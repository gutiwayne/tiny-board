package org.futo.voiceinput.shared.tinyasr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.futo.voiceinput.shared.types.InferenceState
import org.futo.voiceinput.shared.types.ModelInferenceCallback

class VoiceModelRunner(
    private val modelManager: ModelManager
) {
    @Throws(InvalidModelException::class)
    suspend fun preload(model: VoiceModel) {
        withContext(Dispatchers.Default) { modelManager.obtainEngine(model) }
    }

    @Throws(InferenceCancelledException::class, InvalidModelException::class)
    suspend fun run(
        samples: FloatArray,
        model: VoiceModel,
        personalWords: List<String>,
        callback: ModelInferenceCallback
    ): String {
        callback.updateStatus(InferenceState.LoadingModel)
        val engine = withContext(Dispatchers.Default) { modelManager.obtainEngine(model) }

        callback.updateStatus(InferenceState.Encoding)
        return engine.infer(samples, model.language, personalWords) { callback.partialResult(it) }
    }

    fun cancelAll() {
        modelManager.cancelAll()
    }
}
