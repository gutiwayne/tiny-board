package org.futo.voiceinput.shared.tinyasr

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

class InferenceCancelledException : Exception()
class InvalidModelException(message: String) : Exception(message)

// The native code pins this thread to the fast cores, so nothing else may run on it
@OptIn(DelicateCoroutinesApi::class)
private val inferenceContext = newSingleThreadContext("tinyasr-inference")

private const val SAMPLE_RATE = 16000

// Recognition can only be cancelled between chunks
private const val CHUNK_SAMPLES = SAMPLE_RATE

// Without some silence before it, the first word can get lost
private const val LEADING_SILENCE_SAMPLES = SAMPLE_RATE / 2

/** A loaded TinyASR model. Recognitions run one at a time. */
class TinyAsrEngine @Throws(InvalidModelException::class) constructor(asr: File, vad: File) {
    private var handle: Long

    @Volatile
    private var cancelled = false

    init {
        try {
            System.loadLibrary("tinyasr_jni")
        } catch (e: UnsatisfiedLinkError) {
            throw InvalidModelException("The TinyASR library is missing: ${e.message}")
        }

        val error = arrayOfNulls<ByteArray>(1)
        handle = nativeLoad(asr.path.encodeToByteArray(), vad.path.encodeToByteArray(), error)
        if (handle == 0L) {
            throw InvalidModelException(error[0]?.decodeToString() ?: "Unknown error")
        }
    }

    /**
     * @param samples mono audio at 16 kHz
     * @param personalWords words to prefer when the audio is ambiguous
     */
    @Throws(InferenceCancelledException::class, InvalidModelException::class)
    suspend fun infer(
        samples: FloatArray,
        language: String,
        personalWords: List<String>,
        onPartialResult: (String) -> Unit
    ): String = withContext(inferenceContext) {
        // Closed to free memory after this dictation had already obtained it
        if (handle == 0L) throw InferenceCancelledException()
        cancelled = false

        val error = arrayOfNulls<ByteArray>(1)
        val recording = nativeFileNew(
            handle,
            language.encodeToByteArray(),
            personalWords.joinToString(", ").encodeToByteArray(),
            error
        )
        if (recording == 0L) {
            throw InvalidModelException(error[0]?.decodeToString() ?: "Unknown error")
        }

        try {
            val transcript = Transcript()

            // Takes the words that are ready, until more audio is needed
            fun drain() {
                while (true) {
                    if (cancelled) throw InferenceCancelledException()
                    val words = nativeFileNext(recording) ?: break
                    transcript.addWords(words.decodeToString())
                    onPartialResult(transcript.text)
                }
            }

            nativeFilePush(recording, FloatArray(LEADING_SILENCE_SAMPLES), 0, LEADING_SILENCE_SAMPLES)
            for (position in samples.indices step CHUNK_SAMPLES) {
                nativeFilePush(recording, samples, position, min(CHUNK_SAMPLES, samples.size - position))
                drain()
            }
            nativeFileFinish(recording)
            drain()

            transcript.text
        } finally {
            nativeFileFree(recording)
        }
    }

    fun cancel() {
        cancelled = true
    }

    suspend fun close() = withContext(inferenceContext) {
        if (handle != 0L) nativeFree(handle)
        handle = 0L
    }

    // Text crosses as UTF-8 bytes: JNI strings use a different encoding
    private external fun nativeLoad(asrPath: ByteArray, vadPath: ByteArray, error: Array<ByteArray?>): Long
    private external fun nativeFree(handle: Long)
    private external fun nativeFileNew(handle: Long, language: ByteArray, context: ByteArray, error: Array<ByteArray?>): Long
    private external fun nativeFilePush(recording: Long, samples: FloatArray, offset: Int, count: Int)
    private external fun nativeFileFinish(recording: Long)
    private external fun nativeFileNext(recording: Long): ByteArray?
    private external fun nativeFileFree(recording: Long)
}
