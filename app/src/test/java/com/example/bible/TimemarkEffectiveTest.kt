package com.example.bible

import com.example.bible.data.TimemarkCue
import com.example.bible.data.TimemarkEffective
import com.example.bible.data.TimemarkProject
import com.example.bible.data.TimemarkStore
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TimemarkEffectiveTest {

    @get:Rule
    val tempDir = TemporaryFolder()

    private fun cue(verse: Int, timeMs: Long) = TimemarkCue(timeMs = timeMs, verseStart = verse)

    @Test
    fun greekBundle_usesGrkFileNameWhileTranslationIsPodstr() {
        assertEquals("GRK", TimemarkEffective.bundledTrackForTranslation("PODSTR"))
        assertEquals("GRK", TimemarkEffective.bundledTrackForTranslation("podstr"))
        val name = TimemarkEffective.bundledAssetFileName(
            "john",
            TimemarkEffective.bundledTrackForTranslation("PODSTR")!!,
            8,
        )
        assertEquals("align-john-GRK-08.json", name)
        val file = listOf(
            File("src/main/assets/timemark_projects/$name"),
            File("app/src/main/assets/timemark_projects/$name"),
        ).firstOrNull { it.isFile }
        check(file != null) { "Нет комплекта $name" }
        val json = JSONObject(file.readText())
        assertEquals("PODSTR", json.getString("translationCode"))
        assertTrue(json.getJSONArray("cues").length() > 1)
        assertTrue(TimemarkEffective.isBundledProjectId(json.getString("id")))
    }

    @Test
    fun mergeCues_partialEditKeepsOtherVerses() {
        val bundled = listOf(cue(1, 1000), cue(2, 2000), cue(3, 3000))
        val edited = listOf(cue(2, 2500))
        val merged = TimemarkEffective.mergeCues(bundled, edited, overlayComplete = false)
        assertEquals(listOf(1 to 1000L, 2 to 2500L, 3 to 3000L), merged.map { it.verseStart to it.timeMs })
    }

    @Test
    fun mergeCues_completeSnapshotCanDropVerse() {
        val bundled = listOf(cue(1, 1000), cue(2, 2000))
        val edited = listOf(cue(1, 1100))
        val merged = TimemarkEffective.mergeCues(bundled, edited, overlayComplete = true)
        assertEquals(listOf(1), merged.map { it.verseStart })
        assertEquals(1100L, merged.single().timeMs)
    }

    @Test
    fun cuesToPersist_unloadedSessionDoesNotDropBundledVerses() {
        val bundled = listOf(cue(1, 1000), cue(2, 2000), cue(3, 3000))
        val persisted = TimemarkEffective.cuesToPersist(
            bundled,
            edited = listOf(cue(1, 1500)),
            sessionLoadedFull = false,
        )
        assertEquals(setOf(1, 2, 3), persisted.map { it.verseStart }.toSet())
        assertEquals(1500L, persisted.first { it.verseStart == 1 }.timeMs)
    }

    @Test
    fun cuesToPersist_loadedSessionKeepsEditorList() {
        val bundled = listOf(cue(1, 1000), cue(2, 2000))
        val persisted = TimemarkEffective.cuesToPersist(
            bundled,
            edited = listOf(cue(2, 2200)),
            sessionLoadedFull = true,
        )
        assertEquals(listOf(2), persisted.map { it.verseStart })
    }

    @Test
    fun playback_partialUserProjectDoesNotHideBundledVerses() {
        val root = tempDir.newFolder("files")
        val context = FakeFilesContext(root)
        val projects = File(root, "timemark_projects").apply { mkdirs() }
        File(projects, "align-john-SYN-01.json").writeText(
            projectJson(
                id = "align-john-SYN-01",
                cues = listOf(cue(1, 1000), cue(2, 2000), cue(3, 3000)),
            ),
        )
        File(projects, "partial.json").writeText(
            projectJson(
                id = "partial-user",
                cues = listOf(cue(2, 2222)),
                updatedAt = 9_000,
            ),
        )

        val effective = TimemarkStore.findProjectMatchingNarration(
            context,
            translationCode = "SYN",
            bookId = "john",
            chapter = 1,
            narratorId = "bondarenko",
        )
        assertEquals(setOf(1, 2, 3), effective!!.cues.map { it.verseStart }.toSet())
        assertEquals(2222L, effective.cues.first { it.verseStart == 2 }.timeMs)
        assertEquals(1000L, effective.cues.first { it.verseStart == 1 }.timeMs)
    }

    @Test
    fun saveOverride_doesNotRewriteBundledFile_andResetRestoresIt() {
        val root = tempDir.newFolder("files")
        val context = FakeFilesContext(root)
        val projects = File(root, "timemark_projects").apply { mkdirs() }
        val bundledFile = File(projects, "align-acts-SYN-01.json")
        bundledFile.writeText(
            projectJson(
                id = "align-acts-SYN-01",
                bookId = "acts",
                cues = listOf(cue(1, 10), cue(2, 20), cue(3, 30)),
            ),
        )
        val before = bundledFile.readText()

        val seed = TimemarkStore.editorSeed(context, "SYN", "acts", 1, "bondarenko")
        assertEquals(listOf(1, 2, 3), seed.cues.map { it.verseStart })
        assertTrue(seed.hasBundled)

        TimemarkStore.saveChapterOverride(
            context = context,
            translationCode = "SYN",
            bookId = "acts",
            chapter = 1,
            narratorId = "bondarenko",
            title = "правка",
            audioFilePath = "/tmp/44_01.mp3",
            cues = TimemarkEffective.cuesToPersist(
                seed.bundledCues,
                edited = seed.cues.map { if (it.verseStart == 2) it.copy(timeMs = 99) else it },
                sessionLoadedFull = true,
            ),
        )
        assertEquals(before, bundledFile.readText())
        assertTrue(File(root, "timemark_overrides").listFiles().orEmpty().isNotEmpty())

        val heard = TimemarkStore.findProjectMatchingNarration(context, "SYN", "acts", 1, "bondarenko")
        assertEquals(
            mapOf(1 to 10L, 2 to 99L, 3 to 30L),
            heard!!.cues.associate { it.verseStart to it.timeMs },
        )

        val restored = TimemarkStore.resetChapterToBundled(context, "SYN", "acts", 1)
        assertEquals(listOf(10L, 20L, 30L), restored!!.cues.map { it.timeMs })
        assertEquals(before, bundledFile.readText())
        val afterReset = TimemarkStore.findProjectMatchingNarration(context, "SYN", "acts", 1, "bondarenko")
        assertEquals(listOf(10L, 20L, 30L), afterReset!!.cues.map { it.timeMs })
        assertFalse(File(root, "timemark_overrides").listFiles().orEmpty().any { it.isFile })
    }

    @Test
    fun otherNarratorOverride_doesNotReplaceBondarenkoEdit() {
        val root = tempDir.newFolder("files")
        val context = FakeFilesContext(root)
        val projects = File(root, "timemark_projects").apply { mkdirs() }
        File(projects, "align-john-SYN-01.json").writeText(
            projectJson(
                id = "align-john-SYN-01",
                cues = listOf(cue(1, 1000), cue(2, 2000)),
            ),
        )
        TimemarkStore.saveChapterOverride(
            context,
            translationCode = "SYN",
            bookId = "john",
            chapter = 1,
            narratorId = "kozlov",
            title = "козлов",
            audioFilePath = "",
            cues = listOf(cue(1, 5)),
        )
        val bondarenko = TimemarkStore.findProjectMatchingNarration(context, "SYN", "john", 1, "bondarenko")
        assertEquals(listOf(1000L, 2000L), bondarenko!!.cues.map { it.timeMs })
        val kozlov = TimemarkStore.findProjectMatchingNarration(context, "SYN", "john", 1, "kozlov")
        assertEquals(listOf(5L), kozlov!!.cues.map { it.timeMs })
    }

    private fun projectJson(
        id: String,
        bookId: String = "john",
        cues: List<TimemarkCue>,
        updatedAt: Long = 100,
    ): String {
        val project = TimemarkProject(
            id = id,
            translationCode = "SYN",
            bookId = bookId,
            chapter = 1,
            title = id,
            audioFilePath = "",
            cues = cues,
            updatedAt = updatedAt,
        )
        return JSONObject()
            .put("id", project.id)
            .put("translationCode", project.translationCode)
            .put("bookId", project.bookId)
            .put("chapter", project.chapter)
            .put("title", project.title)
            .put("audioFilePath", project.audioFilePath)
            .put("updatedAt", project.updatedAt)
            .put(
                "cues",
                org.json.JSONArray().apply {
                    project.cues.forEach { cue ->
                        put(
                            JSONObject()
                                .put("timeMs", cue.timeMs)
                                .put("verseStart", cue.verseStart)
                                .put("attachments", org.json.JSONArray()),
                        )
                    }
                },
            )
            .toString()
    }

    private class FakeFilesContext(private val filesRoot: File) : android.content.ContextWrapper(null) {
        override fun getApplicationContext(): android.content.Context = this
        override fun getFilesDir(): File = filesRoot
    }
}
