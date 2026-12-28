package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** name, background, card, text, dark. The first one follows the editor. */
data class HomeTheme(val name: String, val desk: Color, val card: Color, val ink: Color)

val HOME_THEMES = listOf(
    HomeTheme("Ikuti editor", Color.Unspecified, Color.Unspecified, Color.Unspecified),
    HomeTheme("Gelap", Color(0xFF100F0D), Color(0xFF1C1A17), Color(0xFFF1EBDD)),
    HomeTheme("Terang", Color(0xFFFAFAF7), Color(0xFFFFFFFF), Color(0xFF1F1D1A)),
    HomeTheme("Sepia", Color(0xFFF1E4CA), Color(0xFFFAF0DC), Color(0xFF3B2F20)),
    HomeTheme("Biru malam", Color(0xFF0D1420), Color(0xFF182335), Color(0xFFE5EDF8)),
    HomeTheme("Hutan", Color(0xFF0F1A14), Color(0xFF1A2A20), Color(0xFFE4F0E6)),
    HomeTheme("Sakura", Color(0xFFFCEEF1), Color(0xFFFFF8F9), Color(0xFF44232D)),
)

@Composable
fun InfoDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("LNTyping") },
        text = { Text("Aplikasi menulis bergaya mesin tik, bisa dipakai offline.\n\nPembuat: LN\nVersi: $version") },
        confirmButton = { TextButton(onClose) { Text("Tutup") } },
    )
}

@Composable
fun SelectionBar(modifier: Modifier, actions: List<Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>>) {
    Surface(modifier.fillMaxWidth(), tonalElevation = 6.dp, shadowElevation = 8.dp) {
        Row(Modifier.padding(vertical = 8.dp)) {
            actions.forEach { (label, icon, action) ->
                Column(Modifier.weight(1f).clickable(onClick = action), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, label)
                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}
