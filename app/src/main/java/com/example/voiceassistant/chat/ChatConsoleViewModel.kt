package com.example.voiceassistant.chat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.voiceassistant.AppContainer
import com.example.voiceassistant.ai.AiRequest
import com.example.voiceassistant.macro.MacroPatch
import com.example.voiceassistant.router.RouteResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class ChatUiState(
val threadId: String = "default_thread",
val messages: List<ChatMessageItem> = emptyList(),
val isStreaming: Boolean = false,
val statusLabel: String = "Ready",
val selectedProviderOverride: String? = null,
val pendingConfirmation: PendingActionConfirmation? = null,
val pendingMacroPatch: MacroPatch? = null
)
class ChatConsoleViewModel(
private val container: AppContainer
) : ViewModel() {
private val _uiState = MutableStateFlow(ChatUiState())
val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()
private var activeJob: Job? = null
init {
viewModelScope.launch {
container.chatRepository.observeMessages(_uiState.value.threadId).collect { items ->
_uiState.update { it.copy(messages = items) }
}
}
}
fun selectProviderOverride(provider: String?) {
_uiState.update { it.copy(selectedProviderOverride = provider) }
}
fun sendMessage(rawText: String, agentMode: Boolean = true) {
val text = rawText.trim()
if (text.isEmpty()) return
activeJob?.cancel()
activeJob = viewModelScope.launch {
val threadId = _uiState.value.threadId
container.chatRepository.appendUserMessage(threadId, text)
_uiState.update { it.copy(isStreaming = true, statusLabel = "Routing...") }
if (agentMode) {
val routeResult: RouteResult = container.executionRouter.route(text) { step ->
_uiState.update { it.copy(statusLabel = step) }
}
if (routeResult.requiresConfirmation && routeResult.pendingConfirmation != null) {
_uiState.update {
it.copy(
isStreaming = false,
statusLabel = "Awaiting confirmation",
pendingConfirmation = routeResult.pendingConfirmation
)
}
return@launch
}
if (routeResult.handled) {
container.chatRepository.appendAssistantMessage(
threadId = threadId,
text = routeResult.summary,
trace = routeResult.trace
)
_uiState.update { it.copy(isStreaming = false, statusLabel = "Done") }
return@launch
}
}
val assistantMsgId = container.chatRepository.createStreamingAssistantMessage(threadId)
val sb = StringBuilder()
val pool = if (agentMode) "chat_and_agent" else "fallback_general"
val resp = container.aiOrchestrator.stream(
poolName = pool,
preferredProvider = _uiState.value.selectedProviderOverride,
request = AiRequest(
prompt = text,
systemPrompt = "You are a helpful, concise voice and screen assistant.",
stream = true
),
onStatus = { status ->
_uiState.update { it.copy(statusLabel = status) }
},
onToken = { chunk ->
sb.append(chunk)
container.chatRepository.updateStreamingMessage(assistantMsgId, sb.toString())
}
)
val finalText = if (resp.success && !resp.text.isNullOrBlank()) {
resp.text
} else if (sb.isNotEmpty()) {
sb.toString()
} else {
"Error: ${resp.error ?: "All AI providers failed"}"
}
container.chatRepository.finalizeMessage(assistantMsgId, finalText)
_uiState.update { it.copy(isStreaming = false, statusLabel = "Ready") }
}
}
fun stopGeneration() {
activeJob?.cancel()
activeJob = null
_uiState.update { it.copy(isStreaming = false, statusLabel = "Stopped") }
}
fun approveConfirmation() {
val pending = _uiState.value.pendingConfirmation ?: return
_uiState.update { it.copy(pendingConfirmation = null, isStreaming = true, statusLabel = "Executing...") }
viewModelScope.launch {
val res = container.executionRouter.executeConfirmed(pending)
container.chatRepository.appendAssistantMessage(_uiState.value.threadId, res.summary, res.trace)
_uiState.update { it.copy(isStreaming = false, statusLabel = "Done") }
}
}
fun cancelConfirmation() {
_uiState.update { it.copy(pendingConfirmation = null, statusLabel = "Cancelled") }
}
fun saveMacroPatch(patch: MacroPatch) {
viewModelScope.launch {
container.configCompiler.savePatchWithBackup(patch)
_uiState.update { it.copy(pendingMacroPatch = null, statusLabel = "Macro saved") }
}
}
fun speakMessage(text: String) {
container.chatTtsPlayer.speak(text)
}
class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
@Suppress("UNCHECKED_CAST")
override fun <T : ViewModel> create(modelClass: Class<T>): T {
return ChatConsoleViewModel(container) as T
}
}
}
