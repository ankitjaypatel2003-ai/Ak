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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Entity(tableName = "memory_notes")
data class MemoryNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val category: String = "FACT", // FACT, PREFERENCE, GOAL
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_tasks")
data class AssistantTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val scheduleText: String = "",
    val hour: Int? = null,
    val minute: Int? = null,
    val isCompleted: Boolean = false,
    val category: String = "TASK", // TASK, ALARM, REMINDER
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "research_history")
data class ResearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val summary: String,
    val sourcesEncoded: String = "", // lines of title|uri
    val createdAt: Long = System.currentTimeMillis()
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

@Dao
interface MemoryNoteDao {
    @Query("SELECT * FROM memory_notes ORDER BY createdAt DESC, id DESC")
    fun observeAllNotes(): Flow<List<MemoryNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: MemoryNoteEntity): Long

    @Query("DELETE FROM memory_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memory_notes")
    suspend fun clearAll()
}

@Dao
interface AssistantTaskDao {
    @Query("SELECT * FROM assistant_tasks ORDER BY isCompleted ASC, createdAt DESC, id DESC")
    fun observeAllTasks(): Flow<List<AssistantTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: AssistantTaskEntity): Long

    @Query("UPDATE assistant_tasks SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM assistant_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM assistant_tasks WHERE isCompleted = 1")
    suspend fun clearCompleted()
}

@Dao
interface ResearchHistoryDao {
    @Query("SELECT * FROM research_history ORDER BY createdAt DESC, id DESC LIMIT 20")
    fun observeRecent(): Flow<List<ResearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ResearchHistoryEntity): Long

    @Query("DELETE FROM research_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM research_history")
    suspend fun clearAll()
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `memory_notes` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `content` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `assistant_tasks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `scheduleText` TEXT NOT NULL,
                `hour` INTEGER,
                `minute` INTEGER,
                `isCompleted` INTEGER NOT NULL,
                `category` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `research_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `query` TEXT NOT NULL,
                `summary` TEXT NOT NULL,
                `sourcesEncoded` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryNoteEntity::class,
        AssistantTaskEntity::class,
        ResearchHistoryEntity::class,
        com.example.superagent.SocialPostEntity::class,
        com.example.superagent.WritingDocEntity::class,
        com.example.superagent.WebProjectEntity::class,
        com.example.superagent.TravelBookingEntity::class,
        com.example.superagent.FoodCartItemEntity::class,
        com.example.superagent.MusicPlaylistEntity::class,
        com.example.superagent.AutomationJobEntity::class,
        com.example.superagent.AiUsageLogEntity::class,
        com.example.superagent.AccountConnectionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryNoteDao(): MemoryNoteDao
    abstract fun assistantTaskDao(): AssistantTaskDao
    abstract fun researchHistoryDao(): ResearchHistoryDao
    abstract fun socialPostDao(): com.example.superagent.SocialPostDao
    abstract fun writingDocDao(): com.example.superagent.WritingDocDao
    abstract fun webProjectDao(): com.example.superagent.WebProjectDao
    abstract fun travelBookingDao(): com.example.superagent.TravelBookingDao
    abstract fun foodCartItemDao(): com.example.superagent.FoodCartItemDao
    abstract fun musicPlaylistDao(): com.example.superagent.MusicPlaylistDao
    abstract fun automationJobDao(): com.example.superagent.AutomationJobDao
    abstract fun aiUsageLogDao(): com.example.superagent.AiUsageLogDao
    abstract fun accountConnectionDao(): com.example.superagent.AccountConnectionDao

    companion object {
        @Volatile
        private var instance: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_neural_log.db"
                )
                    .addMigrations(MIGRATION_1_2, com.example.superagent.MIGRATION_2_3)
                    .build()
                    .also { instance = it }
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

    suspend fun clearHistory() = dao.clearAll()
}

class MemoryRepository(private val dao: MemoryNoteDao) {
    val notes: Flow<List<MemoryNoteEntity>> = dao.observeAllNotes()

    suspend fun addNote(content: String, category: String = "FACT"): Long {
        return dao.insertNote(
            MemoryNoteEntity(
                content = content.trim(),
                category = category
            )
        )
    }

    suspend fun deleteNote(id: Long) = dao.deleteById(id)
    suspend fun clearAll() = dao.clearAll()
}

class TaskRepository(private val dao: AssistantTaskDao) {
    val tasks: Flow<List<AssistantTaskEntity>> = dao.observeAllTasks()

    suspend fun addTask(
        title: String,
        scheduleText: String = "",
        hour: Int? = null,
        minute: Int? = null,
        category: String = "TASK"
    ): Long {
        return dao.insertTask(
            AssistantTaskEntity(
                title = title.trim(),
                scheduleText = scheduleText.trim(),
                hour = hour,
                minute = minute,
                category = category
            )
        )
    }

    suspend fun toggleCompleted(id: Long, completed: Boolean) =
        dao.setCompleted(id, completed)

    suspend fun deleteTask(id: Long) = dao.deleteById(id)
    suspend fun clearCompleted() = dao.clearCompleted()
}

class ResearchRepository(private val dao: ResearchHistoryDao) {
    val history: Flow<List<ResearchHistoryEntity>> = dao.observeRecent()

    suspend fun saveResearch(
        query: String,
        summary: String,
        sources: List<Pair<String, String>>
    ): Long {
        val encoded = sources.joinToString("\n") { (title, uri) ->
            "${title.replace("|", " ").replace("\n", " ")}|$uri"
        }
        return dao.insert(
            ResearchHistoryEntity(
                query = query.trim(),
                summary = summary.trim(),
                sourcesEncoded = encoded
            )
        )
    }

    suspend fun deleteEntry(id: Long) = dao.deleteById(id)
    suspend fun clearAll() = dao.clearAll()
}

fun decodeResearchSources(encoded: String): List<Pair<String, String>> {
    if (encoded.isBlank()) return emptyList()
    return encoded.lineSequence()
        .mapNotNull { line ->
            val idx = line.indexOf('|')
            if (idx <= 0 || idx >= line.lastIndex) null
            else line.substring(0, idx) to line.substring(idx + 1)
        }
        .toList()
}
