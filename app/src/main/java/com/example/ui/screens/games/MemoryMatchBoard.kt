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
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsHockey
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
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
import com.example.games.MemoryMatchEngine
import com.example.games.MemoryStatus
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun MemoryMatchBoard(
    bestMoves: Int,
    onWin: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(MemoryMatchEngine.newGame()) }

    LaunchedEffect(state.needsMismatchReset) {
        if (state.needsMismatchReset) {
            delay(650L)
            state = MemoryMatchEngine.hideMismatched(state)
        }
    }

    val icons = listOf(
        Icons.Rounded.SportsCricket to Color(0xFF00C853),
        Icons.Rounded.SportsSoccer to Color(0xFF0284C7),
        Icons.Rounded.SportsBasketball to Color(0xFFEA580C),
        Icons.Rounded.SportsTennis to Color(0xFF65A30D),
        Icons.Rounded.SportsBaseball to Color(0xFFDC2626),
        Icons.Rounded.DirectionsCar to Color(0xFF7C3AED),
        Icons.Rounded.EmojiEvents to Color(0xFFD97706),
        Icons.Rounded.SportsHockey to Color(0xFF0891B2)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    text = "PAIRS: ${state.matchedPairs}/${state.totalPairs}  •  MOVES: ${state.moves}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (state.status == MemoryStatus.WON) "SOLVED!" else if (bestMoves > 0) "BEST: $bestMoves" else "4×4",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (state.status == MemoryStatus.WON) Color(0xFF00C853) else MaterialTheme.colorScheme.primary
                )
            }
        }

        // 4x4 Grid
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = pulseColors.cardSurface,
            border = BorderStroke(1.dp, pulseColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            val card = state.cards[idx]
                            val (icon, accent) = icons[card.pairId % icons.size]
                            val revealed = card.isFaceUp || card.isMatched
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                                    .testTag("memory_card_$idx")
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !revealed && !state.needsMismatchReset) {
                                        val prevStatus = state.status
                                        val next = MemoryMatchEngine.flipCard(state, idx)
                                        state = next
                                        if (prevStatus == MemoryStatus.PLAYING && next.status == MemoryStatus.WON) {
                                            onWin(next.moves)
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    card.isMatched -> accent.copy(alpha = 0.22f)
                                    card.isFaceUp -> pulseColors.cardElevated
                                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                },
                                border = BorderStroke(
                                    width = if (revealed) 1.5.dp else 1.dp,
                                    color = if (revealed) accent else pulseColors.cardBorder
                                )
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.background(Color.Transparent)
                                ) {
                                    if (revealed) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = card.label,
                                            tint = accent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = card.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.HelpOutline,
                                            contentDescription = "Hidden card",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { state = MemoryMatchEngine.newGame() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("memory_reset"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(" Shuffle Cards", style = MaterialTheme.typography.labelLarge)
        }
    }
}
