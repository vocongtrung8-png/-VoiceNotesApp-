package com.voicenotes.app.util

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AudioFileProcessor {
    private const val TAG = "AudioFileProcessor"
    private const val MAX_DURATION_MS = 60 * 60 * 1000 // 1小时

    data class AudioFileInfo(
        val uri: Uri,
        val fileName: String,
        val size: Long,
        val durationMs: Long,
        val mimeType: String
    )

    @Suppress("UNUSED_PARAMETER")
    fun getAudioFileInfo(context: Context, uri: Uri): AudioFileInfo = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val cursor = resolver.query(uri, null, null, null, null)
        var fileName = "unknown"
        var size = 0L
        var mimeType = "audio/*"

        cursor?.use { c ->
            if (c.moveToFirst()) {
                val nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) fileName = c.getString(nameIndex) ?: "unknown"
                if (sizeIndex >= 0) size = c.getLong(sizeIndex)
            }
        }

        mimeType = resolver.getType(uri) ?: "audio/*"

        val durationMs = getAudioDuration(context, uri)

        AudioFileInfo(uri, fileName, size, durationMs, mimeType)
    }

    private fun getAudioDuration(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationStr?.toLong() ?: 0
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get audio duration", e)
            0
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    fun isValidAudioFile(mimeType: String): Boolean {
        return mimeType.startsWith("audio/") ||
            mimeType == "application/ogg" ||
            mimeType == "video/mp4" || // 有些录音是 mp4 容器
            mimeType == "video/3gpp"
    }

    fun getSupportedMimeTypes(): List<String> {
        return listOf(
            "audio/mpeg",      // MP3
            "audio/mp4",       // M4A
            "audio/wav",       // WAV
            "audio/ogg",       // OGG
            "audio/3gpp",      // 3GP
            "audio/amr",       // AMR
            "audio/aac",       // AAC
            "audio/flac",      // FLAC
            "application/ogg",
            "video/mp4",
            "video/3gpp"
        )
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 * 1024 -> String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024))
            bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024))
            bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun formatDuration(ms: Long): String {
        val seconds = (ms / 1000) % 60
        val minutes = (ms / 60000) % 60
        val hours = ms / 3600000
        return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds)
        else String.format("%02d:%02d", minutes, seconds)
    }
}