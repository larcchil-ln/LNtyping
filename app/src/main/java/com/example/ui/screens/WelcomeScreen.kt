package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.TypewriterPreset
import com.example.model.TypewriterSettings
import com.example.ui.theme.DeskCharcoal
import com.example.ui.theme.PaperIvory
import com.example.ui.theme.PlayfairDisplayFontFamily

@Composable
fun WelcomeScreen(
    settings: TypewriterSettings,
    hasExistingDocuments: Boolean,
    lastDocumentTitle: String?,
    onCreateNew: () -> Unit,
    onContinueWriting: () -> Unit,
    onSelectPreset: (TypewriterPreset) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_typewriter_hero)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeskCharcoal),
    ) {
        // Cinematic studio hero photograph
        AsyncImage(
            model = R.drawable.img_typewriter_hero,
            contentDescription = "Vintage mechanical typewriter and warm ivory paper under desk spotlight",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Moody editorial gradient scrim for crisp contrast on all aspect ratios
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xBB0E0D0B),
                            0.42f to Color(0x780E0D0B),
                            0.72f to Color(0xD90E0D0B),
                            1.0f to Color(0xF80B0A08),
                        ),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xCC0E0D0B),
                            0.55f to Color(0x330E0D0B),
                            1.0f to Color(0x110E0D0B),
                        ),
                    ),
                ),
        )

        // Main editorial layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 28.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.CenterStart),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top engraved monogram
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(450)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1A1815),
                        border = BorderStroke(1.5.dp, settings.accentColor.copy(alpha = 0.85f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "LN",
                                fontFamily = PlayfairDisplayFontFamily,
                                color = settings.accentColor,
                                fontSize = 15.sp,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                    Text(
                        text = "DIGITAL TYPEWRITER",
                        style = MaterialTheme.typography.labelSmall,
                        color = PaperIvory.copy(alpha = 0.65f),
                        letterSpacing = 2.6.sp,
                    )
                }
            }

            // Bottom title, tagline, CTAs & preset preview strip
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(600, delayMillis = 120)) +
                        slideInVertically(tween(600, delayMillis = 120)) { it / 4 },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 52.sp,
                            lineHeight = 56.sp,
                            color = PaperIvory,
                            letterSpacing = (-0.5).sp,
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PaperIvory.copy(alpha = 0.78f),
                            fontSize = 16.sp,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(650, delayMillis = 240)) +
                        slideInVertically(tween(650, delayMillis = 240)) { it / 3 },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onCreateNew,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("welcome_create_new_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = settings.accentColor,
                                contentColor = Color(0xFF17130D),
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.create_new_document),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        if (hasExistingDocuments) {
                            OutlinedButton(
                                onClick = onContinueWriting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("welcome_continue_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, PaperIvory.copy(alpha = 0.30f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = PaperIvory,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (!lastDocumentTitle.isNullOrBlank()) {
                                        "Continue: $lastDocumentTitle"
                                    } else {
                                        stringResource(R.string.continue_writing)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Minimalist preset selector strip
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(700, delayMillis = 360)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "PAPER & ATMOSPHERE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperIvory.copy(alpha = 0.5f),
                            letterSpacing = 2.sp,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 8.dp),
                        ) {
                            items(TypewriterPreset.entries) { preset ->
                                val selected = settings.presetId == preset.id
                                Row(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) PaperIvory.copy(alpha = 0.14f)
                                            else PaperIvory.copy(alpha = 0.06f),
                                        )
                                        .border(
                                            width = if (selected) 1.dp else 0.5.dp,
                                            color = if (selected) settings.accentColor else PaperIvory.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onSelectPreset(preset) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.paperColorHex))
                                            .border(1.dp, PaperIvory.copy(alpha = 0.35f), CircleShape),
                                    )
                                    Text(
                                        text = preset.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) PaperIvory else PaperIvory.copy(alpha = 0.72f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
