package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.games.MinesweeperDifficulty
import com.example.games.MinesweeperEngine
import com.example.games.MinesweeperStatus
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun MinesweeperBoard(
    wins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(MinesweeperEngine.newGame(MinesweeperDifficulty.EASY)) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Difficulty & status row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinesweeperDifficulty.entries.forEach { diff ->
                val selected = state.difficulty == diff
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("minesweeper_diff_${diff.name.lowercase()}")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { state = MinesweeperEngine.newGame(diff) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = diff.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // HUD bar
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
                    text = "MINES: ${state.minesRemaining}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when (state.status) {
                        MinesweeperStatus.WON -> "CLEARED!"
                        MinesweeperStatus.LOST -> "BOOM!"
                        MinesweeperStatus.PLAYING -> "WINS: $wins"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = when (state.status) {
                        MinesweeperStatus.WON -> Color(0xFF00C853)
                        MinesweeperStatus.LOST -> pulseColors.liveBadge
                        MinesweeperStatus.PLAYING -> MaterialTheme.colorScheme.primary
                    }
                )
            }
        }

        // Grid
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val n = state.size
                for (r in 0 until n) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until n) {
                            val cell = state.cells[r * n + c]
                            val bg = when {
                                cell.isRevealed && cell.isMine -> Color(0xFFEF4444)
                                cell.isRevealed -> pulseColors.cardElevated
                                cell.isFlagged -> Color(0xFFF59E0B).copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val numColor = when (cell.adjacentMines) {
                                1 -> Color(0xFF2563EB)
                                2 -> Color(0xFF16A34A)
                                3 -> Color(0xFFDC2626)
                                4 -> Color(0xFF7C3AED)
                                else -> Color(0xFFEA580C)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(bg)
                                    .clickable(enabled = state.status == MinesweeperStatus.PLAYING) {
                                        val prevStatus = state.status
                                        val next = MinesweeperEngine.revealOrFlag(state, r, c)
                                        state = next
                                        if (prevStatus == MinesweeperStatus.PLAYING && next.status == MinesweeperStatus.WON) {
                                            onWin()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    cell.isRevealed && cell.isMine -> Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Mine",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    cell.isRevealed && cell.adjacentMines > 0 -> Text(
                                        text = cell.adjacentMines.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ScoreMonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        ),
                                        color = numColor
                                    )
                                    cell.isFlagged -> Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = "Flagged cell",
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("minesweeper_toggle_flag")
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { state = MinesweeperEngine.toggleFlagMode(state) },
                shape = RoundedCornerShape(14.dp),
                color = if (state.flagMode) Color(0xFFF59E0B).copy(alpha = 0.2f) else pulseColors.cardSurface,
                border = BorderStroke(1.dp, if (state.flagMode) Color(0xFFF59E0B) else pulseColors.cardBorder)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.flagMode) Icons.Rounded.Flag else Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (state.flagMode) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (state.flagMode) " Flag Mode" else " Dig Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            OutlinedButton(
                onClick = { state = MinesweeperEngine.newGame(state.difficulty) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("minesweeper_reset"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(" New Grid", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
