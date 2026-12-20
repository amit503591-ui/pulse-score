package com.example.games

import kotlin.random.Random

data class MemoryCard(
    val id: Int,
    val pairId: Int,
    val label: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

enum class MemoryStatus { PLAYING, WON }

data class MemoryMatchState(
    val cards: List<MemoryCard> = emptyList(),
    val flippedIndices: List<Int> = emptyList(),
    val moves: Int = 0,
    val status: MemoryStatus = MemoryStatus.PLAYING,
    val needsMismatchReset: Boolean = false
) {
    val matchedPairs: Int get() = cards.count { it.isMatched } / 2
    val totalPairs: Int get() = cards.size / 2
}

object MemoryMatchEngine {
    private val sportsLabels = listOf(
        "Cricket",
        "Football",
        "Hoops",
        "Tennis",
        "Baseball",
        "Racing",
        "Trophy",
        "Hockey"
    )

    fun newGame(random: Random = Random.Default): MemoryMatchState {
        val deck = mutableListOf<MemoryCard>()
        var id = 0
        sportsLabels.forEachIndexed { pairId, label ->
            deck.add(MemoryCard(id = id++, pairId = pairId, label = label))
            deck.add(MemoryCard(id = id++, pairId = pairId, label = label))
        }
        return MemoryMatchState(cards = deck.shuffled(random))
    }

    fun flipCard(state: MemoryMatchState, index: Int): MemoryMatchState {
        if (state.status == MemoryStatus.WON || state.needsMismatchReset) return state
        if (index !in state.cards.indices) return state
        val card = state.cards[index]
        if (card.isFaceUp || card.isMatched) return state

        val updated = state.cards.toMutableList()
        updated[index] = card.copy(isFaceUp = true)
        val flipped = state.flippedIndices + index

        if (flipped.size < 2) {
            return state.copy(cards = updated, flippedIndices = flipped)
        }

        val first = updated[flipped[0]]
        val second = updated[flipped[1]]
        val moves = state.moves + 1

        return if (first.pairId == second.pairId) {
            updated[flipped[0]] = first.copy(isMatched = true)
            updated[flipped[1]] = second.copy(isMatched = true)
            val won = updated.all { it.isMatched }
            state.copy(
                cards = updated,
                flippedIndices = emptyList(),
                moves = moves,
                status = if (won) MemoryStatus.WON else MemoryStatus.PLAYING,
                needsMismatchReset = false
            )
        } else {
            state.copy(
                cards = updated,
                flippedIndices = flipped,
                moves = moves,
                needsMismatchReset = true
            )
        }
    }

    fun hideMismatched(state: MemoryMatchState): MemoryMatchState {
        if (!state.needsMismatchReset) return state
        val updated = state.cards.toMutableList()
        for (idx in state.flippedIndices) {
            if (idx in updated.indices && !updated[idx].isMatched) {
                updated[idx] = updated[idx].copy(isFaceUp = false)
            }
        }
        return state.copy(
            cards = updated,
            flippedIndices = emptyList(),
            needsMismatchReset = false
        )
    }
}
