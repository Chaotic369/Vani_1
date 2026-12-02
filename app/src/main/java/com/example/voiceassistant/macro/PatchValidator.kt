package com.example.voiceassistant.macro
class PatchValidator {
fun isValid(patch: MacroPatch?): Boolean {
if (patch == null) return false
if (patch.id.isBlank() || patch.name.isBlank()) return false
if (patch.triggers.isEmpty()) return false
if (patch.steps.isEmpty()) return false
return patch.steps.all { it.action.isNotBlank() && it.name.isNotBlank() }
}
}
