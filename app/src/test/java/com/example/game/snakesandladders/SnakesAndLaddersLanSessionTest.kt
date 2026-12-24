package com.example.game.snakesandladders

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.session.CompletedMatchRecordExtractor
import com.example.session.LiveSessionRuntimeController
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه واقعی LAN برای «مار و پله» روی گره‌های زنده [LiveSessionRuntimeController] با سوکت TCP واقعی:
 * - ایجاد اتاق `snakes_and_ladders` در حالت `PARTY_CHALLENGE`
 * - اتصال و تأیید متقابل SAS بین تمام جفت‌ها
 * - اجرای کامل مسابقه با `rollSnakesAndLaddersDice` و `chooseSnakesAndLaddersSwapTarget` (در صورت وقوع `AWAITING_SWAP_CHOICE`)
 * - همگرایی کامل وضعیت پایانی (`MATCH_FINISHED`) روی تمام گره‌ها
 * - استخراج صحیح رکورد پایانی مسابقه از طریق [CompletedMatchRecordExtractor]
 */
class SnakesAndLaddersLanSessionTest {

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(alias: String): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1",
                connectTimeoutMs = 3_000,
                readTimeoutMs = 10_000
            )
        )
        return LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identityHandle,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 10_000L,
        pollMs: Long = 20L,
        description: String,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description")
    }

    private suspend fun confirmPairwiseSas(
        a: LiveSessionRuntimeController,
        b: LiveSessionRuntimeController
    ) {
        awaitCondition(description = "pending SAS on ${a.localPeerId.value} for ${b.localPeerId.value}") {
            a.uiState.value.pendingSasVerifications.any { it.peerId == b.localPeerId }
        }
        awaitCondition(description = "pending SAS on ${b.localPeerId.value} for ${a.localPeerId.value}") {
            b.uiState.value.pendingSasVerifications.any { it.peerId == a.localPeerId }
        }
        val sasOnA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasOnB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasOnA.sasCode, sasOnB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun twoLiveNodesOverLoopbackTcp_fullPartyChallengeMatchConvergesAndExtractsStats() = runBlocking {
        val node1 = createLiveNode("sl-node-1")
        val node2 = createLiveNode("sl-node-2")
        val allNodes = listOf(node1, node2)

        try {
            val rules = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                finishRule = SnakesAndLaddersFinishRule.BOUNCE_BACK,
                extraTurnOnSix = true,
                tripleSixForfeitsTurn = true
            )
            val lobbySettings = LobbySettings(
                selectedGameId = SnakesAndLaddersConstants.GAME_ID,
                customOptions = rules.toRawConfigMap()
            )
            val roomId = RoomId("room-snakes-ladders-41c")

            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = lobbySettings
            ).getOrThrow()

            awaitCondition(description = "node1 initializes LOBBY as leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = node1.uiState.value.compactJoinCode
            assertNotNull("Compact join code must be generated", joinCode)

            node2.joinByAddressOrCode(joinCode!!, "سارا").getOrThrow()
            confirmPairwiseSas(node1, node2)

            awaitCondition(description = "both nodes see 2 participants and 1 verified peer") {
                allNodes.all { n ->
                    n.uiState.value.roomState.participants.size == 2 &&
                        n.uiState.value.verifiedPeers.size == 1
                }
            }

            // Ready-Lock -> StartMatch -> AWAITING_ROLL
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "both players marked ready") {
                allNodes.all { n -> n.uiState.value.roomState.participants.values.all { it.isReady } }
            }
            node2.startGame().getOrThrow()

            awaitCondition(description = "both nodes enter Snakes & Ladders AWAITING_ROLL") {
                allNodes.all { n ->
                    val sl = n.uiState.value.activeSnakesAndLaddersState
                    sl != null &&
                        sl.phase == SnakesAndLaddersPhase.AWAITING_ROLL &&
                        sl.rulesConfig.mode == SnakesAndLaddersMode.PARTY_CHALLENGE &&
                        sl.players.size == 2
                }
            }

            var steps = 0
            val maxSteps = 400
            while (steps < maxSteps) {
                val cur = node1.uiState.value.activeSnakesAndLaddersState!!
                if (cur.phase == SnakesAndLaddersPhase.MATCH_FINISHED) break

                val activePlayerId = cur.activePlayer!!.playerId
                val actorNode = allNodes.first { it.localPlayerId == activePlayerId }
                val prevRngStep = cur.rngStep
                val prevTurn = cur.turnNumber
                val prevPhase = cur.phase

                when (cur.phase) {
                    SnakesAndLaddersPhase.AWAITING_ROLL -> {
                        actorNode.rollSnakesAndLaddersDice().getOrThrow()
                        awaitCondition(description = "roll step $steps replicates across both nodes") {
                            allNodes.all { n ->
                                val sl = n.uiState.value.activeSnakesAndLaddersState
                                sl != null && (sl.rngStep > prevRngStep || sl.phase == SnakesAndLaddersPhase.MATCH_FINISHED)
                            }
                        }
                    }
                    SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE -> {
                        val targetId = cur.players
                            .firstOrNull { it.playerId != activePlayerId && it.isActive }
                            ?.playerId
                            ?.value
                        actorNode.chooseSnakesAndLaddersSwapTarget(targetId).getOrThrow()
                        awaitCondition(description = "swap step $steps replicates across both nodes") {
                            allNodes.all { n ->
                                val sl = n.uiState.value.activeSnakesAndLaddersState
                                sl != null && (
                                    sl.phase != prevPhase ||
                                        sl.turnNumber > prevTurn ||
                                        sl.phase == SnakesAndLaddersPhase.MATCH_FINISHED
                                    )
                            }
                        }
                    }
                    SnakesAndLaddersPhase.MATCH_FINISHED -> break
                }
                steps++
            }

            awaitCondition(description = "both nodes converge on MATCH_FINISHED") {
                allNodes.all { n ->
                    n.uiState.value.activeSnakesAndLaddersState?.phase == SnakesAndLaddersPhase.MATCH_FINISHED
                }
            }

            val ref = node1.uiState.value.activeSnakesAndLaddersState!!
            val other = node2.uiState.value.activeSnakesAndLaddersState!!
            assertNotNull("winnerPlayerId must be set", ref.winnerPlayerId)
            assertEquals(SnakesAndLaddersFinishReason.REACHED_GOAL, ref.finishReason)
            assertEquals(ref.winnerPlayerId, other.winnerPlayerId)
            assertEquals(ref.standings, other.standings)
            assertEquals(ref.players, other.players)
            assertEquals(ref.turnNumber, other.turnNumber)
            assertEquals(ref.rngStep, other.rngStep)
            assertTrue("Winner must be on square 100", ref.playerById(ref.winnerPlayerId!!)!!.position == SnakesAndLaddersConstants.BOARD_SIZE)

            // Verify stats extraction on completed LAN snapshot
            val registry = DefaultGameRegistry.create()
            val partyRecord = CompletedMatchRecordExtractor.extractIfFinished(node1.uiState.value, registry)
            assertNotNull("PartyMatchRecord must be extracted on MATCH_FINISHED", partyRecord)
            assertEquals(SnakesAndLaddersConstants.GAME_ID, partyRecord!!.gameId)
            assertEquals(2, partyRecord.players.size)

            val playerRecord = CompletedMatchRecordExtractor.extractPlayerMatchRecord(node1.uiState.value)
            assertNotNull("PlayerMatchRecord must be extracted on MATCH_FINISHED", playerRecord)
            assertEquals(SnakesAndLaddersConstants.GAME_ID, playerRecord!!.gameId)
            assertEquals(2, playerRecord.playerCount)

            // Verify clean return-to-lobby transition across both nodes
            node1.completeMatchReturnToLobby(SnakesAndLaddersConstants.GAME_ID).getOrThrow()
            awaitCondition(description = "both nodes return to LOBBY after match") {
                allNodes.all { n -> n.uiState.value.roomState.phase == RoomPhase.LOBBY }
            }
        } finally {
            allNodes.forEach { runCatching { it.shutdown() } }
        }
    }
}
