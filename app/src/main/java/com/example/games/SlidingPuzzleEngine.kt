package com.example.games

import kotlin.math.abs
import kotlin.random.Random

data class SlidingPuzzleState(
    val gridSize: Int,
    val tiles: List<Int>,
    val moves: Int = 0,
    val isSolved: Boolean = false,
    val hintIndex: Int? = null
)

object SlidingPuzzleEngine {

    fun solvedBoard(gridSize: Int): List<Int> {
        val total = gridSize * gridSize
        return (1 until total).toList() + 0
    }

    fun newGame(gridSize: Int = 4, random: Random = Random.Default): SlidingPuzzleState {
        val size = gridSize.coerceIn(3, 4)
        val board = solvedBoard(size).toMutableList()
        var emptyIdx = board.lastIndex
        var lastEmptyIdx = -1
        val shuffleSteps = size * size * 12

        repeat(shuffleSteps) {
            val neighbors = orthogonalNeighbors(emptyIdx, size).filter { it != lastEmptyIdx }
            val pick = neighbors[random.nextInt(neighbors.size)]
            board[emptyIdx] = board[pick]
            board[pick] = 0
            lastEmptyIdx = emptyIdx
            emptyIdx = pick
        }

        // Guarantee the board didn't accidentally land back on solved
        if (isSolved(board)) {
            val neighbors = orthogonalNeighbors(emptyIdx, size)
            val pick = neighbors.first()
            board[emptyIdx] = board[pick]
            board[pick] = 0
        }

        return SlidingPuzzleState(
            gridSize = size,
            tiles = board.toList(),
            moves = 0,
            isSolved = false,
            hintIndex = null
        )
    }

    /**
     * Tapping any tile in the same row or column as the blank slides that tile (or whole line).
     */
    fun tapTile(state: SlidingPuzzleState, tappedIndex: Int): SlidingPuzzleState {
        if (state.isSolved) return state
        if (tappedIndex !in state.tiles.indices) return state
        val size = state.gridSize
        val emptyIdx = state.tiles.indexOf(0)
        if (emptyIdx == -1 || tappedIndex == emptyIdx) return state

        val tapRow = tappedIndex / size
        val tapCol = tappedIndex % size
        val emptyRow = emptyIdx / size
        val emptyCol = emptyIdx % size

        if (tapRow != emptyRow && tapCol != emptyCol) return state

        val next = state.tiles.toMutableList()
        var steps = 0

        if (tapRow == emptyRow) {
            val step = if (tapCol > emptyCol) 1 else -1
            var cur = emptyCol
            while (cur != tapCol) {
                val from = tapRow * size + (cur + step)
                val to = tapRow * size + cur
                next[to] = next[from]
                cur += step
                steps++
            }
            next[tappedIndex] = 0
        } else {
            val step = if (tapRow > emptyRow) 1 else -1
            var cur = emptyRow
            while (cur != tapRow) {
                val from = (cur + step) * size + tapCol
                val to = cur * size + tapCol
                next[to] = next[from]
                cur += step
                steps++
            }
            next[tappedIndex] = 0
        }

        val updated = next.toList()
        return SlidingPuzzleState(
            gridSize = size,
            tiles = updated,
            moves = state.moves + steps,
            isSolved = isSolved(updated),
            hintIndex = null
        )
    }

    fun isSolved(tiles: List<Int>): Boolean {
        if (tiles.isEmpty()) return false
        for (i in 0 until tiles.lastIndex) {
            if (tiles[i] != i + 1) return false
        }
        return tiles.last() == 0
    }

    fun isSolvable(tiles: List<Int>, gridSize: Int): Boolean {
        val nonZero = tiles.filter { it != 0 }
        var inversions = 0
        for (i in nonZero.indices) {
            for (j in i + 1 until nonZero.size) {
                if (nonZero[i] > nonZero[j]) inversions++
            }
        }
        return if (gridSize % 2 == 1) {
            inversions % 2 == 0
        } else {
            val emptyRowFromTop = tiles.indexOf(0) / gridSize
            val emptyRowFromBottom = gridSize - emptyRowFromTop
            if (emptyRowFromBottom % 2 == 0) inversions % 2 == 1 else inversions % 2 == 0
        }
    }

    fun computeHintIndex(state: SlidingPuzzleState): Int? {
        if (state.isSolved) return null
        val size = state.gridSize
        val emptyIdx = state.tiles.indexOf(0)
        if (emptyIdx == -1) return null
        val neighbors = orthogonalNeighbors(emptyIdx, size)
        return neighbors.minByOrNull { candidate ->
            val moved = tapTile(state, candidate)
            manhattanDistance(moved.tiles, size)
        }
    }

    private fun manhattanDistance(tiles: List<Int>, size: Int): Int {
        var total = 0
        tiles.forEachIndexed { idx, value ->
            if (value != 0) {
                val targetIdx = value - 1
                total += abs(idx / size - targetIdx / size) + abs(idx % size - targetIdx % size)
            }
        }
        return total
    }

    private fun orthogonalNeighbors(index: Int, size: Int): List<Int> {
        val row = index / size
        val col = index % size
        val out = mutableListOf<Int>()
        if (row > 0) out.add((row - 1) * size + col)
        if (row + 1 < size) out.add((row + 1) * size + col)
        if (col > 0) out.add(row * size + (col - 1))
        if (col + 1 < size) out.add(row * size + (col + 1))
        return out
    }
}
