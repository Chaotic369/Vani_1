package com.example.voiceassistant.security
import com.example.voiceassistant.chat.PendingActionConfirmation
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
class ConfirmationManager {
private val pendingMap = ConcurrentHashMap<String, PendingActionConfirmation>()
fun createPending(actionType: String, description: String, payloadJson: String): PendingActionConfirmation {
val item = PendingActionConfirmation(
id = UUID.randomUUID().toString(),
actionType = actionType,
description = description,
payloadJson = payloadJson
)
pendingMap[item.id] = item
return item
}
fun consume(id: String): PendingActionConfirmation? = pendingMap.remove(id)
fun peek(id: String): PendingActionConfirmation? = pendingMap[id]
}
