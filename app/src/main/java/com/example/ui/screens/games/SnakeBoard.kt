package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.games.SnakeDirection
import com.example.games.SnakeEngine
import com.example.games.SnakeStatus
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun SnakeBoard(
    bestScore: Int,
    onNewScore: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(SnakeEngine.newGame()) }

    LaunchedEffect(state.status, state.score) {
        if (state.status == SnakeStatus.RUNNING) {
            delay(state.tickDelayMs)
            val next = SnakeEngine.step(state)
            if (next.score > state.score) {
                onNewScore(next.score)
            }
            state = next
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // HUD
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = pulseColors.cardElevated,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SCORE: ${state.score}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (state.status == SnakeStatus.GAME_OVER) "GAME OVER" else "BEST: $bestScore",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (state.status == SnakeStatus.GAME_OVER) pulseColors.liveBadge else MaterialTheme.colorScheme.primary
                )
            }
        }

        // Canvas Field
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .testTag("snake_canvas"),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.5.dp, if (state.wrapWalls) Color(0xFF00C853).copy(alpha = 0.6f) else Color(0xFFEF4444).copy(alpha = 0.7f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        var totalDx = 0f
                        var totalDy = 0f
                        detectDragGestures(
                            onDragStart = {
                                totalDx = 0f
                                totalDy = 0f
                            },
                            onDrag = { _, dragAmount ->
                                totalDx += dragAmount.x
                                totalDy += dragAmount.y
                            },
                            onDragEnd = {
                                if (abs(totalDx) > abs(totalDy) && abs(totalDx) > 24f) {
                                    state = SnakeEngine.changeDirection(
                                        state,
                                        if (totalDx > 0f) SnakeDirection.RIGHT else SnakeDirection.LEFT
                                    )
                                } else if (abs(totalDy) > 24f) {
                                    state = SnakeEngine.changeDirection(
                                        state,
                                        if (totalDy > 0f) SnakeDirection.DOWN else SnakeDirection.UP
                                    )
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = size.width / state.gridSize
                    val cellH = size.height / state.gridSize

                    // Subtle checkerboard pitch grid
                    for (y in 0 until state.gridSize) {
                        for (x in 0 until state.gridSize) {
                            if ((x + y) % 2 == 0) {
                                drawRect(
                                    color = Color(0xFF14213D),
                                    topLeft = Offset(x * cellW, y * cellH),
                                    size = Size(cellW, cellH)
                                )
                            }
                        }
                    }

                    // Food
                    drawCircle(
                        color = Color(0xFFFF3B5C),
                        radius = minOf(cellW, cellH) * 0.36f,
                        center = Offset((state.food.x + 0.5f) * cellW, (state.food.y + 0.5f) * cellH)
                    )

                    // Snake segments
                    state.snake.forEachIndexed { idx, p ->
                        val color = if (idx == 0) Color(0xFF00E676) else Color(0xFF10B981).copy(alpha = (1f - idx * 0.02f).coerceAtLeast(0.45f))
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(p.x * cellW + 1.5f, p.y * cellH + 1.5f),
                            size = Size(cellW - 3f, cellH - 3f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }
        }

        // Primary controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { state = SnakeEngine.startOrTogglePause(state) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("snake_play_pause"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = if (state.status == SnakeStatus.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when (state.status) {
                        SnakeStatus.RUNNING -> " Pause"
                        SnakeStatus.GAME_OVER -> " Restart"
                        SnakeStatus.PAUSED -> " Resume"
                        SnakeStatus.READY -> " Start"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = { state = SnakeEngine.toggleWrapWalls(state) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("snake_toggle_walls"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (state.wrapWalls) "Walls: Wrap" else "Walls: Solid",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        // D-Pad for quick one-hand tap control
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = { state = SnakeEngine.changeDirection(state, SnakeDirection.UP) },
                modifier = Modifier.size(width = 72.dp, height = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move Up")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { state = SnakeEngine.changeDirection(state, SnakeDirection.LEFT) },
                    modifier = Modifier.size(width = 72.dp, height = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move Left")
                }
                OutlinedButton(
                    onClick = { state = SnakeEngine.newGame(wrapWalls = state.wrapWalls) },
                    modifier = Modifier.size(width = 64.dp, height = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset Snake")
                }
                OutlinedButton(
                    onClick = { state = SnakeEngine.changeDirection(state, SnakeDirection.RIGHT) },
                    modifier = Modifier.size(width = 72.dp, height = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move Right")
                }
            }
            OutlinedButton(
                onClick = { state = SnakeEngine.changeDirection(state, SnakeDirection.DOWN) },
                modifier = Modifier.size(width = 72.dp, height = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move Down")
            }
        }
    }
}
