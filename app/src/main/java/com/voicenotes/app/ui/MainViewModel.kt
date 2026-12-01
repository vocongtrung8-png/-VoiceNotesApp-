package com.voicenotes.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.voicenotes.app.data.Recording
import com.voicenotes.app.data.RecordingRepository
import com.voicenotes.app.domain.FileTranscriptionService
import com.voicenotes.app.domain.LocalTextProcessor
import com.voicenotes.app.domain.SpeechRecognitionService
import com.voicenotes.app.domain.TextProcessor
import com.voicenotes.app.util.AudioFileProcessor
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Channel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: RecordingRepository,
    private val textProcessor: TextProcessor,
    private val fileTranscriptionService: FileTranscriptionService,
    @ApplicationContext private val context: Context,
    private val application: Application
) : AndroidViewModel(application) {

    private val _recordings = repository.allRecordings
    val recordings: LiveData<List<Recording>> = _recordings

    private val _recordingState = MutableLiveData<RecordingState>(RecordingState.Idle)
    val recordingState: LiveData<RecordingState> = _recordingState

    private val _partialText = MutableLiveData<String>("")
    val partialText: LiveData<String> = _partialText

    private val _fileTranscriptionState = MutableLiveData<FileTranscriptionState>(FileTranscriptionState.Idle)
    val fileTranscriptionState: LiveData<FileTranscriptionState> = _fileTranscriptionState

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private var speechService: SpeechRecognitionService? = null
    private var resultChannel: Channel<String>? = null
    private var recognitionJob: Job? = null
    private var currentRecording: Recording? = null
    private var startTime: Long = 0

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("voicenotes_prefs", Context.MODE_PRIVATE)
    }

    private val summarizePrompt: String
        get() = prefs.getString("summarize_prompt", context.getString(R.string.default_summarize_prompt))!!

    private val autoSummarize: Boolean
        get() = prefs.getBoolean("auto_summarize", true)

    private val language: String
        get() = prefs.getString("language", "zh-CN")!!

    init {
        observeRecordings()
    }

    private fun observeRecordings() {
        viewModelScope.launch {
            _recordings.observeForever { }
        }
    }

    // ========== Live Recording ==========

    fun toggleRecording() {
        when (val state = _recordingState.value) {
            is RecordingState.Idle -> startRecording()
            is RecordingState.Recording -> stopRecording()
            is RecordingState.Processing -> {}
        }
    }

    private fun startRecording() {
        _recordingState.value = RecordingState.Recording
        _partialText.value = ""
        _errorMessage.value = null
        startTime = System.currentTimeMillis()
        currentRecording = Recording(
            originalText = "",
            keyPoints = "",
            durationMs = 0,
            language = language,
            isProcessing = false
        )

        val intent = Intent(context, SpeechRecognitionService::class.java).apply {
            action = SpeechRecognitionService.ACTION_START
        }
        context.startForegroundService(intent)

        speechService = (context.getSystemService(SpeechRecognitionService::class.java))
        if (speechService == null) {
            val bindIntent = Intent(context, SpeechRecognitionService::class.java)
            context.bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE)
        }

        recognitionJob = viewModelScope.launch {
            resultChannel = speechService?.getResultChannel()
            resultChannel?.consumeEach { result ->
                handleRecognitionResult(result)
            }
        }
    }

    private val serviceConnection = object : android.content.ServiceConnection {
        override fun onServiceConnected(name: android.content.ComponentName?, service: android.os.IBinder?) {}
        override fun onServiceDisconnected(name: android.content.ComponentName?) {}
    }

    private fun handleRecognitionResult(result: String) {
        if (result.startsWith("ERROR:")) {
            _errorMessage.value = result.substringAfter(": ").trim()
            stopRecordingInternal()
            return
        }

        if (result.startsWith("PARTIAL:")) {
            _partialText.value = result.substringAfter(": ").trim()
            return
        }

        // Final result
        _partialText.value = ""
        currentRecording = currentRecording?.copyWith(
            originalText = result,
            durationMs = System.currentTimeMillis() - startTime
        )
        _recordingState.value = RecordingState.Processing

        if (autoSummarize && result.isNotBlank()) {
            viewModelScope.launch {
                val keyPoints = textProcessor.extractKeyPoints(result, summarizePrompt)
                currentRecording = currentRecording?.copyWith(
                    keyPoints = keyPoints,
                    isProcessing = false
                )
                saveRecording()
            }
        } else {
            currentRecording = currentRecording?.copyWith(isProcessing = false)
            saveRecording()
        }
    }

    private fun stopRecording() {
        val intent = Intent(context, SpeechRecognitionService::class.java).apply {
            action = SpeechRecognitionService.ACTION_STOP
        }
        context.startService(intent)
        stopRecordingInternal()
    }

    private fun stopRecordingInternal() {
        recognitionJob?.cancel()
        recognitionJob = null
        resultChannel?.close()
        resultChannel = null

        val intent = Intent(context, SpeechRecognitionService::class.java)
        context.stopService(intent)

        if (currentRecording?.originalText?.isBlank() == true) {
            _recordingState.value = RecordingState.Idle
            currentRecording = null
        }
    }

    private fun saveRecording() {
        currentRecording?.let { recording ->
            viewModelScope.launch {
                if (recording.id == 0L) {
                    val id = repository.insert(recording)
                    currentRecording = recording.copy(id = id)
                } else {
                    repository.update(recording)
                }
                _recordingState.value = RecordingState.Idle
            }
        }
    }

    // ========== File Transcription ==========

    fun transcribeAudioFile(uri: Uri) {
        // Validate file
        val audioInfo = AudioFileProcessor.getAudioFileInfo(context, uri)
        
        if (!AudioFileProcessor.isValidAudioFile(audioInfo.mimeType)) {
            _errorMessage.value = "不支持的音频格式: ${audioInfo.mimeType}"
            return
        }

        if (audioInfo.durationMs > AudioFileProcessor.MAX_DURATION_MS) {
            _errorMessage.value = "音频时长超过限制 (最大 1 小时)"
            return
        }

        _fileTranscriptionState.value = FileTranscriptionState.Processing(audioInfo.fileName)
        _errorMessage.value = null

        viewModelScope.launch {
            val result = fileTranscriptionService.transcribeFile(uri, language)
            
            if (result.isSuccess) {
                val recording = Recording(
                    originalText = result.text,
                    keyPoints = "",
                    durationMs = audioInfo.durationMs,
                    language = language,
                    isProcessing = autoSummarize
                )
                
                val id = repository.insert(recording)
                currentRecording = recording.copy(id = id)
                
                if (autoSummarize && result.text.isNotBlank()) {
                    val keyPoints = textProcessor.extractKeyPoints(result.text, summarizePrompt)
                    currentRecording = currentRecording?.copyWith(
                        keyPoints = keyPoints,
                        isProcessing = false
                    )
                    repository.update(currentRecording!!)
                }
                
                _fileTranscriptionState.value = FileTranscriptionState.Completed
            } else {
                _errorMessage.value = result.error ?: "转写失败"
                _fileTranscriptionState.value = FileTranscriptionState.Error(result.error ?: "未知错误")
            }
        }
    }

    fun deleteRecording(recording: Recording) {
        viewModelScope.launch {
            repository.deleteById(recording.id)
        }
    }

    fun updateRecording(recording: Recording) {
        viewModelScope.launch {
            repository.update(recording)
        }
    }

    fun getSummarizePrompt(): String = summarizePrompt
    fun getAutoSummarize(): Boolean = autoSummarize
    fun getLanguage(): String = language

    override fun onCleared() {
        recognitionJob?.cancel()
        resultChannel?.close()
        super.onCleared()
    }
}

sealed interface RecordingState {
    data class Idle : RecordingState
    data class Recording : RecordingState
    data class Processing : RecordingState
}

sealed interface FileTranscriptionState {
    data class Idle : FileTranscriptionState
    data class Processing(val fileName: String) : FileTranscriptionState
    data class Completed : FileTranscriptionState
    data class Error(val message: String) : FileTranscriptionState
}