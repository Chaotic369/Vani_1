package com.example.voiceassistant.stt

import android.content.Context
import java.io.File
import java.io.FileOutputStream

interface SttListener {
    /** Live partial transcript while the user is speaking. */
    fun onPartial(text: String)

    /** Final transcript. [confidence] is 0..1, or -1 when the engine cannot report one. */
    fun onFinal(text: String, confidence: Float)

    fun onError(t: Throwable)
}

/** A streaming speech recogniser fed with 16 kHz mono PCM. */
interface SttEngine {
    val name: String

    /** Loads models. Returns false when the model is missing or fails to initialise. */
    fun load(): Boolean

    fun start(listener: SttListener)
    fun acceptAudio(pcm: ShortArray)

    /** Flushes the current utterance and delivers [SttListener.onFinal]. */
    fun finalizeUtterance()

    fun reset()

    /** Runtime vocabulary (contact names, app labels, aliases) used to bias/snap results. */
    fun setVocabulary(words: List<String>)

    fun close()

}

fun ShortArray.toFloats(): FloatArray {
    val out = FloatArray(size)
    for (i in indices) out[i] = this[i] / 32768f
    return out
}

/**
 * Finds model files either already on disk (internal or app-specific external storage, so
 * large models can be adb-pushed or downloaded) or bundled in assets, which are then copied
 * to internal storage once because native libraries need real file paths.
 */
object ModelLocator {

    fun resolve(context: Context, relPath: String): File? {
        val candidates = listOf(
            File(context.filesDir, relPath),
            File(context.getExternalFilesDir(null), relPath)
        )
        candidates.firstOrNull { it.isDirectory && !it.list().isNullOrEmpty() }?.let { return it }

        val assetChildren = try {
            context.assets.list(relPath)
        } catch (e: Exception) {
            null
        }
        if (!assetChildren.isNullOrEmpty()) {
            val dest = File(context.filesDir, relPath)
            return try {
                copyAssetDir(context, relPath, dest)
                dest
            } catch (e: Exception) {
                null
            }
        }
        return null
    }

    fun resolveFile(context: Context, relPath: String): File? {
        val candidates = listOf(
            File(context.filesDir, relPath),
            File(context.getExternalFilesDir(null), relPath)
        )
        candidates.firstOrNull { it.isFile }?.let { return it }

        return try {
            val dest = File(context.filesDir, relPath)
            dest.parentFile?.mkdirs()
            context.assets.open(relPath).use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            }
            dest
        } catch (e: Exception) {
            null
        }
    }

    private fun copyAssetDir(context: Context, assetPath: String, dest: File) {
        val children = context.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            dest.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            }
        } else {
            dest.mkdirs()
            for (child in children) {
                copyAssetDir(context, "$assetPath/$child", File(dest, child))
            }
        }
    }
}
