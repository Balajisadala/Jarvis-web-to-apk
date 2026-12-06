package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.JarvisLanguage
import com.example.model.JarvisModule
import com.example.model.UserPreferences
import com.example.ui.components.HudBadgePill
import com.example.ui.components.JarvisHudBackground
import com.example.ui.components.JarvisHudCard
import com.example.ui.theme.BorderBright
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.DeepCyanDim
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.SurfaceHud
import com.example.ui.theme.SurfaceHudElevated
import com.example.ui.theme.VoidNavy
import com.example.util.PhoneAssistantHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    prefs: UserPreferences,
    isServiceRunning: Boolean,
    savedContactsCount: Int,
    suggestionsCount: Int,
    chatsCount: Int,
    sharedInboxText: String?,
    onNavigateModule: (JarvisModule) -> Unit,
    onSpeakGreeting: (String) -> Unit,
    onOpenSharedInChat: () -> Unit,
    onDismissShared: () -> Unit
) {
    val language = JarvisLanguage.fromCode(prefs.languageCode)
    val greeting = PhoneAssistantHelper.buildOwnerGreeting(prefs.preferredName, language)

    JarvisHudBackground {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val columns = if (maxWidth >= 720.dp) 3 else 2

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(columns) }) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceHudElevated),
                        border = BorderStroke(1.2.dp, BorderBright.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_jarvis_hero_1796515222204),
                                    contentDescription = "JARVIS Core Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = VoidNavy.copy(alpha = 0.8f),
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "JARVIS AI v3.0 • HUD",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeakGreeting(greeting) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("speak_greeting_button")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = VoidNavy.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, ElectricCyan)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VolumeUp,
                                            contentDescription = "Speak owner greeting",
                                            tint = ElectricCyan,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HudBadgePill(
                                        label = if (isServiceRunning) "Background Active" else "Background Idle",
                                        icon = Icons.Filled.Layers,
                                        active = isServiceRunning
                                    )
                                    HudBadgePill(
                                        label = "Lang: ${language.nativeName}",
                                        icon = Icons.Filled.RecordVoiceOver,
                                        active = true
                                    )
                                    HudBadgePill(
                                        label = if (prefs.lockScreenCompanionEnabled) "Lock Safe Mode" else "Lock Off",
                                        icon = Icons.Filled.Lock,
                                        active = prefs.lockScreenCompanionEnabled
                                    )
                                    HudBadgePill(
                                        label = "People: $savedContactsCount • Chats: $chatsCount",
                                        icon = Icons.Filled.Shield,
                                        active = true
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onNavigateModule(JarvisModule.ASSISTANT) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricCyan,
                                            contentColor = VoidNavy
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("hero_tap_to_talk_button")
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tap-to-Talk")
                                    }
                                    OutlinedButton(
                                        onClick = { onNavigateModule(JarvisModule.FRIENDLY_CHAT) },
                                        border = BorderStroke(1.dp, ElectricCyan),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("hero_friendly_chat_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Friendly Chat", color = ElectricCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!sharedInboxText.isNullOrBlank()) {
                    item(span = { GridItemSpan(columns) }) {
                        JarvisHudCard(highlighted = true) {
                            Text(
                                text = "Shared Content Received",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                            Text(
                                text = sharedInboxText,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onOpenSharedInChat,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = VoidNavy
                                    )
                                ) {
                                    Text("Ask JARVIS About This")
                                }
                                OutlinedButton(onClick = onDismissShared) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COMMAND MODULES (12)",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "$suggestionsCount suggestions ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(JarvisModule.entries, key = { it.route }) { module ->
                    ModuleGridTile(
                        module = module,
                        badge = when (module) {
                            JarvisModule.BACKGROUND -> if (isServiceRunning) "ACTIVE" else "IDLE"
                            JarvisModule.PEOPLE_MEMORY -> "$savedContactsCount SAVED"
                            JarvisModule.SMART_SUGGESTIONS -> "$suggestionsCount ITEMS"
                            JarvisModule.CHAT_HISTORY -> "$chatsCount LOGS"
                            else -> null
                        },
                        onClick = { onNavigateModule(module) }
                    )
                }

                item(span = { GridItemSpan(columns) }) {
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }
    }
}

@Composable
private fun ModuleGridTile(
    module: JarvisModule,
    badge: String?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("module_tile_${module.number}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceHud),
        border = BorderStroke(1.dp, BorderGlow)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepCyanDim.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = moduleIcon(module),
                        contentDescription = module.title,
                        tint = ElectricCyan,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Text(
                    text = badge ?: "#${module.number.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge == "ACTIVE") EmeraldSafe else ElectricCyan
                )
            }
            Text(
                text = module.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = module.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun moduleIcon(module: JarvisModule): ImageVector = when (module) {
    JarvisModule.ASSISTANT -> Icons.Filled.AutoAwesome
    JarvisModule.BACKGROUND -> Icons.Filled.Layers
    JarvisModule.LOCK_SCREEN -> Icons.Filled.Lock
    JarvisModule.OWNER_GREETING -> Icons.Filled.RecordVoiceOver
    JarvisModule.FRIENDLY_CHAT -> Icons.Filled.ChatBubbleOutline
    JarvisModule.SMART_SUGGESTIONS -> Icons.Filled.Lightbulb
    JarvisModule.PEOPLE_MEMORY -> Icons.Filled.People
    JarvisModule.PHONE_APPS -> Icons.Filled.Apps
    JarvisModule.VOICE_STUDIO -> Icons.Filled.GraphicEq
    JarvisModule.SMART_NOTIFICATIONS -> Icons.Filled.NotificationsActive
    JarvisModule.CHAT_HISTORY -> Icons.Filled.History
    JarvisModule.PRIVACY_SETTINGS -> Icons.Filled.Shield
}
