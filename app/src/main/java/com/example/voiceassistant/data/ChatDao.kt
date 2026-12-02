package com.example.voiceassistant.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface ChatDao {
@Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY timestamp ASC")
fun observeMessages(threadId: String): Flow<List<ChatMessageEntity>>
@Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun insertMessage(entity: ChatMessageEntity)
@Query("UPDATE chat_messages SET text = :text, isStreaming = :streaming WHERE id = :id")
suspend fun updateMessageText(id: String, text: String, streaming: Boolean)
@Query("DELETE FROM chat_messages WHERE threadId = :threadId")
suspend fun clearThread(threadId: String)
}
