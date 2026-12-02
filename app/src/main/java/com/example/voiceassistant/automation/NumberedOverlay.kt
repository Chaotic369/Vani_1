package com.example.voiceassistant.automation
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
data class OverlayBadge(
val index: Int,
val x: Float,
val y: Float,
val label: String? = null
)
class NumberedOverlay(private val context: Context) {
private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
private val handler = Handler(Looper.getMainLooper())
private var overlayView: BadgeCanvasView? = null
private var currentBadges: List<OverlayBadge> = emptyList()
fun show(badges: List<OverlayBadge>, autoDismissMs: Long = 8000L) {
currentBadges = badges
handler.post {
dismissInternal()
val view = BadgeCanvasView(context, badges)
val params = WindowManager.LayoutParams(
WindowManager.LayoutParams.MATCH_PARENT,
WindowManager.LayoutParams.MATCH_PARENT,
WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.TRANSLUCENT
).apply {
gravity = Gravity.TOP or Gravity.START
}
try {
windowManager.addView(view, params)
overlayView = view
} catch (_: Exception) {
overlayView = null
}
handler.removeCallbacksAndMessages(null)
if (autoDismissMs > 0L) {
handler.postDelayed({ dismiss() }, autoDismissMs)
}
}
}
fun dismiss() {
handler.post { dismissInternal() }
}
fun badgeAt(index: Int): OverlayBadge? = currentBadges.firstOrNull { it.index == index }
private fun dismissInternal() {
overlayView?.let { v ->
try {
windowManager.removeView(v)
} catch (_: Exception) {
}
}
overlayView = null
}
private class BadgeCanvasView(
ctx: Context,
private val badges: List<OverlayBadge>
) : View(ctx) {
private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
color = Color.parseColor("#E600FF88")
style = Paint.Style.FILL
}
private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
color = Color.parseColor("#FF000000")
style = Paint.Style.STROKE
strokeWidth = 3f
}
private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
color = Color.parseColor("#FF000000")
textSize = 30f
isFakeBoldText = true
textAlign = Paint.Align.CENTER
}
override fun onDraw(canvas: Canvas) {
super.onDraw(canvas)
for (b in badges) {
val label = b.index.toString()
val halfW = maxOf(24f, textPaint.measureText(label) * 0.65f + 10f)
val halfH = 20f
val left = (b.x - halfW).coerceAtLeast(4f)
val top = (b.y - halfH).coerceAtLeast(4f)
val right = (b.x + halfW).coerceAtMost(width - 4f)
val bottom = (b.y + halfH).coerceAtMost(height - 4f)
val rect = RectF(left, top, right, bottom)
canvas.drawRoundRect(rect, 10f, 10f, boxPaint)
canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
canvas.drawText(label, rect.centerX(), rect.centerY() + 10f, textPaint)
}
}
}
}
