package de.pianoflow.ui.editor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.pianoflow.audio.ToneSynth
import de.pianoflow.data.Library
import de.pianoflow.domain.*
import de.pianoflow.ui.keyboard.PianoKeyboard
import de.pianoflow.ui.sheet.SheetView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private data class Snap(val notes: List<NoteEvent>, val cur: Map<Hand, Double>)
private val DURS = listOf("Ganze" to 4.0, "Halbe" to 2.0, "Viertel" to 1.0, "Achtel" to 0.5, "16tel" to 0.25)

private fun endOf(notes: List<NoteEvent>, h: Hand) = notes.filter { it.hand == h }.maxOfOrNull { it.startBeat + it.durBeats } ?: 0.0

/** Song-Editor: Noten per Tastatur eintippen (Cursor je Hand), Akkord-Modus, Pausen, Undo/Redo, Anhören, Speichern. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(songId: String, onBack: () -> Unit) {
    val existing = remember { if (songId == "new") null else Library.find(songId) }
    val id = remember { existing?.id ?: Library.newId() }
    var title by remember { mutableStateOf(existing?.title ?: "Mein Lied") }
    var composer by remember { mutableStateOf(existing?.composer ?: "") }
    var bpm by remember { mutableIntStateOf(existing?.bpm ?: 100) }
    var sig by remember { mutableStateOf(existing?.timeSig ?: "4/4") }
    var snap by remember { mutableStateOf(Snap(existing?.notes ?: emptyList(),
        mapOf(Hand.RIGHT to endOf(existing?.notes ?: emptyList(), Hand.RIGHT), Hand.LEFT to endOf(existing?.notes ?: emptyList(), Hand.LEFT)))) }
    val undo = remember { mutableStateListOf<Snap>() }
    val redo = remember { mutableStateListOf<Snap>() }
    var dur by remember { mutableDoubleStateOf(1.0) }
    var dotted by remember { mutableStateOf(false) }
    var hand by remember { mutableStateOf(Hand.RIGHT) }
    var chord by remember { mutableStateOf(false) }
    var octave by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { ToneSynth.stop() } }

    fun commit(n: Snap) { undo.add(snap); redo.clear(); snap = n; saved = false }
    val d = dur * if (dotted) 1.5 else 1.0

    fun onKey(m: Int) {
        scope.launch(Dispatchers.Default) { ToneSynth.play(ToneSynth.render(listOf(NoteEvent(m, 0.0, 1.0, hand)), 120)) }
        val c = snap.cur[hand] ?: 0.0
        val start = if (chord) snap.notes.filter { it.hand == hand }.maxOfOrNull { it.startBeat } ?: c else c
        if (snap.notes.any { it.hand == hand && it.midi == m && it.startBeat == start }) return
        commit(Snap(snap.notes + NoteEvent(m, start, d, hand), if (chord) snap.cur else snap.cur + (hand to c + d)))
    }

    val song = Song(id, title, "", composer, "Eigene", bpm, sig, "C-Dur", snap.notes,
        existing?.addedOrder ?: (System.currentTimeMillis() / 1000).toInt())

    Scaffold(topBar = {
        TopAppBar(title = { Text("Lied erstellen") }, navigationIcon = { TextButton(onClick = onBack) { Text("Zurück") } },
            actions = {
                TextButton(enabled = undo.isNotEmpty(), onClick = { redo.add(snap); snap = undo.removeLast(); saved = false }) { Text("↶") }
                TextButton(enabled = redo.isNotEmpty(), onClick = { undo.add(snap); snap = redo.removeLast(); saved = false }) { Text("↷") }
                TextButton(onClick = { Library.save(song); saved = true }) { Text(if (saved) "Gespeichert ✓" else "Speichern") }
            })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(title, { title = it; saved = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Liedname") })
                OutlinedTextField(composer, { composer = it; saved = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Komponist") })
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { bpm = (bpm - 5).coerceAtLeast(30); saved = false }) { Text("−") }
                    Text("♩=$bpm", Modifier.align(androidx.compose.ui.Alignment.CenterVertically))
                    OutlinedButton(onClick = { bpm = (bpm + 5).coerceAtMost(240); saved = false }) { Text("+") }
                    listOf("4/4", "3/4", "2/4", "6/8").forEach { FilterChip(sig == it, { sig = it; saved = false }, label = { Text(it) }) }
                }
                SheetView(song, 1.0f)
                Text("Tonart: nur C-Dur/ohne Vorzeichen (♯ nur per Taste). Pausen werden gezählt, aber noch nicht gezeichnet.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DURS.forEach { (l, v) -> FilterChip(dur == v, { dur = v }, label = { Text(l) }) }
                    FilterChip(dotted, { dotted = !dotted }, label = { Text("Punkt") })
                    FilterChip(chord, { chord = !chord }, label = { Text("Akkord") })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(hand == Hand.RIGHT, { hand = Hand.RIGHT }, label = { Text("Rechte Hand") })
                    FilterChip(hand == Hand.LEFT, { hand = Hand.LEFT }, label = { Text("Linke Hand") })
                    OutlinedButton(onClick = { commit(snap.copy(cur = snap.cur + (hand to (snap.cur[hand] ?: 0.0) + d))) }) { Text("Pause") }
                    OutlinedButton(onClick = {
                        val last = snap.notes.lastOrNull { it.hand == hand }
                        if (last != null) commit(Snap(snap.notes - last, snap.cur + (hand to last.startBeat)))
                    }) { Text("⌫ Note") }
                    OutlinedButton(onClick = { octave = (octave - 1).coerceAtLeast(-1) }) { Text("Okt −") }
                    OutlinedButton(onClick = { octave = (octave + 1).coerceAtMost(1) }) { Text("Okt +") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { scope.launch(Dispatchers.Default) { ToneSynth.play(ToneSynth.render(snap.notes, bpm)) } }) { Text("Anhören") }
                    OutlinedButton(onClick = { ToneSynth.stop() }) { Text("Stopp") }
                }
            }
            PianoKeyboard(Modifier.fillMaxWidth().height(130.dp).padding(8.dp), first = 48 + 12 * octave, last = 83 + 12 * octave, onKey = ::onKey)
        }
    }
}
