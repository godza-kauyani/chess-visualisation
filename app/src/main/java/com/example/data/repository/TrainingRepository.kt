package com.example.data.repository

import com.example.data.database.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar
import java.util.concurrent.TimeUnit

class TrainingRepository(private val dao: ChessVisionDao) {

    val userStats: Flow<UserStats?> = dao.getUserStats()
    val trainingHistory: Flow<List<TrainingHistory>> = dao.getTrainingHistory()
    val dailyQuests: Flow<List<DailyQuest>> = dao.getDailyQuests()
    val settings: Flow<SavedSettings?> = dao.getSettings()
    val missedExercises: Flow<List<MissedExercise>> = dao.getMissedExercises()

    suspend fun getSettingsDirect(): SavedSettings {
        return dao.getSettingsDirect() ?: SavedSettings().also {
            dao.insertSettings(it)
        }
    }

    suspend fun updateSettings(settings: SavedSettings) {
        dao.insertSettings(settings)
    }

    // Records a completed exercise, handles XP, levels, and streaks
    suspend fun completeExercise(
        exerciseType: String,
        accuracy: Int,
        responseTimeMs: Long,
        baseXpReward: Int
    ): Pair<Int, Boolean> { // returns Pair(xpEarned, levelUpped)
        val currentStats = dao.getUserStatsDirect() ?: UserStats()
        
        // Calculate dynamic XP reward based on accuracy
        val accuracyMultiplier = accuracy / 100.0
        val xpEarned = (baseXpReward * accuracyMultiplier).toInt().coerceAtLeast(5)

        // Calculate Streak Updates
        val lastTrain = currentStats.lastTrainingTimestamp
        val now = System.currentTimeMillis()
        val currentStreak = calculateNewStreak(lastTrain, now, currentStats.currentStreak)
        val longestStreak = if (currentStreak > currentStats.longestStreak) currentStreak else currentStats.longestStreak

        // Calculate XP and levels
        var newXp = currentStats.xp + xpEarned
        var newLevel = currentStats.level
        var levelUpped = false

        while (newXp >= getXpNeededForNextLevel(newLevel)) {
            newXp -= getXpNeededForNextLevel(newLevel)
            newLevel++
            levelUpped = true
        }

        // Calculate chess visualization rating change (elo-like)
        val expectedRating = currentStats.visualizationRating
        // If accuracy >= 80, rating increase. If < 50, rating decrease.
        val ratingChange = when {
            accuracy >= 80 -> (10 + (accuracy - 80) / 2)
            accuracy <= 40 -> -(10 + (40 - accuracy) / 2)
            else -> 0
        }
        val newRating = (expectedRating + ratingChange).coerceAtLeast(100)

        // Save stats
        dao.insertUserStats(
            UserStats(
                id = 1,
                xp = newXp,
                level = newLevel,
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                visualizationRating = newRating,
                lastTrainingTimestamp = now
            )
        )

        // Save training history log
        dao.insertTrainingHistory(
            TrainingHistory(
                exerciseType = exerciseType,
                accuracy = accuracy,
                responseTimeMs = responseTimeMs,
                ratingChange = ratingChange,
                timestamp = now
            )
        )

        // Update Quest Progress
        updateQuestProgress(exerciseType, accuracy)

        // If accuracy was low (< 60%), save to missed exercises for spaced repetition
        if (accuracy < 60) {
            dao.insertMissedExercise(
                MissedExercise(
                    exerciseType = exerciseType,
                    dataString = "Accuracy: $accuracy%, Duration: ${responseTimeMs / 1000}s"
                )
            )
        }

        return Pair(xpEarned, levelUpped)
    }

    private fun calculateNewStreak(lastTrainTime: Long, now: Long, currentStreak: Int): Int {
        if (lastTrainTime == 0L) return 1

        val diffMs = now - lastTrainTime
        val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)

        // Check calendar days
        val lastCal = Calendar.getInstance().apply { timeInMillis = lastTrainTime }
        val nowCal = Calendar.getInstance().apply { timeInMillis = now }
        
        val lastYear = lastCal.get(Calendar.YEAR)
        val lastDay = lastCal.get(Calendar.DAY_OF_YEAR)
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowDay = nowCal.get(Calendar.DAY_OF_YEAR)

        return when {
            lastYear == nowYear && lastDay == nowDay -> {
                // Same day, streak remains unchanged
                currentStreak.coerceAtLeast(1)
            }
            (lastYear == nowYear && nowDay - lastDay == 1) || (nowYear - lastYear == 1 && nowDay == 1 && lastDay >= 365) -> {
                // Consecutive day
                currentStreak + 1
            }
            else -> {
                // Streak broken
                1
            }
        }
    }

    fun getXpNeededForNextLevel(level: Int): Int {
        return level * 150 // Level 1 needs 150, Level 2 needs 300, etc.
    }

    // Seed/Generate daily quests for the user
    suspend fun seedDailyQuestsIfNewDay() {
        val quests = dao.getDailyQuestsDirect()
        val stats = dao.getUserStatsDirect()
        val now = System.currentTimeMillis()

        val isNewDay = if (stats == null || stats.lastTrainingTimestamp == 0L) {
            true
        } else {
            val lastCal = Calendar.getInstance().apply { timeInMillis = stats.lastTrainingTimestamp }
            val nowCal = Calendar.getInstance().apply { timeInMillis = now }
            lastCal.get(Calendar.DAY_OF_YEAR) != nowCal.get(Calendar.DAY_OF_YEAR) || lastCal.get(Calendar.YEAR) != nowCal.get(Calendar.YEAR)
        }

        if (quests.isEmpty() || isNewDay) {
            // Generate a fresh set of 3 random quests
            val newQuests = listOf(
                DailyQuest(
                    id = 1,
                    description = "Score 90%+ in Square Visualization",
                    targetCount = 1,
                    currentCount = 0,
                    xpReward = 40
                ),
                DailyQuest(
                    id = 2,
                    description = "Complete 2 Piece Tracking sequences",
                    targetCount = 2,
                    currentCount = 0,
                    xpReward = 50
                ),
                DailyQuest(
                    id = 3,
                    description = "Finish any exercise with 100% accuracy",
                    targetCount = 1,
                    currentCount = 0,
                    xpReward = 60
                )
            )
            dao.insertDailyQuests(newQuests)
        }
    }

    private suspend fun updateQuestProgress(exerciseType: String, accuracy: Int) {
        val quests = dao.getDailyQuestsDirect()
        val updated = quests.map { quest ->
            var count = quest.currentCount
            when (quest.id) {
                1 -> {
                    if (exerciseType == "Square Visualization" && accuracy >= 90) {
                        count++
                    }
                }
                2 -> {
                    if (exerciseType == "Piece Tracking") {
                        count++
                    }
                }
                3 -> {
                    if (accuracy == 100) {
                        count++
                    }
                }
            }
            val completed = count >= quest.targetCount
            val newlyCompleted = completed && !quest.isCompleted
            
            // If newly completed, reward user XP directly
            if (newlyCompleted) {
                rewardXpDirectly(quest.xpReward)
            }

            quest.copy(
                currentCount = count.coerceAtMost(quest.targetCount),
                isCompleted = completed
            )
        }
        dao.insertDailyQuests(updated)
    }

    private suspend fun rewardXpDirectly(xpReward: Int) {
        val stats = dao.getUserStatsDirect() ?: UserStats()
        var newXp = stats.xp + xpReward
        var newLevel = stats.level
        while (newXp >= getXpNeededForNextLevel(newLevel)) {
            newXp -= getXpNeededForNextLevel(newLevel)
            newLevel++
        }
        dao.insertUserStats(
            stats.copy(
                xp = newXp,
                level = newLevel
            )
        )
    }

    suspend fun clearMissedExercise(id: Long) {
        dao.deleteMissedExercise(id)
    }

    suspend fun clearAllMissedExercises() {
        dao.clearAllMissedExercises()
    }
}
