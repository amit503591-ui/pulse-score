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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Edit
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
import com.example.games.SudokuDifficulty
import com.example.games.SudokuEngine
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun SudokuBoard(
    totalWins: Int,
    onSolved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = LocalPulseColors.current
    var state by remember { mutableStateOf(SudokuEngine.newGame(SudokuDifficulty.EASY)) }
    var recordedWin by remember { mutableStateOf(false) }

    val conflicts = remember(state.values) { SudokuEngine.findConflicts(state.values) }

    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted && !recordedWin) {
            recordedWin = true
            onSolved()
        }
    }

    fun startNew(diff: SudokuDifficulty) {
        recordedWin = false
        state = SudokuEngine.newGame(diff)
    }

    val selectedIdx = state.selectedIndex
    val selectedRow = selectedIdx?.div(9)
    val selectedCol = selectedIdx?.rem(9)
    val selectedBoxR = selectedRow?.let { (it / 3) * 3 }
    val selectedBoxC = selectedCol?.let { (it / 3) * 3 }
    val selectedDigit = selectedIdx?.let { state.values[it] }?.takeIf { it != 0 }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sudoku_board"),
        shape = RoundedCornerShape(22.dp),
        color = pulseColors.cardSurface,
        border = BorderStroke(1.dp, pulseColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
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
                        text = "SUDOKU 9×9",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Wins: $totalWins • Mistakes: ${state.mistakes} • Hints: ${state.hintsUsed}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { startNew(state.difficulty) },
                    modifier = Modifier.testTag("sudoku_new_game"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "New Sudoku", modifier = Modifier.size(16.dp))
                    Text(" New", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Difficulty Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SudokuDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = state.difficulty == diff,
                        onClick = { startNew(diff) },
                        modifier = Modifier.testTag("sudoku_diff_${diff.name.lowercase()}"),
                        label = { Text(diff.label) }
                    )
                }
            }

            if (state.isCompleted) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF10B981))
                ) {
                    Text(
                        text = "SUDOKU COMPLETE! Great logic — tap New to play again!",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF047857)
                    )
                }
            }

            // 9x9 Grid grouped into 3x3 bold boxes
            Box(
                modifier = Modifier
                    .widthIn(max = 368.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f))
                    .padding(2.5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (boxRow in 0 until 3) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (boxCol in 0 until 3) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(pulseColors.cardBorder),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    for (inR in 0 until 3) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            for (inC in 0 until 3) {
                                                val r = boxRow * 3 + inR
                                                val c = boxCol * 3 + inC
                                                val idx = r * 9 + c
                                                val value = state.values[idx]
                                                val isGiven = state.given[idx]
                                                val isSelected = selectedIdx == idx
                                                val isPeer = selectedRow != null && (
                                                    r == selectedRow || c == selectedCol ||
                                                        (r in selectedBoxR!! until selectedBoxR + 3 && c in selectedBoxC!! until selectedBoxC + 3)
                                                    )
                                                val isSameDigit = selectedDigit != null && value == selectedDigit
                                                val isConflict = idx in conflicts

                                                val cellBg = when {
                                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                                    isConflict -> MaterialTheme.colorScheme.errorContainer
                                                    isSameDigit -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                                    isPeer -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }

                                                val textColor = when {
                                                    isConflict -> MaterialTheme.colorScheme.error
                                                    isGiven -> MaterialTheme.colorScheme.onSurface
                                                    else -> MaterialTheme.colorScheme.primary
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxSize()
                                                        .background(cellBg)
                                                        .clickable { state = SudokuEngine.selectCell(state, idx) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (value != 0) {
                                                        Text(
                                                            text = value.toString(),
                                                            style = MaterialTheme.typography.titleMedium.copy(
                                                                fontFamily = ScoreMonoFontFamily,
                                                                fontWeight = if (isGiven) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                fontSize = 17.sp
                                                            ),
                                                            color = textColor
                                                        )
                                                    } else if (state.notes[idx].isNotEmpty()) {
                                                        Text(
                                                            text = state.notes[idx].sorted().joinToString(""),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 8.sp,
                                                                lineHeight = 9.sp
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tools Row: Pencil, Erase, Hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.pencilMode,
                    onClick = { state = SudokuEngine.togglePencilMode(state) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sudoku_pencil_toggle"),
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (state.pencilMode) "Notes ON" else "Notes") }
                )
                OutlinedButton(
                    onClick = { state = SudokuEngine.eraseSelected(state) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sudoku_erase"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Backspace, contentDescription = "Erase", modifier = Modifier.size(16.dp))
                    Text(" Erase", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { state = SudokuEngine.applyHint(state) },
                    enabled = !state.isCompleted,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sudoku_hint"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", modifier = Modifier.size(16.dp))
                    Text(" Hint", style = MaterialTheme.typography.labelMedium)
                }
            }

            // 1..9 Number Pad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (digit in 1..9) {
                    val remaining = SudokuEngine.remainingCountForDigit(state.values, digit)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sudoku_digit_$digit")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !state.isCompleted) {
                                state = SudokuEngine.enterNumber(state, digit)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (remaining == 0) pulseColors.cardElevated else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, pulseColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = digit.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ScoreMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (remaining == 0) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                            Text(
                                text = remaining.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
