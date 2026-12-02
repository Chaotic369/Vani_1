package com.example.voiceassistant.bridge
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
data class OcrTextMatch(
val text: String,
val bounds: Rect
)
class OcrBridge {
private val recognizer by lazy {
TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
}
suspend fun recognizeAll(bitmap: Bitmap): List<OcrTextMatch> = suspendCancellableCoroutine { cont ->
val image = InputImage.fromBitmap(bitmap, 0)
recognizer.process(image)
.addOnSuccessListener { visionText ->
val matches = ArrayList<OcrTextMatch>()
for (block in visionText.textBlocks) {
for (line in block.lines) {
line.boundingBox?.let { box ->
matches.add(OcrTextMatch(text = line.text, bounds = box))
}
}
}
if (cont.isActive) cont.resume(matches)
}
.addOnFailureListener {
if (cont.isActive) cont.resume(emptyList())
}
}
suspend fun findText(bitmap: Bitmap, query: String): OcrTextMatch? {
val q = query.trim().lowercase()
if (q.isEmpty()) return null
val all = recognizeAll(bitmap)
return all.firstOrNull { it.text.lowercase() == q }
?: all.firstOrNull { it.text.lowercase().contains(q) }
}
}
