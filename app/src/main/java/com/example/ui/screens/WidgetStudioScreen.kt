package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.model.TypewriterSettings
import com.example.widget.NoteWidgetProvider
import com.example.widget.WidgetBackground

@Composable
fun WidgetStudioScreen(
    settings: TypewriterSettings,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val onDesk = if (settings.isDarkAppearance) Color(0xFFF1EBDD) else Color(0xFF231F1A)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(settings.backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = onDesk)
            }
            Text("Widget Catatan", style = MaterialTheme.typography.headlineMedium, color = onDesk)
        }
        Text(
            "Ketuk teks atau ✎ di widget untuk mengedit. Tombol ‹ › mengganti latar vintage.",
            style = MaterialTheme.typography.bodyMedium,
            color = onDesk,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WidgetBackground.entries.forEach {
                Image(
                    painter = painterResource(it.drawable),
                    contentDescription = it.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)),
                )
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val manager = AppWidgetManager.getInstance(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(ComponentName(context, NoteWidgetProvider::class.java), null, null)
                } else {
                    onNotify("Tekan lama home screen, pilih Widget, lalu LNtyping Note")
                }
            },
        ) { Text("Tambah ke Home Screen") }
    }
}
