package com.voicenotes.app.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface RecordingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: Recording): Long

    @Update
    suspend fun update(recording: Recording): Int

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM recordings")
    suspend fun deleteAll()

    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun getAll(): LiveData<List<Recording>>

    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    suspend fun getAllList(): List<Recording>

    @Query("SELECT * FROM recordings WHERE id = :id")
    suspend fun getById(id: Long): Recording?
}