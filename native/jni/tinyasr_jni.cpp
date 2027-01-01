// JNI bridge for org.futo.voiceinput.shared.tinyasr.TinyAsrEngine

#include <jni.h>
#include <sched.h>

#include <algorithm>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

#include "tinyasr.h"

#define JNI_METHOD(type, name) \
    extern "C" JNIEXPORT type JNICALL Java_org_futo_voiceinput_shared_tinyasr_TinyAsrEngine_##name

namespace {

constexpr int MAX_THREADS = 4;

struct Engine {
    tinyasr_models *models;
    bool threadsReady;
};

std::string toString(JNIEnv *env, jbyteArray bytes) {
    std::string result(static_cast<size_t>(env->GetArrayLength(bytes)), '\0');
    env->GetByteArrayRegion(bytes, 0, static_cast<jsize>(result.size()),
            reinterpret_cast<jbyte *>(&result[0]));
    return result;
}

jbyteArray toBytes(JNIEnv *env, const char *text) {
    if (!text) return nullptr;
    const jsize size = static_cast<jsize>(strlen(text));
    jbyteArray result = env->NewByteArray(size);
    if (result) env->SetByteArrayRegion(result, 0, size, reinterpret_cast<const jbyte *>(text));
    return result;
}

void setError(JNIEnv *env, jobjectArray error, const char *text) {
    jbyteArray bytes = toBytes(env, text);
    if (bytes) env->SetObjectArrayElement(error, 0, bytes);
}

std::vector<long> readPerCpu(const char *format) {
    std::vector<long> values;
    for (int cpu = 0; cpu < CPU_SETSIZE; cpu++) {
        char path[96];
        snprintf(path, sizeof path, format, cpu);
        FILE *file = fopen(path, "r");
        if (!file) break;
        long value = 0;
        if (fscanf(file, "%ld", &value) != 1) value = 0;
        fclose(file);
        values.push_back(value);
    }
    return values;
}

// Pins the calling thread to the fastest cores and returns how many threads to use.
// The threads that TinyASR starts from it inherit the same cores.
int pinToFastCores() {
    std::vector<long> speed = readPerCpu("/sys/devices/system/cpu/cpu%d/cpu_capacity");
    if (speed.empty()) speed = readPerCpu("/sys/devices/system/cpu/cpu%d/cpufreq/cpuinfo_max_freq");
    if (speed.empty()) return 1;

    const long fastest = *std::max_element(speed.begin(), speed.end());
    if (fastest <= 0) return 1;

    cpu_set_t cores;
    CPU_ZERO(&cores);
    int count = 0;
    for (size_t cpu = 0; cpu < speed.size(); cpu++) {
        if (speed[cpu] * 10 >= fastest * 9) {
            CPU_SET(cpu, &cores);
            count++;
        }
    }
    if (sched_setaffinity(0, sizeof cores, &cores) != 0) return 1;
    return std::min(count, MAX_THREADS);
}

}  // namespace

JNI_METHOD(jlong, nativeLoad)(JNIEnv *env, jobject, jbyteArray asrPath, jbyteArray vadPath,
        jobjectArray error) {
    char message[512] = "";
    tinyasr_models *models = tinyasr_load_file(toString(env, asrPath).c_str(),
            toString(env, vadPath).c_str(), message, sizeof message);
    if (!models) {
        setError(env, error, message);
        return 0;
    }
    return reinterpret_cast<jlong>(new Engine{models, false});
}

JNI_METHOD(void, nativeFree)(JNIEnv *, jobject, jlong handle) {
    Engine *engine = reinterpret_cast<Engine *>(handle);
    tinyasr_free(engine->models);
    delete engine;
}

JNI_METHOD(jlong, nativeFileNew)(JNIEnv *env, jobject, jlong handle, jbyteArray language,
        jbyteArray context, jobjectArray error) {
    Engine *engine = reinterpret_cast<Engine *>(handle);
    if (!engine->threadsReady) {
        tinyasr_set_threads(engine->models, static_cast<uint32_t>(pinToFastCores()));
        engine->threadsReady = true;
    }

    char message[512] = "";
    tinyasr_file *file = tinyasr_file_new(engine->models, toString(env, language).c_str(),
            1 /* greedy */, message, sizeof message);
    if (!file) {
        setError(env, error, message);
        return 0;
    }

    const std::string words = toString(env, context);
    if (!words.empty()) {
        tinyasr_file_set_context(file, words.c_str(), nullptr, nullptr, 0.0f);
    }
    return reinterpret_cast<jlong>(file);
}

JNI_METHOD(void, nativeFilePush)(JNIEnv *env, jobject, jlong file, jfloatArray samples,
        jint offset, jint count) {
    std::vector<float> chunk(static_cast<size_t>(count));
    env->GetFloatArrayRegion(samples, offset, count, chunk.data());
    if (env->ExceptionCheck()) return;
    tinyasr_file_push(reinterpret_cast<tinyasr_file *>(file), chunk.data(), chunk.size());
}

JNI_METHOD(void, nativeFileFinish)(JNIEnv *, jobject, jlong file) {
    tinyasr_file_finish(reinterpret_cast<tinyasr_file *>(file));
}

JNI_METHOD(jbyteArray, nativeFileNext)(JNIEnv *env, jobject, jlong file) {
    return toBytes(env, tinyasr_file_next(reinterpret_cast<tinyasr_file *>(file)));
}

JNI_METHOD(void, nativeFileFree)(JNIEnv *, jobject, jlong file) {
    tinyasr_file_free(reinterpret_cast<tinyasr_file *>(file));
}
