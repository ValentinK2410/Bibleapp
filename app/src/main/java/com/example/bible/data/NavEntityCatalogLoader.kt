package com.example.bible.data

import android.content.Context
import com.example.bible.data.mynotes.MyNotesStore
import kotlinx.coroutines.flow.first

/** Каталоги, по которым видно, что пункт списка уже удалён. Сбой одного не режет остальные. */
suspend fun loadNavEntityCatalog(
    context: Context,
    preferences: BiblePreferences,
): NavEntityCatalog {
    val ids = HashMap<String, Set<String>>()
    runCatching { ids["song"] = preferences.userSongs.first().map { it.id }.toSet() }
    runCatching { ids["song_playlist"] = preferences.userSongPlaylists.first().map { it.id }.toSet() }
    runCatching { ids["user_note"] = preferences.userNotes.first().map { it.id }.toSet() }
    runCatching { ids["my_note"] = MyNotesStore(context).document.first().notes.map { it.id }.toSet() }
    runCatching {
        val playlists = preferences.userMediaPlaylists.first()
        ids["media_video_playlist"] = playlists
            .filter { it.kind == UserMediaPlaylistKind.VIDEO }
            .map { it.id }
            .toSet()
        ids["media_audio_playlist"] = playlists
            .filter { it.kind == UserMediaPlaylistKind.AUDIO }
            .map { it.id }
            .toSet()
    }
    runCatching { ids["hymn"] = PesnVozrozhdeniyaCatalog.builtIn(context).map { it.id }.toSet() }
    return NavEntityCatalog(ids)
}
