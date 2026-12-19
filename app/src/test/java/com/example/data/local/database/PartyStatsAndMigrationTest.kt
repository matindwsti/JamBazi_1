package com.example.data.local.database

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.repository.RoomPartyStatsRepository
import com.example.domain.model.PartyMatchPlayerRecord
import com.example.domain.model.PartyMatchRecord
import com.example.domain.repository.PartyStatsAggregator
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PartyStatsAndMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        JamBaziDatabase::class.java,
        emptyList(),
        DurableWalSQLiteOpenHelperFactory()
    )

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val createdDbNames = mutableListOf<String>()

    @After
    fun tearDown() {
        createdDbNames.forEach { context.deleteDatabase(it) }
        createdDbNames.clear()
    }

    @Test
    fun partyStatsAggregator_buildsTonightLeaderboardAndPerGameSummaryAccurately() {
        val now = 100_000_000L
        val oldMatch = PartyMatchRecord(
            matchKey = "JB-OLD:uno:m0",
            roomId = "JB-OLD",
            gameId = "uno",
            gameTitleFa = "اونو",
            finishedAtEpochMs = now - PartyStatsAggregator.DEFAULT_TONIGHT_WINDOW_MS - 60_000L,
            players = listOf(
                PartyMatchPlayerRecord("p1", "آرش", "fox|gold", 100, 1, true),
                PartyMatchPlayerRecord("p2", "سارا", "owl|turquoise", 40, 2, false)
            )
        )
        val tonightMatch1 = PartyMatchRecord(
            matchKey = "JB-1:uno:m0",
            roomId = "JB-1",
            gameId = "uno",
            gameTitleFa = "اونو",
            finishedAtEpochMs = now - 30_000L,
            players = listOf(
                PartyMatchPlayerRecord("p2", "سارا", "owl|turquoise", 120, 1, true),
                PartyMatchPlayerRecord("p1", "آرش", "fox|gold", 80, 2, false)
            )
        )
        val tonightMatch2 = PartyMatchRecord(
            matchKey = "JB-1:yogi:m1",
            roomId = "JB-1",
            gameId = "yogi",
            gameTitleFa = "یوگی",
            finishedAtEpochMs = now - 10_000L,
            players = listOf(
                PartyMatchPlayerRecord("p2", "سارا", "owl|turquoise", 3, 1, true),
                PartyMatchPlayerRecord("p1", "آرش", "fox|gold", 1, 2, false)
            )
        )

        val all = listOf(oldMatch, tonightMatch1, tonightMatch2)
        val tonight = PartyStatsAggregator.buildTonightLeaderboard(all, now)
        assertEquals(2, tonight.size)
        assertEquals("p2", tonight[0].playerId)
        assertEquals(2, tonight[0].wins)
        assertEquals(2, tonight[0].matchesPlayed)
        assertEquals(0, tonight[1].wins)

        val perGame = PartyStatsAggregator.buildPerGameSummary(all)
        assertEquals(2, perGame.size)
        val unoSummary = perGame.first { it.gameId == "uno" }
        assertEquals(2, unoSummary.matchesPlayed)
    }

    @Test
    fun migrationV1ToV2_preservesExistingDataRecordsDeduplicatedMatchesAndCascadesClear() = runBlocking {
        val dbName = "stats_migration_${UUID.randomUUID()}.db"
        createdDbNames += dbName

        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO local_player_profile (profile_id, display_name_fa, avatar_token, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (1, 'نیما', 'crown|gold', 1000, 1000)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO saved_game_config_presets (preset_id, game_id, preset_name_fa, config_schema_version, is_default, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (5, 'uno', 'دورهمی تند', 1, 0, 2000, 2000)
                """.trimIndent()
            )
        }

        val migratedRoom = JamBaziDatabase.create(context, dbName)
        try {
            assertEquals(2, JamBaziDatabaseMigrations.CURRENT_SCHEMA_VERSION)
            val profile = migratedRoom.localPlayerProfileDao().getProfile()
            assertNotNull(profile)
            assertEquals("نیما", profile?.displayNameFa)

            val repo = RoomPartyStatsRepository(migratedRoom.partyStatsDao())
            val record = PartyMatchRecord(
                matchKey = "JB-ROOM1:esm_famil:m0",
                roomId = "JB-ROOM1",
                gameId = "esm_famil",
                gameTitleFa = "اسم فامیل",
                finishedAtEpochMs = 5_000_000L,
                players = listOf(
                    PartyMatchPlayerRecord("p1", "نیما", "crown|gold", 240, 1, true),
                    PartyMatchPlayerRecord("p2", "مریم", "star|coral", 190, 2, false)
                )
            )
            assertTrue(repo.recordCompletedMatch(record))
            assertFalse("Duplicate matchKey must be ignored", repo.recordCompletedMatch(record))

            val history = repo.observeMatchHistory().first()
            assertEquals(1, history.size)
            assertEquals(2, history.first().players.size)
            assertEquals("نیما", history.first().players.first { it.isWinner }.displayNameFa)

            repo.clearAllStats()
            assertTrue(repo.observeMatchHistory().first().isEmpty())
        } finally {
            migratedRoom.close()
        }
    }
}
