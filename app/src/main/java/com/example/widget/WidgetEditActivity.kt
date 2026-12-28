package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** Small editor that opens over the home screen. */
class WidgetEditActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, result)
        if (id !in NoteWidgetProvider.ids(this)) {
            finish()
            return
        }
        val saved = NoteWidgetStore.load(this, id)

        setContent {
            var text by rememberSaveable { mutableStateOf(saved.text) }
            var background by rememberSaveable { mutableStateOf(saved.background) }
            var font by rememberSaveable { mutableStateOf(saved.font) }
            var mode by rememberSaveable { mutableStateOf(saved.mode) }

            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFC9A362))) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Surface(shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("Catatan di home screen", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WidgetMode.entries.forEach { item ->
                                    FilterChip(selected = item == mode, onClick = { mode = item }, label = { Text(item.label) })
                                }
                            }
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it.take(800) },
                                placeholder = { Text(if (mode == WidgetMode.NOTE) "Tulis sesuatu…" else "Satu baris = satu pengingat") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("Latar vintage (geser)", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                WidgetBackground.entries.forEach { item ->
                                    Image(
                                        painter = painterResource(item.drawable),
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                if (item == background) 3.dp else 0.dp,
                                                if (item == background) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                RoundedCornerShape(12.dp),
                                            )
                                            .clickable { background = item },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WidgetFont.entries.forEach { item ->
                                    FilterChip(
                                        selected = item == font,
                                        onClick = { font = item },
                                        label = { Text(item.label) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { finish() }) { Text("Batal") }
                                Button(onClick = {
                                    val context = this@WidgetEditActivity
                                    // Re-read so ticks made on the home screen survive, and follow items that moved.
                                    val old = NoteWidgetStore.load(context, id)
                                    val ticked = noteItems(old.text).filterIndexed { i, _ -> i in old.done }.toSet()
                                    val done = noteItems(text).withIndex().filter { it.value in ticked }.map { it.index }.toSet()
                                    NoteWidgetStore.save(context, id, NoteWidgetData(text.trim(), background, font, mode, done))
                                    NoteWidgetProvider.render(context, AppWidgetManager.getInstance(context), id)
                                    setResult(Activity.RESULT_OK, result)
                                    finish()
                                }) { Text("Simpan") }
                            }
                        }
                    }
                }
            }
        }
    }
}
