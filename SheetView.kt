package de.pianoflow.ui.sheet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import de.pianoflow.domain.*
import kotlin.math.*

private val DIA = intArrayOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)
private val BLACK = setOf(1, 3, 6, 8, 10)
private fun diatonic(midi: Int) = (midi / 12 - 1) * 7 + DIA[midi % 12]

fun measureBeats(sig: String): Double {
    val p = sig.split("/")
    return (p.getOrNull(0)?.toDoubleOrNull() ?: 4.0) * 4.0 / (p.getOrNull(1)?.toDoubleOrNull() ?: 4.0)
}

/**
 * Klassisches Notenblatt: schwarz auf weiß, Violin- und Bassystem, Taktstriche.
 * `highlighted` ist für den späteren Lernmodus vorbereitet (blau); im Normalmodus immer leer.
 * Bekannte Lücken: Pausen, Vorzeichen-Logik der Tonart (nur ♯ pro Note), Bindebögen, Liedtext, echte Notenschlüssel-Glyphen.
 */
@Composable
fun SheetView(song: Song, scale: Float, modifier: Modifier = Modifier,
              highlighted: Set<NoteEvent> = emptySet(), highlightColor: Color = Color(0xFF2F5BEA)) {
    val bpm = measureBeats(song.timeSig)
    val total = song.notes.maxOfOrNull { it.startBeat + it.durBeats } ?: bpm
    val measures = ceil(total / bpm - 1e-9).toInt().coerceAtLeast(1)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val d = LocalDensity.current
        val sp = with(d) { (8.dp * scale).toPx() }
        val widthPx = with(d) { maxWidth.toPx() }
        val left = sp * 4
        val minW = (bpm * sp * 3.0).toFloat().coerceAtLeast(sp * 8)
        val perRow = max(1, ((widthPx - left - sp) / minW).toInt())
        val mw = (widthPx - left - sp) / perRow
        val rows = ceil(measures / perRow.toDouble()).toInt()
        val sysH = sp * 24
        Canvas(Modifier.fillMaxWidth().height(with(d) { (rows * sysH).toDp() }).background(Color.White)) {
            val paint = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.BLACK }
            for (r in 0 until rows) {
                val tBottom = r * sysH + sp * 9
                val bBottom = tBottom + sp * 10
                val inRow = min(perRow, measures - r * perRow)
                val x0 = left; val x1 = left + inRow * mw
                for (bottom in listOf(tBottom, bBottom)) {
                    for (l in 0..4) drawLine(Color.Black, Offset(x0, bottom - l * sp), Offset(x1, bottom - l * sp), 1.2f)
                }
                for (m in 0..inRow) {
                    val x = x0 + m * mw
                    drawLine(Color.Black, Offset(x, tBottom - 4 * sp), Offset(x, bBottom), if (m == inRow && r * perRow + inRow == measures) 4f else 1.5f)
                }
                paint.textSize = sp * 4.2f; paint.isFakeBoldText = true
                drawContext.canvas.nativeCanvas.drawText("G", sp * 0.8f, tBottom - sp * 0.8f, paint)
                drawContext.canvas.nativeCanvas.drawText("F", sp * 0.8f, bBottom - sp * 1.2f, paint)
                paint.isFakeBoldText = false
            }
            for (n in song.notes) {
                val m = floor(n.startBeat / bpm + 1e-9).toInt()
                val r = m / perRow; val c = m % perRow
                if (r >= rows) continue
                val inBeat = n.startBeat - m * bpm
                val x = left + c * mw + mw * 0.1f + (inBeat / bpm).toFloat() * mw * 0.8f
                val bottom = r * sysH + sp * 9 + (if (n.hand == Hand.LEFT) sp * 10 else 0f)
                val ref = if (n.hand == Hand.LEFT) diatonic(43) else diatonic(64) // G2 / E4 unterste Linie
                val p = diatonic(n.midi) - ref
                val y = bottom - p * sp / 2
                val col = if (n in highlighted) highlightColor else Color.Black
                // Hilfslinien
                if (p < 0) for (k in -2 downTo p step 2) drawLine(Color.Black, Offset(x - sp, bottom - k * sp / 2), Offset(x + sp, bottom - k * sp / 2), 1.2f)
                if (p > 8) for (k in 10..p step 2) drawLine(Color.Black, Offset(x - sp, bottom - k * sp / 2), Offset(x + sp, bottom - k * sp / 2), 1.2f)
                if (n.midi % 12 in BLACK) {
                    paint.textSize = sp * 2.2f
                    paint.color = col.toArgb()
                    drawContext.canvas.nativeCanvas.drawText("♯", x - sp * 1.9f, y + sp * 0.7f, paint)
                }
                val hw = sp * 0.65f; val hh = sp * 0.5f
                val tl = Offset(x - hw, y - hh); val sz = Size(hw * 2, hh * 2)
                if (n.durBeats >= 2.0) drawOval(col, tl, sz, style = Stroke(2.2f)) else drawOval(col, tl, sz)
                if (n.durBeats < 4.0) {
                    val up = p < 4
                    val sx = if (up) x + hw else x - hw
                    val ey = if (up) y - sp * 3.5f else y + sp * 3.5f
                    drawLine(col, Offset(sx, y), Offset(sx, ey), 1.8f)
                    val flags = if (n.durBeats < 0.5) 2 else if (n.durBeats < 1.0) 1 else 0
                    for (f in 0 until flags) {
                        val fy = if (up) ey + f * sp * 0.8f else ey - f * sp * 0.8f
                        drawLine(col, Offset(sx, fy), Offset(sx + sp * 1.0f, if (up) fy + sp * 1.2f else fy - sp * 1.2f), 2f)
                    }
                }
                val dotted = abs(n.durBeats * 2 % 3 - 0.0) < 1e-6 || n.durBeats in listOf(1.5, 3.0, 0.75)
                if (dotted) drawCircle(col, sp * 0.18f, Offset(x + hw + sp * 0.6f, y))
            }
        }
    }
}

private fun Color.toArgb(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
