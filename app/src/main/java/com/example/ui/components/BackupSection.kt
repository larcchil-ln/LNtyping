package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.BackupManager
import kotlinx.coroutines.*

@Composable
fun BackupSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<android.net.Uri?>(null) }

    fun run(label: String, work: suspend () -> Unit) {
        busy = true; status = label
        scope.launch {
            runCatching { withContext(Dispatchers.IO + NonCancellable) { work() } }
                .onFailure { status = "Gagal: ${it.message}" }
            busy = false
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) run("Membuat backup…") { status = "Backup tersimpan (${BackupManager.backup(context, uri)} catatan)" }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pending = it }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Simpan semua catatan, kutipan, gambar, pengaturan, pengingat, dan kunci ke satu file. Tanpa internet.")
        Button({ save.launch("LNtyping-backup-${java.time.LocalDate.now()}.zip") }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Backup sekarang") }
        OutlinedButton({ open.launch(arrayOf("application/zip", "application/octet-stream")) }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Restore dari file") }
        Text("File backup tidak dienkripsi, termasuk isi catatan terkunci. Simpan di tempat aman.", style = MaterialTheme.typography.bodySmall)
        if (status.isNotEmpty()) Text(status, color = MaterialTheme.colorScheme.primary)
    }

    pending?.let { uri ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Ganti semua data?") },
            text = { Text("Data di aplikasi sekarang akan diganti isi backup, lalu aplikasi dimulai ulang.") },
            confirmButton = {
                TextButton({
                    pending = null
                    run("Memulihkan…") {
                        BackupManager.restore(context, uri)
                        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
                        context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        Runtime.getRuntime().exit(0)
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton({ pending = null }) { Text("Batal") } },
        )
    }
}
