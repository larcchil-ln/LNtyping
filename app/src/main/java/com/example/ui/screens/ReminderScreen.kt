@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

/** id = document id, or null for a free reminder. */
@Composable
fun ReminderScreen(id: Long?, docTitle: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var list by remember { mutableStateOf(Reminders.all(context)) }
    val old = remember { list.find { it.id == id } }
    val key = remember { id ?: -System.currentTimeMillis() }
    var title by remember { mutableStateOf(old?.title ?: docTitle) }
    var alarm by remember { mutableStateOf(old?.alarm ?: false) }
    var repeat by remember { mutableIntStateOf(old?.repeat ?: 0) }
    var picking by remember { mutableIntStateOf(0) } // 1 = date, 2 = time
    val start = remember { Calendar.getInstance().apply { timeInMillis = old?.at?.takeIf { it > 0 } ?: (System.currentTimeMillis() + 3_600_000) } }
    var at by remember { mutableLongStateOf(old?.at ?: 0L) }
    val date = rememberDatePickerState(initialSelectedDateMillis = start.timeInMillis + TimeZone.getDefault().getOffset(start.timeInMillis))
    val time = rememberTimePickerState(start[Calendar.HOUR_OF_DAY], start[Calendar.MINUTE], true)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    fun save(time: Long, pinned: Boolean = false) {
        Reminders.save(context, Reminder(key, title.ifBlank { "Pengingat" }, time, if (pinned) 0 else repeat, alarm && !pinned, pinned))
        Toast.makeText(context, if (pinned) "Dijepit di status bar" else "Pengingat disimpan", Toast.LENGTH_SHORT).show()
        onClose()
    }
    val format = remember { SimpleDateFormat("EEE, d MMM yyyy · HH:mm", Locale("id")) }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                Text("Pengingat", style = MaterialTheme.typography.headlineMedium)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Judul") }, modifier = Modifier.fillMaxWidth())
                    Text("Jenis")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!alarm, { alarm = false }, { Text("Notifikasi") })
                        FilterChip(alarm, { alarm = true }, { Text("Alarm berbunyi") })
                    }
                    Text("Pengulangan")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        REPEATS.forEachIndexed { i, label -> FilterChip(repeat == i, { repeat = i }, { Text(label) }) }
                    }
                    Text("Pengaturan cepat")
                    @Composable
                    fun quick(label: String, action: () -> Unit) = OutlinedButton(action, Modifier.fillMaxWidth()) { Text(label) }
                    quick("📌 Jepit di status bar") { save(0, true) }
                    quick("📅 Ingatkan saya hari ini / pilih tanggal") { picking = 1 }
                    quick("🕒 Ingatkan dalam 15 menit") { save(System.currentTimeMillis() + 900_000) }
                    quick("🕒 Ingatkan dalam 30 menit") { save(System.currentTimeMillis() + 1_800_000) }
                    if (at > 0) Text("Dipilih: ${format.format(Date(at))} · ${REPEATS[repeat]}", color = MaterialTheme.colorScheme.primary)
                    if (list.isNotEmpty()) Text("Pengingat aktif")
                    list.forEach { r ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                r.title + "\n" + if (r.pinned) "Disematkan" else "${format.format(Date(Reminders.next(r) ?: r.at))} · ${REPEATS[r.repeat]}",
                                Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton({ Reminders.remove(context, r.id); list = Reminders.all(context) }) { Text("Hapus") }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    TextButton({ Reminders.remove(context, key); onClose() }) { Text("Bersihkan") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClose) { Text("Batal") }
                    TextButton({
                        if (at == 0L) onClose()
                        else if (repeat == 0 && at <= System.currentTimeMillis()) Toast.makeText(context, "Waktunya sudah lewat", Toast.LENGTH_SHORT).show()
                        else save(at)
                    }) { Text("Selesai") }
                }
            }
        }
    }
    if (picking == 1) DatePickerDialog({ picking = 0 }, { TextButton({ picking = 2 }) { Text("Lanjut") } }) { DatePicker(date) }
    if (picking == 2) AlertDialog(
        onDismissRequest = { picking = 0 },
        confirmButton = {
            TextButton({
                // The date picker answers in UTC.
                val d = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = date.selectedDateMillis ?: System.currentTimeMillis() }
                at = Calendar.getInstance().apply {
                    clear(); set(d[Calendar.YEAR], d[Calendar.MONTH], d[Calendar.DAY_OF_MONTH], time.hour, time.minute)
                }.timeInMillis
                picking = 0
            }) { Text("Pilih") }
        },
        text = { TimePicker(time) },
    )
}
