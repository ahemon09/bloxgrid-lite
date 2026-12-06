package com.example.game

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.random.Random

const val GRID_SIZE = 8
const val COLOR_COUNT = 8
const val TOTAL_LEVELS = 30

enum class PieceSize { S, M, L }

enum class GoalType { SCORE, LINES }

enum class GameMode { LEVEL, ENDLESS }

data class CellPos(val row: Int, val col: Int)

data class PieceShape(val size: PieceSize, val cells: List<CellPos>)

data class Piece(
    val id: Long,
    val cells: List<CellPos>,
    val color: Int
)

data class PieceBounds(val width: Int, val height: Int)

data class LineClearResult(
    val rows: List<Int>,
    val cols: List<Int>,
    val clearedIndices: Set<Int>
) {
    val count: Int get() = rows.size + cols.size
}

data class LevelDef(
    val number: Int,
    val tier: Int,
    val goalType: GoalType,
    val scoreTarget: Int,
    val linesTarget: Int,
    val pattern: String
)

object BloxGridEngine {

    private var nextPieceId = 1L

    private fun shape(size: PieceSize, vararg coords: Pair<Int, Int>): PieceShape =
        PieceShape(size, coords.map { (r, c) -> CellPos(r, c) })

    val SHAPES: List<PieceShape> = listOf(
        // S (9 shapes)
        shape(PieceSize.S, 0 to 0),
        shape(PieceSize.S, 0 to 0, 0 to 1),
        shape(PieceSize.S, 0 to 0, 1 to 0),
        shape(PieceSize.S, 0 to 0, 0 to 1, 0 to 2),
        shape(PieceSize.S, 0 to 0, 1 to 0, 2 to 0),
        shape(PieceSize.S, 0 to 0, 1 to 0, 1 to 1),
        shape(PieceSize.S, 0 to 0, 0 to 1, 1 to 0),
        shape(PieceSize.S, 0 to 0, 0 to 1, 1 to 1),
        shape(PieceSize.S, 0 to 1, 1 to 0, 1 to 1),
        // M (19 shapes)
        shape(PieceSize.M, 0 to 0, 0 to 1, 1 to 0, 1 to 1),
        shape(PieceSize.M, 0 to 0, 0 to 1, 0 to 2, 0 to 3),
        shape(PieceSize.M, 0 to 0, 1 to 0, 2 to 0, 3 to 0),
        shape(PieceSize.M, 0 to 0, 0 to 1, 0 to 2, 1 to 1),
        shape(PieceSize.M, 0 to 1, 1 to 0, 1 to 1, 1 to 2),
        shape(PieceSize.M, 0 to 0, 1 to 0, 1 to 1, 2 to 0),
        shape(PieceSize.M, 0 to 1, 1 to 0, 1 to 1, 2 to 1),
        shape(PieceSize.M, 0 to 1, 0 to 2, 1 to 0, 1 to 1),
        shape(PieceSize.M, 0 to 0, 0 to 1, 1 to 1, 1 to 2),
        shape(PieceSize.M, 0 to 0, 1 to 0, 1 to 1, 2 to 1),
        shape(PieceSize.M, 0 to 1, 1 to 0, 1 to 1, 2 to 0),
        shape(PieceSize.M, 0 to 0, 1 to 0, 2 to 0, 2 to 1),
        shape(PieceSize.M, 0 to 1, 1 to 1, 2 to 0, 2 to 1),
        shape(PieceSize.M, 0 to 0, 0 to 1, 1 to 0, 2 to 0),
        shape(PieceSize.M, 0 to 0, 0 to 1, 1 to 1, 2 to 1),
        shape(PieceSize.M, 0 to 0, 1 to 0, 1 to 1, 1 to 2),
        shape(PieceSize.M, 0 to 0, 0 to 1, 0 to 2, 1 to 2),
        shape(PieceSize.M, 0 to 2, 1 to 0, 1 to 1, 1 to 2),
        shape(PieceSize.M, 0 to 0, 0 to 1, 0 to 2, 1 to 0),
        // L (14 shapes)
        shape(PieceSize.L, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4),
        shape(PieceSize.L, 0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0),
        shape(PieceSize.L, 0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2),
        shape(PieceSize.L, 0 to 0, 0 to 1, 1 to 0, 1 to 1, 2 to 0, 2 to 1),
        shape(
            PieceSize.L,
            0 to 0, 0 to 1, 0 to 2,
            1 to 0, 1 to 1, 1 to 2,
            2 to 0, 2 to 1, 2 to 2
        ),
        shape(PieceSize.L, 0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2),
        shape(PieceSize.L, 0 to 0, 0 to 1, 0 to 2, 1 to 0, 2 to 0),
        shape(PieceSize.L, 0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2),
        shape(PieceSize.L, 0 to 2, 1 to 2, 2 to 0, 2 to 1, 2 to 2),
        shape(PieceSize.L, 0 to 1, 1 to 0, 1 to 1, 1 to 2, 2 to 1),
        shape(PieceSize.L, 0 to 0, 0 to 1, 0 to 2, 1 to 1, 2 to 1),
        shape(PieceSize.L, 0 to 1, 1 to 1, 2 to 0, 2 to 1, 2 to 2),
        shape(PieceSize.L, 0 to 0, 1 to 0, 1 to 1, 1 to 2, 2 to 0),
        shape(PieceSize.L, 0 to 2, 1 to 0, 1 to 1, 1 to 2, 2 to 2)
    )

    private val PATTERNS = listOf("corners", "scatter", "partial", "center", "checker", "border")

    fun emptyGrid(): List<List<Int?>> = List(GRID_SIZE) { List(GRID_SIZE) { null } }

    fun mutableEmptyGrid(): Array<Array<Int?>> = Array(GRID_SIZE) { arrayOfNulls<Int>(GRID_SIZE) }

    fun Array<Array<Int?>>.toImmutable(): List<List<Int?>> = map { it.toList() }

    fun List<List<Int?>>.toMutableGrid(): Array<Array<Int?>> =
        Array(GRID_SIZE) { r -> Array(GRID_SIZE) { c -> this[r][c] } }

    fun shapeBounds(cells: List<CellPos>): PieceBounds {
        var w = 0
        var h = 0
        for (cell in cells) {
            w = max(w, cell.col + 1)
            h = max(h, cell.row + 1)
        }
        return PieceBounds(w, h)
    }

    fun canPlace(grid: List<List<Int?>>, cells: List<CellPos>, r0: Int, c0: Int): Boolean {
        for ((dr, dc) in cells) {
            val r = r0 + dr
            val c = c0 + dc
            if (r < 0 || r >= GRID_SIZE || c < 0 || c >= GRID_SIZE || grid[r][c] != null) {
                return false
            }
        }
        return true
    }

    fun placeCells(
        grid: Array<Array<Int?>>,
        cells: List<CellPos>,
        r0: Int,
        c0: Int,
        color: Int
    ) {
        for ((dr, dc) in cells) {
            grid[r0 + dr][c0 + dc] = color
        }
    }

    fun findFullLines(grid: List<List<Int?>>): LineClearResult {
        val rows = mutableListOf<Int>()
        val cols = mutableListOf<Int>()
        for (r in 0 until GRID_SIZE) {
            if (grid[r].all { it != null }) rows.add(r)
        }
        for (c in 0 until GRID_SIZE) {
            var full = true
            for (r in 0 until GRID_SIZE) {
                if (grid[r][c] == null) {
                    full = false
                    break
                }
            }
            if (full) cols.add(c)
        }
        val cleared = buildSet {
            rows.forEach { r -> for (c in 0 until GRID_SIZE) add(r * GRID_SIZE + c) }
            cols.forEach { c -> for (r in 0 until GRID_SIZE) add(r * GRID_SIZE + c) }
        }
        return LineClearResult(rows, cols, cleared)
    }

    fun clearLines(grid: Array<Array<Int?>>, lines: LineClearResult) {
        for (idx in lines.clearedIndices) {
            grid[idx / GRID_SIZE][idx % GRID_SIZE] = null
        }
    }

    fun fitsAnywhere(grid: List<List<Int?>>, cells: List<CellPos>): Boolean {
        for (r in 0 until GRID_SIZE) {
            for (c in 0 until GRID_SIZE) {
                if (canPlace(grid, cells, r, c)) return true
            }
        }
        return false
    }

    fun anyPieceFits(grid: List<List<Int?>>, pieces: List<Piece?>): Boolean =
        pieces.any { it != null && fitsAnywhere(grid, it.cells) }

    fun placementScore(cellCount: Int, lineCount: Int, streak: Int): Int {
        var s = cellCount
        if (lineCount > 0) {
            s += 10 * lineCount * lineCount
            if (streak >= 2) s += (streak - 1) * 20
        }
        return s
    }

    fun mulberry32(seed: Int): () -> Double {
        var a = seed
        return {
            a = a + 0x6D2B79F5
            var t = (a xor (a ushr 15)) * (1 or a)
            t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
            ((t xor (t ushr 14)).toUInt().toDouble()) / 4294967296.0
        }
    }

    fun randomPiece(tier: Int, rnd: () -> Double = { Random.nextDouble() }): Piece {
        val weights = when (tier) {
            1 -> mapOf(PieceSize.S to 5, PieceSize.M to 3, PieceSize.L to 1)
            2 -> mapOf(PieceSize.S to 3, PieceSize.M to 4, PieceSize.L to 3)
            3 -> mapOf(PieceSize.S to 2, PieceSize.M to 4, PieceSize.L to 4)
            else -> mapOf(PieceSize.S to 3, PieceSize.M to 4, PieceSize.L to 3)
        }
        var total = 0
        for (sh in SHAPES) total += weights.getValue(sh.size)
        var roll = rnd() * total
        var picked = SHAPES[0]
        for (sh in SHAPES) {
            roll -= weights.getValue(sh.size)
            if (roll <= 0.0) {
                picked = sh
                break
            }
        }
        val color = floor(rnd() * COLOR_COUNT).toInt().coerceIn(0, COLOR_COUNT - 1)
        return Piece(id = nextPieceId++, cells = picked.cells, color = color)
    }

    fun dealTray(grid: List<List<Int?>>, tier: Int): List<Piece?> {
        var tries = 0
        var tray: List<Piece?>
        do {
            tray = List(3) { randomPiece(tier) }
            tries++
        } while (!anyPieceFits(grid, tray) && tries < 12)
        return tray
    }

    fun levelDef(n: Int): LevelDef {
        val tier = when {
            n <= 10 -> 1
            n <= 20 -> 2
            else -> 3
        }
        val goalType = if (n % 2 == 1) GoalType.SCORE else GoalType.LINES
        val scoreTarget = 200 + (n - 1) * 40
        val linesTarget = 3 + n / 3
        val pattern = if (n <= 2) "none" else PATTERNS[(n - 3) % PATTERNS.size]
        return LevelDef(n, tier, goalType, scoreTarget, linesTarget, pattern)
    }

    fun starsFor(def: LevelDef, score: Int, lines: Int): Int {
        val value = if (def.goalType == GoalType.SCORE) score else lines
        val t1 = if (def.goalType == GoalType.SCORE) def.scoreTarget else def.linesTarget
        return when {
            value >= t1 * 2 -> 3
            value >= ceil(t1 * 1.5).toInt() -> 2
            value >= t1 -> 1
            else -> 0
        }
    }

    fun prefillGrid(pattern: String, seed: Int): List<List<Int?>> {
        val g = mutableEmptyGrid()
        if (pattern == "none") return g.toImmutable()
        val rnd = mulberry32(seed * 997 + 13)
        fun col() = floor(rnd() * COLOR_COUNT).toInt().coerceIn(0, COLOR_COUNT - 1)

        when (pattern) {
            "corners" -> {
                listOf(
                    0 to 0, 0 to 1, 1 to 0,
                    0 to 6, 0 to 7, 1 to 7,
                    6 to 0, 7 to 0, 7 to 1,
                    6 to 7, 7 to 6, 7 to 7
                ).forEach { (r, c) -> g[r][c] = col() }
            }
            "scatter" -> {
                val k = 8 + floor(rnd() * 8).toInt()
                repeat(k) {
                    val r = floor(rnd() * GRID_SIZE).toInt().coerceIn(0, GRID_SIZE - 1)
                    val c = floor(rnd() * GRID_SIZE).toInt().coerceIn(0, GRID_SIZE - 1)
                    g[r][c] = col()
                }
            }
            "partial" -> {
                val r1 = floor(rnd() * GRID_SIZE).toInt().coerceIn(0, GRID_SIZE - 1)
                val r2 = (r1 + 3) % GRID_SIZE
                listOf(r1, r2).forEach { r ->
                    val gap = floor(rnd() * GRID_SIZE).toInt().coerceIn(0, GRID_SIZE - 1)
                    for (c in 0 until GRID_SIZE) {
                        if (c != gap) g[r][c] = col()
                    }
                }
            }
            "center" -> {
                for (r in 3..4) {
                    for (c in 3..4) {
                        g[r][c] = col()
                    }
                }
                g[2][3] = col()
                g[5][4] = col()
            }
            "checker" -> {
                for (r in 0 until GRID_SIZE) {
                    for (c in 0 until GRID_SIZE) {
                        if ((r + c) % 2 == 0 && rnd() < 0.5) {
                            g[r][c] = col()
                        }
                    }
                }
            }
            "border" -> {
                for (i in 0 until GRID_SIZE) {
                    if (i != 2 && i != 5) g[0][i] = col()
                    if (i != 1 && i != 6) g[GRID_SIZE - 1][i] = col()
                }
            }
        }
        return g.toImmutable()
    }
}
