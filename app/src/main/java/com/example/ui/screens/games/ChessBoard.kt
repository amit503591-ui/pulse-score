package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.ChessColor
import com.example.games.ChessEngine
import com.example.games.ChessMove
import com.example.games.ChessPieceType
import com.example.games.ChessState
import com.example.games.ChessStatus
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun ChessBoard(
    chessWins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var vsAi by remember { mutableStateOf(true) }
    var state by remember { mutableStateOf(ChessEngine.initialState()) }
    var history by remember { mutableStateOf<List<ChessState>>(emptyList()) }
    var selectedSquare by remember { mutableStateOf<Int?>(null) }
    var isAiThinking by remember { mutableStateOf(false) }
    var recordedWin by remember { mutableStateOf(false) }

    val legalMovesForSelected: List<ChessMove> = remember(state, selectedSquare) {
        val sq = selectedSquare ?: return@remember emptyList()
        ChessEngine.legalMovesFrom(state, sq)
    }
    val legalTargets = remember(legalMovesForSelected) {
        legalMovesForSelected.associateBy { it.to }
    }

    // Track White wins in vs-AI mode or any checkmate in 2P mode
    LaunchedEffect(state.status, state.winner) {
        if (state.status == ChessStatus.CHECKMATE && !recordedWin) {
            if (!vsAi || state.winner == ChessColor.WHITE) {
                recordedWin = true
                onWin()
            }
        }
    }

    // AI plays Black automatically when vsAi is active
    LaunchedEffect(state, vsAi) {
        val gameRunning = state.status == ChessStatus.ACTIVE || state.status == ChessStatus.CHECK
        if (vsAi && state.turn == ChessColor.BLACK && gameRunning) {
            isAiThinking = true
            delay(220L)
            val bestMove = withContext(Dispatchers.Default) {
                ChessEngine.chooseAiMove(state)
            }
            if (bestMove != null) {
                state = ChessEngine.applyMove(state, bestMove)
            }
            isAiThinking = false
        }
    }

    fun resetGame(aiMode: Boolean) {
        vsAi = aiMode
        state = ChessEngine.initialState()
        history = emptyList()
        selectedSquare = null
        isAiThinking = false
        recordedWin = false
    }

    fun onSquareTap(sq: Int) {
        if (isAiThinking) return
        if (state.status != ChessStatus.ACTIVE && state.status != ChessStatus.CHECK) return
        if (vsAi && state.turn == ChessColor.BLACK) return

        val move = legalTargets[sq]
        if (move != null) {
            history = history + state
            state = ChessEngine.applyMove(state, move)
            selectedSquare = null
            return
        }

        val tappedPiece = state.board[sq]
        selectedSquare = if (tappedPiece != null && tappedPiece.color == state.turn) {
            if (selectedSquare == sq) null else sq
        } else {
            null
        }
    }

    val statusText = when {
        isAiThinking -> "AI is thinking..."
        state.status == ChessStatus.CHECKMATE ->
            "CHECKMATE! ${if (state.winner == ChessColor.WHITE) "White" else "Black"} wins!"
        state.status == ChessStatus.STALEMATE -> "STALEMATE • Draw!"
        state.status == ChessStatus.DRAW_INSUFFICIENT -> "DRAW • Insufficient Material"
        state.status == ChessStatus.CHECK ->
            "${if (state.turn == ChessColor.WHITE) "White" else "Black"} is in CHECK!"
        else -> "${if (state.turn == ChessColor.WHITE) "White" else "Black"} to move"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chess_game_board"),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CHESS 2D",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$statusText • Wins: $chessWins",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.status == ChessStatus.CHECK || state.status == ChessStatus.CHECKMATE) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = vsAi,
                        onClick = { resetGame(true) },
                        modifier = Modifier.testTag("chess_mode_ai"),
                        label = { Text("vs AI") }
                    )
                    FilterChip(
                        selected = !vsAi,
                        onClick = { resetGame(false) },
                        modifier = Modifier.testTag("chess_mode_2p"),
                        label = { Text("2P") }
                    )
                }
            }

            // Captured by Black (top)
            if (state.capturedByBlack.isNotEmpty()) {
                Text(
                    text = "Black captured: ${state.capturedByBlack.joinToString("") { it.symbol() }}",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 8x8 Chessboard
            val lightSq = Color(0xFFF0D9B5)
            val darkSq = Color(0xFFB58863)
            val checkedKingColor = if (state.status == ChessStatus.CHECK || state.status == ChessStatus.CHECKMATE) state.turn else null

            Box(
                modifier = Modifier
                    .widthIn(max = 376.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF5D4037))
                    .padding(3.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until 8) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            for (c in 0 until 8) {
                                val sq = r * 8 + c
                                val piece = state.board[sq]
                                val isLight = (r + c) % 2 == 0
                                val isSelected = selectedSquare == sq
                                val isLastMove = state.lastMove?.from == sq || state.lastMove?.to == sq
                                val isLegalTarget = sq in legalTargets
                                val isKingInCheckSq = checkedKingColor != null &&
                                    piece?.type == ChessPieceType.KING &&
                                    piece.color == checkedKingColor

                                val sqBg = when {
                                    isKingInCheckSq -> Color(0xFFEF4444)
                                    isSelected -> Color(0xFFFACC15)
                                    isLastMove -> if (isLight) Color(0xFFF6F669) else Color(0xFFBACA2B)
                                    isLight -> lightSq
                                    else -> darkSq
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(sqBg)
                                        .clickable { onSquareTap(sq) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Coordinate labels on edges
                                    if (c == 0) {
                                        Text(
                                            text = "${8 - r}",
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                            color = if (isLight) darkSq else lightSq
                                        )
                                    }
                                    if (r == 7) {
                                        Text(
                                            text = "${'a' + c}",
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                            color = if (isLight) darkSq else lightSq
                                        )
                                    }

                                    // Legal move indicator
                                    if (isLegalTarget) {
                                        if (piece == null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(11.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0x66111827))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(2.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0x55EF4444))
                                            )
                                        }
                                    }

                                    // Piece symbol with crisp shadow for clear White vs Black contrast
                                    if (piece != null) {
                                        val glyph = when (piece.type) {
                                            ChessPieceType.KING -> "♚"
                                            ChessPieceType.QUEEN -> "♛"
                                            ChessPieceType.ROOK -> "♜"
                                            ChessPieceType.BISHOP -> "♝"
                                            ChessPieceType.KNIGHT -> "♞"
                                            ChessPieceType.PAWN -> "♟"
                                        }
                                        val isWhite = piece.color == ChessColor.WHITE
                                        Text(
                                            text = glyph,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 25.sp,
                                                fontWeight = FontWeight.Bold,
                                                shadow = androidx.compose.ui.graphics.Shadow(
                                                    color = if (isWhite) Color(0xCC0F172A) else Color(0x66FFFFFF),
                                                    offset = androidx.compose.ui.geometry.Offset(1.2f, 1.5f),
                                                    blurRadius = 2.5f
                                                )
                                            ),
                                            color = if (isWhite) Color(0xFFFFFDF7) else Color(0xFF111827)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Captured by White (bottom)
            if (state.capturedByWhite.isNotEmpty()) {
                Text(
                    text = "White captured: ${state.capturedByWhite.joinToString("") { it.symbol() }}",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Bottom Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (history.isNotEmpty() && !isAiThinking) {
                            state = history.last()
                            history = history.dropLast(1)
                            selectedSquare = null
                        }
                    },
                    enabled = history.isNotEmpty() && !isAiThinking,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chess_undo"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo move", modifier = Modifier.size(18.dp))
                    Text(" Undo", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { resetGame(vsAi) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chess_new_game"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "New Chess game", modifier = Modifier.size(18.dp))
                    Text(" New Game", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
