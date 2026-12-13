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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import com.example.games.CardSuit
import com.example.games.FreeCellEngine
import com.example.games.FreeCellSelection
import com.example.games.FreeCellState
import com.example.games.PlayingCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun FreeCellBoard(
    freeCellWins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var game by remember { mutableStateOf(FreeCellEngine.newGame()) }
    var history by remember { mutableStateOf<List<FreeCellState>>(emptyList()) }
    var selection by remember { mutableStateOf<FreeCellSelection?>(null) }
    var recordedWin by remember { mutableStateOf(false) }

    fun commit(next: FreeCellState) {
        history = (history + game).takeLast(30)
        game = next
        selection = null
        if (next.isWon && !recordedWin) {
            recordedWin = true
            onWin()
        }
    }

    fun startFresh() {
        game = FreeCellEngine.newGame()
        history = emptyList()
        selection = null
        recordedWin = false
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("freecell_board"),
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
                        text = "FREECELL",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Score ${game.score} • Moves ${game.moves} • Wins $freeCellWins",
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
                        modifier = Modifier.testTag("freecell_undo"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { startFresh() },
                        modifier = Modifier.testTag("freecell_new_game"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "New Deal", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Emerald Table
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF0B4635), Color(0xFF072F24))))
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Top Row: 4 Free Cells + 4 Foundations
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 0 until 4) {
                            val cellCard = game.freeCells[i]
                            val isSelected = selection == FreeCellSelection.FreeCell(i)
                            MiniCardSlot(
                                card = cellCard,
                                placeholder = "F${i + 1}",
                                isSelected = isSelected,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("freecell_cell_$i")
                                    .clickable {
                                        val sel = selection
                                        if (sel == null) {
                                            if (cellCard != null) selection = FreeCellSelection.FreeCell(i)
                                        } else if (sel == FreeCellSelection.FreeCell(i)) {
                                            val auto = FreeCellEngine.autoSendToFoundation(game, sel)
                                            if (auto != null) commit(auto) else selection = null
                                        } else {
                                            val moved = FreeCellEngine.moveToFreeCell(game, sel, i)
                                            if (moved != null) commit(moved)
                                            else selection = if (cellCard != null) FreeCellSelection.FreeCell(i) else null
                                        }
                                    }
                            )
                        }

                        Spacer(modifier = Modifier.width(3.dp))

                        val suitHints = listOf(CardSuit.SPADES, CardSuit.HEARTS, CardSuit.DIAMONDS, CardSuit.CLUBS)
                        for (f in 0 until 4) {
                            val topCard = game.foundations[f].lastOrNull()
                            MiniCardSlot(
                                card = topCard,
                                placeholder = suitHints[f].symbol,
                                isSelected = false,
                                isFoundation = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("freecell_foundation_$f")
                                    .clickable {
                                        val sel = selection ?: return@clickable
                                        val moved = FreeCellEngine.moveToFoundation(game, sel, f)
                                        if (moved != null) commit(moved) else selection = null
                                    }
                            )
                        }
                    }

                    // 8 Tableau Cascades
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        game.tableau.forEachIndexed { colIdx, col ->
                            val stepDp = if (col.size > 10) 15.dp else 18.dp
                            val boxHeight = (62 + (col.size.coerceAtLeast(1) - 1) * stepDp.value.toInt()).dp
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(boxHeight.coerceAtLeast(86.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (col.isEmpty()) Color(0x1EFFFFFF) else Color.Transparent)
                                    .clickable(enabled = col.isEmpty()) {
                                        val sel = selection ?: return@clickable
                                        val moved = FreeCellEngine.moveToTableau(game, sel, colIdx)
                                        if (moved != null) commit(moved) else selection = null
                                    }
                            ) {
                                col.forEachIndexed { cardIdx, card ->
                                    val isSel = selection is FreeCellSelection.Tableau &&
                                        (selection as FreeCellSelection.Tableau).colIndex == colIdx &&
                                        cardIdx >= (selection as FreeCellSelection.Tableau).cardIndex
                                    CompactPlayingCard(
                                        card = card,
                                        isSelected = isSel,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .offset(y = stepDp * cardIdx)
                                            .clickable {
                                                val sel = selection
                                                val clickedSel = FreeCellSelection.Tableau(colIdx, cardIdx)
                                                if (sel == null) {
                                                    val tail = col.subList(cardIdx, col.size)
                                                    if (FreeCellEngine.isValidDescendingAlternatingRun(tail)) {
                                                        selection = clickedSel
                                                    }
                                                } else if (sel == clickedSel && cardIdx == col.lastIndex) {
                                                    val auto = FreeCellEngine.autoSendToFoundation(game, sel)
                                                    if (auto != null) commit(auto) else selection = null
                                                } else {
                                                    val moved = FreeCellEngine.moveToTableau(game, sel, colIdx)
                                                    if (moved != null) {
                                                        commit(moved)
                                                    } else {
                                                        val tail = col.subList(cardIdx, col.size)
                                                        selection = if (FreeCellEngine.isValidDescendingAlternatingRun(tail)) {
                                                            clickedSel
                                                        } else {
                                                            null
                                                        }
                                                    }
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (game.isWon) "ALL 4 FOUNDATIONS COMPLETE!" else "Tap a card/run, then tap destination or double-tap to send up.",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (game.isWon) pulseColors.winHighlight else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        var current = game
                        var changed = false
                        repeat(12) {
                            val step = FreeCellEngine.autoCollectStep(current)
                            if (step != null) {
                                current = step
                                changed = true
                            }
                        }
                        if (changed) commit(current)
                    },
                    modifier = Modifier.testTag("freecell_auto_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auto Up", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun MiniCardSlot(
    card: PlayingCard?,
    placeholder: String,
    isSelected: Boolean,
    isFoundation: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (card != null) {
        CompactPlayingCard(card = card, isSelected = isSelected, modifier = modifier)
    } else {
        Box(
            modifier = modifier
                .height(54.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (isFoundation) Color(0x3010B981) else Color(0x22FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0x99FFFFFF)
            )
        }
    }
}

@Composable
internal fun CompactPlayingCard(
    card: PlayingCard,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val suitColor = if (card.suit.isRed) Color(0xFFDC2626) else Color(0xFF0F172A)
    Surface(
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(7.dp),
        color = if (!card.faceUp) {
            Color(0xFF1D4ED8)
        } else if (isSelected) {
            Color(0xFFFEF3C7)
        } else {
            Color(0xFFFDFEFE)
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFFF59E0B) else if (card.faceUp) Color(0xFFCBD5E1) else Color(0xFF93C5FD)
        ),
        shadowElevation = if (isSelected) 4.dp else 1.dp
    ) {
        if (card.faceUp) {
            Column(
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${card.rankLabel}${card.suit.symbol}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    ),
                    color = suitColor,
                    maxLines = 1
                )
                Text(
                    text = card.suit.symbol,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = suitColor,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1E3A8A))
            )
        }
    }
}
