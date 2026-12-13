package com.example.games

import kotlin.random.Random

enum class BlackjackPhase {
    BETTING,
    PLAYER_TURN,
    ROUND_OVER
}

enum class BlackjackOutcome(val label: String) {
    NONE(""),
    PLAYER_BLACKJACK("BLACKJACK! 3:2 PAYOUT"),
    PLAYER_WIN("YOU WIN!"),
    DEALER_BUST("DEALER BUST — YOU WIN!"),
    DEALER_WIN("DEALER WINS"),
    PLAYER_BUST("BUST! OVER 21"),
    PUSH("PUSH — BET RETURNED")
}

data class BlackjackState(
    val shoe: List<PlayingCard>,
    val playerHand: List<PlayingCard> = emptyList(),
    val dealerHand: List<PlayingCard> = emptyList(),
    val chips: Int = 1000,
    val currentBet: Int = 50,
    val phase: BlackjackPhase = BlackjackPhase.BETTING,
    val outcome: BlackjackOutcome = BlackjackOutcome.NONE,
    val statusText: String = "Place your wager and tap Deal.",
    val roundsWon: Int = 0,
    val roundsPlayed: Int = 0,
    val didWinLastRound: Boolean = false
) {
    val playerTotal: Int
        get() = BlackjackEngine.evaluateHand(playerHand)

    val dealerVisibleTotal: Int
        get() = BlackjackEngine.evaluateHand(dealerHand.filter { it.faceUp })

    val canDoubleDown: Boolean
        get() = phase == BlackjackPhase.PLAYER_TURN &&
            playerHand.size == 2 &&
            chips >= currentBet
}

object BlackjackEngine {

    fun newTable(random: Random = Random.Default): BlackjackState {
        return BlackjackState(
            shoe = createShuffledShoe(decks = 4, random = random),
            chips = 1000,
            currentBet = 50,
            phase = BlackjackPhase.BETTING,
            statusText = "Choose chips and tap Deal to start!"
        )
    }

    fun createShuffledShoe(decks: Int = 4, random: Random = Random.Default): List<PlayingCard> {
        val shoe = mutableListOf<PlayingCard>()
        repeat(decks) {
            CardSuit.entries.forEach { suit ->
                (1..13).forEach { rank ->
                    shoe.add(PlayingCard(suit = suit, rank = rank, faceUp = true))
                }
            }
        }
        return shoe.shuffled(random)
    }

    fun evaluateHand(cards: List<PlayingCard>): Int {
        var total = 0
        var aces = 0
        cards.forEach { card ->
            when {
                card.rank == 1 -> {
                    total += 11
                    aces++
                }
                card.rank >= 10 -> total += 10
                else -> total += card.rank
            }
        }
        while (total > 21 && aces > 0) {
            total -= 10
            aces--
        }
        return total
    }

    fun isBlackjack(cards: List<PlayingCard>): Boolean = cards.size == 2 && evaluateHand(cards) == 21

    fun setBet(state: BlackjackState, bet: Int): BlackjackState {
        if (state.phase == BlackjackPhase.PLAYER_TURN) return state
        val validBet = bet.coerceIn(10, state.chips.coerceAtLeast(10))
        return state.copy(currentBet = validBet)
    }

    fun rebuyChips(state: BlackjackState, random: Random = Random.Default): BlackjackState {
        return state.copy(
            shoe = if (state.shoe.size < 40) createShuffledShoe(4, random) else state.shoe,
            playerHand = emptyList(),
            dealerHand = emptyList(),
            chips = 1000,
            currentBet = 50,
            phase = BlackjackPhase.BETTING,
            outcome = BlackjackOutcome.NONE,
            didWinLastRound = false,
            statusText = "Bankroll refilled to 1,000 chips."
        )
    }

    fun deal(state: BlackjackState, random: Random = Random.Default): BlackjackState {
        val availableChips = if (state.chips < 10) 1000 else state.chips
        val bet = state.currentBet.coerceIn(10, availableChips)
        val workingShoe = if (state.shoe.size < 40) createShuffledShoe(4, random) else state.shoe

        val p1 = workingShoe[0].copy(faceUp = true)
        val d1 = workingShoe[1].copy(faceUp = true)
        val p2 = workingShoe[2].copy(faceUp = true)
        val d2 = workingShoe[3].copy(faceUp = false)
        val remaining = workingShoe.drop(4)

        val playerHand = listOf(p1, p2)
        val dealerHand = listOf(d1, d2)
        val chipsAfterBet = availableChips - bet

        val playerBJ = isBlackjack(playerHand)
        val dealerBJ = isBlackjack(dealerHand.map { it.copy(faceUp = true) })

        if (playerBJ || dealerBJ) {
            val revealedDealer = dealerHand.map { it.copy(faceUp = true) }
            return when {
                playerBJ && dealerBJ -> state.copy(
                    shoe = remaining,
                    playerHand = playerHand,
                    dealerHand = revealedDealer,
                    chips = chipsAfterBet + bet,
                    currentBet = bet,
                    phase = BlackjackPhase.ROUND_OVER,
                    outcome = BlackjackOutcome.PUSH,
                    roundsPlayed = state.roundsPlayed + 1,
                    didWinLastRound = false,
                    statusText = "Both hit 21 — Push!"
                )
                playerBJ -> {
                    val payout = bet + (bet * 3) / 2
                    state.copy(
                        shoe = remaining,
                        playerHand = playerHand,
                        dealerHand = revealedDealer,
                        chips = chipsAfterBet + payout,
                        currentBet = bet,
                        phase = BlackjackPhase.ROUND_OVER,
                        outcome = BlackjackOutcome.PLAYER_BLACKJACK,
                        roundsWon = state.roundsWon + 1,
                        roundsPlayed = state.roundsPlayed + 1,
                        didWinLastRound = true,
                        statusText = "Natural Blackjack! Won +${(bet * 3) / 2} chips."
                    )
                }
                else -> state.copy(
                    shoe = remaining,
                    playerHand = playerHand,
                    dealerHand = revealedDealer,
                    chips = chipsAfterBet,
                    currentBet = bet,
                    phase = BlackjackPhase.ROUND_OVER,
                    outcome = BlackjackOutcome.DEALER_WIN,
                    roundsPlayed = state.roundsPlayed + 1,
                    didWinLastRound = false,
                    statusText = "Dealer has natural Blackjack."
                )
            }
        }

        return state.copy(
            shoe = remaining,
            playerHand = playerHand,
            dealerHand = dealerHand,
            chips = chipsAfterBet,
            currentBet = bet,
            phase = BlackjackPhase.PLAYER_TURN,
            outcome = BlackjackOutcome.NONE,
            didWinLastRound = false,
            statusText = "Your hand: ${evaluateHand(playerHand)} • Hit, Stand, or Double."
        )
    }

    fun hit(state: BlackjackState, random: Random = Random.Default): BlackjackState {
        if (state.phase != BlackjackPhase.PLAYER_TURN) return state
        val shoe = if (state.shoe.isEmpty()) createShuffledShoe(4, random) else state.shoe
        val nextCard = shoe.first().copy(faceUp = true)
        val nextHand = state.playerHand + nextCard
        val nextShoe = shoe.drop(1)
        val total = evaluateHand(nextHand)

        return when {
            total > 21 -> state.copy(
                shoe = nextShoe,
                playerHand = nextHand,
                dealerHand = state.dealerHand.map { it.copy(faceUp = true) },
                phase = BlackjackPhase.ROUND_OVER,
                outcome = BlackjackOutcome.PLAYER_BUST,
                roundsPlayed = state.roundsPlayed + 1,
                didWinLastRound = false,
                statusText = "Bust with $total! Dealer takes the pot."
            )
            total == 21 -> stand(
                state.copy(shoe = nextShoe, playerHand = nextHand),
                random = random
            )
            else -> state.copy(
                shoe = nextShoe,
                playerHand = nextHand,
                statusText = "Your hand: $total • Hit or Stand?"
            )
        }
    }

    fun doubleDown(state: BlackjackState, random: Random = Random.Default): BlackjackState {
        if (!state.canDoubleDown) return state
        val doubled = state.copy(
            chips = state.chips - state.currentBet,
            currentBet = state.currentBet * 2
        )
        val shoe = if (doubled.shoe.isEmpty()) createShuffledShoe(4, random) else doubled.shoe
        val nextCard = shoe.first().copy(faceUp = true)
        val nextHand = doubled.playerHand + nextCard
        val nextShoe = shoe.drop(1)
        val total = evaluateHand(nextHand)

        return if (total > 21) {
            doubled.copy(
                shoe = nextShoe,
                playerHand = nextHand,
                dealerHand = doubled.dealerHand.map { it.copy(faceUp = true) },
                phase = BlackjackPhase.ROUND_OVER,
                outcome = BlackjackOutcome.PLAYER_BUST,
                roundsPlayed = doubled.roundsPlayed + 1,
                didWinLastRound = false,
                statusText = "Doubled & busted at $total!"
            )
        } else {
            stand(doubled.copy(shoe = nextShoe, playerHand = nextHand), random = random)
        }
    }

    fun stand(state: BlackjackState, random: Random = Random.Default): BlackjackState {
        if (state.phase != BlackjackPhase.PLAYER_TURN) return state
        var workingShoe = if (state.shoe.size < 12) createShuffledShoe(4, random) else state.shoe
        val dealerCards = state.dealerHand.map { it.copy(faceUp = true) }.toMutableList()

        while (evaluateHand(dealerCards) < 17 && workingShoe.isNotEmpty()) {
            dealerCards.add(workingShoe.first().copy(faceUp = true))
            workingShoe = workingShoe.drop(1)
        }

        val playerTotal = evaluateHand(state.playerHand)
        val dealerTotal = evaluateHand(dealerCards)

        val (outcome, payout, won, msg) = when {
            dealerTotal > 21 -> Quad(
                BlackjackOutcome.DEALER_BUST,
                state.currentBet * 2,
                true,
                "Dealer busts at $dealerTotal! You win +${state.currentBet} chips."
            )
            playerTotal > dealerTotal -> Quad(
                BlackjackOutcome.PLAYER_WIN,
                state.currentBet * 2,
                true,
                "You win $playerTotal vs $dealerTotal! +${state.currentBet} chips."
            )
            playerTotal < dealerTotal -> Quad(
                BlackjackOutcome.DEALER_WIN,
                0,
                false,
                "Dealer wins $dealerTotal vs $playerTotal."
            )
            else -> Quad(
                BlackjackOutcome.PUSH,
                state.currentBet,
                false,
                "Push at $playerTotal — wager refunded."
            )
        }

        return state.copy(
            shoe = workingShoe,
            dealerHand = dealerCards,
            chips = state.chips + payout,
            phase = BlackjackPhase.ROUND_OVER,
            outcome = outcome,
            roundsWon = if (won) state.roundsWon + 1 else state.roundsWon,
            roundsPlayed = state.roundsPlayed + 1,
            didWinLastRound = won,
            statusText = msg
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
