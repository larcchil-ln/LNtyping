package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.example.data.NoteLock

/** create = choose a new PIN/password, otherwise ask for the existing one. */
@Composable
fun LockDialog(id: Long, title: String, create: Boolean, onDismiss: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf(create || NoteLock.usesPin(context, id)) }
    var secret by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    @Composable
    fun field(value: String, label: String, onChange: (String) -> Unit) = OutlinedTextField(
        value, { v -> onChange(if (pin) v.filter(Char::isDigit).take(8) else v); error = null },
        label = { Text(label) }, singleLine = true, isError = error != null,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = if (pin) KeyboardType.NumberPassword else KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, null) },
        title = { Text(if (create) "Kunci catatan" else "Catatan terkunci") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, maxLines = 1)
                if (create) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to "PIN", false to "Kata sandi").forEach { (isPin, label) ->
                        FilterChip(pin == isPin, { pin = isPin; secret = ""; again = ""; error = null }, { Text(label) })
                    }
                }
                field(secret, if (pin) "PIN (4–8 angka)" else "Kata sandi") { secret = it }
                if (create) {
                    field(again, "Ulangi") { again = it }
                    Text("Jika lupa, catatan tidak bisa dibuka lagi.", style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(enabled = secret.isNotEmpty(), onClick = {
                when {
                    create && secret.length < 4 -> error = "Minimal 4 karakter"
                    create && secret != again -> error = "Isian tidak sama"
                    create -> { NoteLock.set(context, id, secret, pin); onDone() }
                    NoteLock.verify(context, id, secret) -> onDone()
                    else -> {
                        val wait = NoteLock.waitSeconds()
                        error = if (wait > 0) "Terlalu banyak percobaan. Tunggu $wait detik." else "Salah, coba lagi"
                        secret = ""
                    }
                }
            }) { Text(if (create) "Kunci" else "Buka") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}

/** Shown instead of a note's content until it is unlocked. */
@Composable
fun LockGate(id: Long, title: String, onBack: () -> Unit) {
    var ask by remember(id) { mutableStateOf(true) }
    androidx.activity.compose.BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Icon(Icons.Default.Lock, null, Modifier.size(48.dp), MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Button({ ask = true }) { Text("Buka kunci") }
            TextButton(onBack) { Text("Ke daftar catatan") }
        }
    }
    if (ask) LockDialog(id, title, false, { ask = false }) { NoteLock.unlock(id) }
}
