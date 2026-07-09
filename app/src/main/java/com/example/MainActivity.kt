package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.database.ChessVisionDatabase
import com.example.data.repository.TrainingRepository
import com.example.ui.screens.*
import com.example.ui.theme.ChessVisionTheme
import com.example.ui.viewmodel.ChessVisionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room DB, DAO & Repository
        val database = ChessVisionDatabase.getDatabase(this)
        val dao = database.chessVisionDao()
        val repository = TrainingRepository(dao)

        // 2. Instantiate ChessVisionViewModel via simple Android ViewModel Factory
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ChessVisionViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return ChessVisionViewModel(application, repository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
        val viewModel = ViewModelProvider(this, factory)[ChessVisionViewModel::class.java]

        setContent {
            // Observe custom user board settings (especially selected theme)
            val settings by viewModel.settings.collectAsState()
            
            ChessVisionTheme(themeName = settings.boardTheme) {
                val navController = rememberNavController()
                
                // Observe user stats
                val stats by viewModel.userStats.collectAsState()
                val quests by viewModel.dailyQuests.collectAsState()
                val history by viewModel.trainingHistory.collectAsState()
                val activeExercise by viewModel.activeExercise.collectAsState()
                val coachFeedback by viewModel.coachFeedback.collectAsState()
                val coachLoading by viewModel.coachLoading.collectAsState()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Determine initial route: Show onboarding first if user has no training history yet
                    val startRoute = if (history.isEmpty()) "onboarding" else "dashboard"

                    NavHost(
                        navController = navController,
                        startDestination = startRoute,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        // Onboarding Page
                        composable("onboarding") {
                            OnboardingScreen(
                                onFinished = {
                                    navController.navigate("dashboard") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Dashboard Progress Panel
                        composable("dashboard") {
                            DashboardScreen(
                                stats = stats,
                                quests = quests,
                                onSelectExercise = { exType ->
                                    viewModel.startExercise(exType)
                                    navController.navigate("training")
                                },
                                onNavigateToStats = { navController.navigate("stats") },
                                onNavigateToCoach = { navController.navigate("coach") },
                                onNavigateToSettings = { navController.navigate("settings") }
                            )
                        }

                        // Interactive Workout Arena
                        composable("training") {
                            TrainingScreen(
                                viewModel = viewModel
                            )
                            // If user exited exercise, pop back to dashboard
                            if (activeExercise == null) {
                                LaunchedEffect(Unit) {
                                    navController.popBackStack("dashboard", false)
                                }
                            }
                        }

                        // Analytics & Charts Screen
                        composable("stats") {
                            StatsScreen(
                                history = history,
                                currentRating = stats?.visualizationRating ?: 1200,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // AI Chess Coach (Levon) Chat Screen
                        composable("coach") {
                            AiCoachScreen(
                                coachFeedback = coachFeedback,
                                isLoading = coachLoading,
                                onAskQuestion = { q ->
                                    if (q.isEmpty()) {
                                        viewModel.askAiCoach(null)
                                    } else {
                                        viewModel.askAiCoach(q)
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Theme & Settings Selector
                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                onSave = { updated -> viewModel.saveSettings(updated) },
                                onClearMissed = {
                                    viewModel.clearAllMissedExercises()
                                    viewModel.speak("Reset adaptiveness learning records successfully.")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
