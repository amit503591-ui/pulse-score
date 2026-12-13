package com.example.games

import kotlin.random.Random

enum class SpiderDifficulty(val label: String, val suits: List<CardSuit>) {
    ONE_SUIT("1 Suit", listOf(CardSuit.SPADES)),
    TWO_SUITS("2 Suits", listOf(CardSuit.SPADES, CardSuit.HEARTS))
}

data class SpiderSelection(
    val colIndex: Int,
    val cardIndex: Int
)

data class SpiderState(
    val difficulty: SpiderDifficulty,
    val stock: List<PlayingCard>,          // 50 cards initially (5 deals of 10)
    val tableau: List<List<PlayingCard>>,  // 10 columns
    val completedRuns: Int = 0,            // 8 runs wins the game
    val score: Int = 500,
    val moves: Int = 0,
    val isWon: Boolean = false
) {
    val dealsRemaining: Int
        get() = stock.size / 10
}

object SpiderSolitaireEngine {

    fun newGame(
        difficulty: SpiderDifficulty = SpiderDifficulty.ONE_SUIT,
        random: Random = Random.Default
    ): SpiderState {
        // 104 cards = 8 full 1..13 sequences distributed across chosen suits
        val deck = mutableListOf<PlayingCard>()
        val copiesPerSuit = 8 / difficulty.suits.size
        difficulty.suits.forEach { suit ->
            repeat(copiesPerSuit) {
                (1..13).forEach { rank ->
                    deck.add(PlayingCard(suit = suit, rank = rank, faceUp = false))
                }
            }
        }
        val shuffled = deck.shuffled(random)

        val tableau = MutableList(10) { mutableListOf<PlayingCard>() }
        var cursor = 0
        for (col in 0 until 10) {
            val count = if (col < 4) 6 else 5
            for (row in 0 until count) {
                val card = shuffled[cursor++]
                tableau[col].add(card.copy(faceUp = row == count - 1))
            }
        }
        val stock = shuffled.drop(cursor).map { it.copy(faceUp = false) }

        return SpiderState(
            difficulty = difficulty,
            stock = stock,
            tableau = tableau.map { it.toList() },
            completedRuns = 0,
            score = 500,
            moves = 0,
            isWon = false
        )
    }

    fun canPickUpRun(column: List<PlayingCard>, startIndex: Int): Boolean {
        if (startIndex !in column.indices) return false
        if (!column[startIndex].faceUp) return false
        for (i in startIndex until column.lastIndex) {
            val upper = column[i]
            val lower = column[i + 1]
            if (!lower.faceUp || upper.suit != lower.suit || lower.rank != upper.rank - 1) {
                return false
            }
        }
        return true
    }

    fun canPlaceOnColumn(movingHead: PlayingCard, destCol: List<PlayingCard>): Boolean {
        val top = destCol.lastOrNull() ?: return true
        return top.faceUp && top.rank == movingHead.rank + 1
    }

    fun moveStack(
        state: SpiderState,
        selection: SpiderSelection,
        targetCol: Int
    ): SpiderState? {
        if (state.isWon || targetCol !in 0 until 10 || selection.colIndex == targetCol) return null
        val srcCol = state.tableau.getOrNull(selection.colIndex) ?: return null
        val destCol = state.tableau.getOrNull(targetCol) ?: return null
        if (!canPickUpRun(srcCol, selection.cardIndex)) return null

        val moving = srcCol.subList(selection.cardIndex, srcCol.size)
        if (!canPlaceOnColumn(moving.first(), destCol)) return null

        val nextTab = state.tableau.toMutableList()
        val remainingSrc = srcCol.dropLast(moving.size).toMutableList()
        if (remainingSrc.isNotEmpty() && !remainingSrc.last().faceUp) {
            remainingSrc[remainingSrc.lastIndex] = remainingSrc.last().copy(faceUp = true)
        }
        nextTab[selection.colIndex] = remainingSrc
        nextTab[targetCol] = destCol + moving

        return clearCompletedRuns(
            state.copy(
                tableau = nextTab,
                score = (state.score - 1).coerceAtLeast(0),
                moves = state.moves + 1
            )
        )
    }

    fun dealRowFromStock(state: SpiderState): SpiderState? {
        if (state.isWon || state.stock.size < 10) return null
        val dealt = state.stock.take(10).map { it.copy(faceUp = true) }
        val nextTab = state.tableau.mapIndexed { idx, col ->
            col + dealt[idx]
        }
        return clearCompletedRuns(
            state.copy(
                stock = state.stock.drop(10),
                tableau = nextTab,
                moves = state.moves + 1
            )
        )
    }

    fun clearCompletedRuns(state: SpiderState): SpiderState {
        var completed = state.completedRuns
        var bonusScore = 0
        val updatedTab = state.tableau.map { col ->
            var working = col
            while (working.size >= 13) {
                val tail = working.takeLast(13)
                val targetSuit = tail.first().suit
                val isCompleteRun = tail.all { it.faceUp && it.suit == targetSuit } &&
                    tail.indices.all { idx -> tail[idx].rank == 13 - idx }
                if (isCompleteRun) {
                    completed++
                    bonusScore += 100
                    val trimmed = working.dropLast(13).toMutableList()
                    if (trimmed.isNotEmpty() && !trimmed.last().faceUp) {
                        trimmed[trimmed.lastIndex] = trimmed.last().copy(faceUp = true)
                    }
                    working = trimmed
                } else {
                    break
                }
            }
            working
        }
        return state.copy(
            tableau = updatedTab,
            completedRuns = completed,
            score = state.score + bonusScore,
            isWon = completed >= 8
        )
    }
}
