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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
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
import com.example.games.SlidingPuzzleEngine
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun SlidingPuzzleBoard(
    bestMoves: Int,
    onSolved: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(SlidingPuzzleEngine.newGame(gridSize = 4)) }
    var recordedWin by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSolved) {
        if (state.isSolved && !recordedWin && state.moves > 0) {
            recordedWin = true
            onSolved(state.moves)
        }
    }

    fun startNew(size: Int) {
        recordedWin = false
        state = SlidingPuzzleEngine.newGame(gridSize = size)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sliding_puzzle_board"),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (state.gridSize == 3) "8-PUZZLE (3×3)" else "15-PUZZLE (4×4)",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Order tiles 1→${state.gridSize * state.gridSize - 1}. Tap any aligned tile to slide.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("MOVES", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            state.moves.toString(),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = ScoreMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Grid size selector + Best Moves
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.gridSize == 3,
                        onClick = { startNew(3) },
                        modifier = Modifier.testTag("puzzle_mode_3x3"),
                        label = { Text("3×3 Quick") }
                    )
                    FilterChip(
                        selected = state.gridSize == 4,
                        onClick = { startNew(4) },
                        modifier = Modifier.testTag("puzzle_mode_4x4"),
                        label = { Text("4×4 Classic") }
                    )
                }

                if (bestMoves > 0) {
                    Text(
                        text = "Best: $bestMoves moves",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScoreMonoFontFamily),
                        color = pulseColors.goldAccent
                    )
                }
            }

            if (state.isSolved) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF10B981))
                ) {
                    Text(
                        text = "PUZZLE SOLVED IN ${state.moves} MOVES!",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF047857)
                    )
                }
            }

            // Board
            Box(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(pulseColors.cardElevated)
                    .padding(8.dp)
            ) {
                val n = state.gridSize
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    for (r in 0 until n) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            for (c in 0 until n) {
                                val idx = r * n + c
                                val tile = state.tiles[idx]
                                val isHome = tile != 0 && tile == idx + 1
                                val isHint = state.hintIndex == idx

                                if (tile == 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .testTag("puzzle_tile_$tile")
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { state = SlidingPuzzleEngine.tapTile(state, idx) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isHint -> Color(0xFFF59E0B)
                                            isHome -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        border = BorderStroke(
                                            width = if (isHint) 2.dp else 1.dp,
                                            color = if (isHint) Color.White else pulseColors.cardBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = tile.toString(),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFamily = ScoreMonoFontFamily,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = when {
                                                    isHint -> Color.White
                                                    isHome -> MaterialTheme.colorScheme.onPrimary
                                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hint & Shuffle Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val hint = SlidingPuzzleEngine.computeHintIndex(state)
                        state = state.copy(hintIndex = hint)
                    },
                    enabled = !state.isSolved,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("puzzle_hint_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", modifier = Modifier.size(18.dp))
                    Text(" Hint", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { startNew(state.gridSize) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("puzzle_shuffle_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Shuffle", modifier = Modifier.size(18.dp))
                    Text(" Shuffle", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
