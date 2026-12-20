package com.example.games

import kotlin.random.Random

enum class SnakeDirection(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun isOpposite(other: SnakeDirection): Boolean = dx == -other.dx && dy == -other.dy
}

data class GridPoint(val x: Int, val y: Int)

enum class SnakeStatus { READY, RUNNING, PAUSED, GAME_OVER }

data class SnakeState(
    val gridSize: Int = 16,
    val snake: List<GridPoint> = listOf(GridPoint(8, 8), GridPoint(7, 8), GridPoint(6, 8)),
    val direction: SnakeDirection = SnakeDirection.RIGHT,
    val food: GridPoint = GridPoint(12, 8),
    val score: Int = 0,
    val wrapWalls: Boolean = true,
    val status: SnakeStatus = SnakeStatus.READY
) {
    val tickDelayMs: Long
        get() = (195L - (score / 3) * 10L).coerceAtLeast(85L)
}

object SnakeEngine {
    fun newGame(gridSize: Int = 16, wrapWalls: Boolean = true, random: Random = Random.Default): SnakeState {
        val mid = gridSize / 2
        val startSnake = listOf(GridPoint(mid, mid), GridPoint(mid - 1, mid), GridPoint(mid - 2, mid))
        return SnakeState(
            gridSize = gridSize,
            snake = startSnake,
            direction = SnakeDirection.RIGHT,
            food = spawnFood(startSnake, gridSize, random),
            score = 0,
            wrapWalls = wrapWalls,
            status = SnakeStatus.READY
        )
    }

    fun startOrTogglePause(state: SnakeState): SnakeState = when (state.status) {
        SnakeStatus.READY, SnakeStatus.PAUSED -> state.copy(status = SnakeStatus.RUNNING)
        SnakeStatus.RUNNING -> state.copy(status = SnakeStatus.PAUSED)
        SnakeStatus.GAME_OVER -> newGame(state.gridSize, state.wrapWalls).copy(status = SnakeStatus.RUNNING)
    }

    fun changeDirection(state: SnakeState, desired: SnakeDirection): SnakeState {
        if (state.status == SnakeStatus.GAME_OVER) return state
        if (desired.isOpposite(state.direction)) return state
        val nextStatus = if (state.status == SnakeStatus.READY) SnakeStatus.RUNNING else state.status
        return state.copy(direction = desired, status = nextStatus)
    }

    fun toggleWrapWalls(state: SnakeState): SnakeState = state.copy(wrapWalls = !state.wrapWalls)

    fun step(state: SnakeState, random: Random = Random.Default): SnakeState {
        if (state.status != SnakeStatus.RUNNING) return state
        val head = state.snake.first()
        var nx = head.x + state.direction.dx
        var ny = head.y + state.direction.dy

        if (state.wrapWalls) {
            nx = (nx + state.gridSize) % state.gridSize
            ny = (ny + state.gridSize) % state.gridSize
        } else if (nx !in 0 until state.gridSize || ny !in 0 until state.gridSize) {
            return state.copy(status = SnakeStatus.GAME_OVER)
        }

        val nextHead = GridPoint(nx, ny)
        val ateFood = nextHead == state.food
        val bodyToCheck = if (ateFood) state.snake else state.snake.dropLast(1)
        if (nextHead in bodyToCheck) {
            return state.copy(status = SnakeStatus.GAME_OVER)
        }

        val nextSnake = if (ateFood) {
            listOf(nextHead) + state.snake
        } else {
            listOf(nextHead) + state.snake.dropLast(1)
        }

        val nextFood = if (ateFood) spawnFood(nextSnake, state.gridSize, random) else state.food
        return state.copy(
            snake = nextSnake,
            food = nextFood,
            score = if (ateFood) state.score + 1 else state.score,
            status = if (nextSnake.size >= state.gridSize * state.gridSize) SnakeStatus.GAME_OVER else SnakeStatus.RUNNING
        )
    }

    private fun spawnFood(snake: List<GridPoint>, gridSize: Int, random: Random): GridPoint {
        val occupied = snake.toSet()
        val free = mutableListOf<GridPoint>()
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val p = GridPoint(x, y)
                if (p !in occupied) free.add(p)
            }
        }
        return if (free.isEmpty()) snake.first() else free[random.nextInt(free.size)]
    }
}
