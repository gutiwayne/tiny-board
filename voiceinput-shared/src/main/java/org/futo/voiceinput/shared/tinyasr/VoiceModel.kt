package org.futo.voiceinput.shared.tinyasr

import android.content.Context
import androidx.annotation.StringRes
import org.futo.voiceinput.shared.R
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream

private const val ASSET_DIR = "tinyasr"

// Change this whenever tools/tinyasr/fetch.sh points to other model files, so they get unpacked again.
private const val MODEL_VERSION = "688bb321"

/** The bundled TinyASR model, used to recognize one language. */
class VoiceModel(
    @get:StringRes val name: Int,
    /** Language code inside the model file. Spanish can also write English words. */
    val language: String
) {
    /**
     * Unpacks the bundled files into internal storage the first time. TinyASR needs them uncompressed.
     */
    @Throws(IOException::class)
    internal fun unpack(context: Context): Pair<File, File> = synchronized(VoiceModel::class.java) {
        val root = File(context.noBackupFilesDir, ASSET_DIR)
        val dir = File(root, MODEL_VERSION)

        root.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        dir.mkdirs()

        return Pair(unpackFile(context, dir, "asr.bin"), unpackFile(context, dir, "vad.bin"))
    }

    private fun unpackFile(context: Context, dir: File, name: String): File {
        val target = File(dir, name)
        if (target.exists()) return target

        // Written under another name first: an interrupted copy must never look complete
        val partial = File(dir, "$name.part")
        GZIPInputStream(context.assets.open("$ASSET_DIR/$name")).use { input ->
            partial.outputStream().use { output ->
                input.copyTo(output, 64 * 1024)
                output.fd.sync()
            }
        }

        if (!partial.renameTo(target)) throw IOException("Could not move $partial")
        return target
    }

    /** Forgets the unpacked files, so a damaged copy is replaced on the next attempt. */
    internal fun discard(context: Context) {
        File(context.noBackupFilesDir, ASSET_DIR).deleteRecursively()
    }
}

/** Built-in models by keyboard language. */
val BUILTIN_VOICE_MODELS: Map<String, VoiceModel> = mapOf(
    "es" to VoiceModel(R.string.tinyasr_model_name, "es"),
    "en" to VoiceModel(R.string.tinyasr_model_name, "en")
)
