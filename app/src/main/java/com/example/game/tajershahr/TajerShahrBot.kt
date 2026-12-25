package com.example.game.tajershahr

import com.example.domain.model.BotDifficulty

/**
 * هوش مصنوعی قطعی و ۳‌سطحی (`EASY` / `MEDIUM` / `HARD`) برای بازی «تاجرشهر».
 *
 * ضمانت پایان‌پذیری:
 * - در `AWAITING_DEBT_RESOLUTION` ابتدا `PayDebt`، سپس فروش خانه، سپس رهن، و در نهایت `DeclareBankruptcy`.
 * - در `AWAITING_ROLL` بلافاصله تصمیم زندان یا `RollDice` صادر می‌شود.
 * - در `AWAITING_END_TURN` هر تصمیم `UnmortgageProperty` یا `BuildHouse` نقدینگی را به‌صورت اکید کاهش می‌دهد
 *   و پس از اتمام فرصت‌های به‌صرفه، `EndTurn` صادر می‌شود (بدون حلقه بی‌نهایت).
 */
object TajerShahrBot {

    fun chooseCommand(
        state: TajerShahrState,
        botPlayerId: String,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): TajerShahrCommand? {
        if (state.phase == TajerTurnPhase.MATCH_FINISHED) return null
        val actor = state.activePlayer ?: return null
        if (actor.playerId != botPlayerId || actor.isBankrupt) return null

        return when (state.phase) {
            TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> chooseDebtCommand(state, actor)
            TajerTurnPhase.AWAITING_BUY_DECISION -> chooseBuyCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_ROLL -> chooseRollPhaseCommand(state, actor, difficulty)
            TajerTurnPhase.AWAITING_END_TURN -> chooseEndTurnCommand(state, actor, difficulty)
            TajerTurnPhase.MATCH_FINISHED -> null
        }
    }

    private fun chooseDebtCommand(
        state: TajerShahrState,
        actor: TajerPlayerState
    ): TajerShahrCommand {
        val debt = state.pendingDebt ?: return TajerShahrCommand.DeclareBankruptcy
        if (actor.cash >= debt.amount) {
            return TajerShahrCommand.PayDebt
        }

        // 1. Sell house (even-selling rule, lowest-price group first)
        val sellableTile = state.propertiesOwnedBy(actor.playerId)
            .filter { (tile, own) ->
                val group = tile.colorGroup ?: return@filter false
                own.level > 0 && own.level >= state.groupMaxLevel(group)
            }
            .minWithOrNull(compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { it.first.price }.thenBy { it.first.index })
        if (sellableTile != null) {
            return TajerShahrCommand.SellHouse(sellableTile.first.index)
        }

        // 2. Mortgage property (0 buildings in group; non-monopoly first, lowest price first)
        val mortgageableTile = state.propertiesOwnedBy(actor.playerId)
            .filter { (tile, own) ->
                val group = tile.colorGroup ?: return@filter false
                !own.isMortgaged && state.groupMaxLevel(group) == 0
            }
            .minWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                    val group = tile.colorGroup
                    if (group != null && state.ownsFullGroup(actor.playerId, group)) 1 else 0
                }.thenBy { it.first.price }.thenBy { it.first.index }
            )
        if (mortgageableTile != null) {
            return TajerShahrCommand.MortgageProperty(mortgageableTile.first.index)
        }

        return TajerShahrCommand.DeclareBankruptcy
    }

    private fun chooseBuyCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val tileIndex = state.pendingBuyTileIndex ?: return TajerShahrCommand.SkipBuyProperty
        val tile = TajerShahrBoardAndDecks.tileAt(tileIndex)
        if (actor.cash < tile.price) {
            return TajerShahrCommand.SkipBuyProperty
        }

        val group = tile.colorGroup
        val partnerOwnedBySelf = group != null && TajerShahrBoardAndDecks.partnerTileIndex(tileIndex)?.let {
            state.properties[it]?.ownerId == actor.playerId
        } == true

        val shouldBuy = when (difficulty) {
            BotDifficulty.HARD -> {
                partnerOwnedBySelf || (actor.cash - tile.price) >= 100
            }
            BotDifficulty.MEDIUM -> {
                partnerOwnedBySelf || (actor.cash - tile.price) >= 140
            }
            BotDifficulty.EASY -> {
                val deterministicSkip = ((state.rngState xor state.turnNumber.toLong()) and 3L) == 0L
                !deterministicSkip && (actor.cash - tile.price) >= 220
            }
        }
        return if (shouldBuy) TajerShahrCommand.BuyProperty else TajerShahrCommand.SkipBuyProperty
    }

    private fun chooseRollPhaseCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        if (!actor.inJail) return TajerShahrCommand.RollDice

        if (actor.jailFreeCards > 0) {
            val useCard = when (difficulty) {
                BotDifficulty.HARD -> true
                BotDifficulty.MEDIUM -> true
                BotDifficulty.EASY -> actor.jailTurns >= 1
            }
            if (useCard) return TajerShahrCommand.UseJailFreeCard
        }

        val unownedCount = TajerShahrBoardAndDecks.boardTiles.count {
            it.type == TajerTileType.PROPERTY && !state.properties.containsKey(it.index)
        }
        val fineReserve = when (difficulty) {
            BotDifficulty.HARD -> 180
            BotDifficulty.MEDIUM -> 250
            BotDifficulty.EASY -> 400
        }
        val shouldPayFine = actor.cash >= TajerShahrConstants.JAIL_FINE + fineReserve &&
            (unownedCount >= 3 || difficulty == BotDifficulty.HARD)
        return if (shouldPayFine) TajerShahrCommand.PayJailFine else TajerShahrCommand.RollDice
    }

    private fun chooseEndTurnCommand(
        state: TajerShahrState,
        actor: TajerPlayerState,
        difficulty: BotDifficulty
    ): TajerShahrCommand {
        val reserve = when (difficulty) {
            BotDifficulty.HARD -> 180
            BotDifficulty.MEDIUM -> 260
            BotDifficulty.EASY -> 420
        }

        // 1. Unmortgage profitable properties when above reserve (monopoly groups first)
        if (difficulty != BotDifficulty.EASY) {
            val unmortgageCandidate = state.propertiesOwnedBy(actor.playerId)
                .filter { (tile, own) ->
                    own.isMortgaged && actor.cash >= tile.unmortgageCost + reserve
                }
                .minWithOrNull(
                    compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, _) ->
                        val group = tile.colorGroup
                        if (group != null && state.ownsFullGroup(actor.playerId, group)) 0 else 1
                    }.thenBy { it.first.unmortgageCost }.thenBy { it.first.index }
                )
            if (unmortgageCandidate != null) {
                return TajerShahrCommand.UnmortgageProperty(unmortgageCandidate.first.index)
            }
        }

        // 2. Build houses evenly on unmortgaged monopolies when comfortably above reserve
        val buildCandidate = state.propertiesOwnedBy(actor.playerId)
            .filter { (tile, own) ->
                val group = tile.colorGroup ?: return@filter false
                state.ownsFullGroup(actor.playerId, group) &&
                    !state.groupHasMortgage(group) &&
                    own.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                    own.level <= state.groupMinLevel(group) &&
                    actor.cash >= tile.houseCost + reserve
            }
            .maxWithOrNull(
                compareBy<Pair<TajerBoardTile, TajerPropertyOwnership>> { (tile, own) ->
                    if (difficulty == BotDifficulty.HARD) {
                        val nextRent = tile.rentLevels.getOrElse(own.level + 1) { 0 }
                        val curRent = tile.rentLevels.getOrElse(own.level) { 0 }
                        (nextRent - curRent) * 100 / tile.houseCost.coerceAtLeast(1)
                    } else {
                        tile.price
                    }
                }.thenBy { -it.first.index }
            )
        if (buildCandidate != null) {
            return TajerShahrCommand.BuildHouse(buildCandidate.first.index)
        }

        return TajerShahrCommand.EndTurn
    }
}
