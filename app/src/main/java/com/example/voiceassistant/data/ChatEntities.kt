package com.example.voiceassistant.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
@PrimaryKey val id: String,
val threadId: String,
val role: String,
val text: String,
val timestamp: Long,
val isStreaming: Boolean = false,
val traceTier: Int? = null,
val traceRoute: String? = null,
val traceLatencyMs: Long? = null,
val traceSuccess: Boolean? = null
)
