package com.voicenotes.app.domain

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.LifecycleOwner
import com.voicenotes.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

class SpeechRecognitionService : Service(), LifecycleOwner, RecognitionListener {

    private val TAG = "SpeechRecognitionService"
    private var speechRecognizer: SpeechRecognizer? = null
    private var currentIntent: Intent? = null
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var resultChannel: Channel<String>? = null
    private var startTime: Long = 0
    private var isRecording = false
    private var notificationId = 1001
    private var language = "zh-CN"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START -> startRecording()
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording() {
        if (isRecording) return
        isRecording = true
        startTime = System.currentTimeMillis()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500)
        }
        currentIntent = intent

        resultChannel = Channel<String>(Channel.UNLIMITED)

        showRecordingNotification()
        speechRecognizer?.startListening(intent)
    }

    private fun stopRecording() {
        if (!isRecording) return
        isRecording = false
        speechRecognizer?.stopListening()
        hideNotification()
    }

    private fun showRecordingNotification() {
        val notification = buildRecordingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(notificationId, notification)
        }
    }

    private fun buildRecordingNotification(): Notification {
        val stopIntent = Intent(this, SpeechRecognitionService::class.java).setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val duration = System.currentTimeMillis() - startTime
        val seconds = (duration / 1000) % 60
        val minutes = (duration / 60000)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("正在录音")
            .setContentText(String.format("%02d:%02d 点击停止", minutes, seconds))
            .setOngoing(true)
            .addAction(R.drawable.ic_stop, "停止", stopPendingIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun hideNotification() {
        stopForeground(true)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "语音识别",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "语音识别服务通知"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    // RecognitionListener callbacks
    override fun onReadyForSpeech(params: android.os.Bundle?) {
        Log.d(TAG, "onReadyForSpeech")
    }

    override fun onBeginningOfSpeech() {
        Log.d(TAG, "onBeginningOfSpeech")
    }

    override fun onRmsChanged(rmsdB: Float) {
        // Update notification with RMS if needed
    }

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {
        Log.d(TAG, "onEndOfSpeech")
    }

    override fun onError(error: Int) {
        Log.e(TAG, "Speech recognition error: $error")
        val errorMsg = when (error) {
            SpeechRecognizer.ERROR_NETWORK -> "网络错误"
            SpeechRecognizer.ERROR_AUDIO -> "音频错误"
            SpeechRecognizer.ERROR_SERVER -> "服务器错误"
            SpeechRecognizer.ERROR_CLIENT -> "客户端错误"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "语音超时"
            SpeechRecognizer.ERROR_NO_MATCH -> "未识别到语音"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "识别器忙碌"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "权限不足"
            else -> "未知错误 ($error)"
        }
        scope.launch { resultChannel?.trySend("ERROR: $errorMsg") }
    }

    override fun onResults(results: android.os.Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val finalText = matches?.firstOrNull() ?: ""
        Log.d(TAG, "Final result: $finalText")
        scope.launch { resultChannel?.trySend(finalText) }
    }

    override fun onPartialResults(partialResults: android.os.Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val partialText = matches?.firstOrNull() ?: ""
        if (partialText.isNotBlank()) {
            scope.launch { resultChannel?.trySend("PARTIAL: $partialText") }
        }
    }

    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.coroutineContext.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        hideNotification()
        super.onDestroy()
    }

    override fun getLifecycle(): Lifecycle = lifecycleRegistry

    fun getResultChannel(): Channel<String>? = resultChannel

    fun setLanguage(lang: String) {
        language = lang
    }

    companion object {
        const val ACTION_START = "com.voicenotes.app.START_RECORDING"
        const val ACTION_STOP = "com.voicenotes.app.STOP_RECORDING"
        const val CHANNEL_ID = "speech_recognition_channel"
    }
}