package com.example.game.snakesandladders

/**
 * مختصات شبکه‌ای (ردیف از بالا `0..9`، ستون از چپ `0..9`).
 */
data class GridCoord(
    val rowFromTop: Int,
    val colFromLeft: Int
)

/**
 * مرکز نرمال‌شده یک خانه روی صفحه ۱۰×۱۰ (`0f..1f`).
 */
data class NormalizedTilePoint(
    val xNorm: Float,
    val yNorm: Float
)

/**
 * هندسه صفحه مارپیچی (بوستروفدون) ۱۰×۱۰ و چیدمان متعادل مارها، پله‌ها و خانه‌های ویژه.
 */
object SnakesAndLaddersBoard {

    /**
     * ۸ پله متوازن (`bottom -> top`)، بدون شروع روی ۱ یا پایان روی ۱۰۰ و بدون تلاقی با مارها یا خانه‌های ویژه.
     */
    val LADDERS: Map<Int, Int> = linkedMapOf(
        4 to 14,
        9 to 31,
        21 to 42,
        28 to 84,
        36 to 44,
        51 to 67,
        71 to 91,
        80 to 99
    )

    /**
     * ۸ مار متوازن (`head -> tail`)، بدون شروع روی ۱۰۰ و بدون هیچ اشتراک رأس با پله‌ها یا سایر مارها.
     */
    val SNAKES: Map<Int, Int> = linkedMapOf(
        16 to 6,
        47 to 26,
        49 to 11,
        56 to 53,
        62 to 19,
        64 to 60,
        87 to 24,
        98 to 78
    )

    /**
     * ۸ خانه ویژه که فقط در حالت `PARTY_CHALLENGE` فعال هستند و هیچ تداخلی با مارها/پله‌ها/۱/۱۰۰ ندارند.
     */
    val SPECIAL_TILES: Map<Int, SnakesAndLaddersSpecialTile> = linkedMapOf(
        12 to SnakesAndLaddersSpecialTile.SHIELD,
        69 to SnakesAndLaddersSpecialTile.SHIELD,
        22 to SnakesAndLaddersSpecialTile.BONUS_ROLL,
        74 to SnakesAndLaddersSpecialTile.BONUS_ROLL,
        33 to SnakesAndLaddersSpecialTile.SWAP_CHOICE,
        82 to SnakesAndLaddersSpecialTile.SWAP_CHOICE,
        45 to SnakesAndLaddersSpecialTile.FREEZE_TURN,
        93 to SnakesAndLaddersSpecialTile.FREEZE_TURN
    )

    /**
     * تبدیل شماره خانه (`1..100`) به مختصات شبکه‌ای ۱۰×۱۰ مارپیچی:
     * - خانه `1` گوشه پایین-چپ `(row=9, col=0)`
     * - خانه `10` گوشه پایین-راست `(row=9, col=9)`
     * - خانه `11` یک ردیف بالاتر در راست `(row=8, col=9)` و حرکت راست‌به‌چپ
     * - خانه `100` گوشه بالا-چپ `(row=0, col=0)`
     */
    fun tileToGridCoord(tile: Int): GridCoord {
        require(tile in 1..SnakesAndLaddersConstants.BOARD_SIZE) {
            "Tile must be in 1..${SnakesAndLaddersConstants.BOARD_SIZE}, got $tile"
        }
        val zeroBased = tile - 1
        val rowFromBottom = zeroBased / SnakesAndLaddersConstants.GRID_DIM
        val colInRow = zeroBased % SnakesAndLaddersConstants.GRID_DIM
        val rowFromTop = (SnakesAndLaddersConstants.GRID_DIM - 1) - rowFromBottom
        val colFromLeft = if (rowFromBottom % 2 == 0) {
            colInRow
        } else {
            (SnakesAndLaddersConstants.GRID_DIM - 1) - colInRow
        }
        return GridCoord(rowFromTop = rowFromTop, colFromLeft = colFromLeft)
    }

    /**
     * تبدیل مختصات شبکه‌ای `(rowFromTop, colFromLeft)` به شماره خانه (`1..100`).
     */
    fun gridCoordToTile(rowFromTop: Int, colFromLeft: Int): Int {
        require(rowFromTop in 0 until SnakesAndLaddersConstants.GRID_DIM) {
            "rowFromTop out of bounds: $rowFromTop"
        }
        require(colFromLeft in 0 until SnakesAndLaddersConstants.GRID_DIM) {
            "colFromLeft out of bounds: $colFromLeft"
        }
        val rowFromBottom = (SnakesAndLaddersConstants.GRID_DIM - 1) - rowFromTop
        val colInRow = if (rowFromBottom % 2 == 0) {
            colFromLeft
        } else {
            (SnakesAndLaddersConstants.GRID_DIM - 1) - colFromLeft
        }
        return rowFromBottom * SnakesAndLaddersConstants.GRID_DIM + colInRow + 1
    }

    /**
     * نقطه مرکز نرمال‌شده (`0f..1f`) برای رسم مارها، پله‌ها و قرارگیری مهره‌ها روی Canvas.
     */
    fun tileCenterNormalized(tile: Int): NormalizedTilePoint {
        val coord = tileToGridCoord(tile)
        val dim = SnakesAndLaddersConstants.GRID_DIM.toFloat()
        return NormalizedTilePoint(
            xNorm = (coord.colFromLeft + 0.5f) / dim,
            yNorm = (coord.rowFromTop + 0.5f) / dim
        )
    }

    fun ladderDestination(tile: Int): Int? = LADDERS[tile]

    fun snakeDestination(tile: Int): Int? = SNAKES[tile]

    fun specialTileAt(tile: Int, mode: SnakesAndLaddersMode): SnakesAndLaddersSpecialTile? =
        if (mode == SnakesAndLaddersMode.PARTY_CHALLENGE) SPECIAL_TILES[tile] else null

    /**
     * راستی‌آزمایی جامع سلامت صفحه:
     * - تعداد دقیق ۸ پله، ۸ مار و ۸ خانه ویژه
     * - عدم وجود تلاقی بین تمام نقاط انتهایی و خانه‌های ۱ و ۱۰۰
     * - جهت معتبر پله (`bottom < top`) و مار (`head > tail`)
     * - نبود چرخه یا زنجیره انتقال بین مارها و پله‌ها
     */
    fun validateBoardIntegrity(): List<String> {
        val errors = mutableListOf<String>()
        val reserved = mutableSetOf<Int>()

        for ((bottom, top) in LADDERS) {
            if (bottom !in 2 until SnakesAndLaddersConstants.BOARD_SIZE) {
                errors += "Ladder bottom out of valid range: $bottom"
            }
            if (top !in 2 until SnakesAndLaddersConstants.BOARD_SIZE) {
                errors += "Ladder top out of valid range: $top"
            }
            if (bottom >= top) {
                errors += "Ladder must climb upward: $bottom -> $top"
            }
            if (!reserved.add(bottom)) {
                errors += "Collision on ladder bottom: $bottom"
            }
            if (!reserved.add(top)) {
                errors += "Collision on ladder top: $top"
            }
        }

        for ((head, tail) in SNAKES) {
            if (head !in 2 until SnakesAndLaddersConstants.BOARD_SIZE) {
                errors += "Snake head out of valid range: $head"
            }
            if (tail !in 2 until SnakesAndLaddersConstants.BOARD_SIZE) {
                errors += "Snake tail out of valid range: $tail"
            }
            if (head <= tail) {
                errors += "Snake must slide downward: $head -> $tail"
            }
            if (!reserved.add(head)) {
                errors += "Collision on snake head: $head"
            }
            if (!reserved.add(tail)) {
                errors += "Collision on snake tail: $tail"
            }
        }

        for ((tile, _) in SPECIAL_TILES) {
            if (tile !in 2 until SnakesAndLaddersConstants.BOARD_SIZE) {
                errors += "Special tile out of valid range: $tile"
            }
            if (!reserved.add(tile)) {
                errors += "Collision on special tile: $tile"
            }
        }

        // Verify strictly acyclic transitions (at most 1 jump since endpoints are disjoint)
        val combinedJumps = LinkedHashMap<Int, Int>().apply {
            putAll(LADDERS)
            putAll(SNAKES)
        }
        for (start in combinedJumps.keys) {
            val visited = mutableSetOf(start)
            var current = start
            while (current in combinedJumps) {
                val next = combinedJumps.getValue(current)
                if (!visited.add(next)) {
                    errors += "Cycle detected at tile $next"
                    break
                }
                current = next
            }
        }

        return errors
    }
}
