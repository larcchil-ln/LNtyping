package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TypewriterSettings
import com.example.ui.theme.CourierPrimeFontFamily

@Composable
fun VirtualTypewriterKeyboard(
    settings: TypewriterSettings,
    onInsertText: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var shiftEnabled by remember { mutableStateOf(true) }
    var symbolsMode by remember { mutableStateOf(false) }

    val row1Letters = remember { listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p") }
    val row2Letters = remember { listOf("a", "s", "d", "f", "g", "h", "j", "k", "l") }
    val row3Letters = remember { listOf("z", "x", "c", "v", "b", "n", "m") }

    val row1Symbols = remember { listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0") }
    val row2Symbols = remember { listOf("@", "#", "$", "%", "&", "-", "+", "(", ")") }
    val row3Symbols = remember { listOf("—", "\"", "'", ":", ";", "!", "?") }

    val deskTint = if (settings.isDarkAppearance) {
        Color(0xFF141311)
    } else {
        Color(0xFFDBD4C7)
    }

    fun emitKey(key: String) {
        if (settings.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        val output = if (!symbolsMode && shiftEnabled) key.uppercase() else key
        onInsertText(output)
        if (!symbolsMode && shiftEnabled && (key == "." || key == "!" || key == "?")) {
            // keep shift active after sentence punctuation
        } else if (!symbolsMode && shiftEnabled) {
            shiftEnabled = false
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("virtual_typewriter_keyboard"),
        color = deskTint,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val keys = if (symbolsMode) row1Symbols else row1Letters
                    keys.forEach { k ->
                        val display = if (!symbolsMode && shiftEnabled) k.uppercase() else k
                        VintageKeycap(
                            label = display,
                            settings = settings,
                            modifier = Modifier.weight(1f),
                            onClick = { emitKey(k) },
                        )
                    }
                }

                // Row 2
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val keys = if (symbolsMode) row2Symbols else row2Letters
                    keys.forEach { k ->
                        val display = if (!symbolsMode && shiftEnabled) k.uppercase() else k
                        VintageKeycap(
                            label = display,
                            settings = settings,
                            modifier = Modifier.weight(1f),
                            onClick = { emitKey(k) },
                        )
                    }
                }

                // Row 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VintageIconKeycap(
                        selected = shiftEnabled && !symbolsMode,
                        settings = settings,
                        modifier = Modifier.weight(1.45f),
                        contentDescription = "Shift",
                        onClick = {
                            if (settings.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (symbolsMode) symbolsMode = false else shiftEnabled = !shiftEnabled
                        },
                    ) { tint ->
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Shift",
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    val keys = if (symbolsMode) row3Symbols else row3Letters
                    keys.forEach { k ->
                        val display = if (!symbolsMode && shiftEnabled) k.uppercase() else k
                        VintageKeycap(
                            label = display,
                            settings = settings,
                            modifier = Modifier.weight(1f),
                            onClick = { emitKey(k) },
                        )
                    }

                    VintageIconKeycap(
                        selected = false,
                        settings = settings,
                        modifier = Modifier.weight(1.45f),
                        contentDescription = "Backspace",
                        onClick = {
                            if (settings.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onBackspace()
                        },
                    ) { tint ->
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Row 4: Symbols, comma, Spacebar, period, Carriage Return
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VintageKeycap(
                        label = if (symbolsMode) "ABC" else "123",
                        settings = settings,
                        isSpecial = true,
                        modifier = Modifier.weight(1.5f),
                        onClick = {
                            if (settings.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            symbolsMode = !symbolsMode
                        },
                    )
                    VintageKeycap(
                        label = ",",
                        settings = settings,
                        modifier = Modifier.weight(0.95f),
                        onClick = { emitKey(",") },
                    )
                    // Wide vintage spacebar
                    VintageSpacebar(
                        settings = settings,
                        modifier = Modifier.weight(4.3f),
                        onClick = {
                            if (settings.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onInsertText(" ")
                        },
                    )
                    VintageKeycap(
                        label = ".",
                        settings = settings,
                        modifier = Modifier.weight(0.95f),
                        onClick = {
                            emitKey(".")
                            shiftEnabled = true
                        },
                    )
                    // Brass carriage return key
                    VintageIconKeycap(
                        selected = true,
                        settings = settings,
                        modifier = Modifier.weight(1.65f),
                        contentDescription = "Carriage Return",
                        onClick = {
                            if (settings.hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onInsertText("\n")
                            shiftEnabled = true
                        },
                    ) { tint ->
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Return",
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VintageKeycap(
    label: String,
    settings: TypewriterSettings,
    modifier: Modifier = Modifier,
    isSpecial: Boolean = false,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "key_scale",
    )

    val capFill = when {
        settings.isDarkAppearance && isSpecial -> Color(0xFF2B2721)
        settings.isDarkAppearance -> Color(0xFF201D19)
        isSpecial -> Color(0xFFC8C0B1)
        else -> Color(0xFFF6F1E6)
    }
    val rimColor = if (settings.isDarkAppearance) {
        Color(0xFF9C917D).copy(alpha = 0.52f)
    } else {
        Color(0xFF5A5246).copy(alpha = 0.35f)
    }
    val textColor = if (settings.isDarkAppearance) Color(0xFFF3ECE0) else Color(0xFF231F1A)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .scale(scale)
            .clip(if (isSpecial) RoundedCornerShape(12.dp) else CircleShape)
            .background(capFill)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = if (isSpecial) RoundedCornerShape(10.dp) else CircleShape,
            color = capFill,
            border = BorderStroke(1.2.dp, rimColor),
            shadowElevation = if (pressed) 0.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    fontFamily = CourierPrimeFontFamily,
                    fontSize = if (label.length > 1) 12.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun VintageIconKeycap(
    selected: Boolean,
    settings: TypewriterSettings,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "icon_key_scale",
    )

    val capFill = when {
        selected -> settings.accentColor
        settings.isDarkAppearance -> Color(0xFF2B2721)
        else -> Color(0xFFC8C0B1)
    }
    val tint = when {
        selected -> Color(0xFF1A1610)
        settings.isDarkAppearance -> Color(0xFFF3ECE0)
        else -> Color(0xFF231F1A)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = capFill,
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) settings.accentColor else Color(0xFF9C917D).copy(alpha = 0.4f),
            ),
            shadowElevation = if (pressed) 0.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                content(tint)
            }
        }
    }
}

@Composable
private fun VintageSpacebar(
    settings: TypewriterSettings,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "space_scale",
    )

    val fill = if (settings.isDarkAppearance) Color(0xFF221F1B) else Color(0xFFF4EFE4)
    val rim = if (settings.isDarkAppearance) Color(0xFF8C826F).copy(alpha = 0.45f) else Color(0xFF5A5246).copy(alpha = 0.35f)
    val textColor = if (settings.isDarkAppearance) Color(0xFF9C9280) else Color(0xFF6B6254)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = fill,
            border = BorderStroke(1.2.dp, rim),
            shadowElevation = if (pressed) 0.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "SPACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    letterSpacing = 3.sp,
                )
            }
        }
    }
}
