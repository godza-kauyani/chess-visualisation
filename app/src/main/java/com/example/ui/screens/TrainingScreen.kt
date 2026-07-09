@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChessVisionViewModel
import kotlinx.coroutines.delay

@Composable
fun TrainingScreen(
    viewModel: ChessVisionViewModel,
    modifier: Modifier = Modifier
) {
    val activeExercise by viewModel.activeExercise.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val haptic = LocalHapticFeedback.current

    if (activeExercise == null) return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = activeExercise ?: "", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.exitExercise() },
                        modifier = Modifier.testTag("back_to_dashboard_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeExercise) {
                "Square Visualization" -> SquareVizWorkout(viewModel, settings.boardTheme, settings.showCoordinates)
                "Piece Tracking" -> PieceTrackingWorkout(viewModel, settings.boardTheme, settings.showCoordinates)
                "Piece Counting" -> PieceCountingWorkout(viewModel, settings.boardTheme, settings.showCoordinates)
                "Move Playback" -> MovePlaybackWorkout(viewModel, settings.boardTheme, settings.showCoordinates)
                "Visualization Challenge" -> NotationChallengeWorkout(viewModel)
                "Blindfold Sandbox" -> BlindfoldSandboxWorkout(viewModel, settings.boardTheme)
            }
        }
    }
}

// --- Workout 1: Square Visualization Layout ---
@Composable
fun SquareVizWorkout(
    viewModel: ChessVisionViewModel,
    boardTheme: String,
    globalCoordinates: Boolean
) {
    val targetSquare by viewModel.squareVizTarget.collectAsState()
    val difficulty by viewModel.squareVizDifficulty.collectAsState()
    val isCorrect by viewModel.isSquareVizCorrect.collectAsState()

    // Expert difficulty hides coordinate labels
    val actualCoordinates = if (difficulty == "Expert") false else globalCoordinates
    val isRotated = difficulty == "Hard" || difficulty == "Expert"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Difficulty Selectors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Difficulty:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            listOf("Easy", "Medium", "Hard", "Expert").forEach { diff ->
                FilterChip(
                    selected = difficulty == diff,
                    onClick = {
                        viewModel.squareVizDifficulty.value = diff
                        viewModel.startExercise("Square Visualization")
                    },
                    label = { Text(diff, fontSize = 12.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Target Announcement Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Close your eyes mentally, then find the square:",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = targetSquare?.name?.uppercase() ?: "",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("square_viz_target")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Empty chess board for coordinate click practice
        ChessBoardView(
            board = ChessBoard(), // Completely empty board
            isRotated = isRotated,
            showCoordinates = actualCoordinates,
            highlightedSquares = if (isCorrect != null && targetSquare != null) setOf(targetSquare!!) else emptySet(),
            onSquareClick = { viewModel.submitSquareVizAnswer(it) },
            boardTheme = boardTheme,
            modifier = Modifier.fillMaxWidth().testTag("coordinate_board_view")
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Result Dialog / Banner
        if (isCorrect != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCorrect == true) SuccessGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCorrect == true) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (isCorrect == true) SuccessGreen else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isCorrect == true) "Correct! +20 XP" else "Wrong. Correct square was highlighted in gold.",
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect == true) SuccessGreen else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.nextSquareViz() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Next")
                    }
                }
            }
        }
    }
}

// --- Workout 2: Piece Tracking Layout ---
@Composable
fun PieceTrackingWorkout(
    viewModel: ChessVisionViewModel,
    boardTheme: String,
    globalCoordinates: Boolean
) {
    val moves by viewModel.pieceTrackingMoves.collectAsState()
    val currentLength by viewModel.pieceTrackingLength.collectAsState()
    val isCorrect by viewModel.pieceTrackingCompleted.collectAsState()
    val targetSquare by viewModel.pieceTrackingTarget.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Length Selectors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Moves:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            listOf(2, 4, 6, 10).forEach { length ->
                FilterChip(
                    selected = currentLength == length,
                    onClick = {
                        viewModel.pieceTrackingLength.value = length
                        viewModel.startExercise("Piece Tracking")
                    },
                    label = { Text("$length Moves", fontSize = 12.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Move Sequence Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "A Knight starts on ${viewModel.pieceTrackingStartSquare.name.uppercase()}.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Visualize these hops in your mind:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = moves.joinToString(" → "),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("knight_move_sequence")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // We show a board with ONLY the starting Knight visible so they trace from there
        val startPieces = mapOf(viewModel.pieceTrackingStartSquare to ChessPiece(PieceType.KNIGHT, PieceColor.WHITE))
        val board = ChessBoard(pieces = startPieces)

        ChessBoardView(
            board = board,
            isRotated = false,
            showCoordinates = globalCoordinates,
            highlightedSquares = if (isCorrect != null && targetSquare != null) setOf(targetSquare!!) else emptySet(),
            onSquareClick = { viewModel.submitPieceTrackingAnswer(it) },
            boardTheme = boardTheme,
            modifier = Modifier.fillMaxWidth().testTag("piece_tracking_board_view")
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Result Banner
        if (isCorrect != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCorrect == true) SuccessGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCorrect == true) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = if (isCorrect == true) SuccessGreen else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isCorrect == true) "Perfect Landing! +40 XP" else "Failed. Knight landed on ${targetSquare?.name?.uppercase()}.",
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect == true) SuccessGreen else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.nextPieceTracking() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Next")
                    }
                }
            }
        }
    }
}

// --- Workout 3: Piece Counting (Memorization) Layout ---
@Composable
fun PieceCountingWorkout(
    viewModel: ChessVisionViewModel,
    boardTheme: String,
    globalCoordinates: Boolean
) {
    val board by viewModel.pieceCountingBoard.collectAsState()
    val showingBoard by viewModel.isCountingShowingBoard.collectAsState()
    val countdown by viewModel.countingCountdown.collectAsState()
    val questions by viewModel.countingQuestions.collectAsState()
    val userAnswers by viewModel.countingAnswers.collectAsState()
    val checked by viewModel.countingChecked.collectAsState()
    val score by viewModel.countingResultScore.collectAsState()

    // Handle 10-second countdown in Compose lifecycle
    LaunchedEffect(showingBoard, countdown) {
        if (showingBoard && countdown > 0) {
            delay(1000)
            viewModel.decrementCountingTimer()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showingBoard) {
            // Visual countdown banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "MEMORIZE THE BOARD",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Board hides in $countdown seconds...",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.hideCountingBoard() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Hide Now")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            board?.let {
                ChessBoardView(
                    board = it,
                    isRotated = false,
                    showCoordinates = globalCoordinates,
                    onSquareClick = {},
                    boardTheme = boardTheme,
                    modifier = Modifier.fillMaxWidth().testTag("piece_counting_board")
                )
            }
        } else {
            // Board is hidden, show MCQ questions
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Board is hidden. Answer the questions based on your memory map:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }

            questions.forEachIndexed { qIdx, q ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${qIdx + 1}. ${q.question}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        q.options.forEachIndexed { optIdx, opt ->
                            val isSelected = userAnswers[qIdx] == optIdx
                            val isCorrectOpt = opt == q.correctAnswer
                            val itemColor = when {
                                checked && isCorrectOpt -> SuccessGreen.copy(alpha = 0.15f)
                                checked && isSelected && !isCorrectOpt -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }

                            val itemBorderColor = when {
                                checked && isCorrectOpt -> SuccessGreen
                                checked && isSelected && !isCorrectOpt -> MaterialTheme.colorScheme.error
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(itemColor)
                                    .border(1.5.dp, itemBorderColor, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.selectCountingAnswer(qIdx, optIdx) }
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { viewModel.selectCountingAnswer(qIdx, optIdx) },
                                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = opt,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (!checked) {
                Button(
                    onClick = { viewModel.checkCountingAnswers() },
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("verify_answers_button"),
                    enabled = userAnswers.size == questions.size
                ) {
                    Text("Verify Answers", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Score: $score/${questions.size} correct! +${score * 15} XP",
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.startExercise("Piece Counting") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Try Another")
                        }
                    }
                }
            }
        }
    }
}

// --- Workout 4: Move Playback Layout (Board Reconstruction) ---
@Composable
fun MovePlaybackWorkout(
    viewModel: ChessVisionViewModel,
    boardTheme: String,
    globalCoordinates: Boolean
) {
    val moves by viewModel.playbackMoves.collectAsState()
    val step by viewModel.playbackStep.collectAsState()
    val finalBoard by viewModel.playbackFinalBoard.collectAsState()
    val userBoard by viewModel.playbackReconstructionBoard.collectAsState()
    val selectedSquare by viewModel.playbackSelectedSquare.collectAsState()
    val checked by viewModel.playbackChecked.collectAsState()
    val correct by viewModel.playbackCorrect.collectAsState()

    // Piece tray selection
    var selectedTrayPieceType by remember { mutableStateOf<PieceType?>(null) }
    var selectedTrayColor by remember { mutableStateOf(PieceColor.WHITE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (step < moves.size - 1) {
            // Read stage
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Listen & Visualize the game:",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (step == -1) "Press 'Next Move' to start" else "Visualize Move ${step + 1}:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (step == -1) "Starting Position" else moves[step],
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("playback_active_move")
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { viewModel.nextPlaybackStep() },
                            modifier = Modifier.testTag("playback_next_button")
                        ) {
                            Text("Next Move")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Show starting layout for visual reference
            ChessBoardView(
                board = ChessBoard.createStandardBoard(),
                isRotated = false,
                showCoordinates = globalCoordinates,
                onSquareClick = {},
                boardTheme = boardTheme,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            // Reconstruction stage
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Reconstruct the FINAL board layout! Select a piece from the tray below, then click a square to place it.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }

            // Piece palette tray
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    // Color selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        FilterChip(
                            selected = selectedTrayColor == PieceColor.WHITE,
                            onClick = { selectedTrayColor = PieceColor.WHITE },
                            label = { Text("White Pieces") }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        FilterChip(
                            selected = selectedTrayColor == PieceColor.BLACK,
                            onClick = { selectedTrayColor = PieceColor.BLACK },
                            label = { Text("Black Pieces") }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Pieces list
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        listOf(PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN, PieceType.KING).forEach { type ->
                            val symbol = ChessPiece(type, selectedTrayColor).getUnicodeSymbol()
                            val isSelected = selectedTrayPieceType == type
                            
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else Color.Transparent
                                    )
                                    .border(
                                        2.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.5f),
                                        CircleShape
                                    )
                                    .clickable { selectedTrayPieceType = type }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = symbol, fontSize = 24.sp, color = if (selectedTrayColor == PieceColor.WHITE) Color.White else Color.Black)
                            }
                        }
                    }
                }
            }

            // User's temporary draft board
            ChessBoardView(
                board = ChessBoard(pieces = userBoard),
                isRotated = false,
                showCoordinates = globalCoordinates,
                onSquareClick = { sq ->
                    val type = selectedTrayPieceType
                    if (type != null) {
                        viewModel.placePieceOnReconstruction(sq, type, selectedTrayColor)
                    } else {
                        // If no tray piece selected, clear clicked square
                        viewModel.removePieceFromReconstruction(sq)
                    }
                },
                boardTheme = boardTheme,
                modifier = Modifier.fillMaxWidth().testTag("reconstruction_board")
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (!checked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.playbackReconstructionBoard.value = emptyMap() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear Draft", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = { viewModel.checkPlaybackReconstruction() },
                        modifier = Modifier.weight(1.5f).testTag("verify_reconstruction_button")
                    ) {
                        Text("Verify Layout", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Correct/Incorrect visual card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (correct) SuccessGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (correct) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (correct) SuccessGreen else MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (correct) "Perfect Mindmap! +60 XP" else "Misplaced Pieces. Review real board below.",
                                fontWeight = FontWeight.Bold,
                                color = if (correct) SuccessGreen else MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { viewModel.startExercise("Move Playback") },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Try Another")
                            }
                        }

                        if (!correct) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Actual Expected Board Layout:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            finalBoard?.let {
                                ChessBoardView(
                                    board = it,
                                    onSquareClick = {},
                                    showCoordinates = false,
                                    boardTheme = boardTheme,
                                    modifier = Modifier.fillMaxWidth().height(260.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Workout 5: Notation Challenge Workout Layout ---
@Composable
fun NotationChallengeWorkout(viewModel: ChessVisionViewModel) {
    val challenge by viewModel.notationChallenge.collectAsState()
    val selectedOption by viewModel.selectedChallengeOption.collectAsState()
    val checked by viewModel.challengeChecked.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        challenge?.let { ch ->
            // Context Box
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SettingsSuggest, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Visual Statement Setup:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = ch.setup,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Question Box
            Text(
                text = ch.question,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Options list
            ch.options.forEachIndexed { idx, opt ->
                val isSelected = selectedOption == idx
                val isCorrectOpt = idx == ch.answerIndex

                val cardBg = when {
                    checked && isCorrectOpt -> SuccessGreen.copy(alpha = 0.15f)
                    checked && isSelected && !isCorrectOpt -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                }

                val cardBorder = when {
                    checked && isCorrectOpt -> SuccessGreen
                    checked && isSelected && !isCorrectOpt -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> Color.Transparent
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.5.dp, cardBorder, RoundedCornerShape(12.dp))
                        .clickable { viewModel.selectChallengeOption(idx) }
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { viewModel.selectChallengeOption(idx) },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = opt,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (!checked) {
                Button(
                    onClick = { viewModel.checkChallengeAnswer() },
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("submit_challenge_button"),
                    enabled = selectedOption != null
                ) {
                    Text("Submit Answer", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                // Explanation Details
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (selectedOption == ch.answerIndex) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (selectedOption == ch.answerIndex) SuccessGreen else MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (selectedOption == ch.answerIndex) "Correct! +40 XP" else "Wrong Choice.",
                                fontWeight = FontWeight.Bold,
                                color = if (selectedOption == ch.answerIndex) SuccessGreen else MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Explanation:\n${ch.explanation}",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.startExercise("Visualization Challenge") },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Next Challenge")
                        }
                    }
                }
            }
        }
    }
}

// --- Workout 6: Blindfold Sandbox Workflow Layout ---
@Composable
fun BlindfoldSandboxWorkout(
    viewModel: ChessVisionViewModel,
    boardTheme: String
) {
    val board by viewModel.blindfoldSandboxBoard.collectAsState()
    val moves by viewModel.blindfoldSandboxMoves.collectAsState()
    val revealed by viewModel.blindfoldSandboxRevealed.collectAsState()
    var inputMove by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Welcome to the Blindfold Arena!",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Moves are played on an invisible board. Type legal chess notations (e.g. e4, Nf3, O-O) to update state. Reveal whenever you want to inspect details.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        // Blindfold representation
        ChessBoardView(
            board = board,
            isRotated = false,
            showCoordinates = true,
            blindfoldMode = !revealed,
            onSquareClick = {},
            boardTheme = boardTheme,
            modifier = Modifier.fillMaxWidth().testTag("blindfold_sandbox_board")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Input section
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputMove,
                onValueChange = { inputMove = it },
                label = { Text("Enter SAN Move (e.g., e4)") },
                modifier = Modifier.weight(1f).testTag("sandbox_move_input"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (inputMove.isNotBlank()) {
                        viewModel.submitBlindfoldMove(inputMove.trim())
                        inputMove = ""
                    }
                }),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (inputMove.isNotBlank()) {
                        viewModel.submitBlindfoldMove(inputMove.trim())
                        inputMove = ""
                    }
                },
                modifier = Modifier.height(56.dp)
            ) {
                Text("Play")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { viewModel.toggleBlindfoldSandboxReveal() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.weight(1f).testTag("sandbox_reveal_button")
            ) {
                Text(if (revealed) "Hide Board Pieces" else "Reveal Board Pieces")
            }

            Button(
                onClick = { viewModel.startExercise("Blindfold Sandbox") },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.weight(0.8f)
            ) {
                Text("Reset Game", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Move History list
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Move Log:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (moves.isEmpty()) {
                    Text("No moves played yet.", fontSize = 12.sp, color = Color.Gray)
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moves.forEachIndexed { index, m ->
                            val turnNum = (index / 2) + 1
                            val prefix = if (index % 2 == 0) "$turnNum. " else ""
                            Text(
                                text = "$prefix$m",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
