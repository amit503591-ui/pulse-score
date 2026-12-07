package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.CardSuit
import com.example.games.PlayingCard
import com.example.games.SolitaireEngine
import com.example.games.SolitaireSelection
import com.example.games.SolitaireState
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun SolitaireBoard(
    solitaireWins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(SolitaireEngine.newGame()) }
    var history by remember { mutableStateOf<List<SolitaireState>>(emptyList()) }
    var selection by remember { mutableStateOf<SolitaireSelection?>(null) }
    var recordedWin by remember { mutableStateOf(false) }

    LaunchedEffect(state.isWon) {
        if (state.isWon && !recordedWin) {
            recordedWin = true
            onWin()
        }
    }

    fun commit(next: SolitaireState) {
        history = (history + state).takeLast(30)
        state = next
        selection = null
    }

    fun newDeal() {
        state = SolitaireEngine.newGame()
        history = emptyList()
        selection = null
        recordedWin = false
    }

    fun tapFoundation(pileIdx: Int) {
        val sel = selection
        if (sel != null) {
            val moved = SolitaireEngine.moveToFoundation(state, sel, pileIdx)
            if (moved != null) {
                commit(moved)
                return
            }
        }
        val pile = state.foundations[pileIdx]
        selection = if (pile.isNotEmpty()) {
            if (selection == SolitaireSelection.Foundation(pileIdx)) null else SolitaireSelection.Foundation(pileIdx)
        } else {
            null
        }
    }

    fun tapWaste() {
        if (state.waste.isEmpty()) return
        if (selection == SolitaireSelection.Waste) {
            // Second tap on Waste tries auto-sending to Foundation!
            val auto = SolitaireEngine.autoSendToFoundation(state, SolitaireSelection.Waste)
            if (auto != null) commit(auto) else selection = null
        } else {
            selection = SolitaireSelection.Waste
        }
    }

    fun tapTableauColumn(colIdx: Int, cardIdx: Int?) {
        val sel = selection
        if (sel != null) {
            // Second tap on same top card -> auto send to Foundation!
            if (sel is SolitaireSelection.Tableau && sel.colIndex == colIdx && cardIdx == state.tableau[colIdx].lastIndex) {
                val auto = SolitaireEngine.autoSendToFoundation(state, sel)
                if (auto != null) {
                    commit(auto)
                    return
                }
            }
            val moved = SolitaireEngine.moveToTableau(state, sel, colIdx)
            if (moved != null) {
                commit(moved)
                return
            }
        }

        val col = state.tableau[colIdx]
        if (cardIdx != null && cardIdx in col.indices && col[cardIdx].faceUp) {
            val candidate = SolitaireSelection.Tableau(colIdx, cardIdx)
            selection = if (selection == candidate) null else candidate
        } else {
            selection = null
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("solitaire_board"),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                        text = "KLONDIKE SOLITAIRE",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Score: ${state.score} • Moves: ${state.moves} • Wins: $solitaireWins",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Double-tap card → Ace pile",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Green Felt Card Table
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0F5132), Color(0xFF0A3622))
                        )
                    )
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Top row: Stock + Waste + Spacer + 4 Foundations
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Stock Pile
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag("solitaire_stock")
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (state.stock.isNotEmpty()) Color(0xFF1D4ED8) else Color(0x33FFFFFF)
                                )
                                .clickable {
                                    commit(SolitaireEngine.drawFromStock(state))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.stock.isNotEmpty()) "${state.stock.size}" else "↻",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White
                            )
                        }

                        // Waste Pile
                        val wasteTop = state.waste.lastOrNull()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag("solitaire_waste")
                        ) {
                            if (wasteTop != null) {
                                PlayingCardView(
                                    card = wasteTop,
                                    selected = selection == SolitaireSelection.Waste,
                                    onClick = { tapWaste() },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                EmptyCardSlot("W")
                            }
                        }

                        Spacer(modifier = Modifier.weight(0.55f))

                        // 4 Foundations
                        val suitHints = listOf(CardSuit.SPADES, CardSuit.HEARTS, CardSuit.DIAMONDS, CardSuit.CLUBS)
                        for (f in 0 until 4) {
                            val top = state.foundations[f].lastOrNull()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .testTag("solitaire_foundation_$f")
                                    .clickable { tapFoundation(f) }
                            ) {
                                if (top != null) {
                                    PlayingCardView(
                                        card = top,
                                        selected = selection == SolitaireSelection.Foundation(f),
                                        onClick = { tapFoundation(f) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    EmptyCardSlot(suitHints[f].symbol)
                                }
                            }
                        }
                    }

                    // 7 Tableau Columns
                    val maxDepth = (state.tableau.maxOfOrNull { it.size } ?: 1).coerceAtLeast(6)
                    val tableauHeight = (74 + (maxDepth - 1) * 20).coerceIn(200, 340).dp

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tableauHeight),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val col = state.tableau[colIdx]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable { tapTableauColumn(colIdx, null) }
                            ) {
                                if (col.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                    ) {
                                        EmptyCardSlot("K")
                                    }
                                } else {
                                    col.forEachIndexed { cardIdx, card ->
                                        val isSelectedInStack = selection is SolitaireSelection.Tableau &&
                                            (selection as SolitaireSelection.Tableau).colIndex == colIdx &&
                                            cardIdx >= (selection as SolitaireSelection.Tableau).cardIndex

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                                .offset(y = (cardIdx * 19).dp)
                                        ) {
                                            if (card.faceUp) {
                                                PlayingCardView(
                                                    card = card,
                                                    selected = isSelectedInStack,
                                                    onClick = { tapTableauColumn(colIdx, cardIdx) },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                CardBackView(modifier = Modifier.fillMaxSize())
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isWon) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF10B981))
                ) {
                    Text(
                        text = "SOLITAIRE VICTORY! All 52 cards cleared • Score ${state.score}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF047857)
                    )
                }
            }

            // Bottom Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (history.isNotEmpty()) {
                            state = history.last()
                            history = history.dropLast(1)
                            selection = null
                        }
                    },
                    enabled = history.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("solitaire_undo"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(16.dp))
                    Text(" Undo", style = MaterialTheme.typography.labelMedium)
                }

                if (state.canAutoComplete) {
                    Button(
                        onClick = {
                            var cur = state
                            while (!cur.isWon) {
                                cur = SolitaireEngine.autoCompleteStep(cur) ?: break
                            }
                            commit(cur)
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("solitaire_autocomplete"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Auto Complete", modifier = Modifier.size(16.dp))
                        Text(" Finish", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedButton(
                    onClick = { newDeal() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("solitaire_new_deal"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "New Deal", modifier = Modifier.size(16.dp))
                    Text(" Deal", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PlayingCardView(
    card: PlayingCard,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pipColor = if (card.suit.isRed) Color(0xFFDC2626) else Color(0xFF111827)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFFFFFDF9),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) Color(0xFFF59E0B) else Color(0xFFCBD5E1)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.rankLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    ),
                    color = pipColor
                )
                Text(
                    text = card.suit.symbol,
                    fontSize = 11.sp,
                    color = pipColor
                )
            }
            Text(
                text = card.suit.symbol,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                fontSize = 19.sp,
                color = pipColor
            )
            Spacer(modifier = Modifier.height(1.dp))
        }
    }
}

@Composable
private fun CardBackView(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFF1E3A8A),
        border = BorderStroke(1.dp, Color(0xFF93C5FD))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF2563EB))
        )
    }
}

@Composable
private fun EmptyCardSlot(label: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(7.dp),
        color = Color(0x22FFFFFF),
        border = BorderStroke(1.dp, Color(0x44FFFFFF))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
    }
}
