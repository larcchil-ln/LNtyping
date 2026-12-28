package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.screens.PdfViewerDialog
import com.example.util.DocumentImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Files opened from other apps. Runs in its own task (see the manifest), so it never sits
 * inside the other app and never disturbs what is open in the editor.
 */
class ViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val uri = intent?.data ?: run { finish(); return }
        val type = intent.type ?: contentResolver.getType(uri)
        setContent {
            MaterialTheme {
                if (type == "application/pdf") PdfViewerDialog(uri, onDismiss = { finish() })
                else TextViewer(uri) { finish() }
            }
        }
    }
}

/** Read-only view of the text in Office, OpenDocument, RTF, HTML and plain text files. */
@Composable
private fun TextViewer(uri: Uri, onClose: () -> Unit) {
    val context = LocalContext.current
    val result by produceState<Result<Pair<String, String>>?>(null, uri) {
        value = withContext(Dispatchers.IO) { DocumentImporter.read(context, uri) }
    }
    val paper = Color(0xFFFBF8F1)
    val ink = Color(0xFF2B241C)
    Column(Modifier.fillMaxSize().background(paper).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, "Kembali", tint = ink) }
            Text(
                result?.getOrNull()?.first ?: "Dokumen", Modifier.weight(1f).padding(end = 16.dp), color = ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.titleLarge,
            )
        }
        val loaded = result
        if (loaded == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        else loaded.onSuccess { (_, content) ->
            val lines = remember(content) { content.lines() }
            SelectionContainer {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp)) {
                    items(lines) { Text(it, color = ink, fontFamily = FontFamily.Serif) }
                }
            }
        }.onFailure {
            Text("File tidak bisa dibuka: ${it.message}", Modifier.padding(24.dp), color = ink)
        }
    }
}
