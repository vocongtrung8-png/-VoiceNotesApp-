package com.voicenotes.app.domain

import android.content.Context
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface FileTranscriptionService {
    suspend fun transcribeFile(uri: Uri, language: String): TranscriptionResult
    fun isAvailable(): Boolean
    fun prepare(): Boolean
    fun release()
}

data class TranscriptionResult(
    val text: String,
    val confidence: Float = 1.0f,
    val error: String? = null
) {
    val isSuccess: Boolean
        get() = error == null && text.isNotBlank()
}

class WhisperFileTranscriptionService @Inject constructor(
    private val context: Context
) : FileTranscriptionService, LifecycleObserver {

    private val whisper = WhisperTranscriber(context)
    private var isPrepared = false

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        release()
    }

    override suspend fun transcribeFile(uri: Uri, language: String): TranscriptionResult = withContext(Dispatchers.IO) {
        if (!isPrepared) {
            val prepared = whisper.prepareModel()
            if (!prepared) {
                return@withContext TranscriptionResult(
                    text = "",
                    error = "Whisper 模型加载失败，请检查是否已放入 assets/ggml-tiny.bin"
                )
            }
            isPrepared = true
        }
        whisper.transcribeFile(uri, language)
    }

    override fun isAvailable(): Boolean = isPrepared

    override fun prepare(): Boolean {
        if (isPrepared) return true
        // 同步准备（用于预加载）
        // 注意：实际应用中建议用 suspend 函数
        return false
    }

    override fun release() {
        whisper.release()
        isPrepared = false
    }
}

// 占位实现（无模型时的降级方案）
class PlaceholderFileTranscriptionService : FileTranscriptionService {
    override suspend fun transcribeFile(uri: Uri, language: String): TranscriptionResult = withContext(Dispatchers.IO) {
        TranscriptionResult(
            text = "",
            error = "未配置本地模型。请下载 ggml-tiny.bin 到 assets 目录，或配置云端 API。"
        )
    }

    override fun isAvailable(): Boolean = false
    override fun prepare(): Boolean = false
    override fun release() {}
}