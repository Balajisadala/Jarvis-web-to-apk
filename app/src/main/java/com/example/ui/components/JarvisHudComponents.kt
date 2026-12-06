package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.JarvisLanguage
import com.example.ui.theme.ArcGlowBlue
import com.example.ui.theme.BorderBright
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.DeepCyanDim
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.SurfaceHud
import com.example.ui.theme.SurfaceHudElevated
import com.example.ui.theme.VoidNavy

@Composable
fun JarvisHudBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VoidNavy, DeepHudNavy, VoidNavy)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            val lineColor = Color(0xFF0E294B).copy(alpha = 0.25f)
            var x = 0f
            while (x < size.width) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisModuleTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    language: JarvisLanguage? = null
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Dashboard",
                    tint = ElectricCyan
                )
            }
        },
        actions = {
            if (language != null) {
                Surface(
                    shape = CircleShape,
                    color = SurfaceHudElevated,
                    border = BorderStroke(1.dp, BorderBright.copy(alpha = 0.45f)),
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Text(
                        text = language.nativeName,
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = VoidNavy.copy(alpha = 0.92f)
        )
    )
}

@Composable
fun JarvisHudCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) SurfaceHudElevated else SurfaceHud
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) ElectricCyan else BorderGlow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun LanguageSelectorRow(
    selected: JarvisLanguage,
    onSelect: (JarvisLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        JarvisLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(lang) },
                label = {
                    Text(
                        text = "${lang.displayName} (${lang.nativeName})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("lang_chip_${lang.code}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DeepCyanDim,
                    selectedLabelColor = Color.White,
                    containerColor = SurfaceHud,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = BorderGlow,
                    selectedBorderColor = ElectricCyan
                )
            )
        }
    }
}

@Composable
fun JarvisArcCoreOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    onTapToTalk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "arc_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 650 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .clip(CircleShape)
                .clickable(onClick = onTapToTalk)
                .testTag("tap_to_talk_orb"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val activeColor = when {
                    isListening -> EmeraldSafe
                    isSpeaking -> ArcGlowBlue
                    else -> ElectricCyan
                }
                drawCircle(
                    color = activeColor.copy(alpha = 0.14f),
                    radius = radius * pulse
                )
                drawCircle(
                    color = activeColor.copy(alpha = 0.65f),
                    radius = radius * 0.84f,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = activeColor.copy(alpha = 0.35f),
                    radius = radius * 0.68f,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = DeepCyanDim.copy(alpha = 0.85f),
                    radius = radius * 0.52f
                )
            }
            Icon(
                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = if (isListening) "Stop listening" else "Tap to talk to JARVIS",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(
            text = when {
                isListening -> "Listening… Tap to stop"
                isSpeaking -> "Speaking… Tap to interrupt"
                else -> "Tap orb to talk (Mic activates on tap only)"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (isListening) EmeraldSafe else ElectricCyan
        )
    }
}

@Composable
fun FloatingJarvisOrbShortcut(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = ElectricCyan,
        contentColor = VoidNavy,
        shape = CircleShape,
        modifier = modifier
            .size(56.dp)
            .testTag("floating_jarvis_shortcut")
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "Quick open JARVIS AI Assistant"
        )
    }
}

@Composable
fun HudBadgePill(
    label: String,
    icon: ImageVector? = null,
    active: Boolean = true
) {
    val accent = if (active) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = if (active) DeepCyanDim.copy(alpha = 0.45f) else SurfaceHud,
        border = BorderStroke(1.dp, if (active) ElectricCyan.copy(alpha = 0.6f) else BorderGlow)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHudElevated,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
