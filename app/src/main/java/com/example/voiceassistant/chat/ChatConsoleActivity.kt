package com.example.voiceassistant.chat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.voiceassistant.App
import com.example.voiceassistant.chat.ui.ChatScreen
import com.example.voiceassistant.chat.ui.theme.VoiceAssistantTheme
class ChatConsoleActivity : ComponentActivity() {
private val viewModel: ChatConsoleViewModel by viewModels {
ChatConsoleViewModel.Factory((application as App).container)
}
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
enableEdgeToEdge()
setContent {
VoiceAssistantTheme {
val state by viewModel.uiState.collectAsState()
ChatScreen(
state = state,
onSend = viewModel::sendMessage,
onStopGeneration = viewModel::stopGeneration,
onSelectProvider = viewModel::selectProviderOverride,
onApproveConfirmation = viewModel::approveConfirmation,
onCancelConfirmation = viewModel::cancelConfirmation,
onSaveMacroPatch = viewModel::saveMacroPatch,
onSpeakMessage = viewModel::speakMessage
)
}
}
}
}
