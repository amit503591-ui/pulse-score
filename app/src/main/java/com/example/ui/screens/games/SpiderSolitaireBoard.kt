package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.SpiderDifficulty
import com.example.games.SpiderSelection
import com.example.games.SpiderSolitaireEngine
import com.example.games.SpiderState
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun SpiderSolitaireBoard(
    spiderWins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var difficulty by remember { mutableStateOf(SpiderDifficulty.ONE_SUIT) }
    var game by remember { mutableStateOf(SpiderSolitaireEngine.newGame(difficulty)) }
    var history by remember { mutableStateOf<List<SpiderState>>(emptyList()) }
    var selection by remember { mutableStateOf<SpiderSelection?>(null) }
    var recordedWin by remember { mutableStateOf(false) }

    fun commit(next: SpiderState) {
        history = (history + game).takeLast(30)
        game = next
        selection = null
        if (next.isWon && !recordedWin) {
            recordedWin = true
            onWin()
        }
    }

    fun startNew(diff: SpiderDifficulty = difficulty) {
        difficulty = diff
        game = SpiderSolitaireEngine.newGame(diff)
        history = emptyList()
        selection = null
        recordedWin = false
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("spider_board"),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                        text = "SPIDER SOLITAIRE",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Runs ${game.completedRuns}/8 • Score ${game.score} • Wins $spiderWins",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (history.isNotEmpty()) {
                                game = history.last()
                                history = history.dropLast(1)
                                selection = null
                            }
                        },
                        enabled = history.isNotEmpty(),
                        modifier = Modifier.testTag("spider_undo"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { startNew(difficulty) },
                        modifier = Modifier.testTag("spider_new_game"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "New Deal", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Difficulty Toggle + Stock Deal Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpiderDifficulty.entries.forEach { diff ->
                    val selected = difficulty == diff
                    Surface(
                        modifier = Modifier
                            .testTag("spider_diff_${diff.name.lowercase()}")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { if (!selected) startNew(diff) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondary else pulseColors.cardElevated,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else pulseColors.cardBorder)
                    ) {
                        Text(
                            text = diff.label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        val dealt = SpiderSolitaireEngine.dealRowFromStock(game)
                        if (dealt != null) commit(dealt)
                    },
                    enabled = game.dealsRemaining > 0 && !game.isWon,
                    modifier = Modifier.testTag("spider_deal_stock"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Deal (${game.dealsRemaining})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // 10-Column Emerald Table
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF0A4338), Color(0xFF062C25))))
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    game.tableau.forEachIndexed { colIdx, col ->
                        val stepDp = if (col.size > 11) 12.dp else 15.dp
                        val colHeight = (54 + (col.size.coerceAtLeast(1) - 1) * stepDp.value.toInt()).dp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(colHeight.coerceAtLeast(96.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (col.isEmpty()) Color(0x1EFFFFFF) else Color.Transparent)
                                .clickable(enabled = col.isEmpty()) {
                                    val sel = selection ?: return@clickable
                                    val moved = SpiderSolitaireEngine.moveStack(game, sel, colIdx)
                                    if (moved != null) commit(moved) else selection = null
                                }
                        ) {
                            col.forEachIndexed { cardIdx, card ->
                                val isSel = selection?.colIndex == colIdx && cardIdx >= (selection?.cardIndex ?: Int.MAX_VALUE)
                                SpiderMiniCard(
                                    card = card,
                                    isSelected = isSel,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset(y = stepDp * cardIdx)
                                        .clickable {
                                            val sel = selection
                                            val clicked = SpiderSelection(colIdx, cardIdx)
                                            if (sel == null) {
                                                if (SpiderSolitaireEngine.canPickUpRun(col, cardIdx)) {
                                                    selection = clicked
                                                }
                                            } else if (sel == clicked) {
                                                selection = null
                                            } else {
                                                val moved = SpiderSolitaireEngine.moveStack(game, sel, colIdx)
                                                if (moved != null) {
                                                    commit(moved)
                                                } else if (SpiderSolitaireEngine.canPickUpRun(col, cardIdx)) {
                                                    selection = clicked
                                                } else {
                                                    selection = null
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = if (game.isWon) {
                    "VICTORY! ALL 8 K→A RUNS CLEARED!"
                } else {
                    "Build same-suit K→A runs to auto-clear them. Tap Deal to add 1 card per column."
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (game.isWon) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SpiderMiniCard(
    card: com.example.games.PlayingCard,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val suitColor = if (card.suit.isRed) Color(0xFFDC2626) else Color(0xFF0F172A)
    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(6.dp),
        color = if (!card.faceUp) {
            Color(0xFF1D4ED8)
        } else if (isSelected) {
            Color(0xFFFEF3C7)
        } else {
            Color(0xFFFDFEFE)
        },
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 0.8.dp,
            color = if (isSelected) Color(0xFFF59E0B) else if (card.faceUp) Color(0xFFCBD5E1) else Color(0xFF93C5FD)
        )
    ) {
        if (card.faceUp) {
            Column(
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${card.rankLabel}${card.suit.symbol}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp
                    ),
                    color = suitColor,
                    maxLines = 1
                )
                Text(
                    text = card.suit.symbol,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = suitColor,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1E3A8A))
            )
        }
    }
}
