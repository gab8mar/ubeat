#include <jni.h>
#include <cstdint>
#include <memory>
#include "AudioEngine.h"
#include "Mp3Exporter.h"
#include "VoiceDsp.h"

namespace {
std::unique_ptr<ubeat::AudioEngine> gEngine;
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeStart(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (!gEngine) {
        gEngine = std::make_unique<ubeat::AudioEngine>();
    }
    return gEngine->start() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeStop(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (gEngine) {
        gEngine->stop();
    }
}

JNIEXPORT void JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeSetMaxPolyphony(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint polyphony
) {
    if (!gEngine) {
        gEngine = std::make_unique<ubeat::AudioEngine>();
    }
    gEngine->setMaxPolyphony(static_cast<int>(polyphony));
}

JNIEXPORT void JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeLoadSample(
    JNIEnv* env,
    jobject /*thiz*/,
    jint sampleId,
    jfloatArray pcmData,
    jint sampleRate,
    jint rootMidi
) {
    if (!gEngine || pcmData == nullptr) {
        return;
    }
    const jsize len = env->GetArrayLength(pcmData);
    if (len <= 0) {
        return;
    }
    jfloat* raw = env->GetFloatArrayElements(pcmData, nullptr);
    if (raw != nullptr) {
        gEngine->loadSample(
            static_cast<int>(sampleId),
            raw,
            static_cast<size_t>(len),
            static_cast<int>(sampleRate),
            static_cast<int>(rootMidi)
        );
        env->ReleaseFloatArrayElements(pcmData, raw, JNI_ABORT);
    }
}

JNIEXPORT void JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeNoteOn(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint sampleId,
    jint midiNote,
    jfloat velocity,
    jfloat pan
) {
    if (gEngine) {
        gEngine->noteOn(
            static_cast<int>(sampleId),
            static_cast<int>(midiNote),
            static_cast<float>(velocity),
            static_cast<float>(pan)
        );
    }
}

JNIEXPORT void JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeNoteOff(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint sampleId,
    jint midiNote
) {
    if (gEngine) {
        gEngine->noteOff(static_cast<int>(sampleId), static_cast<int>(midiNote));
    }
}

JNIEXPORT void JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeStopAll(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (gEngine) {
        gEngine->stopAll();
    }
}

JNIEXPORT jint JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeGetSampleRate(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gEngine ? static_cast<jint>(gEngine->getSampleRate()) : 44100;
}

JNIEXPORT jstring JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeGetBackendName(JNIEnv* env, jobject /*thiz*/) {
    const std::string name = gEngine ? gEngine->getBackendName() : "Oboe";
    return env->NewStringUTF(name.c_str());
}

JNIEXPORT jint JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeGetActiveVoices(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gEngine ? static_cast<jint>(gEngine->getActiveVoicesCount()) : 0;
}

JNIEXPORT jfloatArray JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeProcessVoice(
    JNIEnv* env,
    jobject /*thiz*/,
    jfloatArray inputPcm,
    jint sampleRate,
    jint presetId,
    jfloat bpm
) {
    if (inputPcm == nullptr) return nullptr;
    const jsize len = env->GetArrayLength(inputPcm);
    if (len <= 0) return nullptr;

    jfloat* raw = env->GetFloatArrayElements(inputPcm, nullptr);
    if (raw == nullptr) return nullptr;

    std::vector<float> processed = ubeat::processVoiceBuffer(
        raw,
        static_cast<size_t>(len),
        static_cast<int>(sampleRate),
        static_cast<int>(presetId),
        static_cast<float>(bpm)
    );
    env->ReleaseFloatArrayElements(inputPcm, raw, JNI_ABORT);

    if (processed.empty()) return nullptr;
    jfloatArray outArray = env->NewFloatArray(static_cast<jsize>(processed.size()));
    if (outArray != nullptr) {
        env->SetFloatArrayRegion(outArray, 0, static_cast<jsize>(processed.size()), processed.data());
    }
    return outArray;
}

JNIEXPORT jlong JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeMp3Open(
    JNIEnv* env,
    jobject /*thiz*/,
    jstring outputPath,
    jint sampleRate,
    jint bitrateKbps
) {
    if (outputPath == nullptr) return 0L;
    const char* rawPath = env->GetStringUTFChars(outputPath, nullptr);
    if (rawPath == nullptr) return 0L;
    void* handle = ubeat::openMp3Encoder(
        rawPath,
        static_cast<int>(sampleRate),
        static_cast<int>(bitrateKbps)
    );
    env->ReleaseStringUTFChars(outputPath, rawPath);
    return reinterpret_cast<jlong>(handle);
}

JNIEXPORT jint JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeMp3Write(
    JNIEnv* env,
    jobject /*thiz*/,
    jlong handle,
    jfloatArray leftChannel,
    jfloatArray rightChannel,
    jint frames
) {
    if (handle == 0L || leftChannel == nullptr || rightChannel == nullptr || frames <= 0) {
        return -1;
    }
    jfloat* leftPtr = env->GetFloatArrayElements(leftChannel, nullptr);
    jfloat* rightPtr = env->GetFloatArrayElements(rightChannel, nullptr);
    int result = -1;
    if (leftPtr != nullptr && rightPtr != nullptr) {
        result = ubeat::writeMp3Float(
            reinterpret_cast<void*>(handle),
            leftPtr,
            rightPtr,
            static_cast<int>(frames)
        );
    }
    if (leftPtr != nullptr) env->ReleaseFloatArrayElements(leftChannel, leftPtr, JNI_ABORT);
    if (rightPtr != nullptr) env->ReleaseFloatArrayElements(rightChannel, rightPtr, JNI_ABORT);
    return static_cast<jint>(result);
}

JNIEXPORT jboolean JNICALL
Java_com_ubeat_app_audio_NativeAudioEngine_nativeMp3Close(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jlong handle
) {
    if (handle == 0L) return JNI_FALSE;
    return ubeat::closeMp3Encoder(reinterpret_cast<void*>(handle)) ? JNI_TRUE : JNI_FALSE;
}

}  // extern "C"
