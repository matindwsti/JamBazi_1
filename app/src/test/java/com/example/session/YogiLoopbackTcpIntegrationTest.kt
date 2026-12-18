package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiCustomCardSpec
import com.example.game.yogi.YogiFinishReason
import com.example.game.yogi.YogiMode
import com.example.game.yogi.YogiPhase
import com.example.game.yogi.YogiViolationReason
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.RaftClock
import com.example.raft.core.RaftTimingConfig
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون یکپارچه ۳ گره واقعی [LiveSessionRuntimeController] روی سوکت‌های TCP `127.0.0.1` برای بازی «یوگی»:
 * - تغییر بازی اتاق در لابی به `yogi` با تنظیمات دلخواه و شروع با Ready-Lock
 * - همگرایی کشیدن کارت و ثبت وضعیت‌های انباشته میان ۳ دستگاه واقعی
 * - آزمایش تایمر ۱۵ ثانیه‌ای اجرای حرکت از طریق ساعت منطقی (`ExpirePoseTimer`)، داوری و تأیید خطا تا قهرمانی آخرین بازمانده
 * - بازگشت تمیز به لابی و تضمین ادامه بازی دوم هنگام خروج امن یکی از بازیکنان
 */
class YogiLoopbackTcpIntegrationTest {

    private class OffsettableSessionClock : RaftClock {
        private val base = MonotonicSessionClock()
        private val offsetMs = AtomicLong(0L)
        override fun nowMs(): Long = base.nowMs() + offsetMs.get()
        fun advanceBy(deltaMs: Long) {
            offsetMs.addAndGet(deltaMs)
        }
    }

    private val fastTiming = RaftTimingConfig(
        heartbeatIntervalMs = 45L,
        minElectionTimeoutMs = 150L,
        maxElectionTimeoutMs = 280L,
        leadershipTransferTimeoutMs = 1_500L
    )

    private fun createLiveNode(
        alias: String,
        clock: RaftClock
    ): LiveSessionRuntimeController {
        val keyStore = InMemoryIdentityStore()
        val identityHandle = keyStore.getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val hpkeKeyPair = keyStore.getOrCreateHpkeKeyPair("hpke-$alias")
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
            localHpkeKeyPair = hpkeKeyPair,
            clock = clock,
            timingConfig = fastTiming,
            tickIntervalMs = 20L
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 20_000L,
        pollMs: Long = 20L,
        description: String,
        diagnostics: (() -> String)? = null,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(pollMs)
        }
        val extra = diagnostics?.invoke()?.let { " | state=$it" } ?: ""
        throw AssertionError("Timed out after ${timeoutMs}ms waiting for: $description$extra")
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
        val sasA = a.uiState.value.pendingSasVerifications.first { it.peerId == b.localPeerId }
        val sasB = b.uiState.value.pendingSasVerifications.first { it.peerId == a.localPeerId }
        assertEquals(sasA.sasCode, sasB.sasCode)
        a.confirmPeerSas(b.localPeerId).getOrThrow()
        b.confirmPeerSas(a.localPeerId).getOrThrow()
    }

    @Test
    fun threeLiveNodesOverTcp_runsFullYogiMatch_timerExpiryEliminationAndLobbyReturn() = runBlocking {
        val sharedClock = OffsettableSessionClock()
        val node1 = createLiveNode("yg-tcp-1", sharedClock)
        val node2 = createLiveNode("yg-tcp-2", sharedClock)
        val node3 = createLiveNode("yg-tcp-3", sharedClock)
        val allNodes = listOf(node1, node2, node3)

        try {
            val roomId = RoomId("room-yg-tcp-p15")
            val initialLobby = LobbySettings(
                selectedGameId = "esm_famil",
                maxPlayers = 6,
                minPlayersToStart = 2
            )

            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = initialLobby
            ).getOrThrow()

            awaitCondition(description = "node1 becomes Raft leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)

            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            node3.joinByAddressOrCode(joinCode, "رضا").getOrThrow()

            for (i in allNodes.indices) {
                for (j in (i + 1) until allNodes.size) {
                    confirmPairwiseSas(allNodes[i], allNodes[j])
                }
            }

            awaitCondition(description = "all 3 nodes see 3 active participants in lobby") {
                allNodes.all { n ->
                    val st = n.uiState.value
                    st.roomState.phase == RoomPhase.LOBBY &&
                        st.roomState.activeParticipants.size == 3
                }
            }

            val ygConfig = YogiConfig(
                mode = YogiMode.CLASSIC_ELIMINATION,
                includePhysicalCardChallenges = false,
                livesPerPlayer = 1,
                poseAdoptTimerSeconds = 15,
                customCards = listOf(YogiCustomCardSpec("یک دست روی زانوی چپ", YogiCardColor.GREEN, false))
            )
            node1.updateLobbySettings(
                initialLobby.copy(
                    selectedGameId = YogiConstants.GAME_ID,
                    customOptions = ygConfig.toRawConfigMap()
                )
            ).getOrThrow()
            awaitCondition(description = "all 3 nodes switch to yogi") {
                allNodes.all { it.uiState.value.roomState.settings?.selectedGameId == YogiConstants.GAME_ID }
            }

            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all 3 nodes ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()

            awaitCondition(description = "all 3 nodes reach TURN_DRAW in yogi") {
                allNodes.all { it.uiState.value.activeYogiState?.phase == YogiPhase.TURN_DRAW }
            }

            val byPlayerId = allNodes.associateBy { it.localPlayerId }

            // Play 3 clean turns so all 3 players hold 1 active constraint card
            for (turnIdx in 1..3) {
                awaitCondition(description = "all nodes sync TURN_DRAW for turn $turnIdx") {
                    val expectedTurn = node1.uiState.value.activeYogiState?.currentTurnPlayerId
                    expectedTurn != null && allNodes.all {
                        val yg = it.uiState.value.activeYogiState
                        yg?.phase == YogiPhase.TURN_DRAW && yg.currentTurnPlayerId == expectedTurn
                    }
                }
                val actorId = requireNotNull(node1.uiState.value.activeYogiState?.currentTurnPlayerId)
                val actorNode = byPlayerId.getValue(actorId)
                actorNode.drawYogiCard().getOrThrow()

                awaitCondition(description = "all nodes reach POSE_ADOPT for turn $turnIdx") {
                    allNodes.all {
                        val yg = it.uiState.value.activeYogiState
                        yg?.phase == YogiPhase.POSE_ADOPT && yg.pendingDrawnCards.size == 1
                    }
                }
                actorNode.confirmYogiPoseAdopted().getOrThrow()

                awaitCondition(description = "all nodes confirm pose adopted on turn $turnIdx") {
                    allNodes.all {
                        val yg = it.uiState.value.activeYogiState
                        yg?.phase == YogiPhase.TURN_DRAW && yg.constraintsFor(actorId).size == 1
                    }
                }
            }

            // Turn 4: current player draws, then shared logical clock advances 16s so leader triggers ExpirePoseTimer
            val timedOutPlayer = requireNotNull(node1.uiState.value.activeYogiState?.currentTurnPlayerId)
            byPlayerId.getValue(timedOutPlayer).drawYogiCard().getOrThrow()
            awaitCondition(description = "all nodes reach POSE_ADOPT for turn 4") {
                allNodes.all { it.uiState.value.activeYogiState?.phase == YogiPhase.POSE_ADOPT }
            }

            sharedClock.advanceBy(16_000L)
            awaitCondition(description = "leader timer expiration moves all 3 nodes to VIOLATION_REVIEW") {
                allNodes.all {
                    val yg = it.uiState.value.activeYogiState
                    yg?.phase == YogiPhase.VIOLATION_REVIEW &&
                        yg.pendingViolation?.targetPlayerId == timedOutPlayer &&
                        yg.pendingViolation.reason == YogiViolationReason.TIMER_EXPIRED
                }
            }

            // Confirm violation -> timedOutPlayer is eliminated, 2 players remain
            val refereeNode = allNodes.first { it.localPlayerId != timedOutPlayer }
            refereeNode.confirmYogiViolation().getOrThrow()
            awaitCondition(description = "timedOutPlayer eliminated across all 3 nodes") {
                allNodes.all {
                    val yg = it.uiState.value.activeYogiState
                    yg?.phase == YogiPhase.TURN_DRAW &&
                        yg.isPlayerEliminated(timedOutPlayer) &&
                        yg.livingPlayerIds.size == 2
                }
            }

            // Report & confirm violation on next player -> remaining player wins LAST_SURVIVOR
            val target2 = requireNotNull(node1.uiState.value.activeYogiState?.currentTurnPlayerId)
            val survivor = node1.uiState.value.activeYogiState!!.livingPlayerIds.first { it != target2 }
            byPlayerId.getValue(survivor).reportYogiViolation(target2).getOrThrow()
            awaitCondition(description = "all nodes enter VIOLATION_REVIEW for target2") {
                allNodes.all {
                    val yg = it.uiState.value.activeYogiState
                    yg?.phase == YogiPhase.VIOLATION_REVIEW && yg.pendingViolation?.targetPlayerId == target2
                }
            }
            byPlayerId.getValue(survivor).confirmYogiViolation().getOrThrow()

            awaitCondition(description = "all 3 nodes converge bit-for-bit on MATCH_FINISHED") {
                allNodes.all { it.uiState.value.activeYogiState?.phase == YogiPhase.MATCH_FINISHED }
            }
            val f1 = requireNotNull(node1.uiState.value.activeYogiState)
            val f2 = requireNotNull(node2.uiState.value.activeYogiState)
            val f3 = requireNotNull(node3.uiState.value.activeYogiState)
            assertEquals(f1, f2)
            assertEquals(f1, f3)
            assertEquals(YogiFinishReason.LAST_SURVIVOR, f1.finishReason)
            assertEquals(setOf(survivor), f1.winnerPlayerIds)
            assertFalse(f1.endedEarly)

            // Return to lobby cleanly
            node1.completeMatchReturnToLobby(null).getOrThrow()
            awaitCondition(description = "all 3 nodes return cleanly to LOBBY") {
                allNodes.all {
                    it.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                        it.uiState.value.roomState.completedMatchCount == 1 &&
                        it.uiState.value.activeGameId == null
                }
            }

            // Verify second match continues cleanly when node3 leaves gracefully mid-match
            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "all ready for match 2") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()
            awaitCondition(description = "match 2 enters TURN_DRAW") {
                allNodes.all { it.uiState.value.activeYogiState?.phase == YogiPhase.TURN_DRAW }
            }
            node3.leaveRoomGracefully()
            awaitCondition(description = "remaining 2 nodes keep playing yogi cleanly") {
                listOf(node1, node2).all { n ->
                    val yg = n.uiState.value.activeYogiState
                    yg != null && yg.phase == YogiPhase.TURN_DRAW && yg.livingPlayerIds.size == 2
                }
            }
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }

    @Test
    fun skewedDeviceClocksOverTcp_synchronizeYogiPoseCountdownWithoutPrematureTimeout() = runBlocking {
        // شبیه‌سازی دو گوشی فیزیکی با ۱ ساعت اختلاف ساعت یکنواخت/دیواری
        val clock1 = OffsettableSessionClock()
        val clock2 = OffsettableSessionClock().apply { advanceBy(3_600_000L) }
        val node1 = createLiveNode("yg-skew-1", clock1)
        val node2 = createLiveNode("yg-skew-2", clock2)
        val allNodes = listOf(node1, node2)

        try {
            val roomId = RoomId("room-yg-skew-p17c")
            val lobby = LobbySettings(
                selectedGameId = YogiConstants.GAME_ID,
                maxPlayers = 4,
                minPlayersToStart = 2,
                customOptions = YogiConfig(
                    mode = YogiMode.CLASSIC_ELIMINATION,
                    includePhysicalCardChallenges = false,
                    livesPerPlayer = 1,
                    poseAdoptTimerSeconds = 15
                ).toRawConfigMap()
            )
            node1.createRoom(
                roomId = roomId,
                displayName = "علی",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = lobby
            ).getOrThrow()

            awaitCondition(description = "node1 becomes Raft leader") {
                val st = node1.uiState.value
                st.roomState.phase == RoomPhase.LOBBY && st.technicalRaftLeaderId == node1.localNodeId
            }
            val joinCode = requireNotNull(node1.uiState.value.compactJoinCode)
            node2.joinByAddressOrCode(joinCode, "سارا").getOrThrow()
            confirmPairwiseSas(node1, node2)

            awaitCondition(description = "both nodes see 2 active participants in lobby") {
                allNodes.all { n ->
                    n.uiState.value.roomState.phase == RoomPhase.LOBBY &&
                        n.uiState.value.roomState.activeParticipants.size == 2
                }
            }

            allNodes.forEach { it.setReady(true).getOrThrow() }
            awaitCondition(description = "both nodes ready") {
                allNodes.all { n -> n.uiState.value.roomState.activeParticipants.all { it.isReady } }
            }
            node1.startGame().getOrThrow()
            awaitCondition(description = "both nodes reach TURN_DRAW") {
                allNodes.all { it.uiState.value.activeYogiState?.phase == YogiPhase.TURN_DRAW }
            }

            val actorId = requireNotNull(node1.uiState.value.activeYogiState?.currentTurnPlayerId)
            val actorNode = if (node1.localPlayerId == actorId) node1 else node2
            actorNode.drawYogiCard().getOrThrow()

            awaitCondition(description = "both skewed nodes reach POSE_ADOPT with full ~15s synced countdown") {
                allNodes.all { n ->
                    val yg = n.uiState.value.activeYogiState
                    val rem = n.uiState.value.syncedTimerRemainingMsByKey[SyncedTimerKeys.YOGI_POSE]
                    yg?.phase == YogiPhase.POSE_ADOPT && rem != null && rem in 12_500L..15_000L
                }
            }

            // با گذشت ۳۰۰ میلی‌ثانیه واقعی هیچ انقضای زودهنگامی به‌علت اختلاف ساعت رخ نمی‌دهد
            delay(300L)
            assertTrue(allNodes.all { it.uiState.value.activeYogiState?.phase == YogiPhase.POSE_ADOPT })

            // با گذر هم‌زمان ۵ ثانیه روی ساعت‌های داخلی، هر دو گوشی به حدود ۱۰ ثانیه می‌رسند
            clock1.advanceBy(5_000L)
            clock2.advanceBy(5_000L)
            awaitCondition(description = "both skewed nodes count down to ~10s") {
                allNodes.all { n ->
                    val yg = n.uiState.value.activeYogiState
                    val rem = n.uiState.value.syncedTimerRemainingMsByKey[SyncedTimerKeys.YOGI_POSE]
                    yg?.phase == YogiPhase.POSE_ADOPT && rem != null && rem in 7_500L..10_500L
                }
            }

            // گذر ۱۱ ثانیه دیگر -> اتمام قطعی تایمر ۱۵ ثانیه‌ای و ورود هر دو دستگاه به VIOLATION_REVIEW
            clock1.advanceBy(11_000L)
            clock2.advanceBy(11_000L)
            awaitCondition(description = "timer expires deterministically across both skewed nodes") {
                allNodes.all { n ->
                    val yg = n.uiState.value.activeYogiState
                    yg?.phase == YogiPhase.VIOLATION_REVIEW &&
                        yg.pendingViolation?.reason == YogiViolationReason.TIMER_EXPIRED
                }
            }
        } finally {
            allNodes.forEach { it.shutdown() }
        }
    }
}
