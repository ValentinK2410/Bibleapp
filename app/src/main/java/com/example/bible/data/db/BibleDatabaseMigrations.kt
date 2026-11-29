package com.example.bible.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE bible_verses ADD COLUMN searchNorm TEXT NOT NULL DEFAULT ''")
        // FTS5 отключён: на части устройств SQLite без модуля fts5.
        // Раньше здесь создавалась bible_verses_fts — см. MIGRATION_2_3.
    }
}

/** Удаление виртуальной таблицы FTS5 (если была) — быстрый поиск только через searchNorm + LIKE. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS bible_verses_fts")
    }
}

/**
 * Базы, созданные Room на версии 3, хранят searchNorm без SQL-значения по умолчанию.
 * Схема теперь ждёт DEFAULT ''. Пересборка таблицы копирует текст стихов как есть.
 */
internal val BIBLE_VERSES_NORMALIZE_SQL = listOf(
    """
    CREATE TABLE IF NOT EXISTS `bible_verses_new` (
      `translationCode` TEXT NOT NULL,
      `bookId` TEXT NOT NULL,
      `chapterNumber` INTEGER NOT NULL,
      `verseNumber` INTEGER NOT NULL,
      `text` TEXT NOT NULL,
      `imageUrl` TEXT,
      `searchNorm` TEXT NOT NULL DEFAULT '',
      PRIMARY KEY(`translationCode`, `bookId`, `chapterNumber`, `verseNumber`)
    )
    """.trimIndent(),
    """
    INSERT INTO `bible_verses_new` (
      `translationCode`, `bookId`, `chapterNumber`, `verseNumber`, `text`, `imageUrl`, `searchNorm`
    )
    SELECT `translationCode`, `bookId`, `chapterNumber`, `verseNumber`, `text`, `imageUrl`, `searchNorm`
    FROM `bible_verses`
    """.trimIndent(),
    "DROP TABLE `bible_verses`",
    "ALTER TABLE `bible_verses_new` RENAME TO `bible_verses`",
    "CREATE INDEX IF NOT EXISTS `index_bible_verses_translationCode_bookId` ON `bible_verses` (`translationCode`, `bookId`)",
)

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        BIBLE_VERSES_NORMALIZE_SQL.forEach { db.execSQL(it) }
    }
}
