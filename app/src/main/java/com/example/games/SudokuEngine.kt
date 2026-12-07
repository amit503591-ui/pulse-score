package com.example.games

import kotlin.random.Random

enum class SudokuDifficulty(val label: String, val cluesCount: Int) {
    EASY("Easy", 40),
    MEDIUM("Medium", 32),
    HARD("Hard", 26)
}

data class SudokuState(
    val difficulty: SudokuDifficulty,
    val values: List<Int>,
    val solution: List<Int>,
    val given: List<Boolean>,
    val notes: List<Set<Int>>,
    val selectedIndex: Int? = null,
    val pencilMode: Boolean = false,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val isCompleted: Boolean = false
)

object SudokuEngine {

    private val baseSolvedGrid = listOf(
        5, 3, 4, 6, 7, 8, 9, 1, 2,
        6, 7, 2, 1, 9, 5, 3, 4, 8,
        1, 9, 8, 3, 4, 2, 5, 6, 7,
        8, 5, 9, 7, 6, 1, 4, 2, 3,
        4, 2, 6, 8, 5, 3, 7, 9, 1,
        7, 1, 3, 9, 2, 4, 8, 5, 6,
        9, 6, 1, 5, 3, 7, 2, 8, 4,
        2, 8, 7, 4, 1, 9, 6, 3, 5,
        3, 4, 5, 2, 8, 6, 1, 7, 9
    )

    fun newGame(
        difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
        random: Random = Random.Default
    ): SudokuState {
        val solution = generateRandomizedSolution(random)
        val puzzle = solution.toMutableList()
        val given = MutableList(81) { true }

        val toRemove = (81 - difficulty.cluesCount).coerceIn(20, 56)
        val indices = (0 until 81).shuffled(random)
        var removed = 0
        for (idx in indices) {
            if (removed >= toRemove) break
            puzzle[idx] = 0
            given[idx] = false
            removed++
        }

        val firstEmpty = puzzle.indexOfFirst { it == 0 }.takeIf { it >= 0 }

        return SudokuState(
            difficulty = difficulty,
            values = puzzle.toList(),
            solution = solution,
            given = given.toList(),
            notes = List(81) { emptySet() },
            selectedIndex = firstEmpty,
            pencilMode = false,
            mistakes = 0,
            hintsUsed = 0,
            isCompleted = false
        )
    }

    fun selectCell(state: SudokuState, index: Int): SudokuState {
        if (index !in 0 until 81) return state
        return state.copy(selectedIndex = index)
    }

    fun togglePencilMode(state: SudokuState): SudokuState =
        state.copy(pencilMode = !state.pencilMode)

    fun enterNumber(state: SudokuState, digit: Int): SudokuState {
        if (state.isCompleted || digit !in 1..9) return state
        val idx = state.selectedIndex ?: return state
        if (state.given[idx]) return state

        if (state.pencilMode) {
            if (state.values[idx] != 0) return state
            val updatedNotes = state.notes.toMutableList()
            val cur = updatedNotes[idx].toMutableSet()
            if (!cur.add(digit)) cur.remove(digit)
            updatedNotes[idx] = cur
            return state.copy(notes = updatedNotes)
        }

        val updatedValues = state.values.toMutableList()
        val updatedNotes = state.notes.toMutableList()
        updatedValues[idx] = digit
        updatedNotes[idx] = emptySet()

        // Remove digit from peer pencil notes
        val row = idx / 9
        val col = idx % 9
        val boxR = (row / 3) * 3
        val boxC = (col / 3) * 3
        for (i in 0 until 81) {
            val r = i / 9
            val c = i % 9
            if (r == row || c == col || (r in boxR until boxR + 3 && c in boxC until boxC + 3)) {
                if (digit in updatedNotes[i]) {
                    updatedNotes[i] = updatedNotes[i] - digit
                }
            }
        }

        val isMistake = digit != state.solution[idx]
        val completed = isBoardValidAndComplete(updatedValues)

        return state.copy(
            values = updatedValues,
            notes = updatedNotes,
            mistakes = if (isMistake) state.mistakes + 1 else state.mistakes,
            isCompleted = completed
        )
    }

    fun eraseSelected(state: SudokuState): SudokuState {
        if (state.isCompleted) return state
        val idx = state.selectedIndex ?: return state
        if (state.given[idx]) return state
        val updatedValues = state.values.toMutableList()
        val updatedNotes = state.notes.toMutableList()
        updatedValues[idx] = 0
        updatedNotes[idx] = emptySet()
        return state.copy(values = updatedValues, notes = updatedNotes)
    }

    fun applyHint(state: SudokuState): SudokuState {
        if (state.isCompleted) return state
        val target = state.selectedIndex
            ?.takeIf { !state.given[it] && state.values[it] != state.solution[it] }
            ?: state.values.indices.firstOrNull { !state.given[it] && state.values[it] != state.solution[it] }
            ?: return state

        val updatedValues = state.values.toMutableList()
        val updatedNotes = state.notes.toMutableList()
        updatedValues[target] = state.solution[target]
        updatedNotes[target] = emptySet()

        return state.copy(
            values = updatedValues,
            notes = updatedNotes,
            selectedIndex = target,
            hintsUsed = state.hintsUsed + 1,
            isCompleted = isBoardValidAndComplete(updatedValues)
        )
    }

    fun findConflicts(values: List<Int>): Set<Int> {
        val conflicts = mutableSetOf<Int>()
        for (i in 0 until 81) {
            val v = values[i]
            if (v == 0) continue
            val row = i / 9
            val col = i % 9
            val boxR = (row / 3) * 3
            val boxC = (col / 3) * 3
            for (j in 0 until 81) {
                if (i == j || values[j] != v) continue
                val r = j / 9
                val c = j % 9
                if (r == row || c == col || (r in boxR until boxR + 3 && c in boxC until boxC + 3)) {
                    conflicts.add(i)
                    conflicts.add(j)
                }
            }
        }
        return conflicts
    }

    fun isBoardValidAndComplete(values: List<Int>): Boolean {
        if (values.size != 81 || values.any { it !in 1..9 }) return false
        return findConflicts(values).isEmpty()
    }

    fun remainingCountForDigit(values: List<Int>, digit: Int): Int {
        val placed = values.count { it == digit }
        return (9 - placed).coerceAtLeast(0)
    }

    private fun generateRandomizedSolution(random: Random): List<Int> {
        val digitMap = (1..9).shuffled(random)
        val bandOrder = listOf(0, 1, 2).shuffled(random)
        val stackOrder = listOf(0, 1, 2).shuffled(random)
        val rowOrder = bandOrder.flatMap { band ->
            listOf(0, 1, 2).shuffled(random).map { band * 3 + it }
        }
        val colOrder = stackOrder.flatMap { stack ->
            listOf(0, 1, 2).shuffled(random).map { stack * 3 + it }
        }
        val transpose = random.nextBoolean()

        val result = MutableList(81) { 0 }
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val srcR = rowOrder[r]
                val srcC = colOrder[c]
                val baseDigit = baseSolvedGrid[srcR * 9 + srcC]
                val mapped = digitMap[baseDigit - 1]
                val dstIdx = if (transpose) c * 9 + r else r * 9 + c
                result[dstIdx] = mapped
            }
        }
        return result
    }
}
