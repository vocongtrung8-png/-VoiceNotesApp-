package com.voicenotes.app.di

import android.content.Context
import com.voicenotes.app.data.AppDatabase
import com.voicenotes.app.data.RecordingDao
import com.voicenotes.app.data.RecordingRepository
import com.voicenotes.app.domain.FileTranscriptionService
import com.voicenotes.app.domain.LocalTextProcessor
import com.voicenotes.app.domain.TextProcessor
import com.voicenotes.app.domain.WhisperFileTranscriptionService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }

    @Provides
    @Singleton
    fun provideRecordingDao(database: AppDatabase): RecordingDao {
        return database.recordingDao()
    }

    @Provides
    @Singleton
    fun provideRecordingRepository(dao: RecordingDao): RecordingRepository {
        return RecordingRepository(dao)
    }

    @Provides
    @Singleton
    fun provideTextProcessor(): TextProcessor {
        return LocalTextProcessor()
    }

    @Provides
    @Singleton
    fun provideFileTranscriptionService(@ApplicationContext context: Context): FileTranscriptionService {
        return WhisperFileTranscriptionService(context)
    }
}