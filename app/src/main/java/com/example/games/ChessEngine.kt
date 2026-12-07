package com.example.games

import kotlin.math.abs

enum class ChessColor {
    WHITE, BLACK;
    fun opposite(): ChessColor = if (this == WHITE) BLACK else WHITE
}

enum class ChessPieceType(val materialValue: Int) {
    PAWN(100),
    KNIGHT(320),
    BISHOP(330),
    ROOK(500),
    QUEEN(900),
    KING(20000)
}

data class ChessPiece(
    val color: ChessColor,
    val type: ChessPieceType
) {
    fun symbol(): String = when (color) {
        ChessColor.WHITE -> when (type) {
            ChessPieceType.KING -> "♔"
            ChessPieceType.QUEEN -> "♕"
            ChessPieceType.ROOK -> "♖"
            ChessPieceType.BISHOP -> "♗"
            ChessPieceType.KNIGHT -> "♘"
            ChessPieceType.PAWN -> "♙"
        }
        ChessColor.BLACK -> when (type) {
            ChessPieceType.KING -> "♚"
            ChessPieceType.QUEEN -> "♛"
            ChessPieceType.ROOK -> "♜"
            ChessPieceType.BISHOP -> "♝"
            ChessPieceType.KNIGHT -> "♞"
            ChessPieceType.PAWN -> "♟"
        }
    }
}

data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: ChessPieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastling: Boolean = false
)

enum class ChessStatus {
    ACTIVE, CHECK, CHECKMATE, STALEMATE, DRAW_INSUFFICIENT
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

data class ChessState(
    val board: List<ChessPiece?>,
    val turn: ChessColor = ChessColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantSquare: Int? = null,
    val lastMove: ChessMove? = null,
    val capturedByWhite: List<ChessPiece> = emptyList(),
    val capturedByBlack: List<ChessPiece> = emptyList(),
    val status: ChessStatus = ChessStatus.ACTIVE,
    val winner: ChessColor? = null,
    val moveCount: Int = 0
)

object ChessEngine {

    fun initialState(): ChessState {
        val b = MutableList<ChessPiece?>(64) { null }
        val backRank = listOf(
            ChessPieceType.ROOK, ChessPieceType.KNIGHT, ChessPieceType.BISHOP, ChessPieceType.QUEEN,
            ChessPieceType.KING, ChessPieceType.BISHOP, ChessPieceType.KNIGHT, ChessPieceType.ROOK
        )
        for (c in 0 until 8) {
            b[c] = ChessPiece(ChessColor.BLACK, backRank[c])
            b[8 + c] = ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN)
            b[48 + c] = ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN)
            b[56 + c] = ChessPiece(ChessColor.WHITE, backRank[c])
        }
        return ChessState(board = b.toList())
    }

    fun legalMovesFrom(state: ChessState, square: Int): List<ChessMove> {
        val piece = state.board.getOrNull(square) ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        return pseudoLegalMovesForSquare(state, square, piece)
            .filter { move ->
                val after = applyMoveRaw(state, move)
                !isKingInCheck(after.board, piece.color)
            }
    }

    fun allLegalMoves(state: ChessState): List<ChessMove> {
        val out = mutableListOf<ChessMove>()
        for (sq in 0 until 64) {
            val p = state.board[sq]
            if (p != null && p.color == state.turn) {
                out.addAll(legalMovesFrom(state, sq))
            }
        }
        return out
    }

    fun applyMove(state: ChessState, move: ChessMove): ChessState {
        val next = applyMoveRaw(state, move)
        val opponent = next.turn
        val opponentInCheck = isKingInCheck(next.board, opponent)
        val hasReply = allLegalMoves(next).isNotEmpty()

        val (status, winner) = when {
            !hasReply && opponentInCheck -> ChessStatus.CHECKMATE to state.turn
            !hasReply -> ChessStatus.STALEMATE to null
            isInsufficientMaterial(next.board) -> ChessStatus.DRAW_INSUFFICIENT to null
            opponentInCheck -> ChessStatus.CHECK to null
            else -> ChessStatus.ACTIVE to null
        }

        return next.copy(status = status, winner = winner)
    }

    fun isKingInCheck(board: List<ChessPiece?>, color: ChessColor): Boolean {
        val kingSq = board.indexOfFirst { it?.color == color && it.type == ChessPieceType.KING }
        if (kingSq == -1) return false
        return isSquareAttacked(board, kingSq, byColor = color.opposite())
    }

    /**
     * Fast 2-ply Alpha-Beta AI for responsive single-player Chess.
     */
    fun chooseAiMove(state: ChessState): ChessMove? {
        val moves = allLegalMoves(state)
        if (moves.isEmpty()) return null
        val maximizing = state.turn == ChessColor.WHITE
        var bestMove = moves.first()
        var bestScore = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE

        // Move ordering: captures & promotions first for stronger alpha-beta cutoffs
        val ordered = moves.sortedByDescending { m ->
            val capVal = state.board[m.to]?.type?.materialValue ?: 0
            capVal + if (m.promotion != null) 800 else 0
        }

        var alpha = -1_000_000
        var beta = 1_000_000

        for (move in ordered) {
            val next = applyMove(state, move)
            val score = minimax(next, depth = 1, alpha = alpha, beta = beta, maximizing = !maximizing)
            if (maximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
                if (score > alpha) alpha = score
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMove = move
                }
                if (score < beta) beta = score
            }
        }
        return bestMove
    }

    private fun minimax(
        state: ChessState,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizing: Boolean
    ): Int {
        if (state.status == ChessStatus.CHECKMATE) {
            return if (state.winner == ChessColor.WHITE) 500_000 + depth else -500_000 - depth
        }
        if (state.status == ChessStatus.STALEMATE || state.status == ChessStatus.DRAW_INSUFFICIENT) {
            return 0
        }
        if (depth == 0) return evaluateBoard(state.board)

        val moves = allLegalMoves(state)
        var a = alpha
        var b = beta

        return if (maximizing) {
            var best = -1_000_000
            for (move in moves) {
                val score = minimax(applyMove(state, move), depth - 1, a, b, false)
                if (score > best) best = score
                if (best > a) a = best
                if (b <= a) break
            }
            best
        } else {
            var best = 1_000_000
            for (move in moves) {
                val score = minimax(applyMove(state, move), depth - 1, a, b, true)
                if (score < best) best = score
                if (best < b) b = best
                if (b <= a) break
            }
            best
        }
    }

    private fun evaluateBoard(board: List<ChessPiece?>): Int {
        var score = 0
        for (sq in 0 until 64) {
            val p = board[sq] ?: continue
            val r = sq / 8
            val c = sq % 8
            val centerBonus = (3 - abs(3.5 - c).toInt()) * 6 + (3 - abs(3.5 - r).toInt()) * 6
            val pawnAdvance = if (p.type == ChessPieceType.PAWN) {
                if (p.color == ChessColor.WHITE) (6 - r) * 10 else (r - 1) * 10
            } else {
                0
            }
            val value = p.type.materialValue + (if (p.type != ChessPieceType.KING) centerBonus else 0) + pawnAdvance
            score += if (p.color == ChessColor.WHITE) value else -value
        }
        return score
    }

    private fun applyMoveRaw(state: ChessState, move: ChessMove): ChessState {
        val b = state.board.toMutableList()
        val moving = b[move.from] ?: return state
        var captured: ChessPiece? = b[move.to]

        b[move.from] = null
        if (move.isEnPassant) {
            val captureSq = if (moving.color == ChessColor.WHITE) move.to + 8 else move.to - 8
            captured = b[captureSq]
            b[captureSq] = null
        }

        val placed = if (move.promotion != null) {
            moving.copy(type = move.promotion)
        } else {
            moving
        }
        b[move.to] = placed

        if (move.isCastling) {
            when (move.to) {
                62 -> { b[61] = b[63]; b[63] = null }
                58 -> { b[59] = b[56]; b[56] = null }
                6 -> { b[5] = b[7]; b[7] = null }
                2 -> { b[3] = b[0]; b[0] = null }
            }
        }

        val newEnPassant = if (moving.type == ChessPieceType.PAWN && abs(move.to - move.from) == 16) {
            (move.from + move.to) / 2
        } else {
            null
        }

        val rights = state.castling.copy(
            whiteKingSide = state.castling.whiteKingSide && move.from != 60 && move.from != 63 && move.to != 63,
            whiteQueenSide = state.castling.whiteQueenSide && move.from != 60 && move.from != 56 && move.to != 56,
            blackKingSide = state.castling.blackKingSide && move.from != 4 && move.from != 7 && move.to != 7,
            blackQueenSide = state.castling.blackQueenSide && move.from != 4 && move.from != 0 && move.to != 0
        )

        val capW = if (captured != null && moving.color == ChessColor.WHITE) {
            state.capturedByWhite + captured
        } else {
            state.capturedByWhite
        }
        val capB = if (captured != null && moving.color == ChessColor.BLACK) {
            state.capturedByBlack + captured
        } else {
            state.capturedByBlack
        }

        return state.copy(
            board = b.toList(),
            turn = state.turn.opposite(),
            castling = rights,
            enPassantSquare = newEnPassant,
            lastMove = move,
            capturedByWhite = capW,
            capturedByBlack = capB,
            moveCount = state.moveCount + 1
        )
    }

    private fun pseudoLegalMovesForSquare(
        state: ChessState,
        sq: Int,
        piece: ChessPiece
    ): List<ChessMove> {
        val board = state.board
        val row = sq / 8
        val col = sq % 8
        val moves = mutableListOf<ChessMove>()

        when (piece.type) {
            ChessPieceType.PAWN -> {
                val dir = if (piece.color == ChessColor.WHITE) -1 else 1
                val startRow = if (piece.color == ChessColor.WHITE) 6 else 1
                val promoRow = if (piece.color == ChessColor.WHITE) 0 else 7

                val r1 = row + dir
                if (r1 in 0..7) {
                    val forward1 = r1 * 8 + col
                    if (board[forward1] == null) {
                        moves.add(
                            ChessMove(
                                from = sq,
                                to = forward1,
                                promotion = if (r1 == promoRow) ChessPieceType.QUEEN else null
                            )
                        )
                        val r2 = row + dir * 2
                        if (row == startRow && r2 in 0..7) {
                            val forward2 = r2 * 8 + col
                            if (board[forward2] == null) {
                                moves.add(ChessMove(from = sq, to = forward2))
                            }
                        }
                    }

                    for (dc in listOf(-1, 1)) {
                        val nc = col + dc
                        if (nc in 0..7) {
                            val target = r1 * 8 + nc
                            val occ = board[target]
                            if (occ != null && occ.color != piece.color) {
                                moves.add(
                                    ChessMove(
                                        from = sq,
                                        to = target,
                                        promotion = if (r1 == promoRow) ChessPieceType.QUEEN else null
                                    )
                                )
                            } else if (state.enPassantSquare == target) {
                                moves.add(ChessMove(from = sq, to = target, isEnPassant = true))
                            }
                        }
                    }
                }
            }

            ChessPieceType.KNIGHT -> {
                val jumps = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                for ((dr, dc) in jumps) {
                    val nr = row + dr
                    val nc = col + dc
                    if (nr in 0..7 && nc in 0..7) {
                        val t = nr * 8 + nc
                        if (board[t]?.color != piece.color) moves.add(ChessMove(sq, t))
                    }
                }
            }

            ChessPieceType.BISHOP -> addSlidingMoves(board, sq, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
            ChessPieceType.ROOK -> addSlidingMoves(board, sq, piece.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
            ChessPieceType.QUEEN -> addSlidingMoves(
                board,
                sq,
                piece.color,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                moves
            )

            ChessPieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = row + dr
                        val nc = col + dc
                        if (nr in 0..7 && nc in 0..7) {
                            val t = nr * 8 + nc
                            if (board[t]?.color != piece.color) moves.add(ChessMove(sq, t))
                        }
                    }
                }
                val enemy = piece.color.opposite()
                if (!isSquareAttacked(board, sq, enemy)) {
                    if (piece.color == ChessColor.WHITE && sq == 60) {
                        if (state.castling.whiteKingSide && board[61] == null && board[62] == null &&
                            board[63] == ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK) &&
                            !isSquareAttacked(board, 61, enemy) && !isSquareAttacked(board, 62, enemy)
                        ) {
                            moves.add(ChessMove(60, 62, isCastling = true))
                        }
                        if (state.castling.whiteQueenSide && board[59] == null && board[58] == null && board[57] == null &&
                            board[56] == ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK) &&
                            !isSquareAttacked(board, 59, enemy) && !isSquareAttacked(board, 58, enemy)
                        ) {
                            moves.add(ChessMove(60, 58, isCastling = true))
                        }
                    } else if (piece.color == ChessColor.BLACK && sq == 4) {
                        if (state.castling.blackKingSide && board[5] == null && board[6] == null &&
                            board[7] == ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK) &&
                            !isSquareAttacked(board, 5, enemy) && !isSquareAttacked(board, 6, enemy)
                        ) {
                            moves.add(ChessMove(4, 6, isCastling = true))
                        }
                        if (state.castling.blackQueenSide && board[3] == null && board[2] == null && board[1] == null &&
                            board[0] == ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK) &&
                            !isSquareAttacked(board, 3, enemy) && !isSquareAttacked(board, 2, enemy)
                        ) {
                            moves.add(ChessMove(4, 2, isCastling = true))
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        board: List<ChessPiece?>,
        from: Int,
        color: ChessColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        val r0 = from / 8
        val c0 = from % 8
        for ((dr, dc) in dirs) {
            var r = r0 + dr
            var c = c0 + dc
            while (r in 0..7 && c in 0..7) {
                val t = r * 8 + c
                val occ = board[t]
                if (occ == null) {
                    out.add(ChessMove(from, t))
                } else {
                    if (occ.color != color) out.add(ChessMove(from, t))
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    fun isSquareAttacked(board: List<ChessPiece?>, square: Int, byColor: ChessColor): Boolean {
        val row = square / 8
        val col = square % 8

        // Pawn attacks
        val pawnSrcRow = if (byColor == ChessColor.WHITE) row + 1 else row - 1
        if (pawnSrcRow in 0..7) {
            for (dc in listOf(-1, 1)) {
                val nc = col + dc
                if (nc in 0..7) {
                    val p = board[pawnSrcRow * 8 + nc]
                    if (p?.color == byColor && p.type == ChessPieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        val knightJumps = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, dc) in knightJumps) {
            val nr = row + dr
            val nc = col + dc
            if (nr in 0..7 && nc in 0..7) {
                val p = board[nr * 8 + nc]
                if (p?.color == byColor && p.type == ChessPieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0..7 && nc in 0..7) {
                    val p = board[nr * 8 + nc]
                    if (p?.color == byColor && p.type == ChessPieceType.KING) return true
                }
            }
        }

        // Orthogonal (Rook/Queen)
        val orthDirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in orthDirs) {
            var r = row + dr
            var c = col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r * 8 + c]
                if (p != null) {
                    if (p.color == byColor && (p.type == ChessPieceType.ROOK || p.type == ChessPieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        // Diagonal (Bishop/Queen)
        val diagDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, dc) in diagDirs) {
            var r = row + dr
            var c = col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r * 8 + c]
                if (p != null) {
                    if (p.color == byColor && (p.type == ChessPieceType.BISHOP || p.type == ChessPieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        return false
    }

    private fun isInsufficientMaterial(board: List<ChessPiece?>): Boolean {
        val nonKings = board.filterNotNull().filter { it.type != ChessPieceType.KING }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1 && (nonKings[0].type == ChessPieceType.BISHOP || nonKings[0].type == ChessPieceType.KNIGHT)) {
            return true
        }
        return false
    }
}
