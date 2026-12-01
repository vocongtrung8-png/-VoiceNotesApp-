#include "whisper_jni.h"
#include <android/log.h>
#include <string>

#define LOG_TAG "WhisperJNI"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct WhisperContext {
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

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeInit(
    JNIEnv* env, jobject thiz, jstring model_path, jint n_threads
) {
    std::string model = jstring_to_string(env, model_path);
    LOGD("Whisper stub init: model=%s, threads=%d", model.c_str(), n_threads);

    WhisperContext* wctx = new WhisperContext();
    env->GetJavaVM(&wctx->jvm);
    return reinterpret_cast<jlong>(wctx);
}

JNIEXPORT void JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeFree(
    JNIEnv* env, jobject thiz, jlong ctx_ptr
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (wctx) {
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
    std::string audio_file = jstring_to_string(env, audio_path);
    std::string lang = jstring_to_string(env, language);
    LOGD("Whisper stub transcribeFile: file=%s, lang=%s", audio_file.c_str(), lang.c_str());
    return env->NewStringUTF("");
}

JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeTranscribeBuffer(
    JNIEnv* env, jobject thiz, jlong ctx_ptr, jfloatArray audio_data, jint length, jstring language
) {
    std::string lang = jstring_to_string(env, language);
    LOGD("Whisper stub transcribeBuffer: len=%d, lang=%s", length, lang.c_str());
    return env->NewStringUTF("");
}

JNIEXPORT jstring JNICALL
Java_com_voicenotes_app_domain_WhisperTranscriber_nativeGetLastError(
    JNIEnv* env, jobject thiz, jlong ctx_ptr
) {
    WhisperContext* wctx = reinterpret_cast<WhisperContext*>(ctx_ptr);
    if (!wctx) {
        return env->NewStringUTF("");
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
        wctx->log_callback = callback ? env->NewGlobalRef(callback) : nullptr;
    }
}

}
