package com.example.voiceassistant.macro
data class MacroStep(
val step: Int,
val name: String,
val action: String,
val targetIdSuffix: String? = null,
val targetText: String? = null,
val targetDesc: String? = null,
val value: String? = null,
val waitFor: String = "window_update",
val timeoutMs: Long = 3000L
)
data class MacroPatch(
val id: String,
val name: String,
val triggers: List<String>,
val slots: List<String> = emptyList(),
val steps: List<MacroStep>
)
