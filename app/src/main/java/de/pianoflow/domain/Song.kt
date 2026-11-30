package de.pianoflow.domain

enum class Hand { RIGHT, LEFT }
enum class Difficulty(val label: String) { EASY("Leicht"), MEDIUM("Mittel"), HARD("Schwer") }

/** Zeiten in Vierteln (Beats). midi: 60 = C4. */
data class NoteEvent(val midi: Int, val startBeat: Double, val durBeats: Double, val hand: Hand)

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val composer: String,
    val genre: String,
    val bpm: Int,
    val timeSig: String,
    val key: String,
    val notes: List<NoteEvent>,
    val addedOrder: Int,
    val note: String = "",
) {
    val difficulty: Difficulty by lazy { DifficultyCalculator.rate(this) }
}
