package com.example.chess

import kotlin.math.abs
import kotlin.random.Random

enum class PieceType(val symbol: String, val char: Char) {
    PAWN("", 'P'),
    KNIGHT("N", 'N'),
    BISHOP("B", 'B'),
    ROOK("R", 'R'),
    QUEEN("Q", 'Q'),
    KING("K", 'K')
}

enum class PieceColor {
    WHITE, BLACK;
    fun opponent() = if (this == WHITE) BLACK else WHITE
}

data class ChessPiece(val type: PieceType, val color: PieceColor) {
    fun getUnicodeSymbol(): String {
        return when (color) {
            PieceColor.WHITE -> when (type) {
                PieceType.PAWN -> "♙"
                PieceType.KNIGHT -> "♘"
                PieceType.BISHOP -> "♗"
                PieceType.ROOK -> "♖"
                PieceType.QUEEN -> "♕"
                PieceType.KING -> "♔"
            }
            PieceColor.BLACK -> when (type) {
                PieceType.PAWN -> "♟"
                PieceType.KNIGHT -> "♞"
                PieceType.BISHOP -> "♝"
                PieceType.ROOK -> "♜"
                PieceType.QUEEN -> "♛"
                PieceType.KING -> "♚"
            }
        }
    }
}

data class Square(val file: Int, val rank: Int) {
    init {
        require(file in 0..7 && rank in 0..7) { "Square indices must be 0..7" }
    }

    val name: String
        get() = "${('a' + file)}${rank + 1}"

    val isLight: Boolean
        get() = (file + rank) % 2 != 0

    companion object {
        fun fromName(name: String): Square? {
            if (name.length != 2) return null
            val f = name[0] - 'a'
            val r = name[1] - '1'
            if (f !in 0..7 || r !in 0..7) return null
            return Square(f, r)
        }
    }
}

class ChessBoard(
    val pieces: Map<Square, ChessPiece> = emptyMap(),
    val activeColor: PieceColor = PieceColor.WHITE,
    val castlingRights: String = "KQkq",
    val enPassantSquare: Square? = null,
    val halfmoveClock: Int = 0,
    val fullmoveNumber: Int = 1
) {

    fun getPiece(square: Square): ChessPiece? = pieces[square]

    fun rotate(): ChessBoard {
        // Keeps state but UI can handle visual flip
        return this
    }

    fun copyWithMove(from: Square, to: Square): ChessBoard {
        val piece = pieces[from] ?: return this
        val newPieces = pieces.toMutableMap()
        newPieces.remove(from)
        newPieces[to] = piece
        
        // Handle castling rook movement simply if king moved
        if (piece.type == PieceType.KING && abs(from.file - to.file) == 2) {
            if (to.file == 6) { // Kingside
                val rookSquare = Square(7, to.rank)
                val newRookSquare = Square(5, to.rank)
                val rook = pieces[rookSquare]
                if (rook != null) {
                    newPieces.remove(rookSquare)
                    newPieces[newRookSquare] = rook
                }
            } else if (to.file == 2) { // Queenside
                val rookSquare = Square(0, to.rank)
                val newRookSquare = Square(3, to.rank)
                val rook = pieces[rookSquare]
                if (rook != null) {
                    newPieces.remove(rookSquare)
                    newPieces[newRookSquare] = rook
                }
            }
        }

        return ChessBoard(
            pieces = newPieces,
            activeColor = activeColor.opponent(),
            castlingRights = updateCastlingRights(piece, from, to),
            enPassantSquare = if (piece.type == PieceType.PAWN && abs(from.rank - to.rank) == 2) {
                Square(from.file, (from.rank + to.rank) / 2)
            } else null,
            fullmoveNumber = if (activeColor == PieceColor.BLACK) fullmoveNumber + 1 else fullmoveNumber
        )
    }

    private fun updateCastlingRights(movingPiece: ChessPiece, from: Square, to: Square): String {
        var rights = castlingRights
        if (movingPiece.type == PieceType.KING) {
            rights = if (movingPiece.color == PieceColor.WHITE) {
                rights.replace("K", "").replace("Q", "")
            } else {
                rights.replace("k", "").replace("q", "")
            }
        }
        if (movingPiece.type == PieceType.ROOK) {
            if (from.file == 7 && from.rank == 0) rights = rights.replace("K", "")
            if (from.file == 0 && from.rank == 0) rights = rights.replace("Q", "")
            if (from.file == 7 && from.rank == 7) rights = rights.replace("k", "")
            if (from.file == 0 && from.rank == 7) rights = rights.replace("q", "")
        }
        return if (rights.isEmpty()) "-" else rights
    }

    fun makeMove(san: String): ChessBoard? {
        val parsed = parseSanMove(san) ?: return null
        return copyWithMove(parsed.first, parsed.second)
    }

    // Helper to find piece of type and color that can move to destination
    fun parseSanMove(san: String): Pair<Square, Square>? {
        val cleanSan = san.replace("+", "").replace("#", "").trim()
        if (cleanSan == "O-O" || cleanSan == "0-0") {
            val rank = if (activeColor == PieceColor.WHITE) 0 else 7
            val kingSquare = Square(4, rank)
            val targetSquare = Square(6, rank)
            return kingSquare to targetSquare
        }
        if (cleanSan == "O-O-O" || cleanSan == "0-0-0") {
            val rank = if (activeColor == PieceColor.WHITE) 0 else 7
            val kingSquare = Square(4, rank)
            val targetSquare = Square(2, rank)
            return kingSquare to targetSquare
        }

        // Standard move e.g. Nf3, exd5, e4, Bxe4, Rad1
        val isCapture = cleanSan.contains("x")
        val parts = cleanSan.split("x")
        val left = parts[0]
        val right = parts.getOrNull(1) ?: parts[0]

        // Parse destination square
        val destStr = right.takeLast(2)
        val toSquare = Square.fromName(destStr) ?: return null

        // Determine Piece Type
        val firstChar = left[0]
        val pieceType = when (firstChar) {
            'N' -> PieceType.KNIGHT
            'B' -> PieceType.BISHOP
            'R' -> PieceType.ROOK
            'Q' -> PieceType.QUEEN
            'K' -> PieceType.KING
            else -> PieceType.PAWN
        }

        // Determine specific file or rank helper for disambiguation
        var disambiguateFile: Int? = null
        var disambiguateRank: Int? = null

        if (pieceType != PieceType.PAWN) {
            val helperStr = left.drop(1)
            if (helperStr.length == 1) {
                if (helperStr[0] in 'a'..'h') {
                    disambiguateFile = helperStr[0] - 'a'
                } else if (helperStr[0] in '1'..'8') {
                    disambiguateRank = helperStr[0] - '1'
                }
            } else if (helperStr.length == 2) {
                disambiguateFile = helperStr[0] - 'a'
                disambiguateRank = helperStr[1] - '1'
            }
        } else {
            // For pawns, if capture, the left contains the starting file, e.g. "exd5" -> first char is 'e'
            if (isCapture) {
                disambiguateFile = firstChar - 'a'
            }
        }

        // Find candidate starting squares
        val candidates = pieces.filter { (sq, piece) ->
            piece.type == pieceType &&
            piece.color == activeColor &&
            (disambiguateFile == null || sq.file == disambiguateFile) &&
            (disambiguateRank == null || sq.rank == disambiguateRank) &&
            isLegalMove(sq, toSquare, piece)
        }

        if (candidates.isEmpty()) return null
        // Returns the first match (in disambiguated contexts, usually exactly one match exists)
        return candidates.keys.first() to toSquare
    }

    private fun isLegalMove(from: Square, to: Square, piece: ChessPiece): Boolean {
        if (from == to) return false
        val targetPiece = pieces[to]
        if (targetPiece != null && targetPiece.color == piece.color) return false

        val df = abs(from.file - to.file)
        val dr = abs(from.rank - to.rank)

        return when (piece.type) {
            PieceType.PAWN -> {
                val direction = if (piece.color == PieceColor.WHITE) 1 else -1
                if (from.file == to.file) {
                    // Regular push
                    if (to.rank == from.rank + direction) {
                        pieces[to] == null
                    } else if ((from.rank == 1 && piece.color == PieceColor.WHITE && to.rank == 3) ||
                               (from.rank == 6 && piece.color == PieceColor.BLACK && to.rank == 4)) {
                        pieces[to] == null && pieces[Square(from.file, from.rank + direction)] == null
                    } else false
                } else if (df == 1 && to.rank == from.rank + direction) {
                    // Capture
                    pieces[to] != null || enPassantSquare == to
                } else false
            }
            PieceType.KNIGHT -> {
                (df == 1 && dr == 2) || (df == 2 && dr == 1)
            }
            PieceType.BISHOP -> {
                if (df == dr) isPathClear(from, to) else false
            }
            PieceType.ROOK -> {
                if (from.file == to.file || from.rank == to.rank) isPathClear(from, to) else false
            }
            PieceType.QUEEN -> {
                if (df == dr || from.file == to.file || from.rank == to.rank) isPathClear(from, to) else false
            }
            PieceType.KING -> {
                df <= 1 && dr <= 1
            }
        }
    }

    private fun isPathClear(from: Square, to: Square): Boolean {
        val stepFile = Integer.compare(to.file, from.file)
        val stepRank = Integer.compare(to.rank, from.rank)
        var f = from.file + stepFile
        var r = from.rank + stepRank
        while (f != to.file || r != to.rank) {
            if (pieces[Square(f, r)] != null) return false
            f += stepFile
            r += stepRank
        }
        return true
    }

    companion object {
        fun createStandardBoard(): ChessBoard {
            val p = mutableMapOf<Square, ChessPiece>()
            // Rooks
            p[Square(0, 0)] = ChessPiece(PieceType.ROOK, PieceColor.WHITE)
            p[Square(7, 0)] = ChessPiece(PieceType.ROOK, PieceColor.WHITE)
            p[Square(0, 7)] = ChessPiece(PieceType.ROOK, PieceColor.BLACK)
            p[Square(7, 7)] = ChessPiece(PieceType.ROOK, PieceColor.BLACK)
            // Knights
            p[Square(1, 0)] = ChessPiece(PieceType.KNIGHT, PieceColor.WHITE)
            p[Square(6, 0)] = ChessPiece(PieceType.KNIGHT, PieceColor.WHITE)
            p[Square(1, 7)] = ChessPiece(PieceType.KNIGHT, PieceColor.BLACK)
            p[Square(6, 7)] = ChessPiece(PieceType.KNIGHT, PieceColor.BLACK)
            // Bishops
            p[Square(2, 0)] = ChessPiece(PieceType.BISHOP, PieceColor.WHITE)
            p[Square(5, 0)] = ChessPiece(PieceType.BISHOP, PieceColor.WHITE)
            p[Square(2, 7)] = ChessPiece(PieceType.BISHOP, PieceColor.BLACK)
            p[Square(5, 7)] = ChessPiece(PieceType.BISHOP, PieceColor.BLACK)
            // Queens
            p[Square(3, 0)] = ChessPiece(PieceType.QUEEN, PieceColor.WHITE)
            p[Square(3, 7)] = ChessPiece(PieceType.QUEEN, PieceColor.BLACK)
            // Kings
            p[Square(4, 0)] = ChessPiece(PieceType.KING, PieceColor.WHITE)
            p[Square(4, 7)] = ChessPiece(PieceType.KING, PieceColor.BLACK)

            // Pawns
            for (i in 0..7) {
                p[Square(i, 1)] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                p[Square(i, 6)] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            }
            return ChessBoard(p)
        }
    }
}

object ChessExerciseGenerator {
    private val random = Random(System.currentTimeMillis())

    // Generate square coordinates, e.g. "e4", "g6"
    fun generateRandomSquare(): Square {
        return Square(random.nextInt(8), random.nextInt(8))
    }

    // Generate Knight Path tracking sequence
    // Start square: e.g. g1
    // Generates N moves
    fun generateKnightTrackingExercise(length: Int): Pair<List<String>, Square> {
        var current = Square(6, 0) // starts on g1 usually, or a random square
        val moves = mutableListOf<String>()
        val visited = mutableListOf(current)

        for (i in 0 until length) {
            val legalMoves = getKnightMoves(current)
            // Pick a move that doesn't immediately backpedal if possible
            val nextMove = legalMoves.filter { it !in visited.takeLast(2) }.randomOrNull() ?: legalMoves.random()
            moves.add(getKnightMoveNotation(current, nextMove))
            current = nextMove
            visited.add(current)
        }
        return moves to current
    }

    private fun getKnightMoves(sq: Square): List<Square> {
        val offsets = listOf(
            Pair(-2, -1), Pair(-2, 1), Pair(-1, -2), Pair(-1, 2),
            Pair(1, -2), Pair(1, 2), Pair(2, -1), Pair(2, 1)
        )
        return offsets.mapNotNull { (df, dr) ->
            val nf = sq.file + df
            val nr = sq.rank + dr
            if (nf in 0..7 && nr in 0..7) Square(nf, nr) else null
        }
    }

    private fun getKnightMoveNotation(from: Square, to: Square): String {
        return "N" + to.name
    }

    // Generate piece counting setups (Exercise 3)
    fun generatePieceCountingSetup(): ChessBoard {
        val pieces = mutableMapOf<Square, ChessPiece>()
        // Put Kings first
        val wk = Square(random.nextInt(8), random.nextInt(2))
        val bk = Square(random.nextInt(8), random.nextInt(2) + 6)
        pieces[wk] = ChessPiece(PieceType.KING, PieceColor.WHITE)
        pieces[bk] = ChessPiece(PieceType.KING, PieceColor.BLACK)

        val totalPieces = random.nextInt(8) + 6 // 6 to 14 pieces
        val types = listOf(PieceType.PAWN, PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN)

        while (pieces.size < totalPieces) {
            val sq = generateRandomSquare()
            if (sq != wk && sq != bk) {
                val color = if (random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
                val type = types.random()
                pieces[sq] = ChessPiece(type, color)
            }
        }
        return ChessBoard(pieces)
    }

    // Generate some simple predefined mini-games for Blindfold Move Playback (Exercise 4)
    fun getPredefinedPlaybackGame(): Pair<List<String>, ChessBoard> {
        val games = listOf(
            // Scholar's mate variation
            listOf("e4", "e5", "Qh5", "Nc6", "Bc4", "Nf6", "Qxf7") to ChessBoard.createStandardBoard()
                .makeMove("e4")!!.makeMove("e5")!!.makeMove("Qh5")!!.makeMove("Nc6")!!
                .makeMove("Bc4")!!.makeMove("Nf6")!!.makeMove("Qxf7")!!,

            // Simple Italian development
            listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5") to ChessBoard.createStandardBoard()
                .makeMove("e4")!!.makeMove("e5")!!.makeMove("Nf3")!!.makeMove("Nc6")!!
                .makeMove("Bc4")!!.makeMove("Bc5")!!,

            // Queen's Gambit Declined simple line
            listOf("d4", "d5", "c4", "e6", "Nc3", "Nf6") to ChessBoard.createStandardBoard()
                .makeMove("d4")!!.makeMove("d5")!!.makeMove("c4")!!.makeMove("e6")!!
                .makeMove("Nc3")!!.makeMove("Nf6")!!,

            // Caro-Kann
            listOf("e4", "c6", "d4", "d5", "exd5", "cxd5") to ChessBoard.createStandardBoard()
                .makeMove("e4")!!.makeMove("c6")!!.makeMove("d4")!!.makeMove("d5")!!
                .makeMove("exd5")!!.makeMove("cxd5")!!
        )
        return games.random()
    }

    // Generate static notation challenge (Exercise 5)
    fun generateNotationChallenge(): Challenge {
        val challenges = listOf(
            Challenge(
                setup = "White has a Knight on f3, Pawn on e4. Black has a Pawn on e5.",
                question = "Which White piece attacks the Black pawn on e5?",
                options = listOf("White Knight on f3", "White King", "White Bishop", "No piece attacks e5"),
                answerIndex = 0,
                explanation = "The Knight on f3 attacks the pawn on e5. Pawns attack diagonally forwards."
            ),
            Challenge(
                setup = "White has a Rook on e1, King on g1, Pawns on f2, g2, h2. Black has a Queen on e8.",
                question = "Is the e-file fully open, half-open, or closed?",
                options = listOf("Fully open", "Half-open (only Black has no pawns there)", "Closed (Rook and Queen are blockaded)", "Semi-open with major pieces"),
                answerIndex = 0,
                explanation = "Since there are no pawns on the e-file, it is fully open."
            ),
            Challenge(
                setup = "White Bishop on b5, Pawn on d4. Black King on e8, Black Knight on c6.",
                question = "Is the Black Knight on c6 pinned?",
                options = "Yes, it is pinned to the King by the Bishop on b5.\nNo, knights cannot be pinned.\nYes, pinned by the pawn on d4.\nNo, it can move freely.".split("\n"),
                answerIndex = 0,
                explanation = "The Bishop on b5 pins the c6 Knight to the King on e8. If the Knight moves, the King would be in check."
            ),
            Challenge(
                setup = "White Knight on c3, White Bishop on c4. Black Pawn on f7.",
                question = "Which file is the Black f7 pawn on, and which White piece can attack f7 in one move?",
                options = listOf(
                    "f-file, attacked by the Bishop on c4",
                    "e-file, attacked by the Knight on c3",
                    "f-file, attacked by the Knight on c3",
                    "g-file, no white piece can attack it"
                ),
                answerIndex = 0,
                explanation = "The f7 pawn is on the f-file. The White Bishop on c4 directly targets the f7 square diagonally."
            )
        )
        return challenges.random()
    }
}

data class Challenge(
    val setup: String,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String
)
