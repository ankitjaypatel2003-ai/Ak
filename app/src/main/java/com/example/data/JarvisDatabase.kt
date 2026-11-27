package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val languageCode: String = JarvisLanguage.HINDI.code,
    val actionLabel: String? = null
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Database(
    entities = [ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var instance: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_neural_log.db"
                ).build().also { instance = it }
            }
        }
    }
}

class ChatRepository(private val dao: ChatMessageDao) {
    val messages: Flow<List<ChatMessageEntity>> = dao.observeAllMessages()

    suspend fun saveMessage(
        role: String,
        content: String,
        language: JarvisLanguage,
        actionLabel: String? = null
    ): Long {
        return dao.insertMessage(
            ChatMessageEntity(
                role = role,
                content = content,
                timestamp = System.currentTimeMillis(),
                languageCode = language.code,
                actionLabel = actionLabel
            )
        )
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
