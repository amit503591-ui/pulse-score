package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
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
import com.example.games.ConnectFourEngine
import com.example.games.ConnectFourMode
import com.example.games.ConnectFourStatus
import com.example.ui.theme.LocalPulseColors

@Composable
fun ConnectFourBoard(
    wins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(ConnectFourEngine.newGame(ConnectFourMode.VS_AI)) }

    val p1Color = Color(0xFF00C853)
    val p2Color = Color(0xFFFFB300)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConnectFourMode.entries.forEach { mode ->
                val selected = state.mode == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("connect4_mode_${mode.name.lowercase()}")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { state = ConnectFourEngine.newGame(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Status strip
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
                    text = when (state.status) {
                        ConnectFourStatus.P1_WON -> "PLAYER 1 WINS!"
                        ConnectFourStatus.P2_WON -> if (state.mode == ConnectFourMode.VS_AI) "AI WINS!" else "PLAYER 2 WINS!"
                        ConnectFourStatus.DRAW -> "DRAW!"
                        ConnectFourStatus.PLAYING -> if (state.currentPlayer == 1) "Green Turn (P1)" else "Amber Turn"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = when (state.status) {
                        ConnectFourStatus.P1_WON -> p1Color
                        ConnectFourStatus.P2_WON -> p2Color
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = "WINS: $wins",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 7x6 Board
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1E3A8A),
            border = BorderStroke(1.5.dp, Color(0xFF3B82F6).copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (r in 0 until state.rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until state.cols) {
                            val idx = r * state.cols + c
                            val owner = state.board[idx]
                            val isWinCell = idx in state.winningCells
                            val discColor = when (owner) {
                                1 -> p1Color
                                2 -> p2Color
                                else -> Color(0xFF0B142E)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(discColor)
                                    .border(
                                        width = if (isWinCell) 3.dp else 1.dp,
                                        color = if (isWinCell) Color.White else Color(0x33FFFFFF),
                                        shape = CircleShape
                                    )
                                    .clickable(enabled = state.status == ConnectFourStatus.PLAYING) {
                                        var next = ConnectFourEngine.dropDisc(state, c)
                                        if (next != state) {
                                            if (next.status == ConnectFourStatus.P1_WON) {
                                                onWin()
                                            } else if (next.status == ConnectFourStatus.PLAYING &&
                                                next.mode == ConnectFourMode.VS_AI &&
                                                next.currentPlayer == 2
                                            ) {
                                                val aiCol = ConnectFourEngine.chooseAiColumn(next)
                                                next = ConnectFourEngine.dropDisc(next, aiCol)
                                            }
                                            state = next
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { state = ConnectFourEngine.newGame(state.mode) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("connect4_reset"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(" New Match", style = MaterialTheme.typography.labelLarge)
        }
    }
}
