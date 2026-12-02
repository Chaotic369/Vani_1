package com.example.voiceassistant.ai
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class AiOrchestratorTest {
@Test
fun failsOverFromFirstProviderToSecondOnError() = runBlocking {
val client1 = object : AiClient {
override val providerId: String = "groq"
override suspend fun complete(model: String, timeoutMs: Long, request: AiRequest): AiResponse {
return AiResponse(success = false, provider = providerId, model = model, error = "HTTP 429")
}
}
val client2 = object : AiClient {
override val providerId: String = "gemini"
override suspend fun complete(model: String, timeoutMs: Long, request: AiRequest): AiResponse {
return AiResponse(success = true, text = "ok-from-gemini", provider = providerId, model = model)
}
}
val pools = mapOf(
"fast_routing_and_parser" to listOf(
ModelRoute("groq", "llama-3.1-8b-instant", 1500),
ModelRoute("gemini", "gemini-3.1-flash-lite", 2000)
)
)
val orchestrator = AiOrchestrator(
clients = mapOf("groq" to client1, "gemini" to client2),
pools = pools,
circuitBreaker = CircuitBreaker(failureThreshold = 3, cooldownMs = 60_000L)
)
val res = orchestrator.complete("fast_routing_and_parser", AiRequest(prompt = "hi"))
assertTrue(res.success)
assertEquals("gemini", res.provider)
assertEquals("ok-from-gemini", res.text)
}
}
