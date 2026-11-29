package com.example.bible.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object StudyDbMigrations {

    /** Только добавление таблиц языкового изучения; Strong's и материалы «Изучение» сохраняются. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `lang_vocab_words` (
                  `wordKey` TEXT NOT NULL,
                  `langCode` TEXT NOT NULL,
                  `sourceStableId` TEXT NOT NULL,
                  `lemma` TEXT NOT NULL,
                  `display` TEXT NOT NULL,
                  `glossRu` TEXT NOT NULL,
                  `ipa` TEXT,
                  `pos` TEXT,
                  `frequencyRank` INTEGER,
                  `exampleL2` TEXT,
                  `exampleRu` TEXT,
                  `mnemonicHint` TEXT,
                  `morphologyNotes` TEXT,
                  `packVersion` TEXT NOT NULL,
                  PRIMARY KEY(`wordKey`)
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_lang_vocab_words_langCode` ON `lang_vocab_words` (`langCode`)")
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_lang_vocab_words_langCode_sourceStableId` " +
                    "ON `lang_vocab_words` (`langCode`, `sourceStableId`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `lang_srs_cards` (
                  `wordKey` TEXT NOT NULL,
                  `easeFactor` REAL NOT NULL,
                  `intervalDays` INTEGER NOT NULL,
                  `repetitions` INTEGER NOT NULL,
                  `nextReviewAtEpochMs` INTEGER NOT NULL,
                  `lastReviewAtEpochMs` INTEGER,
                  `userNote` TEXT,
                  PRIMARY KEY(`wordKey`),
                  FOREIGN KEY(`wordKey`) REFERENCES `lang_vocab_words`(`wordKey`) ON UPDATE NO ACTION ON DELETE CASCADE 
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_lang_srs_cards_wordKey` ON `lang_srs_cards` (`wordKey`)")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `ai_chats` (
                  `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  `title` TEXT NOT NULL,
                  `createdAtMs` INTEGER NOT NULL,
                  `updatedAtMs` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                  `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  `chatId` INTEGER NOT NULL,
                  `role` TEXT NOT NULL,
                  `content` TEXT NOT NULL,
                  `createdAtMs` INTEGER NOT NULL,
                  FOREIGN KEY(`chatId`) REFERENCES `ai_chats`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_chatId` ON `ai_chat_messages` (`chatId`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_createdAtMs` ON `ai_chat_messages` (`createdAtMs`)",
            )
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `microblog_posts` (
                  `id` TEXT NOT NULL,
                  `body` TEXT NOT NULL,
                  `spansJson` TEXT NOT NULL,
                  `imagesJson` TEXT NOT NULL,
                  `createdAtMs` INTEGER NOT NULL,
                  `updatedAtMs` INTEGER NOT NULL,
                  PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `microblog_posts` ADD COLUMN `title` TEXT NOT NULL DEFAULT ''")
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `ai_chats` ADD COLUMN `provider` TEXT NOT NULL DEFAULT 'deepseek'",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_ai_chats_provider` ON `ai_chats` (`provider`)",
            )
        }
    }

    /**
     * Версия 6, созданная Room с нуля, не пишет SQL DEFAULT, хотя миграции 4→5 и 5→6 его ставят.
     * Проверка схемы после такого расхождения вместе с fallbackToDestructiveMigration стирала
     * чаты, микроблог и карточки изучения. Здесь таблицы собираются заново с теми же строками
     * и с DEFAULT, которого ждёт текущая схема. Сообщения переносятся до удаления чатов,
     * чтобы внешний ключ не оборвал миграцию.
     */
    internal val STUDY_USER_TABLES_NORMALIZE_SQL = listOf(
        """
        CREATE TABLE IF NOT EXISTS `microblog_posts_new` (
          `id` TEXT NOT NULL,
          `title` TEXT NOT NULL DEFAULT '',
          `body` TEXT NOT NULL,
          `spansJson` TEXT NOT NULL,
          `imagesJson` TEXT NOT NULL,
          `createdAtMs` INTEGER NOT NULL,
          `updatedAtMs` INTEGER NOT NULL,
          PRIMARY KEY(`id`)
        )
        """.trimIndent(),
        """
        INSERT INTO `microblog_posts_new` (
          `id`, `title`, `body`, `spansJson`, `imagesJson`, `createdAtMs`, `updatedAtMs`
        )
        SELECT `id`, `title`, `body`, `spansJson`, `imagesJson`, `createdAtMs`, `updatedAtMs`
        FROM `microblog_posts`
        """.trimIndent(),
        "DROP TABLE `microblog_posts`",
        "ALTER TABLE `microblog_posts_new` RENAME TO `microblog_posts`",
        "ALTER TABLE `ai_chat_messages` RENAME TO `ai_chat_messages_old`",
        "ALTER TABLE `ai_chats` RENAME TO `ai_chats_old`",
        """
        CREATE TABLE IF NOT EXISTS `ai_chats` (
          `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
          `title` TEXT NOT NULL,
          `createdAtMs` INTEGER NOT NULL,
          `updatedAtMs` INTEGER NOT NULL,
          `provider` TEXT NOT NULL DEFAULT 'deepseek'
        )
        """.trimIndent(),
        """
        INSERT INTO `ai_chats` (`id`, `title`, `createdAtMs`, `updatedAtMs`, `provider`)
        SELECT `id`, `title`, `createdAtMs`, `updatedAtMs`, `provider` FROM `ai_chats_old`
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
          `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
          `chatId` INTEGER NOT NULL,
          `role` TEXT NOT NULL,
          `content` TEXT NOT NULL,
          `createdAtMs` INTEGER NOT NULL,
          FOREIGN KEY(`chatId`) REFERENCES `ai_chats`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
        """
        INSERT INTO `ai_chat_messages` (`id`, `chatId`, `role`, `content`, `createdAtMs`)
        SELECT `id`, `chatId`, `role`, `content`, `createdAtMs` FROM `ai_chat_messages_old`
        """.trimIndent(),
        "DROP TABLE `ai_chat_messages_old`",
        "DROP TABLE `ai_chats_old`",
        "CREATE INDEX IF NOT EXISTS `index_ai_chats_provider` ON `ai_chats` (`provider`)",
        "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_chatId` ON `ai_chat_messages` (`chatId`)",
        "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_createdAtMs` ON `ai_chat_messages` (`createdAtMs`)",
    )

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            STUDY_USER_TABLES_NORMALIZE_SQL.forEach { db.execSQL(it) }
        }
    }
}
