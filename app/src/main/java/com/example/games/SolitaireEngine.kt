package com.example.games

import kotlin.random.Random

enum class CardSuit(val symbol: String, val isRed: Boolean) {
    SPADES("♠", false),
    HEARTS("♥", true),
    DIAMONDS("♦", true),
    CLUBS("♣", false)
}

data class PlayingCard(
    val suit: CardSuit,
    val rank: Int, // 1 = Ace ... 11 = J, 12 = Q, 13 = K
    val faceUp: Boolean = false
) {
    val rankLabel: String
        get() = when (rank) {
            1 -> "A"
            11 -> "J"
            12 -> "Q"
            13 -> "K"
            else -> rank.toString()
        }
}

sealed interface SolitaireSelection {
    data object Waste : SolitaireSelection
    data class Foundation(val pileIndex: Int) : SolitaireSelection
    data class Tableau(val colIndex: Int, val cardIndex: Int) : SolitaireSelection
}

data class SolitaireState(
    val stock: List<PlayingCard>,
    val waste: List<PlayingCard>,
    val foundations: List<List<PlayingCard>>,
    val tableau: List<List<PlayingCard>>,
    val score: Int = 0,
    val moves: Int = 0,
    val isWon: Boolean = false
) {
    val canAutoComplete: Boolean
        get() = !isWon && stock.isEmpty() && waste.isEmpty() &&
            tableau.all { col -> col.all { it.faceUp } }
}

object SolitaireEngine {

    fun newGame(random: Random = Random.Default): SolitaireState {
        val deck = CardSuit.entries.flatMap { suit ->
            (1..13).map { rank -> PlayingCard(suit = suit, rank = rank, faceUp = false) }
        }.shuffled(random)

        val tableau = MutableList(7) { mutableListOf<PlayingCard>() }
        var cursor = 0
        for (col in 0 until 7) {
            for (row in 0..col) {
                val card = deck[cursor++]
                tableau[col].add(card.copy(faceUp = row == col))
            }
        }
        val remainingStock = deck.drop(cursor).map { it.copy(faceUp = false) }

        return SolitaireState(
            stock = remainingStock,
            waste = emptyList(),
            foundations = List(4) { emptyList() },
            tableau = tableau.map { it.toList() },
            score = 0,
            moves = 0,
            isWon = false
        )
    }

    fun drawFromStock(state: SolitaireState): SolitaireState {
        if (state.isWon) return state
        return if (state.stock.isNotEmpty()) {
            val drawn = state.stock.last().copy(faceUp = true)
            state.copy(
                stock = state.stock.dropLast(1),
                waste = state.waste + drawn,
                moves = state.moves + 1
            )
        } else if (state.waste.isNotEmpty()) {
            state.copy(
                stock = state.waste.reversed().map { it.copy(faceUp = false) },
                waste = emptyList(),
                moves = state.moves + 1
            )
        } else {
            state
        }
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
        val top = column.lastOrNull()
        return if (top == null) {
            card.rank == 13
        } else {
            top.faceUp && top.suit.isRed != card.suit.isRed && card.rank == top.rank - 1
        }
    }

    fun moveToFoundation(
        state: SolitaireState,
        selection: SolitaireSelection,
        targetFoundation: Int
    ): SolitaireState? {
        if (targetFoundation !in 0 until 4) return null
        val foundation = state.foundations[targetFoundation]

        return when (selection) {
            SolitaireSelection.Waste -> {
                val card = state.waste.lastOrNull() ?: return null
                if (!canPlaceOnFoundation(card, foundation)) return null
                val nextFoundations = state.foundations.toMutableList()
                nextFoundations[targetFoundation] = foundation + card
                finalizeState(
                    state.copy(
                        waste = state.waste.dropLast(1),
                        foundations = nextFoundations,
                        score = state.score + 10,
                        moves = state.moves + 1
                    )
                )
            }

            is SolitaireSelection.Tableau -> {
                val col = state.tableau.getOrNull(selection.colIndex) ?: return null
                if (selection.cardIndex != col.lastIndex) return null
                val card = col.lastOrNull()?.takeIf { it.faceUp } ?: return null
                if (!canPlaceOnFoundation(card, foundation)) return null

                val nextFoundations = state.foundations.toMutableList()
                nextFoundations[targetFoundation] = foundation + card
                val nextTableau = state.tableau.toMutableList()
                val (updatedCol, flippedBonus) = popAndFlip(col, 1)
                nextTableau[selection.colIndex] = updatedCol

                finalizeState(
                    state.copy(
                        foundations = nextFoundations,
                        tableau = nextTableau,
                        score = state.score + 10 + flippedBonus,
                        moves = state.moves + 1
                    )
                )
            }

            is SolitaireSelection.Foundation -> null
        }
    }

    fun moveToTableau(
        state: SolitaireState,
        selection: SolitaireSelection,
        targetCol: Int
    ): SolitaireState? {
        if (targetCol !in 0 until 7) return null
        val destCol = state.tableau[targetCol]

        return when (selection) {
            SolitaireSelection.Waste -> {
                val card = state.waste.lastOrNull() ?: return null
                if (!canPlaceOnTableau(card, destCol)) return null
                val nextTableau = state.tableau.toMutableList()
                nextTableau[targetCol] = destCol + card
                finalizeState(
                    state.copy(
                        waste = state.waste.dropLast(1),
                        tableau = nextTableau,
                        score = state.score + 5,
                        moves = state.moves + 1
                    )
                )
            }

            is SolitaireSelection.Foundation -> {
                val srcPile = state.foundations.getOrNull(selection.pileIndex) ?: return null
                val card = srcPile.lastOrNull() ?: return null
                if (!canPlaceOnTableau(card, destCol)) return null
                val nextFoundations = state.foundations.toMutableList()
                nextFoundations[selection.pileIndex] = srcPile.dropLast(1)
                val nextTableau = state.tableau.toMutableList()
                nextTableau[targetCol] = destCol + card
                finalizeState(
                    state.copy(
                        foundations = nextFoundations,
                        tableau = nextTableau,
                        score = (state.score - 5).coerceAtLeast(0),
                        moves = state.moves + 1
                    )
                )
            }

            is SolitaireSelection.Tableau -> {
                if (selection.colIndex == targetCol) return null
                val srcCol = state.tableau.getOrNull(selection.colIndex) ?: return null
                if (selection.cardIndex !in srcCol.indices) return null
                val movingStack = srcCol.subList(selection.cardIndex, srcCol.size)
                if (movingStack.isEmpty() || !movingStack.first().faceUp) return null
                if (!canPlaceOnTableau(movingStack.first(), destCol)) return null

                val nextTableau = state.tableau.toMutableList()
                val (updatedSrc, flippedBonus) = popAndFlip(srcCol, movingStack.size)
                nextTableau[selection.colIndex] = updatedSrc
                nextTableau[targetCol] = destCol + movingStack

                finalizeState(
                    state.copy(
                        tableau = nextTableau,
                        score = state.score + flippedBonus,
                        moves = state.moves + 1
                    )
                )
            }
        }
    }

    /**
     * Tries sending the selected card directly to any legal Foundation pile.
     */
    fun autoSendToFoundation(state: SolitaireState, selection: SolitaireSelection): SolitaireState? {
        for (f in 0 until 4) {
            val moved = moveToFoundation(state, selection, f)
            if (moved != null) return moved
        }
        return null
    }

    /**
     * Advances one card to Foundations when all tableau cards are face-up.
     */
    fun autoCompleteStep(state: SolitaireState): SolitaireState? {
        for (colIdx in state.tableau.indices) {
            val col = state.tableau[colIdx]
            if (col.isNotEmpty()) {
                val moved = autoSendToFoundation(state, SolitaireSelection.Tableau(colIdx, col.lastIndex))
                if (moved != null) return moved
            }
        }
        return null
    }

    private fun popAndFlip(column: List<PlayingCard>, count: Int): Pair<List<PlayingCard>, Int> {
        val remaining = column.dropLast(count).toMutableList()
        var bonus = 0
        if (remaining.isNotEmpty() && !remaining.last().faceUp) {
            remaining[remaining.lastIndex] = remaining.last().copy(faceUp = true)
            bonus = 5
        }
        return remaining.toList() to bonus
    }

    private fun finalizeState(state: SolitaireState): SolitaireState {
        val won = state.foundations.sumOf { it.size } == 52
        return state.copy(isWon = won)
    }
}
