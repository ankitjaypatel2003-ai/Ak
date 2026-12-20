package com.example.superagent

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "social_posts")
data class SocialPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val platform: String, // INSTAGRAM, YOUTUBE, FACEBOOK
    val title: String,
    val hook: String = "",
    val caption: String,
    val hashtags: String = "",
    val mediaUri: String = "",
    val scheduledAt: String = "",
    val status: String = "DRAFT", // DRAFT, APPROVED, SCHEDULED, PUBLISHED, FAILED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "writing_docs")
data class WritingDocEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val docType: String, // ARTICLE, BLOG, SCRIPT, EMAIL, SEO, YOUTUBE_DESC
    val title: String,
    val content: String,
    val languageCode: String = "hi",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "web_projects")
data class WebProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val prompt: String,
    val html: String,
    val css: String = "",
    val js: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "travel_bookings")
data class TravelBookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainQuery: String,
    val pnr: String = "",
    val passengerNotes: String = "",
    val status: String = "DRAFT", // DRAFT, PORTAL_OPENED, SAVED_PNR
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "food_cart_items")
data class FoodCartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val restaurant: String,
    val itemName: String,
    val priceInr: Int = 0,
    val quantity: Int = 1,
    val platform: String = "SWIGGY", // SWIGGY, ZOMATO, ONDC
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "music_playlists")
data class MusicPlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val trackNotes: String = "",
    val query: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_jobs")
data class AutomationJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val actionType: String, // SOCIAL_POST, WHATSAPP_DRAFT, WRITING_BACKUP, TRAVEL_CHECK, REMINDER
    val scheduleLabel: String = "Manual",
    val recurring: Boolean = false,
    val requiresApproval: Boolean = true,
    val autoRunLowRisk: Boolean = false,
    val status: String = "PENDING_APPROVAL", // PENDING_APPROVAL, SCHEDULED, SUCCESS, FAILED
    val lastRunLog: String = "",
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_usage_logs")
data class AiUsageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String, // ONLINE, OPEN_SOURCE, LOCAL
    val provider: String,
    val feature: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "account_connections")
data class AccountConnectionEntity(
    @PrimaryKey val serviceKey: String,
    val displayName: String,
    val authMode: String, // OAUTH_PORTAL, API_KEY, DEVICE_INTENT
    val isConnected: Boolean = false,
    val statusNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface SocialPostDao {
    @Query("SELECT * FROM social_posts ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<SocialPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(post: SocialPostEntity): Long

    @Query("UPDATE social_posts SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE social_posts SET scheduledAt = :scheduledAt, status = :status WHERE id = :id")
    suspend fun schedule(id: Long, scheduledAt: String, status: String = "SCHEDULED")

    @Query("DELETE FROM social_posts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WritingDocDao {
    @Query("SELECT * FROM writing_docs ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<WritingDocEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: WritingDocEntity): Long

    @Query("DELETE FROM writing_docs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WebProjectDao {
    @Query("SELECT * FROM web_projects ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<WebProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: WebProjectEntity): Long

    @Query("DELETE FROM web_projects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TravelBookingDao {
    @Query("SELECT * FROM travel_bookings ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<TravelBookingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(booking: TravelBookingEntity): Long

    @Query("UPDATE travel_bookings SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM travel_bookings WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FoodCartItemDao {
    @Query("SELECT * FROM food_cart_items ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<FoodCartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FoodCartItemEntity): Long

    @Query("UPDATE food_cart_items SET quantity = :quantity WHERE id = :id")
    suspend fun updateQuantity(id: Long, quantity: Int)

    @Query("DELETE FROM food_cart_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM food_cart_items")
    suspend fun clearAll()
}

@Dao
interface MusicPlaylistDao {
    @Query("SELECT * FROM music_playlists ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<MusicPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: MusicPlaylistEntity): Long

    @Query("DELETE FROM music_playlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AutomationJobDao {
    @Query("SELECT * FROM automation_jobs ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<AutomationJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: AutomationJobEntity): Long

    @Query("UPDATE automation_jobs SET status = :status, lastRunLog = :log, retryCount = :retryCount WHERE id = :id")
    suspend fun updateExecution(id: Long, status: String, log: String, retryCount: Int)

    @Query("UPDATE automation_jobs SET requiresApproval = :requiresApproval WHERE id = :id")
    suspend fun updateApprovalPolicy(id: Long, requiresApproval: Boolean)

    @Query("DELETE FROM automation_jobs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AiUsageLogDao {
    @Query("SELECT * FROM ai_usage_logs ORDER BY timestamp DESC, id DESC LIMIT 200")
    fun observeRecent(): Flow<List<AiUsageLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AiUsageLogEntity): Long

    @Query("DELETE FROM ai_usage_logs")
    suspend fun clearAll()
}

@Dao
interface AccountConnectionDao {
    @Query("SELECT * FROM account_connections ORDER BY displayName ASC")
    fun observeAll(): Flow<List<AccountConnectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountConnectionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(accounts: List<AccountConnectionEntity>)

    @Query("UPDATE account_connections SET isConnected = :connected, statusNote = :note, updatedAt = :updatedAt WHERE serviceKey = :serviceKey")
    suspend fun updateStatus(serviceKey: String, connected: Boolean, note: String, updatedAt: Long = System.currentTimeMillis())
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `social_posts` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `platform` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `hook` TEXT NOT NULL,
                `caption` TEXT NOT NULL,
                `hashtags` TEXT NOT NULL,
                `mediaUri` TEXT NOT NULL,
                `scheduledAt` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `writing_docs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `docType` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `languageCode` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `web_projects` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `prompt` TEXT NOT NULL,
                `html` TEXT NOT NULL,
                `css` TEXT NOT NULL,
                `js` TEXT NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `travel_bookings` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `trainQuery` TEXT NOT NULL,
                `pnr` TEXT NOT NULL,
                `passengerNotes` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `food_cart_items` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `restaurant` TEXT NOT NULL,
                `itemName` TEXT NOT NULL,
                `priceInr` INTEGER NOT NULL,
                `quantity` INTEGER NOT NULL,
                `platform` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `music_playlists` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `trackNotes` TEXT NOT NULL,
                `query` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `automation_jobs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `actionType` TEXT NOT NULL,
                `scheduleLabel` TEXT NOT NULL,
                `recurring` INTEGER NOT NULL,
                `requiresApproval` INTEGER NOT NULL,
                `autoRunLowRisk` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `lastRunLog` TEXT NOT NULL,
                `retryCount` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ai_usage_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `mode` TEXT NOT NULL,
                `provider` TEXT NOT NULL,
                `feature` TEXT NOT NULL,
                `timestamp` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `account_connections` (
                `serviceKey` TEXT PRIMARY KEY NOT NULL,
                `displayName` TEXT NOT NULL,
                `authMode` TEXT NOT NULL,
                `isConnected` INTEGER NOT NULL,
                `statusNote` TEXT NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

class SuperAgentRepository(
    val socialPostDao: SocialPostDao,
    val writingDocDao: WritingDocDao,
    val webProjectDao: WebProjectDao,
    val travelBookingDao: TravelBookingDao,
    val foodCartItemDao: FoodCartItemDao,
    val musicPlaylistDao: MusicPlaylistDao,
    val automationJobDao: AutomationJobDao,
    val aiUsageLogDao: AiUsageLogDao,
    val accountConnectionDao: AccountConnectionDao
) {
    val socialPosts = socialPostDao.observeAll()
    val writingDocs = writingDocDao.observeAll()
    val webProjects = webProjectDao.observeAll()
    val travelBookings = travelBookingDao.observeAll()
    val foodCartItems = foodCartItemDao.observeAll()
    val musicPlaylists = musicPlaylistDao.observeAll()
    val automationJobs = automationJobDao.observeAll()
    val aiUsageLogs = aiUsageLogDao.observeRecent()
    val accountConnections = accountConnectionDao.observeAll()

    suspend fun ensureDefaultAccounts() {
        accountConnectionDao.insertIfAbsent(defaultAccountSeed())
    }

    suspend fun logAiUsage(mode: String, provider: String, feature: String) {
        aiUsageLogDao.insert(
            AiUsageLogEntity(
                mode = mode,
                provider = provider,
                feature = feature
            )
        )
    }
}

fun defaultAccountSeed(): List<AccountConnectionEntity> = listOf(
    AccountConnectionEntity("google", "Google Account", "OAUTH_PORTAL", false, "Uses Android/Firebase free tier — OAuth required for Gmail/Drive sync"),
    AccountConnectionEntity("facebook", "Facebook Pages", "OAUTH_PORTAL", false, "Direct auto-post requires Meta Graph API OAuth backend; share sheet ready"),
    AccountConnectionEntity("instagram", "Instagram", "OAUTH_PORTAL", false, "Direct Reels publishing requires Meta Business OAuth; app share ready"),
    AccountConnectionEntity("youtube", "YouTube", "OAUTH_PORTAL", false, "Direct upload/analytics require YouTube Data API OAuth; Studio link ready"),
    AccountConnectionEntity("whatsapp", "WhatsApp / Wabi AI", "API_KEY", false, "Official wa.me share link ready; Wabi API key configurable in Agents Hub"),
    AccountConnectionEntity("music", "Music Services", "DEVICE_INTENT", true, "On-device media search intent & AudioManager volume control ready"),
    AccountConnectionEntity("travel", "Travel (IRCTC / Ixigo)", "DEVICE_INTENT", true, "Official booking & PNR portals ready; no passwords stored"),
    AccountConnectionEntity("food", "Food (Swiggy / Zomato)", "DEVICE_INTENT", true, "Official restaurant search links & local cart planner ready")
)
