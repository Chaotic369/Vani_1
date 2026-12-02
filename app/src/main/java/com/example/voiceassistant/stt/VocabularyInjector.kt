package com.example.voiceassistant.stt

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.voiceassistant.App
import com.example.voiceassistant.text.TextNormalizer
import com.example.voiceassistant.text.Transliterator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

/**
 * Builds the runtime vocabulary (contacts, installed app labels, aliases, per-app keywords) and
 * snaps near-miss recogniser output onto it. This works without retraining any model: the engines
 * call [snap] on their final text with the vocabulary supplied via [SttEngine.setVocabulary].
 */
class VocabularyInjector(private val context: Context) {

    suspend fun build(): List<String> = withContext(Dispatchers.IO) {
        val raw = LinkedHashSet<String>()

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                context.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                    null, null, null
                )?.use { c ->
                    while (c.moveToNext()) c.getString(0)?.let { raw.add(it) }
                }
            }
        }

        runCatching {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcher, 0).forEach { raw.add(it.loadLabel(pm).toString()) }
        }

        val app = App.instance
        runCatching { raw.addAll(app.aliasManager.allAliases().keys) }
        runCatching {
            app.configManager.allApps().forEach { a ->
                raw.addAll(a.match.aliases)
                raw.addAll(a.voice.vocabulary)
            }
        }

        raw.map { TextNormalizer.clean(it) }
            .filter { it.isNotBlank() }
            .flatMap { listOf(it, Transliterator.alternate(it)) }
            .distinct()
            .take(MAX_TERMS)
    }

    companion object {
        private const val MAX_TERMS = 5000

        /**
         * Replaces tokens that are within a small edit distance of a vocabulary word with that
         * word, e.g. "rahool" -> "rahul". Only tokens of 4+ characters are touched so that
         * short command words are never rewritten.
         */
        fun snap(text: String, vocabulary: Collection<String>): String {
            if (text.isBlank() || vocabulary.isEmpty()) return text
            val words = HashSet<String>()
            for (v in vocabulary) {
                for (part in v.lowercase().split(' ')) if (part.length >= 4) words.add(part)
            }
            if (words.isEmpty()) return text

            return text.split(' ').joinToString(" ") { token ->
                if (token.length < 4 || token in words) {
                    token
                } else {
                    val maxDist = if (token.length >= 8) 2 else 1
                    var best: String? = null
                    var bestDist = maxDist + 1
                    for (w in words) {
                        if (abs(w.length - token.length) > maxDist) continue
                        val d = levenshtein(token, w, maxDist)
                        if (d < bestDist) {
                            bestDist = d
                            best = w
                        }
                    }
                    if (best != null && bestDist <= maxDist) best else token
                }
            }
        }

        private fun levenshtein(a: String, b: String, limit: Int): Int {
            var prev = IntArray(b.length + 1) { it }
            var cur = IntArray(b.length + 1)
            for (i in 1..a.length) {
                cur[0] = i
                var rowMin = cur[0]
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                    if (cur[j] < rowMin) rowMin = cur[j]
                }
                if (rowMin > limit) return limit + 1
                val tmp = prev; prev = cur; cur = tmp
            }
            return prev[b.length]
        }
    }
}
