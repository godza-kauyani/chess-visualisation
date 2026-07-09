package com.example.data.database

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val id: Int = 1,
    val xp: Int = 0,
    val level: Int = 1,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val visualizationRating: Int = 1200,
    val lastTrainingTimestamp: Long = 0L
)

@Entity(tableName = "training_history")
data class TrainingHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseType: String,
    val accuracy: Int, // 0 to 100
    val responseTimeMs: Long,
    val ratingChange: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_quests")
data class DailyQuest(
    @PrimaryKey val id: Int,
    val description: String,
    val targetCount: Int,
    val currentCount: Int,
    val xpReward: Int,
    val isCompleted: Boolean = false
)

@Entity(tableName = "saved_settings")
data class SavedSettings(
    @PrimaryKey val id: Int = 1,
    val boardTheme: String = "slate", // classic, slate, cosmic, wood
    val pieceStyle: String = "standard", // standard (unicode/vector-based), modern
    val showCoordinates: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val ttsSpeed: Float = 1.0f,
    val speechRecognitionEnabled: Boolean = false,
    val blindfoldModeEnabled: Boolean = false
)

@Entity(tableName = "missed_exercises")
data class MissedExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseType: String,
    val dataString: String, // serialized properties for retry
    val timestamp: Long = System.currentTimeMillis(),
    val repetitions: Int = 1
)

// --- DAO Interface ---

@Dao
interface ChessVisionDao {
    // User Stats
    @Query("SELECT * FROM user_stats WHERE id = 1")
    fun getUserStats(): Flow<UserStats?>

    @Query("SELECT * FROM user_stats WHERE id = 1")
    suspend fun getUserStatsDirect(): UserStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserStats(stats: UserStats)

    // Training History
    @Query("SELECT * FROM training_history ORDER BY timestamp DESC")
    fun getTrainingHistory(): Flow<List<TrainingHistory>>

    @Query("SELECT * FROM training_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentHistory(limit: Int): Flow<List<TrainingHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrainingHistory(historyItem: TrainingHistory)

    // Daily Quests
    @Query("SELECT * FROM daily_quests")
    fun getDailyQuests(): Flow<List<DailyQuest>>

    @Query("SELECT * FROM daily_quests")
    suspend fun getDailyQuestsDirect(): List<DailyQuest>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyQuests(quests: List<DailyQuest>)

    @Update
    suspend fun updateDailyQuest(quest: DailyQuest)

    // Settings
    @Query("SELECT * FROM saved_settings WHERE id = 1")
    fun getSettings(): Flow<SavedSettings?>

    @Query("SELECT * FROM saved_settings WHERE id = 1")
    suspend fun getSettingsDirect(): SavedSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: SavedSettings)

    // Missed Exercises (Spaced Repetition)
    @Query("SELECT * FROM missed_exercises ORDER BY timestamp ASC")
    fun getMissedExercises(): Flow<List<MissedExercise>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMissedExercise(exercise: MissedExercise)

    @Query("DELETE FROM missed_exercises WHERE id = :id")
    suspend fun deleteMissedExercise(id: Long)

    @Query("DELETE FROM missed_exercises")
    suspend fun clearAllMissedExercises()
}

// --- App Database Definition ---

@Database(
    entities = [
        UserStats::class,
        TrainingHistory::class,
        DailyQuest::class,
        SavedSettings::class,
        MissedExercise::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChessVisionDatabase : RoomDatabase() {
    abstract fun chessVisionDao(): ChessVisionDao

    companion object {
        @Volatile
        private var INSTANCE: ChessVisionDatabase? = null

        fun getDatabase(context: Context): ChessVisionDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ChessVisionDatabase::class.java,
                    "chess_vision_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
