package org.futo.voiceinput.shared.tinyasr

import android.content.Context

/** Keeps the recognizer loaded between dictations. All languages share the same model files. */
class ModelManager(
    val context: Context
) {
    private var engine: TinyAsrEngine? = null

    @Synchronized
    @Throws(InvalidModelException::class)
    fun obtainEngine(model: VoiceModel): TinyAsrEngine {
        engine?.let { return it }

        try {
            val (asr, vad) = model.unpack(context)
            return TinyAsrEngine(asr, vad).also { engine = it }
        } catch (e: java.io.IOException) {
            throw InvalidModelException("Could not unpack the model: ${e.message}")
        } catch (e: InvalidModelException) {
            model.discard(context)
            throw e
        }
    }

    fun cancelAll() {
        engine?.cancel()
    }

    suspend fun cleanUp() {
        val current = synchronized(this) { engine.also { engine = null } }
        current?.cancel()
        current?.close()
    }
}
