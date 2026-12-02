package com.example.voiceassistant.router
import org.junit.Assert.assertEquals
import org.junit.Test
class ExecutionRouterTest {
@Test
fun routeResultDefaultsAreConsistent() {
val r = RouteResult(handled = true, summary = "Opened", trace = null)
assertEquals(true, r.handled)
assertEquals("Opened", r.summary)
}
}
