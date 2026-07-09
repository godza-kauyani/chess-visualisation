package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.*
import com.example.ui.theme.*

@Composable
fun ChessBoardView(
    board: ChessBoard,
    isRotated: Boolean = false,
    showCoordinates: Boolean = true,
    blindfoldMode: Boolean = false,
    highlightedSquares: Set<Square> = emptySet(),
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier,
    boardTheme: String = "slate"
) {
    // Determine square colors based on active theme
    val (darkSquareColor, lightSquareColor) = when (boardTheme.lowercase()) {
        "classic" -> Pair(ClassicGreenDark, ClassicGreenLight)
        "wood" -> Pair(WoodWalnutDark, WoodAshLight)
        "cosmic" -> Pair(CosmicSurface, CosmicSpaceLight.copy(alpha = 0.5f))
        else -> Pair(Color(0xFF779556), Color(0xFFEBECD0)) // Elegant Dark (Default)
    }

    val borderStrokeColor = when (boardTheme.lowercase()) {
        "cosmic" -> CosmicSpaceLight
        "wood" -> WoodWalnutDark
        "classic" -> ClassicGreenDark
        else -> ElegantDarkSecondary
    }

    // Outer Container
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(12.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(4.dp, borderStrokeColor, RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .testTag("chessboard_outer_box")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val ranks = if (isRotated) 0..7 else 7 downTo 0
            val files = if (isRotated) 7 downTo 0 else 0..7

            for (rank in ranks) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    for (file in files) {
                        val sq = Square(file, rank)
                        val isLight = sq.isLight
                        val squareColor = if (isLight) lightSquareColor else darkSquareColor
                        val piece = board.getPiece(sq)
                        val isHighlighted = sq in highlightedSquares

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    if (isHighlighted) GoldGold.copy(alpha = 0.7f) else squareColor
                                )
                                .clickable { onSquareClick(sq) }
                                .testTag("square_${sq.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            // Coordinate Labels Inside Squares if configured
                            if (showCoordinates) {
                                // File coordinates (a-h) on bottom row
                                if ((!isRotated && rank == 0) || (isRotated && rank == 7)) {
                                    Text(
                                        text = ('a' + file).toString(),
                                        color = if (isLight) darkSquareColor.copy(alpha = 0.7f) else lightSquareColor.copy(alpha = 0.7f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(2.dp)
                                    )
                                }
                                // Rank coordinates (1-8) on left column
                                if ((!isRotated && file == 0) || (isRotated && file == 7)) {
                                    Text(
                                        text = (rank + 1).toString(),
                                        color = if (isLight) darkSquareColor.copy(alpha = 0.7f) else lightSquareColor.copy(alpha = 0.7f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(2.dp)
                                    )
                                }
                            }

                            // Render Piece if present and NOT in blindfold mode
                            if (piece != null && !blindfoldMode) {
                                Text(
                                    text = piece.getUnicodeSymbol(),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (piece.color == PieceColor.WHITE) Color.White else Color.Black,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.wrapContentSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
