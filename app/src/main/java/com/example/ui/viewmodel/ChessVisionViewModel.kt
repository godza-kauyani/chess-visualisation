package com.example.ui.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.*
import com.example.data.database.*
import com.example.data.network.GeminiClient
import com.example.data.repository.TrainingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

class ChessVisionViewModel(
    application: Application,
    private val repository: TrainingRepository
) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    // --- State Exposes ---
    val userStats: StateFlow<UserStats?> = repository.userStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val trainingHistory: StateFlow<List<TrainingHistory>> = repository.trainingHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyQuests: StateFlow<List<DailyQuest>> = repository.dailyQuests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<SavedSettings> = repository.settings
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SavedSettings())

    val missedExercises: StateFlow<List<MissedExercise>> = repository.missedExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Exercise State ---
    private val _activeExercise = MutableStateFlow<String?>(null)
    val activeExercise: StateFlow<String?> = _activeExercise.asStateFlow()

    // Exercise 1: Square Viz State
    var squareVizTarget = MutableStateFlow<Square?>(null)
    var squareVizDifficulty = MutableStateFlow("Medium") // Easy, Medium, Hard, Expert
    var isSquareVizCorrect = MutableStateFlow<Boolean?>(null)

    // Exercise 2: Piece Tracking State
    var pieceTrackingMoves = MutableStateFlow<List<String>>(emptyList())
    var pieceTrackingStartSquare = Square(6, 0) // g1
    var pieceTrackingTarget = MutableStateFlow<Square?>(null)
    var pieceTrackingLength = MutableStateFlow(3) // 2, 4, 6, 10
    var pieceTrackingCompleted = MutableStateFlow<Boolean?>(null)

    // Exercise 3: Blindfold Piece Counting State
    var pieceCountingBoard = MutableStateFlow<ChessBoard?>(null)
    var isCountingShowingBoard = MutableStateFlow(true)
    var countingCountdown = MutableStateFlow(10) // 10 seconds display
    var countingQuestions = MutableStateFlow<List<CountingQuestion>>(emptyList())
    var countingAnswers = MutableStateFlow<Map<Int, Int>>(emptyMap()) // map of question index -> option index
    var countingChecked = MutableStateFlow(false)
    var countingResultScore = MutableStateFlow(0) // how many correct

    // Exercise 4: Blindfold Move Playback State
    var playbackMoves = MutableStateFlow<List<String>>(emptyList())
    var playbackFinalBoard = MutableStateFlow<ChessBoard?>(null)
    var isPlaybackShowingBoard = MutableStateFlow(false)
    var playbackStep = MutableStateFlow(-1) // index of moves shown
    var playbackReconstructionBoard = MutableStateFlow<Map<Square, ChessPiece>>(emptyMap()) // user pieces
    var playbackSelectedSquare = MutableStateFlow<Square?>(null)
    var playbackChecked = MutableStateFlow(false)
    var playbackCorrect = MutableStateFlow(false)

    // Exercise 5: Notation Challenge State
    var notationChallenge = MutableStateFlow<Challenge?>(null)
    var selectedChallengeOption = MutableStateFlow<Int?>(null)
    var challengeChecked = MutableStateFlow(false)

    // Game blindfold mode (Custom full blindfold sandbox)
    var blindfoldSandboxBoard = MutableStateFlow(ChessBoard.createStandardBoard())
    var blindfoldSandboxMoves = MutableStateFlow<List<String>>(emptyList())
    var blindfoldSandboxRevealed = MutableStateFlow(false)

    // Common timer for response time
    var exerciseStartTime: Long = 0L

    // AI Coach states
    var coachFeedback = MutableStateFlow<String>("Welcome to Chess Vision Trainer! Train your visualization skills, and click the 'Analyze My Chess Mind' button below when you are ready for a Grandmaster evaluation.")
    var coachLoading = MutableStateFlow(false)

    // TTS Engine
    private var textToSpeech: TextToSpeech? = null
    private var ttsInitialized = false

    init {
        textToSpeech = TextToSpeech(application, this)
        
        viewModelScope.launch {
            repository.seedDailyQuestsIfNewDay()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale.US
            ttsInitialized = true
        }
    }

    fun speak(text: String) {
        if (ttsInitialized && settings.value.soundEffectsEnabled) {
            textToSpeech?.setSpeechRate(settings.value.ttsSpeed)
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onCleared() {
        super.onCleared()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
    }

    // --- Action Handlers ---

    fun startExercise(type: String) {
        _activeExercise.value = type
        exerciseStartTime = System.currentTimeMillis()
        speak("Starting $type")
        
        when (type) {
            "Square Visualization" -> initSquareViz()
            "Piece Tracking" -> initPieceTracking()
            "Piece Counting" -> initPieceCounting()
            "Move Playback" -> initMovePlayback()
            "Visualization Challenge" -> initNotationChallenge()
            "Blindfold Sandbox" -> initBlindfoldSandbox()
        }
    }

    fun exitExercise() {
        _activeExercise.value = null
    }

    fun saveSettings(updated: SavedSettings) {
        viewModelScope.launch {
            repository.updateSettings(updated)
        }
    }

    // --- Square Visualization Logic ---
    private fun initSquareViz() {
        isSquareVizCorrect.value = null
        val diff = squareVizDifficulty.value
        val sq = ChessExerciseGenerator.generateRandomSquare()
        
        if (diff == "Easy") {
            // easy is only light squares
            var target = sq
            while (!target.isLight) {
                target = ChessExerciseGenerator.generateRandomSquare()
            }
            squareVizTarget.value = target
        } else {
            squareVizTarget.value = sq
        }
        
        speak("Locate the square ${squareVizTarget.value?.name}")
    }

    fun submitSquareVizAnswer(clickedSquare: Square) {
        if (isSquareVizCorrect.value != null) return
        val target = squareVizTarget.value ?: return
        val isCorrect = clickedSquare == target
        isSquareVizCorrect.value = isCorrect

        val duration = System.currentTimeMillis() - exerciseStartTime
        viewModelScope.launch {
            repository.completeExercise(
                exerciseType = "Square Visualization",
                accuracy = if (isCorrect) 100 else 0,
                responseTimeMs = duration,
                baseXpReward = 20
            )
        }

        if (isCorrect) {
            speak("Correct!")
        } else {
            speak("Incorrect. That is ${clickedSquare.name}. Target was ${target.name}")
        }
    }

    fun nextSquareViz() {
        initSquareViz()
        exerciseStartTime = System.currentTimeMillis()
    }

    // --- Piece Tracking Logic ---
    private fun initPieceTracking() {
        pieceTrackingCompleted.value = null
        // Pick a random starting square for the knight
        val startSq = Square(listOf(1, 6).random(), listOf(0, 7).random())
        pieceTrackingStartSquare = startSq
        
        val length = pieceTrackingLength.value
        val (moves, target) = ChessExerciseGenerator.generateKnightTrackingExercise(length)
        pieceTrackingMoves.value = moves
        pieceTrackingTarget.value = target

        // Read moves
        speak("Knight starts on ${startSq.name}. Visualize: ${moves.joinToString(", ")}")
    }

    fun submitPieceTrackingAnswer(clickedSquare: Square) {
        if (pieceTrackingCompleted.value != null) return
        val target = pieceTrackingTarget.value ?: return
        val isCorrect = clickedSquare == target
        pieceTrackingCompleted.value = isCorrect

        val duration = System.currentTimeMillis() - exerciseStartTime
        viewModelScope.launch {
            repository.completeExercise(
                exerciseType = "Piece Tracking",
                accuracy = if (isCorrect) 100 else 0,
                responseTimeMs = duration,
                baseXpReward = 40
            )
        }

        if (isCorrect) {
            speak("Excellent! Knight landed exactly on ${target.name}")
        } else {
            speak("Wrong square. It landed on ${target.name}")
        }
    }

    fun nextPieceTracking() {
        initPieceTracking()
        exerciseStartTime = System.currentTimeMillis()
    }

    // --- Piece Counting Logic ---
    private fun initPieceCounting() {
        countingChecked.value = false
        countingAnswers.value = emptyMap()
        countingResultScore.value = 0
        countingCountdown.value = 10
        isCountingShowingBoard.value = true

        val board = ChessExerciseGenerator.generatePieceCountingSetup()
        pieceCountingBoard.value = board

        // Generate questions
        val qList = mutableListOf<CountingQuestion>()
        
        // Question 1: Total white pieces
        val whiteCount = board.pieces.values.count { it.color == PieceColor.WHITE }
        qList.add(
            CountingQuestion(
                "How many white pieces are on the board?",
                listOf(whiteCount.toString(), (whiteCount + 1).toString(), (whiteCount - 1).coerceAtLeast(1).toString(), (whiteCount + 2).toString()).shuffled(),
                whiteCount.toString()
            )
        )

        // Question 2: Queens
        val blackQueensCount = board.pieces.values.count { it.type == PieceType.QUEEN && it.color == PieceColor.BLACK }
        val bqAns = if (blackQueensCount > 0) "Yes, on ${board.pieces.filter { it.value.type == PieceType.QUEEN && it.value.color == PieceColor.BLACK }.keys.first().name}" else "No black queens exist"
        qList.add(
            CountingQuestion(
                "Is there a black Queen on the board?",
                listOf(bqAns, "No black queens exist", "Yes, on e8", "Yes, on d5").distinct(),
                bqAns
            )
        )

        // Question 3: Total pawns
        val pawnCount = board.pieces.values.count { it.type == PieceType.PAWN }
        qList.add(
            CountingQuestion(
                "What is the total number of pawns on the board?",
                listOf(pawnCount.toString(), (pawnCount + 1).toString(), (pawnCount - 1).coerceAtLeast(0).toString(), (pawnCount + 2).toString()).distinct(),
                pawnCount.toString()
            )
        )

        countingQuestions.value = qList
        speak("Memorize this board. You have 10 seconds.")
    }

    fun decrementCountingTimer() {
        if (countingCountdown.value > 1) {
            countingCountdown.value--
        } else {
            hideCountingBoard()
        }
    }

    fun hideCountingBoard() {
        isCountingShowingBoard.value = false
        speak("Time is up. Answer the questions mentally.")
    }

    fun selectCountingAnswer(questionIndex: Int, optionIndex: Int) {
        if (countingChecked.value) return
        val current = countingAnswers.value.toMutableMap()
        current[questionIndex] = optionIndex
        countingAnswers.value = current
    }

    fun checkCountingAnswers() {
        if (countingChecked.value) return
        val qList = countingQuestions.value
        val answers = countingAnswers.value
        var correctCount = 0
        
        qList.forEachIndexed { idx, q ->
            val chosenOptIndex = answers[idx]
            if (chosenOptIndex != null) {
                val chosenVal = q.options[chosenOptIndex]
                if (chosenVal == q.correctAnswer) {
                    correctCount++
                }
            }
        }

        countingResultScore.value = correctCount
        countingChecked.value = true

        val accuracyPercent = (correctCount * 100) / qList.size
        val duration = System.currentTimeMillis() - exerciseStartTime
        viewModelScope.launch {
            repository.completeExercise(
                exerciseType = "Piece Counting",
                accuracy = accuracyPercent,
                responseTimeMs = duration,
                baseXpReward = 50
            )
        }

        speak("Scored $correctCount out of ${qList.size} correct.")
    }

    // --- Move Playback Logic ---
    private fun initMovePlayback() {
        playbackChecked.value = false
        playbackCorrect.value = false
        isPlaybackShowingBoard.value = false
        playbackStep.value = -1
        playbackReconstructionBoard.value = emptyMap()
        playbackSelectedSquare.value = null

        val (moves, finalBoard) = ChessExerciseGenerator.getPredefinedPlaybackGame()
        playbackMoves.value = moves
        playbackFinalBoard.value = finalBoard

        // Wait to show user moves step-by-step
        speak("Starting move playback. I will read moves. Visualize each of them.")
    }

    fun nextPlaybackStep() {
        val current = playbackStep.value
        if (current < playbackMoves.value.size - 1) {
            val nextIdx = current + 1
            playbackStep.value = nextIdx
            val move = playbackMoves.value[nextIdx]
            speak(move)
        } else {
            speak("Moves finished. Reconstruct the final board now.")
        }
    }

    fun placePieceOnReconstruction(sq: Square, type: PieceType, color: PieceColor) {
        if (playbackChecked.value) return
        val board = playbackReconstructionBoard.value.toMutableMap()
        board[sq] = ChessPiece(type, color)
        playbackReconstructionBoard.value = board
    }

    fun removePieceFromReconstruction(sq: Square) {
        if (playbackChecked.value) return
        val board = playbackReconstructionBoard.value.toMutableMap()
        board.remove(sq)
        playbackReconstructionBoard.value = board
    }

    fun checkPlaybackReconstruction() {
        if (playbackChecked.value) return
        val expected = playbackFinalBoard.value?.pieces ?: emptyMap()
        val user = playbackReconstructionBoard.value

        // Simplify comparison: we check if user board has identical placements as expected for crucial active pieces
        var matches = 0
        var totalExpected = expected.size

        expected.forEach { (sq, piece) ->
            if (user[sq] == piece) {
                matches++
            }
        }

        // accuracy proportional to placements
        val accuracy = if (totalExpected > 0) (matches * 100) / totalExpected else 100
        val isCorr = accuracy >= 85 // high threshold
        playbackCorrect.value = isCorr
        playbackChecked.value = true

        val duration = System.currentTimeMillis() - exerciseStartTime
        viewModelScope.launch {
            repository.completeExercise(
                exerciseType = "Move Playback",
                accuracy = accuracy,
                responseTimeMs = duration,
                baseXpReward = 60
            )
        }

        if (isCorr) {
            speak("Success! Board reconstructed correctly!")
        } else {
            speak("Some pieces are misplaced. Review the actual final layout.")
        }
    }

    // --- Notation Challenge Logic ---
    private fun initNotationChallenge() {
        challengeChecked.value = false
        selectedChallengeOption.value = null
        val challenge = ChessExerciseGenerator.generateNotationChallenge()
        notationChallenge.value = challenge
        speak("Close your eyes and listen to this challenge: ${challenge.setup}. Question: ${challenge.question}")
    }

    fun selectChallengeOption(optionIndex: Int) {
        if (challengeChecked.value) return
        selectedChallengeOption.value = optionIndex
    }

    fun checkChallengeAnswer() {
        val challenge = notationChallenge.value ?: return
        val selected = selectedChallengeOption.value ?: return
        if (challengeChecked.value) return

        val isCorrect = selected == challenge.answerIndex
        challengeChecked.value = true

        val duration = System.currentTimeMillis() - exerciseStartTime
        viewModelScope.launch {
            repository.completeExercise(
                exerciseType = "Visualization Challenge",
                accuracy = if (isCorrect) 100 else 0,
                responseTimeMs = duration,
                baseXpReward = 40
            )
        }

        if (isCorrect) {
            speak("Excellent work! That is correct.")
        } else {
            speak("Incorrect. ${challenge.explanation}")
        }
    }

    // --- Blindfold Sandbox Mode Logic ---
    private fun initBlindfoldSandbox() {
        blindfoldSandboxBoard.value = ChessBoard.createStandardBoard()
        blindfoldSandboxMoves.value = emptyList()
        blindfoldSandboxRevealed.value = false
    }

    fun submitBlindfoldMove(moveSan: String) {
        val board = blindfoldSandboxBoard.value
        val nextBoard = board.makeMove(moveSan)
        if (nextBoard != null) {
            blindfoldSandboxBoard.value = nextBoard
            val list = blindfoldSandboxMoves.value.toMutableList()
            list.add(moveSan)
            blindfoldSandboxMoves.value = list
            speak(moveSan)
        } else {
            speak("Invalid move. Try again.")
        }
    }

    fun toggleBlindfoldSandboxReveal() {
        blindfoldSandboxRevealed.value = !blindfoldSandboxRevealed.value
    }

    // --- AI Coach Ask & Analyze Action ---
    fun askAiCoach(userQuestion: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            coachLoading.value = true
            
            val stats = userStats.value
            val history = trainingHistory.value

            val statsSum = if (stats != null) {
                "Level: ${stats.level}, XP: ${stats.xp}, Current Streak: ${stats.currentStreak} days, " +
                "Longest Streak: ${stats.longestStreak} days, Visualization Rating: ${stats.visualizationRating}"
            } else {
                "No stats recorded yet"
            }

            val historySum = if (history.isNotEmpty()) {
                history.take(10).joinToString("\n") {
                    "Type: ${it.exerciseType}, Accuracy: ${it.accuracy}%, Time: ${it.responseTimeMs / 1000}s"
                }
            } else {
                "No training history logged yet. Complete standard visualization puzzles first."
            }

            val response = GeminiClient.getCoachResponse(statsSum, historySum, userQuestion)
            coachFeedback.value = response
            coachLoading.value = false
            speak("Coach Levon has updated your analysis!")
        }
    }

    fun clearAllMissedExercises() {
        viewModelScope.launch {
            repository.clearAllMissedExercises()
        }
    }
}

// Helper models
data class CountingQuestion(
    val question: String,
    val options: List<String>,
    val correctAnswer: String
)
