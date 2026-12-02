package com.example.voiceassistant.config
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test
class ConfigMergerTest {
@Test
fun deepMergesNestedObjectsWithOverlayPrecedence() {
val merger = ConfigMerger()
val base = JsonParser.parseString("""{"stt":{"engine":"vosk","vad_threshold":0.5},"x":1}""").asJsonObject
val overlay = JsonParser.parseString("""{"stt":{"vad_threshold":0.7}}""").asJsonObject
val merged = merger.merge(base, overlay)
assertEquals("vosk", merged.getAsJsonObject("stt").get("engine").asString)
assertEquals(0.7, merged.getAsJsonObject("stt").get("vad_threshold").asDouble, 0.0001)
assertEquals(1, merged.get("x").asInt)
}
}
