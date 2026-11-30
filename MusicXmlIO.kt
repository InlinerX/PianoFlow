package de.pianoflow.io

import android.util.Xml
import de.pianoflow.domain.*
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import kotlin.math.*

/** MusicXML (unkomprimiert, score-partwise). Schreiben: 1 Part, 2 Systeme. Lesen: Noten, Akkorde, Pausen, Backup/Forward, Bindebögen, Tempo, Taktart. */
object MusicXmlIO {
    private val STEP = arrayOf("C", "C", "D", "D", "E", "F", "F", "G", "G", "A", "A", "B")
    private val ALTER = intArrayOf(0, 1, 0, 1, 0, 0, 1, 0, 1, 0, 1, 0)
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    fun write(s: Song): String {
        val div = 4
        val sg = s.timeSig.split("/"); val num = sg.getOrNull(0)?.toIntOrNull() ?: 4; val den = sg.getOrNull(1)?.toIntOrNull() ?: 4
        val mBeats = num * 4.0 / den; val mDiv = (mBeats * div).roundToInt()
        val total = s.notes.maxOfOrNull { it.startBeat + it.durBeats } ?: mBeats
        val mc = ceil(total / mBeats - 1e-9).toInt().coerceAtLeast(1)
        fun qd(x: Double) = (x * div).roundToInt()
        val b = StringBuilder()
        b.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<score-partwise version=\"3.1\">\n")
        b.append("<work><work-title>${esc(s.title)}</work-title></work>\n<identification><creator type=\"composer\">${esc(s.composer)}</creator></identification>\n")
        b.append("<part-list><score-part id=\"P1\"><part-name>Klavier</part-name></score-part></part-list>\n<part id=\"P1\">\n")
        for (m in 0 until mc) {
            b.append("<measure number=\"${m + 1}\">")
            if (m == 0) {
                b.append("<attributes><divisions>$div</divisions><key><fifths>0</fifths></key><time><beats>$num</beats><beat-type>$den</beat-type></time><staves>2</staves>")
                b.append("<clef number=\"1\"><sign>G</sign><line>2</line></clef><clef number=\"2\"><sign>F</sign><line>4</line></clef></attributes>")
                b.append("<direction placement=\"above\"><direction-type><metronome><beat-unit>quarter</beat-unit><per-minute>${s.bpm}</per-minute></metronome></direction-type><sound tempo=\"${s.bpm}\"/></direction>")
            }
            for (hand in listOf(Hand.RIGHT, Hand.LEFT)) {
                val staff = if (hand == Hand.RIGHT) 1 else 2
                if (hand == Hand.LEFT) b.append("<backup><duration>$mDiv</duration></backup>")
                fun rest(d: Int) = b.append("<note><rest/><duration>$d</duration><voice>$staff</voice><staff>$staff</staff></note>")
                val groups = s.notes.filter { it.hand == hand && floor(it.startBeat / mBeats + 1e-9).toInt() == m }
                    .groupBy { qd(it.startBeat - m * mBeats) }.toSortedMap()
                var t = 0
                for ((st, g) in groups) {
                    val start = max(st, t); if (start >= mDiv) continue
                    if (start > t) rest(start - t)
                    val dd = min(g.minOf { qd(it.durBeats) }.coerceAtLeast(1), mDiv - start)
                    g.sortedBy { it.midi }.forEachIndexed { i, n ->
                        b.append("<note>").append(if (i > 0) "<chord/>" else "")
                        b.append("<pitch><step>${STEP[n.midi % 12]}</step>")
                        if (ALTER[n.midi % 12] != 0) b.append("<alter>1</alter>")
                        b.append("<octave>${n.midi / 12 - 1}</octave></pitch><duration>$dd</duration><voice>$staff</voice><staff>$staff</staff></note>")
                    }
                    t = start + dd
                }
                if (t < mDiv) rest(mDiv - t)
            }
            b.append("</measure>\n")
        }
        b.append("</part>\n</score-partwise>\n")
        return b.toString()
    }

    fun read(input: InputStream, id: String, added: Int): Song? = runCatching {
        val p = Xml.newPullParser(); p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false); p.setInput(input, null)
        var divisions = 1; var beats = 4; var beatType = 4; var bpm = 100; var tempoSet = false
        var title = ""; var composer = ""; var creatorComposer = false
        var partIdx = -1; var pos = 0; var maxPos = 0; var measureStart = 0; var lastStart = 0
        var step = ""; var alter = 0; var octave = 4; var staff = 1; var dur = 0; var lastDur = 0
        var isChord = false; var isRest = false; var isGrace = false; var tieStop = false
        val notes = ArrayList<NoteEvent>()
        var text = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> {
                    when (p.name) {
                        "part" -> { partIdx++; measureStart = 0; pos = 0; maxPos = 0 }
                        "measure" -> { pos = 0; maxPos = 0 }
                        "note" -> { step = ""; alter = 0; octave = 4; staff = 1; dur = 0; isChord = false; isRest = false; isGrace = false; tieStop = false }
                        "tie" -> if (p.getAttributeValue(null, "type") == "stop") tieStop = true
                        "sound" -> if (!tempoSet) p.getAttributeValue(null, "tempo")?.toDoubleOrNull()?.let { bpm = it.toInt(); tempoSet = true }
                        "creator" -> creatorComposer = p.getAttributeValue(null, "type") == "composer"
                        "rest" -> isRest = true
                        "chord" -> isChord = true
                        "grace" -> isGrace = true
                    }
                    text = ""
                }
                XmlPullParser.TEXT -> text += p.text
                XmlPullParser.END_TAG -> {
                    val t = text.trim()
                    when (p.name) {
                        "divisions" -> divisions = t.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        "beats" -> beats = t.toIntOrNull() ?: 4
                        "beat-type" -> beatType = t.toIntOrNull() ?: 4
                        "step" -> step = t
                        "alter" -> alter = t.toDoubleOrNull()?.roundToInt() ?: 0
                        "octave" -> octave = t.toIntOrNull() ?: 4
                        "staff" -> staff = t.toIntOrNull() ?: 1
                        "duration" -> { dur = t.toIntOrNull() ?: 0; lastDur = dur }
                        "work-title" -> if (title.isEmpty()) title = t
                        "creator" -> if (creatorComposer && composer.isEmpty()) composer = t
                        "backup" -> pos -= lastDur
                        "forward" -> { pos += lastDur; maxPos = max(maxPos, pos) }
                        "note" -> if (!isGrace) {
                            val start = if (isChord) lastStart else pos
                            if (!isChord) { lastStart = pos; pos += dur; maxPos = max(maxPos, pos) }
                            val base = when (step) { "C" -> 0; "D" -> 2; "E" -> 4; "F" -> 5; "G" -> 7; "A" -> 9; "B" -> 11; else -> -1 }
                            if (!isRest && base >= 0) {
                                val midi = 12 * (octave + 1) + base + alter
                                val hand = if (staff == 2 || partIdx >= 1) Hand.LEFT else Hand.RIGHT
                                val s0 = (measureStart + start).toDouble() / divisions; val d0 = dur.toDouble() / divisions
                                val prev = if (tieStop) notes.indexOfLast { it.midi == midi && it.hand == hand && abs(it.startBeat + it.durBeats - s0) < 1e-6 } else -1
                                if (prev >= 0) notes[prev] = notes[prev].copy(durBeats = notes[prev].durBeats + d0)
                                else notes += NoteEvent(midi, s0, d0, hand)
                            }
                        }
                        "measure" -> measureStart += maxPos
                    }
                    text = ""
                }
            }
            ev = p.next()
        }
        if (notes.isEmpty() || notes.size > 20000) return null
        Song(id, title.ifBlank { "Importiertes Lied" }, "", composer, "Importiert", bpm.coerceIn(30, 300), "$beats/$beatType", "C-Dur",
            notes.sortedBy { it.startBeat }, added, "MusicXML-Import")
    }.getOrNull()
}
