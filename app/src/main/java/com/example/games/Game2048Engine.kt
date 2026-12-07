package com.example.games

import kotlin.random.Random

enum class Direction2048 {
    UP, DOWN, LEFT, RIGHT
}

data class Game2048State(
    val board: List<Int>,
    val score: Int = 0,
    val moves: Int = 0,
    val hasReached2048: Boolean = false,
    val isGameOver: Boolean = false,
    val previousBoard: List<Int>? = null,
    val previousScore: Int = 0
) {
    val bestTile: Int get() = board.maxOrNull() ?: 0
    val canUndo: Boolean get() = previousBoard != null
}

object Game2048Engine {

    fun newGame(random: Random = Random.Default): Game2048State {
        val empty = MutableList(16) { 0 }
        spawnTile(empty, random)
        spawnTile(empty, random)
        return Game2048State(
            board = empty.toList(),
            score = 0,
            moves = 0,
            hasReached2048 = false,
            isGameOver = false
        )
    }

    fun move(
        state: Game2048State,
        direction: Direction2048,
        random: Random = Random.Default
    ): Game2048State {
        if (state.isGameOver) return state
        val next = state.board.toMutableList()
        var gained = 0
        var changed = false

        for (line in 0 until 4) {
            val indices = lineIndices(line, direction)
            val original = indices.map { next[it] }
            val (merged, lineScore) = compressAndMerge(original)
            gained += lineScore
            for (k in 0 until 4) {
                if (next[indices[k]] != merged[k]) {
                    changed = true
                    next[indices[k]] = merged[k]
                }
            }
        }

        if (!changed) return state

        spawnTile(next, random)
        val newBoard = next.toList()
        val newScore = state.score + gained
        val reached2048 = state.hasReached2048 || newBoard.any { it >= 2048 }
        return Game2048State(
            board = newBoard,
            score = newScore,
            moves = state.moves + 1,
            hasReached2048 = reached2048,
            isGameOver = !hasAvailableMoves(newBoard),
            previousBoard = state.board,
            previousScore = state.score
        )
    }

    fun undo(state: Game2048State): Game2048State {
        val prev = state.previousBoard ?: return state
        return state.copy(
            board = prev,
            score = state.previousScore,
            moves = (state.moves - 1).coerceAtLeast(0),
            isGameOver = false,
            previousBoard = null,
            previousScore = 0
        )
    }

    fun compressAndMerge(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it != 0 }
        val result = mutableListOf<Int>()
        var scoreGain = 0
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val merged = nonZero[i] * 2
                result.add(merged)
                scoreGain += merged
                i += 2
            } else {
                result.add(nonZero[i])
                i += 1
            }
        }
        while (result.size < 4) result.add(0)
        return result to scoreGain
    }

    fun hasAvailableMoves(board: List<Int>): Boolean {
        if (board.any { it == 0 }) return true
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                val value = board[r * 4 + c]
                if (c + 1 < 4 && board[r * 4 + (c + 1)] == value) return true
                if (r + 1 < 4 && board[(r + 1) * 4 + c] == value) return true
            }
        }
        return false
    }

    private fun lineIndices(line: Int, direction: Direction2048): List<Int> = when (direction) {
        Direction2048.LEFT -> listOf(line * 4, line * 4 + 1, line * 4 + 2, line * 4 + 3)
        Direction2048.RIGHT -> listOf(line * 4 + 3, line * 4 + 2, line * 4 + 1, line * 4)
        Direction2048.UP -> listOf(line, line + 4, line + 8, line + 12)
        Direction2048.DOWN -> listOf(line + 12, line + 8, line + 4, line)
    }

    private fun spawnTile(board: MutableList<Int>, random: Random) {
        val emptyIndices = board.indices.filter { board[it] == 0 }
        if (emptyIndices.isEmpty()) return
        val chosen = emptyIndices[random.nextInt(emptyIndices.size)]
        board[chosen] = if (random.nextInt(10) == 0) 4 else 2
    }
}
