package com.example.voiceassistant.config
data class AppSecurityConfig(
val sendScreenToAI: String = "on_error_only",
val confirmActions: List<String> = emptyList()
)
data class AppVoiceConfig(
val hints: List<String> = emptyList()
)
data class AppConfigProfile(
val packageName: String,
val aliases: List<String> = emptyList(),
val voice: AppVoiceConfig = AppVoiceConfig(),
val security: AppSecurityConfig = AppSecurityConfig()
)
