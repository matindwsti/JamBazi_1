package com.example.game.dotsandboxes

import com.example.domain.model.BotDifficulty

/**
 * هوش مصنوعی قطعی و استراتژیک برای بازی «نقطه و خط» (Dots and Boxes).
 *
 * اولویت تصمیم‌گیری در هر نوبت:
 * ۱. بستن فوری خانه‌های سه‌ضلعی (با اولویت بستن هم‌زمان ۲ خانه).
 * ۲. انتخاب یال‌های امن (یال‌هایی که هیچ خانه هم‌جواری را سه‌ضلعی و آماده تصاحب نمی‌کنند).
 * ۳. در صورت نبود یال امن (اجبار به قربانی)، انتخاب یالی که کوتاه‌ترین زنجیره ممکن
 *    را به حریف واگذار می‌کند (برآورد زنجیره با BFS / Flood-Fill روی شبیه‌ساز تخته).
 */
object DotsAndBoxesBotAi {

    fun chooseNextMove(
        state: DotsAndBoxesMatchState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): BoardEdge? {
        if (state.phase != DotsAndBoxesPhase.PLAYING) return null
        val config = state.config
        val dotsRows = config.dotsRows
        val dotsCols = config.dotsCols
        val boxRows = config.boxRows
        val boxCols = config.boxCols

        val hClaimed = Array(dotsRows) { r ->
            BooleanArray(dotsCols - 1) { c -> state.horizontalEdges[r][c] != null }
        }
        val vClaimed = Array(dotsRows - 1) { r ->
            BooleanArray(dotsCols) { c -> state.verticalEdges[r][c] != null }
        }

        val undrawn = collectUndrawnEdges(dotsRows, dotsCols, hClaimed, vClaimed)
        if (undrawn.isEmpty()) return null

        // حالت آسان: انتخاب آزاد و قطعی بین یال‌های مجاز (گاهی از بستن فوری یا یال امن چشم‌پوشی می‌کند)
        if (difficulty == BotDifficulty.EASY && undrawn.size >= 2) {
            val seed = state.moveCount * 73856093 xor
                (state.turnSequenceNumber.toInt() * 19349663) xor
                (undrawn.size * 83492791)
            if (deterministicBucket(seed) < 45) {
                return undrawn[deterministicHash(seed + 17) % undrawn.size]
            }
        }

        // ۱. بستن فوری خانه‌های ۳ ضلعی (با اولویت بستن ۲ خانه هم‌زمان)
        val immediateEdges = ArrayList<Pair<BoardEdge, Int>>()
        var bestImmediate: BoardEdge? = null
        var bestImmediateGain = 0
        var bestImmediateTie = Int.MAX_VALUE
        for (edge in undrawn) {
            val adj = adjacentBoxes(edge, boxRows, boxCols)
            val gain = adj.count { box -> countDrawnEdges(box.row, box.col, hClaimed, vClaimed) == 3 }
            if (gain > 0) {
                immediateEdges += edge to gain
                val tie = deterministicEdgeTie(state.moveCount, state.turnSequenceNumber, edge)
                if (gain > bestImmediateGain || (gain == bestImmediateGain && tie < bestImmediateTie)) {
                    bestImmediate = edge
                    bestImmediateGain = gain
                    bestImmediateTie = tie
                }
            }
        }
        if (bestImmediate != null) {
            // تاکتیک حرفه‌ای Double-Cross (پاس دوخانه‌ای): وقتی فقط یک خانه از زنجیره مانده که با
            // گرفتن آن مجبور به باز کردن زنجیره بزرگ‌تر بعدی می‌شویم، دو خانه آخر را واگذار می‌کنیم
            // تا حریف مجبور به باز کردن زنجیره بعدی شود.
            if (difficulty == BotDifficulty.HARD && bestImmediateGain == 1 && immediateEdges.size == 1) {
                val doubleCrossEdge = findDoubleCrossSacrificeEdge(
                    closingEdge = bestImmediate,
                    dotsRows = dotsRows,
                    dotsCols = dotsCols,
                    boxRows = boxRows,
                    boxCols = boxCols,
                    hClaimed = hClaimed,
                    vClaimed = vClaimed,
                    undrawn = undrawn
                )
                if (doubleCrossEdge != null) return doubleCrossEdge
            }
            return bestImmediate
        }

        // ۲. انتخاب بهترین یال امن (هیچ خانه هم‌جواری ۲ ضلعی نیست، بنابراین با کشیدن یال ۳ ضلعی نمی‌شود)
        val safeCandidates = undrawn.filter { edge ->
            adjacentBoxes(edge, boxRows, boxCols).all { box ->
                countDrawnEdges(box.row, box.col, hClaimed, vClaimed) <= 1
            }
        }
        if (safeCandidates.isNotEmpty()) {
            // در حالت متوسط: در میانه بازی واقعی گاهی یک تله ظریف یال امن را از دست می‌دهد
            if (difficulty == BotDifficulty.MEDIUM && state.turnSequenceNumber > 0L && undrawn.size > safeCandidates.size) {
                val seed = state.moveCount * 73856093 xor
                    (state.turnSequenceNumber.toInt() * 19349663) xor
                    (undrawn.size * 83492791)
                if (deterministicBucket(seed) < 20) {
                    val unsafeCandidates = undrawn.filter { it !in safeCandidates }
                    if (unsafeCandidates.isNotEmpty()) {
                        return unsafeCandidates[deterministicHash(seed + 41) % unsafeCandidates.size]
                    }
                }
            }
            // در حالت حرفه‌ای: اولویت اکید با یال‌هایی که همه خانه‌های مجاورشان ۰ ضلع دارند تا زنجیره ساخته نشود
            return safeCandidates.minWithOrNull(
                if (difficulty == BotDifficulty.HARD) {
                    compareBy<BoardEdge>(
                        { edge ->
                            adjacentBoxes(edge, boxRows, boxCols).maxOfOrNull { box ->
                                countDrawnEdges(box.row, box.col, hClaimed, vClaimed)
                            } ?: 0
                        },
                        { edge ->
                            adjacentBoxes(edge, boxRows, boxCols).sumOf { box ->
                                countDrawnEdges(box.row, box.col, hClaimed, vClaimed)
                            }
                        },
                        { edge -> deterministicEdgeTie(state.moveCount, state.turnSequenceNumber, edge) }
                    )
                } else {
                    compareBy<BoardEdge>(
                        { edge ->
                            adjacentBoxes(edge, boxRows, boxCols).sumOf { box ->
                                countDrawnEdges(box.row, box.col, hClaimed, vClaimed)
                            }
                        },
                        { edge -> deterministicEdgeTie(state.moveCount, state.turnSequenceNumber, edge) }
                    )
                }
            )
        }

        // ۳. اجبار به قربانی: انتخاب یالی که کمترین تعداد خانه را در زنجیره حریف واگذار می‌کند
        val scoredSacrifices = undrawn.map { edge ->
            val chainLoss = simulateSacrificeChainLoss(
                candidate = edge,
                dotsRows = dotsRows,
                dotsCols = dotsCols,
                boxRows = boxRows,
                boxCols = boxCols,
                baseH = hClaimed,
                baseV = vClaimed
            )
            val tie = deterministicEdgeTie(state.moveCount, state.turnSequenceNumber, edge)
            Triple(edge, chainLoss, tie)
        }.sortedWith(compareBy<Triple<BoardEdge, Int, Int>> { it.second }.thenBy { it.third })

        if (difficulty == BotDifficulty.MEDIUM && state.turnSequenceNumber > 0L && scoredSacrifices.size >= 2) {
            val seed = state.moveCount * 73856093 xor
                (state.turnSequenceNumber.toInt() * 19349663) xor
                (scoredSacrifices.size * 297121507)
            if (deterministicBucket(seed) < 40) {
                // ربات متوسط گاهی به‌جای کوتاه‌ترین زنجیره، یکی از گزینه‌های بعدی را انتخاب می‌کند
                val pickIdx = 1 + (deterministicHash(seed + 23) % (scoredSacrifices.size - 1))
                return scoredSacrifices[pickIdx].first
            }
        }
        return scoredSacrifices.first().first
    }

    internal fun estimateSacrificeChainLoss(
        state: DotsAndBoxesMatchState,
        candidate: BoardEdge
    ): Int {
        val config = state.config
        val hClaimed = Array(config.dotsRows) { r ->
            BooleanArray(config.dotsCols - 1) { c -> state.horizontalEdges[r][c] != null }
        }
        val vClaimed = Array(config.dotsRows - 1) { r ->
            BooleanArray(config.dotsCols) { c -> state.verticalEdges[r][c] != null }
        }
        return simulateSacrificeChainLoss(
            candidate = candidate,
            dotsRows = config.dotsRows,
            dotsCols = config.dotsCols,
            boxRows = config.boxRows,
            boxCols = config.boxCols,
            baseH = hClaimed,
            baseV = vClaimed
        )
    }

    /**
     * بررسی امکان اجرای تاکتیک «پاس دوخانه‌ای» (Double-Cross / Hard-Hearted Handout):
     * وقتی هیچ یال امنی باقی نمانده و بستن خانه اول زنجیره (box1) تنها باعث سه‌ضلعی‌شدن
     * خانه پایانی همان زنجیره (box2) می‌شود، با کشیدن یال بیرونی box2 دقیقاً ۲ خانه به
     * حریف واگذار می‌کنیم تا پس از گرفتن آن‌ها مجبور به بازکردن زنجیره بزرگ‌تر بعدی شود.
     */
    private fun findDoubleCrossSacrificeEdge(
        closingEdge: BoardEdge,
        dotsRows: Int,
        dotsCols: Int,
        boxRows: Int,
        boxCols: Int,
        hClaimed: Array<BooleanArray>,
        vClaimed: Array<BooleanArray>,
        undrawn: List<BoardEdge>
    ): BoardEdge? {
        // فقط زمانی که هیچ یال امنی برای کشیدن باقی نمانده باشد
        val hasSafeEdge = undrawn.any { edge ->
            edge != closingEdge && adjacentBoxes(edge, boxRows, boxCols).all { box ->
                countDrawnEdges(box.row, box.col, hClaimed, vClaimed) <= 1
            }
        }
        if (hasSafeEdge) return null

        val adj = adjacentBoxes(closingEdge, boxRows, boxCols)
        if (adj.size != 2) return null
        val box1 = adj.firstOrNull { countDrawnEdges(it.row, it.col, hClaimed, vClaimed) == 3 } ?: return null
        val box2 = adj.firstOrNull { it != box1 && countDrawnEdges(it.row, it.col, hClaimed, vClaimed) == 2 } ?: return null

        // تعداد کل خانه‌های هنوز نگرفته‌شده روی صفحه باید حداقل ۴ باشد تا بعد از واگذاری ۲ خانه،
        // زنجیره دیگری برای تحمیل به حریف باقی بماند.
        var uncapturedCount = 0
        for (r in 0 until boxRows) {
            for (c in 0 until boxCols) {
                if (countDrawnEdges(r, c, hClaimed, vClaimed) < 4) uncapturedCount++
            }
        }
        if (uncapturedCount < 4) return null

        // یال دیگرِ box2 (به‌جز closingEdge) که با کشیدن آن زنجیره ۲خانه‌ای آماده پاس دادن به حریف می‌شود
        val farEdge = undrawn.firstOrNull { candidate ->
            candidate != closingEdge &&
                box2 in adjacentBoxes(candidate, boxRows, boxCols)
        } ?: return null

        // باید با دادن farEdge دقیقاً همین ۲ خانه (box1 و box2) به حریف برسد، نه کل زنجیره بلند!
        val loss = simulateSacrificeChainLoss(
            candidate = farEdge,
            dotsRows = dotsRows,
            dotsCols = dotsCols,
            boxRows = boxRows,
            boxCols = boxCols,
            baseH = hClaimed,
            baseV = vClaimed
        )
        if (loss != 2) return null

        // و نباید این کار یک زنجیره بلندتر را بلافاصله بدون اختیار حریف باز کند:
        // حریف پس از گرفتن box1 و box2 مجبور به کشیدن یک یال جدید است؛ حداقل یک زنجیره
        // با زیان >= 3 باید باقی بماند تا Double-Cross سود خالص داشته باشد.
        val simH = Array(dotsRows) { r -> hClaimed[r].copyOf() }
        val simV = Array(dotsRows - 1) { r -> vClaimed[r].copyOf() }
        markEdge(farEdge, simH, simV)
        markEdge(closingEdge, simH, simV)
        val remainingUndrawn = collectUndrawnEdges(dotsRows, dotsCols, simH, simV)
        val bestForcedLossForOpponent = remainingUndrawn.minOfOrNull { edge ->
            simulateSacrificeChainLoss(edge, dotsRows, dotsCols, boxRows, boxCols, simH, simV)
        } ?: 0
        return if (bestForcedLossForOpponent >= 3) farEdge else null
    }

    private fun simulateSacrificeChainLoss(
        candidate: BoardEdge,
        dotsRows: Int,
        dotsCols: Int,
        boxRows: Int,
        boxCols: Int,
        baseH: Array<BooleanArray>,
        baseV: Array<BooleanArray>
    ): Int {
        val simH = Array(dotsRows) { r -> baseH[r].copyOf() }
        val simV = Array(dotsRows - 1) { r -> baseV[r].copyOf() }
        markEdge(candidate, simH, simV)

        val captured = Array(boxRows) { BooleanArray(boxCols) }
        val inQueue = Array(boxRows) { BooleanArray(boxCols) }
        val queue = ArrayDeque<BoardBox>()

        for (box in adjacentBoxes(candidate, boxRows, boxCols)) {
            val cnt = countDrawnEdges(box.row, box.col, simH, simV)
            if (cnt == 4) {
                captured[box.row][box.col] = true
            } else if (cnt == 3 && !inQueue[box.row][box.col]) {
                inQueue[box.row][box.col] = true
                queue.addLast(box)
            }
        }

        var totalCaptured = 0
        for (r in 0 until boxRows) {
            for (c in 0 until boxCols) {
                if (captured[r][c]) totalCaptured++
            }
        }

        while (queue.isNotEmpty()) {
            val box = queue.removeFirst()
            inQueue[box.row][box.col] = false
            if (captured[box.row][box.col]) continue

            val closingEdge = findSingleUndrawnEdge(box.row, box.col, simH, simV) ?: continue
            markEdge(closingEdge, simH, simV)

            for (adj in adjacentBoxes(closingEdge, boxRows, boxCols)) {
                if (captured[adj.row][adj.col]) continue
                val cnt = countDrawnEdges(adj.row, adj.col, simH, simV)
                if (cnt == 4) {
                    captured[adj.row][adj.col] = true
                    totalCaptured++
                } else if (cnt == 3 && !inQueue[adj.row][adj.col]) {
                    inQueue[adj.row][adj.col] = true
                    queue.addLast(adj)
                }
            }
        }
        return totalCaptured
    }

    private fun collectUndrawnEdges(
        dotsRows: Int,
        dotsCols: Int,
        hClaimed: Array<BooleanArray>,
        vClaimed: Array<BooleanArray>
    ): List<BoardEdge> {
        val result = ArrayList<BoardEdge>(dotsRows * (dotsCols - 1) + (dotsRows - 1) * dotsCols)
        for (r in 0 until dotsRows) {
            for (c in 0 until dotsCols - 1) {
                if (!hClaimed[r][c]) {
                    result += BoardEdge(EdgeOrientation.HORIZONTAL, r, c)
                }
            }
        }
        for (r in 0 until dotsRows - 1) {
            for (c in 0 until dotsCols) {
                if (!vClaimed[r][c]) {
                    result += BoardEdge(EdgeOrientation.VERTICAL, r, c)
                }
            }
        }
        return result
    }

    private fun adjacentBoxes(
        edge: BoardEdge,
        boxRows: Int,
        boxCols: Int
    ): List<BoardBox> {
        val boxes = ArrayList<BoardBox>(2)
        when (edge.orientation) {
            EdgeOrientation.HORIZONTAL -> {
                if (edge.row - 1 in 0 until boxRows && edge.col in 0 until boxCols) {
                    boxes += BoardBox(edge.row - 1, edge.col)
                }
                if (edge.row in 0 until boxRows && edge.col in 0 until boxCols) {
                    boxes += BoardBox(edge.row, edge.col)
                }
            }
            EdgeOrientation.VERTICAL -> {
                if (edge.row in 0 until boxRows && edge.col - 1 in 0 until boxCols) {
                    boxes += BoardBox(edge.row, edge.col - 1)
                }
                if (edge.row in 0 until boxRows && edge.col in 0 until boxCols) {
                    boxes += BoardBox(edge.row, edge.col)
                }
            }
        }
        return boxes
    }

    private fun countDrawnEdges(
        boxRow: Int,
        boxCol: Int,
        hClaimed: Array<BooleanArray>,
        vClaimed: Array<BooleanArray>
    ): Int {
        var count = 0
        if (hClaimed[boxRow][boxCol]) count++
        if (hClaimed[boxRow + 1][boxCol]) count++
        if (vClaimed[boxRow][boxCol]) count++
        if (vClaimed[boxRow][boxCol + 1]) count++
        return count
    }

    private fun findSingleUndrawnEdge(
        boxRow: Int,
        boxCol: Int,
        hClaimed: Array<BooleanArray>,
        vClaimed: Array<BooleanArray>
    ): BoardEdge? {
        var undrawn: BoardEdge? = null
        var openCount = 0
        if (!hClaimed[boxRow][boxCol]) {
            undrawn = BoardEdge(EdgeOrientation.HORIZONTAL, boxRow, boxCol)
            openCount++
        }
        if (!hClaimed[boxRow + 1][boxCol]) {
            undrawn = BoardEdge(EdgeOrientation.HORIZONTAL, boxRow + 1, boxCol)
            openCount++
        }
        if (!vClaimed[boxRow][boxCol]) {
            undrawn = BoardEdge(EdgeOrientation.VERTICAL, boxRow, boxCol)
            openCount++
        }
        if (!vClaimed[boxRow][boxCol + 1]) {
            undrawn = BoardEdge(EdgeOrientation.VERTICAL, boxRow, boxCol + 1)
            openCount++
        }
        return if (openCount == 1) undrawn else null
    }

    private fun markEdge(
        edge: BoardEdge,
        hClaimed: Array<BooleanArray>,
        vClaimed: Array<BooleanArray>
    ) {
        when (edge.orientation) {
            EdgeOrientation.HORIZONTAL -> hClaimed[edge.row][edge.col] = true
            EdgeOrientation.VERTICAL -> vClaimed[edge.row][edge.col] = true
        }
    }

    private fun deterministicEdgeTie(
        moveCount: Int,
        turnSeq: Long,
        edge: BoardEdge
    ): Int {
        var h = moveCount * 73856093
        h = h xor (turnSeq.toInt() * 19349663)
        h = h xor (edge.orientation.ordinal * 83492791)
        h = h xor (edge.row * 297121507)
        h = h xor (edge.col * 49979687)
        h = h xor (h ushr 16)
        return h and 0x7FFFFFFF
    }

    private fun deterministicBucket(seed: Int): Int = deterministicHash(seed) % 100

    private fun deterministicHash(seed: Int): Int {
        var h = seed * -1640531527
        h = h xor (h ushr 16)
        h *= 0x7feb352d
        h = h xor (h ushr 15)
        return h and 0x7FFFFFFF
    }
}
