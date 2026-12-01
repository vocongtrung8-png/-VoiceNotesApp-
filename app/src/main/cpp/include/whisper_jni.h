#ifndef WHISPER_JNI_H
#define WHISPER_JNI_H

#include <jni.h>
#include <string>
#include <vector>

#ifdef __cplusplus
extern "C" {
#endif

// Initialize whisper context with model
// Returns pointer to whisper_context (as jlong), or 0 on failure
JNIEXPORT jlong JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path, jint n_threads
);

// Free whisper context
JNIEXPORT void JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeFree(
    JNIEnv* env, jobject thiz, jlong ctx_ptr
);

// Transcribe audio file
// Returns UTF-8 string (transcribed text), or nullptr on failure
JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeTranscribeFile(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jstring audio_path, jstring language
);

// Transcribe audio from buffer (float samples, 16kHz mono)
// Returns UTF-8 string, or nullptr on failure
JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeTranscribeBuffer(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jfloatArray audio_data, jint length, jstring language
);

// Get last error message
JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeGetLastError(
    JNIEnv* env, jobject thiz, jlong ctx_ptr
);

// Set logging callback
JNIEXPORT void JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeSetLogCallback(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jobject callback
);

#ifdef __cplusplus
}
#endif

#endif // WHISPER_JNI_H