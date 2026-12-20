package com.example.games

enum class ConnectFourMode(val label: String) {
    VS_AI("vs Smart AI"),
    TWO_PLAYER("2 Players")
}

enum class ConnectFourStatus { PLAYING, P1_WON, P2_WON, DRAW }

data class ConnectFourState(
    val cols: Int = 7,
    val rows: Int = 6,
    val board: List<Int> = List(7 * 6) { 0 }, // 0=empty, 1=Player 1 (Cyan/Green), 2=Player 2/AI (Amber/Red)
    val currentPlayer: Int = 1,
    val mode: ConnectFourMode = ConnectFourMode.VS_AI,
    val status: ConnectFourStatus = ConnectFourStatus.PLAYING,
    val winningCells: Set<Int> = emptySet(),
    val lastMoveIndex: Int = -1
)

object ConnectFourEngine {
    const val COLS = 7
    const val ROWS = 6

    fun newGame(mode: ConnectFourMode = ConnectFourMode.VS_AI): ConnectFourState =
        ConnectFourState(mode = mode)

    fun dropDisc(state: ConnectFourState, col: Int): ConnectFourState {
        if (state.status != ConnectFourStatus.PLAYING || col !in 0 until state.cols) return state
        val row = findLowestEmptyRow(state.board, state.cols, state.rows, col) ?: return state
        val idx = row * state.cols + col
        val updated = state.board.toMutableList()
        updated[idx] = state.currentPlayer

        val winLine = findWinningLine(updated, state.cols, state.rows, state.currentPlayer)
        val status = when {
            winLine.isNotEmpty() -> if (state.currentPlayer == 1) ConnectFourStatus.P1_WON else ConnectFourStatus.P2_WON
            updated.none { it == 0 } -> ConnectFourStatus.DRAW
            else -> ConnectFourStatus.PLAYING
        }

        return state.copy(
            board = updated,
            currentPlayer = if (status == ConnectFourStatus.PLAYING) (if (state.currentPlayer == 1) 2 else 1) else state.currentPlayer,
            status = status,
            winningCells = winLine,
            lastMoveIndex = idx
        )
    }

    fun chooseAiColumn(state: ConnectFourState): Int {
        val validCols = (0 until state.cols).filter { findLowestEmptyRow(state.board, state.cols, state.rows, it) != null }
        if (validCols.isEmpty()) return 0

        // 1. Take immediate winning move
        for (c in validCols) {
            val r = findLowestEmptyRow(state.board, state.cols, state.rows, c) ?: continue
            val copy = state.board.toMutableList()
            copy[r * state.cols + c] = 2
            if (findWinningLine(copy, state.cols, state.rows, 2).isNotEmpty()) return c
        }

        // 2. Block player 1's immediate win
        for (c in validCols) {
            val r = findLowestEmptyRow(state.board, state.cols, state.rows, c) ?: continue
            val copy = state.board.toMutableList()
            copy[r * state.cols + c] = 1
            if (findWinningLine(copy, state.cols, state.rows, 1).isNotEmpty()) return c
        }

        // 3. Heuristic: prefer center, avoid giving P1 an immediate winning square above
        val centerOrder = listOf(3, 2, 4, 1, 5, 0, 6)
        return validCols.maxByOrNull { c ->
            var score = (3 - kotlin.math.abs(c - 3)) * 4
            val r = findLowestEmptyRow(state.board, state.cols, state.rows, c) ?: 0
            val copy = state.board.toMutableList()
            copy[r * state.cols + c] = 2
            score += countWindows(copy, state.cols, state.rows, 2, 3) * 6
            score += countWindows(copy, state.cols, state.rows, 2, 2) * 2
            // Penalize if dropping here lets P1 win right on top
            if (r > 0) {
                copy[(r - 1) * state.cols + c] = 1
                if (findWinningLine(copy, state.cols, state.rows, 1).isNotEmpty()) {
                    score -= 40
                }
            }
            score * 10 - centerOrder.indexOf(c)
        } ?: validCols.first()
    }

    private fun findLowestEmptyRow(board: List<Int>, cols: Int, rows: Int, col: Int): Int? {
        for (r in rows - 1 downTo 0) {
            if (board[r * cols + col] == 0) return r
        }
        return null
    }

    private fun findWinningLine(board: List<Int>, cols: Int, rows: Int, player: Int): Set<Int> {
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (board[r * cols + c] != player) continue
                for ((dc, dr) in dirs) {
                    val line = mutableSetOf<Int>()
                    for (k in 0 until 4) {
                        val nr = r + dr * k
                        val nc = c + dc * k
                        if (nr in 0 until rows && nc in 0 until cols && board[nr * cols + nc] == player) {
                            line.add(nr * cols + nc)
                        } else {
                            break
                        }
                    }
                    if (line.size == 4) return line
                }
            }
        }
        return emptySet()
    }

    private fun countWindows(board: List<Int>, cols: Int, rows: Int, player: Int, targetCount: Int): Int {
        var total = 0
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                for ((dc, dr) in dirs) {
                    var mine = 0
                    var empty = 0
                    var ok = true
                    for (k in 0 until 4) {
                        val nr = r + dr * k
                        val nc = c + dc * k
                        if (nr !in 0 until rows || nc !in 0 until cols) {
                            ok = false
                            break
                        }
                        val v = board[nr * cols + nc]
                        when {
                            v == player -> mine++
                            v == 0 -> empty++
                            else -> {
                                ok = false
                                break
                            }
                        }
                    }
                    if (ok && mine == targetCount && empty == 4 - targetCount) total++
                }
            }
        }
        return total
    }
}
