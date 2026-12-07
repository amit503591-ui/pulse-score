package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.Direction2048
import com.example.games.Game2048Engine
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlin.math.abs

@Composable
fun Game2048Board(
    bestScore: Int,
    onNewHighScore: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(Game2048Engine.newGame()) }
    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.score) {
        if (state.score > bestScore) {
            onNewHighScore(state.score)
        }
    }

    fun applyMove(dir: Direction2048) {
        state = Game2048Engine.move(state, dir)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("game_2048_board"),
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
            // Top bar: Title + Score + Best
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "2048 CLASSIC",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Swipe board or use arrows to merge tiles",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScorePill2048("SCORE", state.score.toString(), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    ScorePill2048("BEST", maxOf(bestScore, state.score).toString(), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }

            if (state.hasReached2048 && !state.isGameOver) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B))
                ) {
                    Text(
                        text = "2048 REACHED! Keep merging for an even bigger score!",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFB45309)
                    )
                }
            } else if (state.isGameOver) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "GAME OVER • Final Score: ${state.score} • Best Tile: ${state.bestTile}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            // 4x4 Interactive Swipe Grid
            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFBBADA0))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                dragDx = 0f
                                dragDy = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDx += dragAmount.x
                                dragDy += dragAmount.y
                            },
                            onDragEnd = {
                                val threshold = 36f
                                if (abs(dragDx) > abs(dragDy)) {
                                    if (dragDx > threshold) applyMove(Direction2048.RIGHT)
                                    else if (dragDx < -threshold) applyMove(Direction2048.LEFT)
                                } else {
                                    if (dragDy > threshold) applyMove(Direction2048.DOWN)
                                    else if (dragDy < -threshold) applyMove(Direction2048.UP)
                                }
                            }
                        )
                    }
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (r in 0 until 4) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (c in 0 until 4) {
                                val value = state.board[r * 4 + c]
                                val (bg, fg) = tileColors2048(value)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (value > 0) {
                                        Text(
                                            text = value.toString(),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = ScoreMonoFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = when {
                                                    value >= 1024 -> 18.sp
                                                    value >= 128 -> 22.sp
                                                    else -> 26.sp
                                                }
                                            ),
                                            color = fg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Directional Pad + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { state = Game2048Engine.undo(state) },
                        enabled = state.canUndo,
                        modifier = Modifier.testTag("game_2048_undo"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo move", modifier = Modifier.size(18.dp))
                        Text(" Undo", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { state = Game2048Engine.newGame() },
                        modifier = Modifier.testTag("game_2048_restart"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "New 2048 game", modifier = Modifier.size(18.dp))
                        Text(" New", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Compact Arrow Pad for tap play
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { applyMove(Direction2048.LEFT) },
                        modifier = Modifier.testTag("game_2048_left")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move left")
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalIconButton(
                            onClick = { applyMove(Direction2048.UP) },
                            modifier = Modifier.testTag("game_2048_up")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                        }
                        FilledTonalIconButton(
                            onClick = { applyMove(Direction2048.DOWN) },
                            modifier = Modifier.testTag("game_2048_down")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                        }
                    }
                    FilledTonalIconButton(
                        onClick = { applyMove(Direction2048.RIGHT) },
                        modifier = Modifier.testTag("game_2048_right")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move right")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScorePill2048(label: String, value: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(10.dp), color = bg) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = fg.copy(alpha = 0.8f))
            Text(
                value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = ScoreMonoFontFamily, fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

private fun tileColors2048(value: Int): Pair<Color, Color> = when (value) {
    0 -> Color(0xFFCDC1B4) to Color.Transparent
    2 -> Color(0xFFEEE4DA) to Color(0xFF776E65)
    4 -> Color(0xFFEDE0C8) to Color(0xFF776E65)
    8 -> Color(0xFFF2B179) to Color.White
    16 -> Color(0xFFF59563) to Color.White
    32 -> Color(0xFFF67C5F) to Color.White
    64 -> Color(0xFFF65E3B) to Color.White
    128 -> Color(0xFFEDCF72) to Color.White
    256 -> Color(0xFFEDCC61) to Color.White
    512 -> Color(0xFFEDC850) to Color.White
    1024 -> Color(0xFFEDC53F) to Color.White
    2048 -> Color(0xFFEDC22E) to Color.White
    else -> Color(0xFF3C3A32) to Color.White
}
