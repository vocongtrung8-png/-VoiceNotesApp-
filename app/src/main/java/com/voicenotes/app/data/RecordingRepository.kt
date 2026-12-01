package com.voicenotes.app.data

import android.content.Context
import androidx.lifecycle.LiveData

class RecordingRepository @Inject constructor(
    private val dao: RecordingDao
) {
    val allRecordings: LiveData<List<Recording>> = dao.getAll()

    suspend fun insert(recording: Recording): Long = dao.insert(recording)

    suspend fun update(recording: Recording) = dao.update(recording)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun deleteAll() = dao.deleteAll()

    suspend fun getById(id: Long): Recording? = dao.getById(id)

    suspend fun getAllList(): List<Recording> = dao.getAllList()
}