package de.pianoflow.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.pianoflow.data.Library
import de.pianoflow.data.isCustom
import de.pianoflow.domain.*

enum class SortBy(val label: String) { ALPHA("Alphabetisch"), ARTIST("Künstler"), GENRE("Genre"), EASY_FIRST("Leicht → Schwer"), HARD_FIRST("Schwer → Leicht"), NEWEST("Neu hinzugefügt") }

/** filter: ALL, EASY, MEDIUM, HARD, FAV, NEW */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(title: String, filter: String, onBack: () -> Unit, onOpenSong: (Song) -> Unit, onEditSong: (Song) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(if (filter == "NEW") SortBy.NEWEST else SortBy.ALPHA) }
    val allSongs by Library.songs.collectAsState()
    val favSet by Library.favorites.collectAsState()

    val songs = allSongs
        .filter {
            when (filter) {
                "EASY" -> it.difficulty == Difficulty.EASY
                "MEDIUM" -> it.difficulty == Difficulty.MEDIUM
                "HARD" -> it.difficulty == Difficulty.HARD
                "FAV" -> it.id in favSet
                else -> true
            }
        }
        .filter { s -> query.isBlank() || listOf(s.title, s.artist, s.composer, s.genre).any { it.contains(query, ignoreCase = true) } }
        .let { list ->
            when (sort) {
                SortBy.ALPHA -> list.sortedBy { it.title.lowercase() }
                SortBy.ARTIST -> list.sortedBy { it.artist.lowercase() }
                SortBy.GENRE -> list.sortedBy { it.genre.lowercase() }
                SortBy.EASY_FIRST -> list.sortedBy { DifficultyCalculator.score(it) }
                SortBy.HARD_FIRST -> list.sortedByDescending { DifficultyCalculator.score(it) }
                SortBy.NEWEST -> list.sortedByDescending { it.addedOrder }
            }
        }

    Scaffold(topBar = {
        TopAppBar(title = { Text(title) }, navigationIcon = { TextButton(onClick = onBack) { Text("Zurück") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Suche: Titel, Künstler, Komponist, Genre") })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortBy.values().forEach { FilterChip(sort == it, { sort = it }, label = { Text(it.label) }) }
            }
            if (songs.isEmpty()) Text("Keine Lieder gefunden.", color = MaterialTheme.colorScheme.secondary)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(songs, key = { it.id }) { s ->
                    Card(Modifier.fillMaxWidth().clickable { onOpenSong(s) }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.title, style = MaterialTheme.typography.titleMedium)
                                Text("${s.composer} · ${s.genre} · ${s.difficulty.label}", style = MaterialTheme.typography.bodySmall)
                                if (s.note.isNotEmpty()) Text(s.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            if (s.isCustom) {
                                TextButton(onClick = { onEditSong(s) }) { Text("Bearb.") }
                                TextButton(onClick = { Library.duplicate(s.id) }) { Text("Dupl.") }
                                TextButton(onClick = { Library.delete(s.id) }) { Text("Lösch.") }
                            }
                            TextButton(onClick = { Library.toggleFavorite(s.id) }) { Text(if (s.id in favSet) "★" else "☆") }
                        }
                    }
                }
            }
        }
    }
}
