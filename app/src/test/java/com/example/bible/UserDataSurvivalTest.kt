package com.example.bible

import com.example.bible.data.AppUsageEvents
import com.example.bible.data.HistoryEntry
import com.example.bible.data.ReadingTraceEntry
import com.example.bible.data.StoredJson
import com.example.bible.data.UserMediaPlaylist
import com.example.bible.data.UserNote
import com.example.bible.data.db.BIBLE_VERSES_NORMALIZE_SQL
import com.example.bible.data.db.StudyDbMigrations
import com.example.bible.data.housecare.HouseCareData
import com.example.bible.data.mynotes.MyNotesDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.sql.DriverManager

class UserDataSurvivalTest {
    @Test
    fun readingHistoryKeepsLegacyRowsAndSkipsBrokenOnes() {
        val json = """
            [
              {"t":"syn","b":"john","n":"Ин","c":3,"v":16,"ts":10,"ds":4},
              "битая-запись",
              {"translation":"rst","bookId":"gen","bookName":"Быт","chapter":"1","verse":"2","timestamp":"5","dwellSeconds":"9","tools":"словарь"}
            ]
        """.trimIndent()
        val rows = HistoryEntry.parseListResult(json)
        assertEquals(2, rows?.size)
        assertEquals("john", rows!![0].bookId)
        assertEquals(4, rows[0].dwellSeconds)
        assertEquals("gen", rows[1].bookId)
        assertEquals(1, rows[1].chapter)
        assertEquals(2, rows[1].verse)
        assertEquals(9, rows[1].dwellSeconds)
        assertEquals("словарь", rows[1].toolsUsed)
        assertNull(HistoryEntry.parseListResult("{это не массив"))
        assertTrue(HistoryEntry.parseList("[]").isEmpty())
        assertTrue(HistoryEntry.parseList("").isEmpty())
    }

    @Test
    fun readingTraceAndUsageEventsSurviveMixedFormats() {
        val trace = """
            [{"ts":"100","t":"syn","b":"mrk","c":"2","v":"3","d":"8"}, {"oops":true}]
        """.trimIndent()
        val traces = ReadingTraceEntry.parseListResult(trace)
        assertEquals(1, traces?.size)
        assertEquals(2, traces!![0].chapter)
        assertEquals(8, traces[0].dwellSeconds)
        assertNull(ReadingTraceEntry.parseListResult("["))

        val events = """
            [{"t":"read","s":"reading","ts":3,"d":"a"}, {"type":"open","sectionId":"habits","timestamp":4}, false]
        """.trimIndent()
        val parsed = AppUsageEvents.parseResult(events)
        assertEquals(listOf("read", "open"), parsed?.map { it.type })
        assertEquals("habits", parsed!![1].sectionId)
        assertNull(AppUsageEvents.parseResult("{events:"))
        assertTrue(StoredJson.hasPayload("""[{"t":"read"}]"""))
        assertTrue(!StoredJson.hasPayload("[]"))
    }

    @Test
    fun habitsNotesAndPlaylistsDoNotCollapseOnOneBadItem() {
        val house = """
            {"habits":[{"id":"h","placeId":"p","name":"Чай","doneDates":["2026-01-01", 1]}],
             "zones":[{"floorId":"f","dayOfWeek":1,"name":"Кухня"}, "oops"]}
        """.trimIndent()
        val data = HouseCareData.parseResult(house)
        assertEquals("Чай", data?.habits?.single()?.name)
        assertTrue(data!!.habits.single().doneDates.contains("2026-01-01"))
        assertEquals("Кухня", data.zones.single().name)
        assertTrue(data.zones.single().date.isNotBlank())
        assertNull(HouseCareData.parseResult("{"))

        val notes = """[{"id":"n","title":"Мысль","body":"текст","spans":[{"s":0,"e":2},{"no":1}]}]"""
        val note = UserNote.parseListResult(notes)?.single()
        assertEquals("Мысль", note?.title)
        assertEquals(1, note?.spans?.size)
        assertNull(UserNote.parseListResult("не json"))

        val playlists = """[{"id":"p","name":"Утро","kind":"audio","items":["a", 2, "b"]}]"""
        assertEquals(listOf("a", "2", "b"), UserMediaPlaylist.parseListResult(playlists)?.single()?.itemIds)
        assertNull(UserMediaPlaylist.parseListResult("<<<"))

        val notebook = """{"version":1,"notes":[{"id":"ok","title":"A"},{"title":"без id"},"x"],"sort":"manual"}"""
        assertEquals(listOf("ok"), MyNotesDocument.parseResult(notebook)?.notes?.map { it.id })
        assertNull(MyNotesDocument.parseResult("<<<"))
    }

    @Test
    fun roomMigrationsKeepVersesChatsAndPosts() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { db ->
            val sql = db.createStatement()
            sql.execute("PRAGMA foreign_keys=ON")
            sql.execute(
                """
                CREATE TABLE bible_verses (
                  translationCode TEXT NOT NULL,
                  bookId TEXT NOT NULL,
                  chapterNumber INTEGER NOT NULL,
                  verseNumber INTEGER NOT NULL,
                  text TEXT NOT NULL,
                  imageUrl TEXT,
                  searchNorm TEXT NOT NULL,
                  PRIMARY KEY(translationCode, bookId, chapterNumber, verseNumber)
                )
                """.trimIndent(),
            )
            sql.execute(
                "INSERT INTO bible_verses VALUES ('syn','john',3,16,'Ибо так возлюбил',NULL,'иго так')",
            )
            db.autoCommit = false
            BIBLE_VERSES_NORMALIZE_SQL.forEach { sql.execute(it) }
            db.commit()
            db.autoCommit = true
            sql.executeQuery("SELECT text, searchNorm FROM bible_verses").use { verse ->
                assertTrue(verse.next())
                assertEquals("Ибо так возлюбил", verse.getString(1))
                assertEquals("иго так", verse.getString(2))
            }
            assertEquals("''", defaultOf(sql, "bible_verses", "searchNorm"))

            sql.execute(
                """
                CREATE TABLE microblog_posts (
                  id TEXT NOT NULL PRIMARY KEY,
                  title TEXT NOT NULL,
                  body TEXT NOT NULL,
                  spansJson TEXT NOT NULL,
                  imagesJson TEXT NOT NULL,
                  createdAtMs INTEGER NOT NULL,
                  updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sql.execute(
                "INSERT INTO microblog_posts VALUES ('m','Заметка','тело','[]','[]',1,2)",
            )
            sql.execute(
                """
                CREATE TABLE ai_chats (
                  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  title TEXT NOT NULL,
                  createdAtMs INTEGER NOT NULL,
                  updatedAtMs INTEGER NOT NULL,
                  provider TEXT NOT NULL
                )
                """.trimIndent(),
            )
            sql.execute("INSERT INTO ai_chats VALUES (7,'Разговор',10,11,'gigachat')")
            sql.execute(
                """
                CREATE TABLE ai_chat_messages (
                  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  chatId INTEGER NOT NULL,
                  role TEXT NOT NULL,
                  content TEXT NOT NULL,
                  createdAtMs INTEGER NOT NULL,
                  FOREIGN KEY(chatId) REFERENCES ai_chats(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            sql.execute("INSERT INTO ai_chat_messages VALUES (3,7,'user','Привет',12)")
            db.autoCommit = false
            StudyDbMigrations.STUDY_USER_TABLES_NORMALIZE_SQL.forEach { sql.execute(it) }
            db.commit()
            sql.executeQuery("SELECT title, body FROM microblog_posts").use { post ->
                assertTrue(post.next())
                assertEquals("Заметка", post.getString(1))
                assertEquals("тело", post.getString(2))
            }
            sql.executeQuery("SELECT title, provider FROM ai_chats").use { chat ->
                assertTrue(chat.next())
                assertEquals("Разговор", chat.getString(1))
                assertEquals("gigachat", chat.getString(2))
            }
            sql.executeQuery("SELECT content, chatId FROM ai_chat_messages").use { message ->
                assertTrue(message.next())
                assertEquals("Привет", message.getString(1))
                assertEquals(7, message.getInt(2))
            }
            assertEquals("''", defaultOf(sql, "microblog_posts", "title"))
            assertEquals("'deepseek'", defaultOf(sql, "ai_chats", "provider"))
        }
    }

    private fun defaultOf(sql: java.sql.Statement, table: String, column: String): String? {
        sql.executeQuery("PRAGMA table_info(`$table`)").use { info ->
            while (info.next()) {
                if (info.getString("name") == column) return info.getString("dflt_value")
            }
        }
        return null
    }
}
