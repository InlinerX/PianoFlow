package de.pianoflow.ui.song
import de.pianoflow.data.DisplayMode
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import de.pianoflow.audio.ToneSynth
import de.pianoflow.io.MidiIO
import de.pianoflow.io.MusicXmlIO
import de.pianoflow.data.*
import de.pianoflow.domain.*
import de.pianoflow.ui.keyboard.PianoKeyboard
import de.pianoflow.ui.sheet.SheetView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** MODUS A: normales Notenblatt. Hier gibt es bewusst KEINE Mikrofonerkennung und KEINE blaue Markierung. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongScreen(song: Song, settings: AppSettings, onBack: () -> Unit) {
    var scale by remember { mutableFloatStateOf(settings.noteScale) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val safeName = song.title.replace(Regex("[^A-Za-z0-9ÄÖÜäöüß _-]"), "_")
    val midiOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/midi")) { uri ->
        uri?.let { u -> ctx.contentResolver.openOutputStream(u)?.use { it.write(MidiIO.write(song)) } }
    }
    val xmlOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/xml")) { uri ->
        uri?.let { u -> ctx.contentResolver.openOutputStream(u)?.use { it.write(MusicXmlIO.write(song).toByteArray()) } }
    }
    DisposableEffect(Unit) { onDispose { ToneSynth.stop() } }

    Scaffold(topBar = {
        TopAppBar(title = { Text(song.title) }, navigationIcon = { TextButton(onClick = onBack) { Text("Zurück") } },
            actions = {
                TextButton(onClick = { scale = (scale - 0.15f).coerceAtLeast(0.6f) }) { Text("A−") }
                TextButton(onClick = { scale = (scale + 0.15f).coerceAtMost(2.0f) }) { Text("A+") }
            })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch(Dispatchers.Default) { ToneSynth.play(ToneSynth.render(song.notes, song.bpm)) } }) { Text("Anhören") }
                OutlinedButton(onClick = { ToneSynth.stop() }) { Text("Stopp") }
                OutlinedButton(onClick = {}, enabled = false) { Text("Lernmodus (folgt)") }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { midiOut.launch("$safeName.mid") }) { Text("Export MIDI") }
                OutlinedButton(onClick = { xmlOut.launch("$safeName.musicxml") }) { Text("Export MusicXML") }
            }
            Text("${song.composer} · ${song.key} · ${song.timeSig} · ♩=${song.bpm}",
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall)
            val tap: (Int) -> Unit = { m -> scope.launch(Dispatchers.Default) {
                ToneSynth.play(ToneSynth.render(listOf(NoteEvent(m, 0.0, 1.0, Hand.RIGHT)), 120)) } }
            when (settings.displayMode) {
                DisplayMode.SHEET -> Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { SheetView(song, scale) }
                DisplayMode.KEYS -> PianoKeyboard(Modifier.fillMaxWidth().weight(1f).padding(8.dp), onKey = tap)
                DisplayMode.COMBINED -> {
                    Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { SheetView(song, scale) }
                    PianoKeyboard(Modifier.fillMaxWidth().height(140.dp).padding(8.dp), onKey = tap)
                }
            }
        }
    }
}
