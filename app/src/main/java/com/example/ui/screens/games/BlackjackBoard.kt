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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.games.BlackjackEngine
import com.example.games.BlackjackOutcome
import com.example.games.BlackjackPhase
import com.example.games.PlayingCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun BlackjackBoard(
    blackjackWins: Int,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var game by remember { mutableStateOf(BlackjackEngine.newTable()) }

    fun applyState(next: com.example.games.BlackjackState) {
        val newlyWon = next.phase == BlackjackPhase.ROUND_OVER && next.didWinLastRound && game.phase != BlackjackPhase.ROUND_OVER
        game = next
        if (newlyWon) onWin()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("blackjack_board"),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BLACKJACK 21",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Chips ${game.chips} • Bet ${game.currentBet} • Wins $blackjackWins",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedButton(
                    onClick = { game = BlackjackEngine.newTable() },
                    modifier = Modifier.testTag("blackjack_reset_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Emerald Casino Felt Table
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0E4D36), Color(0xFF093626))
                        )
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Dealer Hand
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DEALER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = Color(0xFFA7F3D0)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x44000000)
                            ) {
                                Text(
                                    text = if (game.dealerHand.isEmpty()) "--" else "${game.dealerVisibleTotal}",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        if (game.dealerHand.isEmpty()) {
                            BlackjackCardRowPlaceholder("Dealer stands on all 17")
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(game.dealerHand) { idx, card ->
                                    BlackjackCardFace(card = card, tag = "bj_dealer_$idx")
                                }
                            }
                        }
                    }

                    // Center Status / Outcome Ribbon
                    val bannerColor = when (game.outcome) {
                        BlackjackOutcome.PLAYER_BLACKJACK,
                        BlackjackOutcome.PLAYER_WIN,
                        BlackjackOutcome.DEALER_BUST -> Color(0xFF10B981)
                        BlackjackOutcome.PLAYER_BUST,
                        BlackjackOutcome.DEALER_WIN -> Color(0xFFEF4444)
                        BlackjackOutcome.PUSH -> Color(0xFFF59E0B)
                        BlackjackOutcome.NONE -> Color(0x33FFFFFF)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = bannerColor.copy(alpha = if (game.outcome == BlackjackOutcome.NONE) 0.16f else 0.9f)
                    ) {
                        Text(
                            text = if (game.outcome != BlackjackOutcome.NONE) {
                                "${game.outcome.label} • ${game.statusText}"
                            } else {
                                game.statusText
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Player Hand
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "YOUR HAND",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = Color(0xFFFDE68A)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x44000000)
                            ) {
                                Text(
                                    text = if (game.playerHand.isEmpty()) "--" else "${game.playerTotal}",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ScoreMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (game.playerTotal == 21) Color(0xFF4ADE80) else Color.White
                                )
                            }
                        }

                        if (game.playerHand.isEmpty()) {
                            BlackjackCardRowPlaceholder("Blackjack pays 3:2")
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(game.playerHand) { idx, card ->
                                    BlackjackCardFace(card = card, tag = "bj_player_$idx")
                                }
                            }
                        }
                    }
                }
            }

            // Wager Chip Selector (when not mid-hand)
            if (game.phase != BlackjackPhase.PLAYER_TURN) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(25, 50, 100, 250).forEach { chip ->
                        val selected = game.currentBet == chip
                        val enabled = game.chips >= chip || game.chips < 10
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("blackjack_bet_$chip")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = enabled) {
                                    game = BlackjackEngine.setBet(game, chip)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                            )
                        ) {
                            Text(
                                text = "$$chip",
                                modifier = Modifier.padding(vertical = 9.dp),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (game.chips < 10) {
                    Button(
                        onClick = { game = BlackjackEngine.rebuyChips(game) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("blackjack_rebuy_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Refill 1,000 Free Chips", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = { applyState(BlackjackEngine.deal(game)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("blackjack_deal_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = if (game.phase == BlackjackPhase.ROUND_OVER) "DEAL NEXT HAND ($${game.currentBet})" else "DEAL CARDS ($${game.currentBet})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            } else {
                // Active Player Controls: HIT / STAND / DOUBLE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { applyState(BlackjackEngine.hit(game)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("blackjack_hit_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("HIT", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }

                    Button(
                        onClick = { applyState(BlackjackEngine.stand(game)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("blackjack_stand_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Text("STAND", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }

                    OutlinedButton(
                        onClick = { applyState(BlackjackEngine.doubleDown(game)) },
                        enabled = game.canDoubleDown,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("blackjack_double_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                    ) {
                        Text("2× DBL", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun BlackjackCardRowPlaceholder(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x22FFFFFF)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xBBFFFFFF)
        )
    }
}

@Composable
private fun BlackjackCardFace(card: PlayingCard, tag: String) {
    val cardColor = if (card.suit.isRed) Color(0xFFDC2626) else Color(0xFF0F172A)
    Surface(
        modifier = Modifier
            .width(62.dp)
            .height(86.dp)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (card.faceUp) Color(0xFFFDFEFE) else Color(0xFF1D4ED8),
        border = BorderStroke(1.2.dp, if (card.faceUp) Color(0xFFCBD5E1) else Color(0xFF93C5FD)),
        shadowElevation = 3.dp
    ) {
        if (card.faceUp) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${card.rankLabel}${card.suit.symbol}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = cardColor
                )
                Text(
                    text = card.suit.symbol,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = cardColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = card.rankLabel,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ScoreMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = cardColor,
                    textAlign = TextAlign.End
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1E3A8A)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♠♥",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFBFDBFE)
                )
            }
        }
    }
}
