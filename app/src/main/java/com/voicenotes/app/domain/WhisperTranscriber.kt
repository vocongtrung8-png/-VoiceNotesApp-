package com.voicenotes.app.domain

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class WhisperTranscriber(private val context: Context) {
    companion object {
        private const val TAG = "WhisperTranscriber"
        private const val MODEL_FILE_NAME = "ggml-tiny.bin"  // ~75MB, 改为 base.bin 更准确
        private var isLoaded = false
        private var loadError: String? = null
    }

    private var nativeContext: Long = 0
    private var modelPath: String? = null

    init {
        System.loadLibrary("whisper_jni")
    }

    /** 准备模型文件（首次运行从 assets 复制到文件目录） */
    suspend fun prepareModel(): Boolean = withContext(Dispatchers.IO) {
        if (isLoaded && modelPath != null) return@withContext true

        val modelFile = File(context.filesDir, MODEL_FILE_NAME)
        if (!modelFile.exists()) {
            Log.i(TAG, "Copying model from assets...")
            try {
                context.assets.open(MODEL_FILE_NAME).use { input ->
                    FileOutputStream(modelFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Log.i(TAG, "Model copied to: ${modelFile.absolutePath}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to copy model", e)
                loadError = "模型文件复制失败: ${e.message}"
                return@withContext false
            }
        }

        modelPath = modelFile.absolutePath
        val nThreads = Runtime.getRuntime().availableProcessors()
        nativeContext = nativeInit(modelPath!!, nThreads)

        if (nativeContext == 0L) {
            loadError = nativeGetLastError(nativeContext)
            Log.e(TAG, "Failed to init whisper: $loadError")
            return@withContext false
        }

        isLoaded = true
        loadError = null
        Log.i(TAG, "Whisper model loaded successfully")
        true
    }

    /** 转写音频文件 */
    suspend fun transcribeFile(uri: Uri, language: String = "zh"): TranscriptionResult = withContext(Dispatchers.IO) {
        if (!isLoaded) {
            val prepared = prepareModel()
            if (!prepared) {
                return@withContext TranscriptionResult(text = "", error = loadError ?: "模型未加载")
            }
        }

        // 将 URI 内容复制到临时文件（whisper.cpp 需要文件路径）
        val tempFile = createTempAudioFile(uri) ?: return@withContext TranscriptionResult(text = "", error = "无法读取音频文件")

        try {
            val result = nativeTranscribeFile(nativeContext, tempFile.absolutePath, language)
            if (result.startsWith("Error:")) {
                TranscriptionResult(text = "", error = result)
            } else {
                TranscriptionResult(text = result.trim(), confidence = 0.95f)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Transcription error", e)
            TranscriptionResult(text = "", error = e.message ?: "转写异常")
        } finally {
            tempFile.delete()
        }
    }

    /** 转写音频缓冲区（实时流式识别可用） */
    suspend fun transcribeBuffer(audioData: FloatArray, language: String = "zh"): TranscriptionResult = withContext(Dispatchers.IO) {
        if (!isLoaded) {
            val prepared = prepareModel()
            if (!prepared) return@withContext TranscriptionResult(text = "", error = loadError ?: "模型未加载")
        }
        val result = nativeTranscribeBuffer(nativeContext, audioData, audioData.size, language)
        if (result.startsWith("Error:")) TranscriptionResult(text = "", error = result)
        else TranscriptionResult(text = result.trim(), confidence = 0.9f)
    }

    /** 释放资源 */
    fun release() {
        if (nativeContext != 0L) {
            nativeFree(nativeContext)
            nativeContext = 0
            isLoaded = false
        }
    }

    private fun createTempAudioFile(uri: Uri): File? = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "whisper_input_${System.currentTimeMillis()}.wav")
        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null
        tempFile
    }

    // JNI native methods
    external fun nativeInit(modelPath: String, nThreads: Int): Long
    external fun nativeFree(ctx: Long)
    external fun nativeTranscribeFile(ctx: Long, audioPath: String, language: String): String
    external fun nativeTranscribeBuffer(ctx: Long, audioData: FloatArray, length: Int, language: String): String
    external fun nativeGetLastError(ctx: Long): String
    external fun nativeSetLogCallback(ctx: Long, callback: LogCallback)

    interface LogCallback {
        fun onLog(level: Int, message: String)
    }
}