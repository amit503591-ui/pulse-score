package com.example.games

import kotlin.random.Random

sealed interface FreeCellSelection {
    data class FreeCell(val index: Int) : FreeCellSelection
    data class Tableau(val colIndex: Int, val cardIndex: Int) : FreeCellSelection
}

data class FreeCellState(
    val freeCells: List<PlayingCard?>,       // 4 cells
    val foundations: List<List<PlayingCard>>, // 4 suit piles
    val tableau: List<List<PlayingCard>>,     // 8 columns
    val moves: Int = 0,
    val score: Int = 0,
    val isWon: Boolean = false
) {
    val emptyFreeCellCount: Int
        get() = freeCells.count { it == null }

    val emptyTableauCount: Int
        get() = tableau.count { it.isEmpty() }
}

object FreeCellEngine {

    fun newGame(random: Random = Random.Default): FreeCellState {
        val deck = CardSuit.entries.flatMap { suit ->
            (1..13).map { rank -> PlayingCard(suit = suit, rank = rank, faceUp = true) }
        }.shuffled(random)

        val columns = MutableList(8) { mutableListOf<PlayingCard>() }
        deck.forEachIndexed { idx, card ->
            columns[idx % 8].add(card)
        }

        return FreeCellState(
            freeCells = List(4) { null },
            foundations = List(4) { emptyList() },
            tableau = columns.map { it.toList() },
            moves = 0,
            score = 0,
            isWon = false
        )
    }

    fun canPlaceOnFoundation(card: PlayingCard, foundation: List<PlayingCard>): Boolean {
        val top = foundation.lastOrNull()
        return if (top == null) {
            card.rank == 1
        } else {
            top.suit == card.suit && card.rank == top.rank + 1
        }
    }

    fun canPlaceOnTableau(card: PlayingCard, column: List<PlayingCard>): Boolean {
        val top = column.lastOrNull() ?: return true
        return top.suit.isRed != card.suit.isRed && card.rank == top.rank - 1
    }

    fun isValidDescendingAlternatingRun(cards: List<PlayingCard>): Boolean {
        if (cards.isEmpty()) return false
        for (i in 0 until cards.lastIndex) {
            val upper = cards[i]
            val lower = cards[i + 1]
            if (upper.suit.isRed == lower.suit.isRed || lower.rank != upper.rank - 1) {
                return false
            }
        }
        return true
    }

    fun maxMovableStackSize(state: FreeCellState, targetColIsEmpty: Boolean): Int {
        val emptyCells = state.emptyFreeCellCount
        val emptyCols = (state.emptyTableauCount - if (targetColIsEmpty) 1 else 0).coerceAtLeast(0)
        return (emptyCells + 1) * (1 shl emptyCols.coerceAtMost(4))
    }

    fun moveToFreeCell(
        state: FreeCellState,
        selection: FreeCellSelection,
        targetCellIndex: Int
    ): FreeCellState? {
        if (targetCellIndex !in 0 until 4) return null
        if (state.freeCells[targetCellIndex] != null) return null

        return when (selection) {
            is FreeCellSelection.FreeCell -> {
                if (selection.index == targetCellIndex) return null
                val card = state.freeCells.getOrNull(selection.index) ?: return null
                val nextCells = state.freeCells.toMutableList()
                nextCells[selection.index] = null
                nextCells[targetCellIndex] = card
                finalize(state.copy(freeCells = nextCells, moves = state.moves + 1))
            }

            is FreeCellSelection.Tableau -> {
                val col = state.tableau.getOrNull(selection.colIndex) ?: return null
                if (selection.cardIndex != col.lastIndex) return null
                val card = col.lastOrNull() ?: return null
                val nextCells = state.freeCells.toMutableList()
                nextCells[targetCellIndex] = card
                val nextTab = state.tableau.toMutableList()
                nextTab[selection.colIndex] = col.dropLast(1)
                finalize(state.copy(freeCells = nextCells, tableau = nextTab, moves = state.moves + 1))
            }
        }
    }

    fun moveToFoundation(
        state: FreeCellState,
        selection: FreeCellSelection,
        targetFoundation: Int
    ): FreeCellState? {
        if (targetFoundation !in 0 until 4) return null
        val foundation = state.foundations[targetFoundation]

        return when (selection) {
            is FreeCellSelection.FreeCell -> {
                val card = state.freeCells.getOrNull(selection.index) ?: return null
                if (!canPlaceOnFoundation(card, foundation)) return null
                val nextCells = state.freeCells.toMutableList()
                nextCells[selection.index] = null
                val nextFound = state.foundations.toMutableList()
                nextFound[targetFoundation] = foundation + card
                finalize(
                    state.copy(
                        freeCells = nextCells,
                        foundations = nextFound,
                        score = state.score + 10,
                        moves = state.moves + 1
                    )
                )
            }

            is FreeCellSelection.Tableau -> {
                val col = state.tableau.getOrNull(selection.colIndex) ?: return null
                if (selection.cardIndex != col.lastIndex) return null
                val card = col.lastOrNull() ?: return null
                if (!canPlaceOnFoundation(card, foundation)) return null
                val nextTab = state.tableau.toMutableList()
                nextTab[selection.colIndex] = col.dropLast(1)
                val nextFound = state.foundations.toMutableList()
                nextFound[targetFoundation] = foundation + card
                finalize(
                    state.copy(
                        tableau = nextTab,
                        foundations = nextFound,
                        score = state.score + 10,
                        moves = state.moves + 1
                    )
                )
            }
        }
    }

    fun moveToTableau(
        state: FreeCellState,
        selection: FreeCellSelection,
        targetCol: Int
    ): FreeCellState? {
        if (targetCol !in 0 until 8) return null
        val dest = state.tableau[targetCol]

        return when (selection) {
            is FreeCellSelection.FreeCell -> {
                val card = state.freeCells.getOrNull(selection.index) ?: return null
                if (!canPlaceOnTableau(card, dest)) return null
                val nextCells = state.freeCells.toMutableList()
                nextCells[selection.index] = null
                val nextTab = state.tableau.toMutableList()
                nextTab[targetCol] = dest + card
                finalize(
                    state.copy(
                        freeCells = nextCells,
                        tableau = nextTab,
                        score = state.score + 5,
                        moves = state.moves + 1
                    )
                )
            }

            is FreeCellSelection.Tableau -> {
                if (selection.colIndex == targetCol) return null
                val src = state.tableau.getOrNull(selection.colIndex) ?: return null
                if (selection.cardIndex !in src.indices) return null
                val moving = src.subList(selection.cardIndex, src.size)
                if (!isValidDescendingAlternatingRun(moving)) return null
                val maxAllowed = maxMovableStackSize(state, targetColIsEmpty = dest.isEmpty())
                if (moving.size > maxAllowed) return null
                if (!canPlaceOnTableau(moving.first(), dest)) return null

                val nextTab = state.tableau.toMutableList()
                nextTab[selection.colIndex] = src.dropLast(moving.size)
                nextTab[targetCol] = dest + moving
                finalize(
                    state.copy(
                        tableau = nextTab,
                        score = state.score + 5,
                        moves = state.moves + 1
                    )
                )
            }
        }
    }

    fun autoSendToFoundation(state: FreeCellState, selection: FreeCellSelection): FreeCellState? {
        for (f in 0 until 4) {
            val moved = moveToFoundation(state, selection, f)
            if (moved != null) return moved
        }
        return null
    }

    fun autoCollectStep(state: FreeCellState): FreeCellState? {
        for (i in 0 until 4) {
            if (state.freeCells[i] != null) {
                val moved = autoSendToFoundation(state, FreeCellSelection.FreeCell(i))
                if (moved != null) return moved
            }
        }
        for (colIdx in 0 until 8) {
            val col = state.tableau[colIdx]
            if (col.isNotEmpty()) {
                val moved = autoSendToFoundation(state, FreeCellSelection.Tableau(colIdx, col.lastIndex))
                if (moved != null) return moved
            }
        }
        return null
    }

    private fun finalize(state: FreeCellState): FreeCellState {
        val won = state.foundations.sumOf { it.size } == 52
        return state.copy(isWon = won)
    }
}
