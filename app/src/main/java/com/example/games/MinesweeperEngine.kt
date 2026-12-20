package com.example.games

import kotlin.random.Random

enum class MinesweeperDifficulty(val label: String, val size: Int, val mineCount: Int) {
    EASY("Easy 8×8", 8, 10),
    MEDIUM("Medium 9×9", 9, 15)
}

enum class MinesweeperStatus { PLAYING, WON, LOST }

data class MineCell(
    val isMine: Boolean = false,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false,
    val adjacentMines: Int = 0
)

data class MinesweeperState(
    val difficulty: MinesweeperDifficulty = MinesweeperDifficulty.EASY,
    val cells: List<MineCell> = List(MinesweeperDifficulty.EASY.size * MinesweeperDifficulty.EASY.size) { MineCell() },
    val generated: Boolean = false,
    val flagMode: Boolean = false,
    val status: MinesweeperStatus = MinesweeperStatus.PLAYING
) {
    val size: Int get() = difficulty.size
    val totalMines: Int get() = difficulty.mineCount
    val flagsUsed: Int get() = cells.count { it.isFlagged }
    val minesRemaining: Int get() = (totalMines - flagsUsed).coerceAtLeast(0)
}

object MinesweeperEngine {
    fun newGame(difficulty: MinesweeperDifficulty = MinesweeperDifficulty.EASY): MinesweeperState {
        return MinesweeperState(
            difficulty = difficulty,
            cells = List(difficulty.size * difficulty.size) { MineCell() },
            generated = false,
            flagMode = false,
            status = MinesweeperStatus.PLAYING
        )
    }

    fun toggleFlagMode(state: MinesweeperState): MinesweeperState =
        state.copy(flagMode = !state.flagMode)

    fun revealOrFlag(
        state: MinesweeperState,
        row: Int,
        col: Int,
        random: Random = Random.Default
    ): MinesweeperState {
        if (state.status != MinesweeperStatus.PLAYING) return state
        val size = state.size
        if (row !in 0 until size || col !in 0 until size) return state
        val idx = row * size + col
        val target = state.cells[idx]

        if (state.flagMode) {
            if (target.isRevealed) return state
            val updated = state.cells.toMutableList()
            updated[idx] = target.copy(isFlagged = !target.isFlagged)
            return state.copy(cells = updated)
        }

        if (target.isRevealed || target.isFlagged) return state

        val populated = if (!state.generated) {
            populateMines(state, safeRow = row, safeCol = col, random = random)
        } else {
            state
        }

        val working = populated.cells.toMutableList()
        if (working[idx].isMine) {
            for (i in working.indices) {
                if (working[i].isMine) {
                    working[i] = working[i].copy(isRevealed = true)
                }
            }
            return populated.copy(cells = working, status = MinesweeperStatus.LOST)
        }

        floodReveal(working, size, row, col)
        val allSafeRevealed = working.all { it.isMine || it.isRevealed }
        return populated.copy(
            cells = working,
            status = if (allSafeRevealed) MinesweeperStatus.WON else MinesweeperStatus.PLAYING
        )
    }

    private fun populateMines(
        state: MinesweeperState,
        safeRow: Int,
        safeCol: Int,
        random: Random
    ): MinesweeperState {
        val size = state.size
        val forbidden = mutableSetOf<Int>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                val r = safeRow + dr
                val c = safeCol + dc
                if (r in 0 until size && c in 0 until size) {
                    forbidden.add(r * size + c)
                }
            }
        }
        val candidates = (0 until size * size).filterNot { it in forbidden }.shuffled(random)
        val mineIndices = candidates.take(state.totalMines).toSet()
        val cells = MutableList(size * size) { i -> MineCell(isMine = i in mineIndices) }

        for (r in 0 until size) {
            for (c in 0 until size) {
                val i = r * size + c
                if (cells[i].isMine) continue
                var count = 0
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = r + dr
                        val nc = c + dc
                        if (nr in 0 until size && nc in 0 until size && cells[nr * size + nc].isMine) {
                            count++
                        }
                    }
                }
                cells[i] = cells[i].copy(adjacentMines = count)
            }
        }
        return state.copy(cells = cells, generated = true)
    }

    private fun floodReveal(cells: MutableList<MineCell>, size: Int, startRow: Int, startCol: Int) {
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(startRow to startCol)
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            val idx = r * size + c
            val cell = cells[idx]
            if (cell.isRevealed || cell.isFlagged || cell.isMine) continue
            cells[idx] = cell.copy(isRevealed = true)
            if (cell.adjacentMines == 0) {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = r + dr
                        val nc = c + dc
                        if (nr in 0 until size && nc in 0 until size) {
                            val nIdx = nr * size + nc
                            if (!cells[nIdx].isRevealed && !cells[nIdx].isMine && !cells[nIdx].isFlagged) {
                                queue.add(nr to nc)
                            }
                        }
                    }
                }
            }
        }
    }
}
