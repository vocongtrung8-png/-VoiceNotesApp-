#include "whisper_jni.h"
#include <whisper.h>
#include <android/log.h>
#include <cstring>
#include <vector>
#include <string>

#define LOG_TAG "WhisperJNI"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct WhisperContext {
    whisper_context* ctx = nullptr;
    whisper_full_params params;
    std::string last_error;
    JavaVM* jvm = nullptr;
    jobject log_callback = nullptr;
};

static std::string jstring_to_string(JNIEnv* env, jstring jstr) {
    if (!jstr) return "";
    const char* chars = env->GetStringUTFChars(jstr, nullptr);
    std::string result(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return result;
}

static void whisper_log_callback(ggml_log_level level, const char* text, void* user_data) {
    WhisperContext* wctx = static_cast<WhisperContext*>(user_data);
    if (wctx && wctx->log_callback && wctx->jvm) {
        JNIEnv* env = nullptr;
        jint res = wctx->jvm->GetEnv((void**)&env, JNI_VERSION_1_6);
        bool attached = false;
        if (res == JNI_EDETACHED) {
            res = wctx->jvm->AttachCurrentThread(&env, nullptr);
            attached = (res == JNI_OK);
        }
        if (res == JNI_OK && env) {
            jclass callback_class = env->GetObjectClass(wctx->log_callback);
            jmethodID method = env->GetMethodID(callback_class, "onLog", "(ILjava/lang/String;)V");
            if (method) {
                jstring jtext = env->NewStringUTF(text);
                env->CallVoidMethod(wctx->log_callback, method, (jint)level, jtext);
                env->DeleteLocalRef(jtext);
            }
            env->DeleteLocalRef(callback_class);
        }
        if (attached) {
            wctx->jvm->DetachCurrentThread();
        }
    }
    // Also log to Android logcat
    switch (level) {
        case GGML_LOG_LEVEL_DEBUG: LOGD("%s", text); break;
        case GGML_LOG_LEVEL_INFO:  __android_log_print(ANDROID_LOG_INFO, LOG_TAG, "%s", text); break;
        case GGML_LOG_LEVEL_WARN:  __android_log_print(ANDROID_LOG_WARN, LOG_TAG, "%s", text); break;
        case GGML_LOG_LEVEL_ERROR: LOGE("%s", text); break;
        default: LOGD("%s", text); break;
    }
}

JNIEXPORT jlong JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path, jint n_threads
) {
    std::string model = jstring_to_string(env, model_path);
    LOGD("Initializing whisper with model: %s, threads: %d", model.c_str(), n_threads);

    WhisperContext* wctx = new WhisperContext();
    env->GetJavaVM(&wctx->jvm);

    // Default parameters
    wctx->params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    wctx->params.n_threads = n_threads > 0 ? n_threads : 4;
    wctx->params.print_progress = false;
    wctx->params.print_realtime = false;
    wctx->params.print_timestamps = true;
    wctx->params.translate = false;
    wctx->params.language = "zh";  // Default to Chinese
    wctx->params.detect_language = true;
    wctx->params.suppress_blank = true;
    wctx->params.suppress_nst = true;

    // Load model
    wctx->ctx = whisper_init_from_file_with_params(model.c_str(), whisper_context_default_params());
    if (!wctx->ctx) {
        wctx->last_error = "Failed to load model: " + model;
        LOGE("%s", wctx->last_error.c_str());
        delete wctx;
        return 0;
    }

    // Set log callback
    whisper_set_log_callback(wctx->ctx, whisper_log_callback, wctx);

    LOGD("Whisper initialized successfully");
    return reinterpret_cast<jlong>(wctx);
}

JNIEXPORT void JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeFree(
    JNIEnv* env, jobject thiz, jlong ctx_ptr
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (wctx) {
        if (wctx->ctx) {
            whisper_free(wctx->ctx);
        }
        if (wctx->log_callback) {
            env->DeleteGlobalRef(wctx->log_callback);
        }
        delete wctx;
    }
}

JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeTranscribeFile(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jstring audio_path, jstring language
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (!wctx || !wctx->ctx) {
        return env->NewStringUTF("Error: Whisper not initialized");
    }

    std::string audio_file = jstring_to_string(env, audio_path);
    std::string lang = jstring_to_string(env, language);

    LOGD("Transcribing file: %s, language: %s", audio_file.c_str(), lang.c_str());

    // Update language parameter
    if (!lang.empty() && lang != "auto") {
        wctx->params.language = lang.c_str();
        wctx->params.detect_language = false;
    } else {
        wctx->params.detect_language = true;
    }

    // Run transcription
    int result = whisper_full(wctx->ctx, wctx->params, audio_file.c_str());
    if (result != 0) {
        wctx->last_error = "Transcription failed with code: " + std::to_string(result);
        LOGE("%s", wctx->last_error.c_str());
        return env->NewStringUTF(("Error: " + wctx->last_error).c_str());
    }

    // Extract text
    std::string full_text;
    int n_segments = whisper_full_n_segments(wctx->ctx);
    for (int i = 0; i < n_segments; ++i) {
        const char* segment_text = whisper_full_get_segment_text(wctx->ctx, i);
        if (segment_text && *segment_text) {
            if (!full_text.empty()) full_text += " ";
            full_text += segment_text;
        }
    }

    LOGD("Transcription completed, length: %zu", full_text.length());
    return env->NewStringUTF(full_text.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeTranscribeBuffer(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jfloatArray audio_data, jint length, jstring language
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (!wctx || !wctx->ctx) {
        return env->NewStringUTF("Error: Whisper not initialized");
    }

    std::string lang = jstring_to_string(env, language);
    if (!lang.empty() && lang != "auto") {
        wctx->params.language = lang.c_str();
        wctx->params.detect_language = false;
    } else {
        wctx->params.detect_language = true;
    }

    // Get audio data
    jfloat* samples = env->GetFloatArrayElements(audio_data, nullptr);
    if (!samples) {
        return env->NewStringUTF("Error: Failed to get audio data");
    }

    LOGD("Transcribing buffer, length: %d samples", length);

    // Run transcription from buffer
    int result = whisper_full(wctx->ctx, wctx->params, samples, length);
    env->ReleaseFloatArrayElements(audio_data, samples, JNI_ABORT);

    if (result != 0) {
        wctx->last_error = "Buffer transcription failed with code: " + std::to_string(result);
        LOGE("%s", wctx->last_error.c_str());
        return env->NewStringUTF(("Error: " + wctx->last_error).c_str());
    }

    // Extract text
    std::string full_text;
    int n_segments = whisper_full_n_segments(wctx->ctx);
    for (int i = 0; i < n_segments; ++i) {
        const char* segment_text = whisper_full_get_segment_text(wctx->ctx, i);
        if (segment_text && *segment_text) {
            if (!full_text.empty()) full_text += " ";
            full_text += segment_text;
        }
    }

    return env->NewStringUTF(full_text.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeGetLastError(
    JNIEnv* env, jobject thiz, jlong ctx_ptr
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (!wctx) {
        return env->NewStringUTF("Error: Whisper not initialized");
    }
    return env->NewStringUTF(wctx->last_error.c_str());
}

JNIEXPORT void JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeSetLogCallback(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jobject callback
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (wctx) {
        if (wctx->log_callback) {
            env->DeleteGlobalRef(wctx->log_callback);
        }
        if (callback) {
            wctx->log_callback = env->NewGlobalRef(callback);
        } else {
            wctx->log_callback = nullptr;
        }
    }
}