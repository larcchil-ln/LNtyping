@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

val SORT_NAMES = listOf("waktu diubah", "waktu dibuat", "alfabet", "warna", "waktu pengingat")
val VIEW_NAMES = listOf("Daftar", "Detail", "Petak", "Petak Besar")

/** Colour of the thick side line, one per note, stored as ARGB. */
object Stripes {
    val presets = listOf(
        0xFFC62828, 0xFFEF6C00, 0xFFF9C80E, 0xFF2E7D32,
        0xFF1E63C4, 0xFF7B1FA2, 0xFF8A8A8A, 0xFFE8E8E8,
    ).map { it.toInt() }

    private fun prefs(c: Context) = c.getSharedPreferences("stripes", Context.MODE_PRIVATE)

    fun load(c: Context): Map<Long, Int> =
        prefs(c).all.mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> (v as? Int)?.let { id to it } } }.toMap()

    fun save(c: Context, id: Long, color: Int?): Map<Long, Int> {
        prefs(c).edit().apply { if (color == null) remove("$id") else putInt("$id", color) }.apply()
        return load(c)
    }
}

@Composable
private fun Swatch(color: Int?, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(44.dp)
            .background(color?.let { Color(it) } ?: Color.Transparent)
            .border(if (chosen) 3.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.onSurface else Color.Gray)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { if (color == null) Text("Tanpa filter / bawaan") }
}

/** The three tabs: filter by colour, sort order, and layout. */
@Composable
fun ListOptionsSheet(
    sort: Int, view: Int, filter: Int?, used: Collection<Int>,
    onSort: (Int) -> Unit, onView: (Int) -> Unit, onFilter: (Int?) -> Unit, onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(1) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        TabRow(selectedTabIndex = tab) {
            listOf("Warna", "Urutkan", "Lihat").forEachIndexed { i, name ->
                Tab(tab == i, { tab = i }, text = { Text(name) })
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 280.dp)) {
            if (tab == 0) {
                (listOf<Int?>(null) + (Stripes.presets + used).distinct()).chunked(2).forEach { row ->
                    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { c -> Swatch(c, c == filter, Modifier.weight(1f)) { onFilter(c); onDismiss() } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                val names = if (tab == 1) SORT_NAMES.map { "Berdasarkan $it" } else VIEW_NAMES
                val current = if (tab == 1) sort else view
                names.forEachIndexed { i, name ->
                    Text(
                        name,
                        fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                        color = if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                            .clickable { if (tab == 1) onSort(i) else onView(i); onDismiss() }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
    }
}

/** Preset colours plus a hue slider for any other colour. */
@Composable
fun StripeDialog(current: Int?, onPick: (Int?) -> Unit, onDismiss: () -> Unit) {
    var hue by remember { mutableFloatStateOf(200f) }
    val custom = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.75f, 0.9f))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Warna garis") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Stripes.presets.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { c -> Swatch(c, c == current, Modifier.weight(1f)) { onPick(c) } }
                    }
                }
                Text("Warna sendiri (geser, lalu Pakai)", textAlign = TextAlign.Start)
                Slider(hue, { hue = it }, valueRange = 0f..360f)
                Swatch(custom, false, Modifier.fillMaxWidth()) { onPick(custom) }
            }
        },
        confirmButton = { TextButton({ onPick(custom) }) { Text("Pakai") } },
        dismissButton = { TextButton({ onPick(null) }) { Text("Bawaan") } },
    )
}

/** Soft glows behind the list, so the see-through cards have something to frost. */
fun Modifier.glassBackdrop(accent: Color): Modifier = drawBehind {
    listOf(
        Triple(accent, 0.1f, 0.15f),
        Triple(Color(0xFF7B61FF), 0.95f, 0.45f),
        Triple(Color(0xFF00B8A9), 0.15f, 0.85f),
    ).forEach { (color, x, y) ->
        val center = androidx.compose.ui.geometry.Offset(size.width * x, size.height * y)
        val radius = size.width * 0.75f
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), center, radius), radius, center)
    }
}
