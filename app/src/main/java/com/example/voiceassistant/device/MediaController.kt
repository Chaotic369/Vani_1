package com.example.voiceassistant.device
import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
class MediaController(private val context: Context) {
private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
fun sendKey(keyCode: Int): Boolean {
return try {
audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
true
} catch (_: Exception) {
false
}
}
fun playPause(): Boolean = sendKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
fun next(): Boolean = sendKey(KeyEvent.KEYCODE_MEDIA_NEXT)
fun previous(): Boolean = sendKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
fun volumeUp(): Boolean {
audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
return true
}
fun volumeDown(): Boolean {
audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
return true
}
}
