package com.example.voiceassistant.chat.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.voiceassistant.chat.ChatUiState
@Composable
fun OverlayChatDrawer(
state: ChatUiState,
onSend: (String) -> Unit,
onStop: () -> Unit,
modifier: Modifier = Modifier
) {
Column(
modifier = modifier
.fillMaxWidth()
.background(Color(0xEE08080A), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
.padding(8.dp)
) {
Text(
text = "OVERLAY • ${state.statusLabel}",
style = MaterialTheme.typography.labelSmall,
color = Color(0xFF00FF88),
modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
)
MessageList(
messages = state.messages.takeLast(8),
onSpeak = {},
modifier = Modifier.heightIn(min = 120.dp, max = 260.dp)
)
ComposerBar(
isStreaming = state.isStreaming,
onSend = onSend,
onStop = onStop
)
}
}
