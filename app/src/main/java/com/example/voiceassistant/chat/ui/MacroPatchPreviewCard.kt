package com.example.voiceassistant.chat.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.voiceassistant.macro.MacroPatch
@Composable
fun MacroPatchPreviewCard(
patch: MacroPatch,
onSave: () -> Unit,
modifier: Modifier = Modifier
) {
Column(
modifier = modifier
.fillMaxWidth()
.background(Color(0xFF0D0E12), RoundedCornerShape(12.dp))
.padding(12.dp)
) {
Text(
text = "MACRO PATCH: ${patch.name}",
style = MaterialTheme.typography.labelMedium,
color = Color(0xFFA855F7)
)
Spacer(modifier = Modifier.height(4.dp))
Text(
text = "Triggers: ${patch.triggers.joinToString(", ")}",
style = MaterialTheme.typography.bodySmall,
color = Color(0xFFCCCCCC)
)
Text(
text = "Steps: ${patch.steps.size}",
style = MaterialTheme.typography.bodySmall,
color = Color(0xFF9AA0A6)
)
Spacer(modifier = Modifier.height(8.dp))
Row {
Button(
onClick = onSave,
colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7), contentColor = Color.White)
) {
Text("Save & Backup")
}
Spacer(modifier = Modifier.width(8.dp))
}
}
}
