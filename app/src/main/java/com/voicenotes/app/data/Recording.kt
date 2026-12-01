package com.voicenotes.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "recordings")
@Serializable
data class Recording(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalText: String = "",
    val keyPoints: String = "",
    val durationMs: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val language: String = "zh-CN",
    val isProcessing: Boolean = false
) {
    fun copyWith(
        originalText: String = this.originalText,
        keyPoints: String = this.keyPoints,
        durationMs: Long = this.durationMs,
        updatedAt: Long = System.currentTimeMillis(),
        isProcessing: Boolean = this.isProcessing
    ): Recording = Recording(
        id = this.id,
        originalText = originalText,
        keyPoints = keyPoints,
        durationMs = durationMs,
        createdAt = this.createdAt,
        updatedAt = updatedAt,
        language = this.language,
        isProcessing = isProcessing
    )
}