package com.example.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * رجیستری مرکزی مهاجرت‌های صریح پایگاه‌داده «جمع‌بازی».
 *
 * اصول غیرقابل‌نقض:
 * - استفاده از `fallbackToDestructiveMigration()` به‌طور کامل ممنوع است.
 * - برای هر افزایش نسخه طرح، یک آبجکت `Migration` صریح، فایل طرح صادرشده در `app/schemas/`
 *   و آزمون مهاجرت کامل به این مجموعه افزوده می‌شود.
 */
object JamBaziDatabaseMigrations {
    const val CURRENT_SCHEMA_VERSION: Int = 2

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `party_match_history` (
                    `match_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `match_key` TEXT NOT NULL,
                    `room_id` TEXT NOT NULL,
                    `game_id` TEXT NOT NULL,
                    `game_title_fa` TEXT NOT NULL,
                    `finished_at_epoch_ms` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX IF NOT EXISTS `index_party_match_history_match_key`
                ON `party_match_history` (`match_key`)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `index_party_match_history_finished_at_epoch_ms`
                ON `party_match_history` (`finished_at_epoch_ms`)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `party_match_player_scores` (
                    `match_id` INTEGER NOT NULL,
                    `player_id` TEXT NOT NULL,
                    `display_name_fa` TEXT NOT NULL,
                    `avatar_token` TEXT NOT NULL,
                    `total_score` INTEGER NOT NULL,
                    `rank` INTEGER NOT NULL,
                    `is_winner` INTEGER NOT NULL,
                    PRIMARY KEY(`match_id`, `player_id`),
                    FOREIGN KEY(`match_id`) REFERENCES `party_match_history`(`match_id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS `index_party_match_player_scores_match_id`
                ON `party_match_player_scores` (`match_id`)
                """.trimIndent()
            )
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
