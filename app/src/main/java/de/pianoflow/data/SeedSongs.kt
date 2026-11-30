package de.pianoflow.data

import de.pianoflow.domain.*

/** Gemeinfreie Melodien (vereinfachte Fassungen) als Start-Bibliothek. Mehr kommt per Import / Phase 4. */
object SeedSongs {
    private fun melody(pairs: List<Pair<Int, Double>>, hand: Hand, start: Double = 0.0): List<NoteEvent> {
        var t = start
        return pairs.map { (m, d) -> NoteEvent(m, t, d, hand).also { t += d } }
    }
    private fun bass(root: List<Int>, beatsEach: Double) =
        root.mapIndexed { i, m -> NoteEvent(m, i * beatsEach, beatsEach, Hand.LEFT) }

    val all: List<Song> = listOf(
        Song("ode", "Ode an die Freude", "Ludwig van Beethoven", "Ludwig van Beethoven", "Klassik", 100, "4/4", "C-Dur",
            melody(listOf(64 to 1.0, 64 to 1.0, 65 to 1.0, 67 to 1.0, 67 to 1.0, 65 to 1.0, 64 to 1.0, 62 to 1.0,
                60 to 1.0, 60 to 1.0, 62 to 1.0, 64 to 1.0, 64 to 1.5, 62 to 0.5, 62 to 2.0), Hand.RIGHT) +
                bass(listOf(48, 55, 48, 55), 4.0), 1, "Vereinfacht"),
        Song("entchen", "Alle meine Entchen", "Volkslied", "Traditionell", "Kinderlieder", 90, "4/4", "C-Dur",
            melody(listOf(60 to 1.0, 62 to 1.0, 64 to 1.0, 65 to 1.0, 67 to 2.0, 67 to 2.0,
                69 to 1.0, 69 to 1.0, 69 to 1.0, 69 to 1.0, 67 to 4.0), Hand.RIGHT), 2),
        Song("jingle", "Jingle Bells (Refrain)", "James Lord Pierpont", "James Lord Pierpont", "Weihnachtslieder", 120, "4/4", "C-Dur",
            melody(listOf(64 to 1.0, 64 to 1.0, 64 to 2.0, 64 to 1.0, 64 to 1.0, 64 to 2.0,
                64 to 1.0, 67 to 1.0, 60 to 1.5, 62 to 0.5, 64 to 4.0), Hand.RIGHT), 3),
        Song("elise", "Für Elise (Anfang)", "Ludwig van Beethoven", "Ludwig van Beethoven", "Klassik", 72, "3/8", "a-Moll",
            melody(listOf(76 to 0.5, 75 to 0.5, 76 to 0.5, 75 to 0.5, 76 to 0.5, 71 to 0.5, 74 to 0.5, 72 to 0.5, 69 to 1.5), Hand.RIGHT) +
                melody(listOf(45 to 0.5, 52 to 0.5, 57 to 0.5), Hand.LEFT, 4.5), 4, "Nur Themenanfang, vereinfacht"),
    )
}
