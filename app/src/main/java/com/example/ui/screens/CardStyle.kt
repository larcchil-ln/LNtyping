@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Look of a document card, kept as a short string: "" default, "c0".."c7" a colour,
 * "t0".."t5" a gradient theme, "i:<path>" a picture.
 */
object CardStyles {
    val colors = listOf(
        Color(0xFF2E3A59), Color(0xFF1F4D45), Color(0xFF5B2A3C), Color(0xFF4A3B6B),
        Color(0xFFF4D8C6), Color(0xFFD7E8D0), Color(0xFFD3E4F4), Color(0xFFF6E7B0),
    )
    val themes = listOf(
        listOf(Color(0xFF0F2027), Color(0xFF2C5364)),
        listOf(Color(0xFF41295A), Color(0xFF2F0743)),
        listOf(Color(0xFF8E2D5A), Color(0xFFD9704B)),
        listOf(Color(0xFF134E5E), Color(0xFF3B7D54)),
        listOf(Color(0xFF232526), Color(0xFF55595D)),
        listOf(Color(0xFFFBD3A6), Color(0xFFF3A9B8)),
    )

    private fun prefs(context: Context) = context.getSharedPreferences("card_styles", Context.MODE_PRIVATE)

    fun load(context: Context): Map<String, String> =
        prefs(context).all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()

    fun of(all: Map<String, String>, id: Long): String = all["doc_$id"] ?: all["default"].orEmpty()

    /** Saves the choice for one card, or for every card, and removes pictures nobody uses. */
    fun save(context: Context, id: Long, style: String, everyCard: Boolean): Map<String, String> {
        prefs(context).edit().apply {
            if (everyCard) {
                clear()
                putString("default", style)
            } else putString("doc_$id", style)
        }.commit()
        val all = load(context)
        File(context.filesDir, "card_bg").listFiles()?.filter { "i:${it.path}" !in all.values }?.forEach { it.delete() }
        return all
    }

    fun copyPicture(context: Context, uri: Uri): String? = runCatching {
        val folder = File(context.filesDir, "card_bg").apply { mkdirs() }
        val file = File(folder, "${System.currentTimeMillis()}.img")
        context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
        "i:${file.path}"
    }.getOrNull()

    fun brush(style: String): Brush? = when {
        style.startsWith("c") -> colors.getOrNull(style.drop(1).toIntOrNull() ?: -1)?.let { Brush.linearGradient(listOf(it, it)) }
        style.startsWith("t") -> themes.getOrNull(style.drop(1).toIntOrNull() ?: -1)?.let { Brush.linearGradient(it) }
        else -> null
    }

    /** Text colour that stays readable on the style, or null for the app's own colours. */
    fun textColor(style: String): Color? {
        val dark = Color(0xFF231F1A)
        val light = Color.White
        return when {
            style.startsWith("i:") -> light
            style.startsWith("c") -> if ((style.drop(1).toIntOrNull() ?: 0) >= 4) dark else light
            style.startsWith("t") -> if (style == "t5") dark else light
            else -> null
        }
    }
}

@Composable
fun CardStyleSheet(
    current: String,
    accent: Color,
    glass: Boolean,
    onGlass: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onPick: (style: String, everyCard: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var everyCard by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            withContext(Dispatchers.IO) { CardStyles.copyPicture(context, uri) }?.let { onPick(it, everyCard) }
        }
    }

    @Composable
    fun swatch(style: String) = Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(CardStyles.brush(style)!!)
            .border(if (current == style) 3.dp else 0.dp, if (current == style) accent else Color.Transparent, CircleShape)
            .clickable { onPick(style, everyCard) },
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Tampilan kartu", style = MaterialTheme.typography.titleLarge)
            Text("Warna", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CardStyles.colors.indices.forEach { swatch("c$it") }
            }
            Text("Tema", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CardStyles.themes.indices.forEach { swatch("t$it") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Default.Image, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pakai gambar")
                }
                OutlinedButton(onClick = { onPick("", everyCard) }, shape = RoundedCornerShape(50), border = BorderStroke(1.dp, accent)) {
                    Text("Bawaan")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Efek kaca (glass blur)", Modifier.weight(1f))
                Switch(glass, onGlass)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Terapkan ke semua kartu", Modifier.weight(1f))
                Switch(everyCard, { everyCard = it })
            }
        }
    }
}
