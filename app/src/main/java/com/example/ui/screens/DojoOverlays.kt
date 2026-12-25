package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserSettings
import com.example.game.BladeStyle
import com.example.game.GameMode
import com.example.game.GameUiState
import com.example.ui.theme.DojoCardScrim
import com.example.ui.theme.DojoCream
import com.example.ui.theme.DojoCrimson
import com.example.ui.theme.DojoEmerald
import com.example.ui.theme.DojoGold
import com.example.ui.theme.DojoGoldBright
import com.example.ui.theme.DojoOutlineWarm
import com.example.ui.theme.DojoSandMuted
import com.example.ui.theme.DojoTangerine
import com.example.ui.theme.DojoWalnutDeep
import com.example.ui.theme.DojoWalnutElevated
import com.example.ui.theme.DojoWalnutSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale

@Composable
fun DojoMenuOverlay(
    bestScores: Map<GameMode, Int>,
    selectedBlade: BladeStyle,
    onStartMode: (GameMode) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with Settings button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DojoCardScrim,
                    border = BorderStroke(1.dp, DojoOutlineWarm),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(selectedBlade.glowColor),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = selectedBlade.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = DojoCream,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = DojoCardScrim,
                    border = BorderStroke(1.dp, DojoOutlineWarm),
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = DojoGold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Realistic Hero Showcase Cluster (Green Apple, Bomb, Orange)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                contentAlignment = Alignment.Center,
            ) {
                val applePlaceholder = if (LocalInspectionMode.current) painterResource(R.drawable.sprite_apple) else null
                val orangePlaceholder = if (LocalInspectionMode.current) painterResource(R.drawable.sprite_orange) else null
                val bombPlaceholder = if (LocalInspectionMode.current) painterResource(R.drawable.sprite_bomb) else null

                // Ambient glow behind fruit cluster
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0x44F4B942), Color.Transparent)
                            ),
                            shape = CircleShape,
                        ),
                )

                AsyncImage(
                    model = R.drawable.sprite_orange,
                    contentDescription = stringResource(R.string.cd_hero_orange),
                    placeholder = orangePlaceholder,
                    error = orangePlaceholder,
                    modifier = Modifier
                        .size(96.dp)
                        .offset(x = (-82).dp, y = 16.dp),
                    contentScale = ContentScale.Fit,
                )
                AsyncImage(
                    model = R.drawable.sprite_bomb,
                    contentDescription = stringResource(R.string.cd_hero_bomb),
                    placeholder = bombPlaceholder,
                    error = bombPlaceholder,
                    modifier = Modifier
                        .size(96.dp)
                        .offset(x = 82.dp, y = 10.dp),
                    contentScale = ContentScale.Fit,
                )
                AsyncImage(
                    model = R.drawable.sprite_apple,
                    contentDescription = stringResource(R.string.cd_hero_apple),
                    placeholder = applePlaceholder,
                    error = applePlaceholder,
                    modifier = Modifier
                        .size(126.dp)
                        .offset(y = (-6).dp),
                    contentScale = ContentScale.Fit,
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = DojoCream,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.menu_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = DojoSandMuted,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))

            // 3 Game Mode Cards
            ModeSelectCard(
                mode = GameMode.CLASSIC,
                bestScore = bestScores[GameMode.CLASSIC] ?: 0,
                accentColor = DojoCrimson,
                icon = Icons.Filled.LocalFireDepartment,
                testTag = "mode_card_classic",
                onClick = { onStartMode(GameMode.CLASSIC) },
            )
            Spacer(Modifier.height(12.dp))
            ModeSelectCard(
                mode = GameMode.ZEN,
                bestScore = bestScores[GameMode.ZEN] ?: 0,
                accentColor = DojoEmerald,
                icon = Icons.Filled.SelfImprovement,
                testTag = "mode_card_zen",
                onClick = { onStartMode(GameMode.ZEN) },
            )
            Spacer(Modifier.height(12.dp))
            ModeSelectCard(
                mode = GameMode.BLITZ,
                bestScore = bestScores[GameMode.BLITZ] ?: 0,
                accentColor = DojoTangerine,
                icon = Icons.Filled.Bolt,
                testTag = "mode_card_blitz",
                onClick = { onStartMode(GameMode.BLITZ) },
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.menu_swipe_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = DojoSandMuted.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ModeSelectCard(
    mode: GameMode,
    bestScore: Int,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DojoCardScrim),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp),
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = DojoCream,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DojoSandMuted,
                )
            }

            if (bestScore > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DojoWalnutElevated,
                    border = BorderStroke(1.dp, DojoGold.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = DojoGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = bestScore.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = DojoGoldBright,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
            }

            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_mode, mode.title),
                tint = DojoGold,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun DojoHudOverlay(
    state: GameUiState,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val best = state.bestScores[state.selectedMode] ?: 0
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        // Score & Best Column
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DojoCardScrim,
            border = BorderStroke(1.dp, DojoOutlineWarm),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.score.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = DojoGoldBright,
                    )
                    if (state.isFrenzy) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DojoTangerine,
                        ) {
                            Text(
                                text = stringResource(R.string.frenzy_badge),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = DojoWalnutDeep,
                            )
                        }
                    }
                }
                Text(
                    text = if (best > 0) "BEST ${maxOf(best, state.score)}" else state.selectedMode.title.uppercase(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = DojoSandMuted,
                )
            }
        }

        // Right cluster: Lives/Timer + Mute + Pause
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Lives (Classic) or Timer (Zen/Blitz)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DojoCardScrim,
                border = BorderStroke(1.dp, DojoOutlineWarm),
            ) {
                if (state.selectedMode.durationSec != null) {
                    val secs = state.timeRemainingSec.toInt().coerceAtLeast(0)
                    val mins = secs / 60
                    val rem = secs % 60
                    val formatted = String.format(Locale.US, "%d:%02d", mins, rem)
                    val urgent = secs <= 10
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = stringResource(R.string.cd_time_remaining),
                            tint = if (urgent) DojoCrimson else DojoGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatted,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = if (urgent) DojoCrimson else DojoCream,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(state.selectedMode.maxLives) { idx ->
                            val alive = idx < state.livesRemaining
                            Icon(
                                imageVector = if (alive) Icons.Filled.Favorite else Icons.Filled.Close,
                                contentDescription = if (alive) stringResource(R.string.cd_life_active) else stringResource(R.string.cd_life_lost),
                                tint = if (alive) DojoCrimson else DojoSandMuted.copy(alpha = 0.45f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = DojoCardScrim,
                border = BorderStroke(1.dp, DojoOutlineWarm),
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("mute_button"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_toggle_sound),
                        tint = if (soundEnabled) DojoCream else DojoSandMuted,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = DojoCardScrim,
                border = BorderStroke(1.dp, DojoOutlineWarm),
            ) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier.testTag("pause_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_pause_game),
                        tint = DojoGold,
                    )
                }
            }
        }
    }
}

@Composable
fun PausedOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA60B0603))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = DojoWalnutSurface),
            border = BorderStroke(1.dp, DojoOutlineWarm),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.paused_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = DojoCream,
                )
                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("resume_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DojoGold,
                        contentColor = DojoWalnutDeep,
                    ),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("restart_button"),
                    border = BorderStroke(1.dp, DojoOutlineWarm),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = DojoCream)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_restart), color = DojoCream)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_menu_button"),
                    border = BorderStroke(1.dp, DojoOutlineWarm),
                ) {
                    Text(stringResource(R.string.action_main_menu), color = DojoSandMuted)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    state: GameUiState,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler(onBack = onMainMenu)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99090503))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
        ) {
            Card(
                modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = DojoWalnutSurface),
                border = BorderStroke(1.5.dp, if (state.isNewBest) DojoGold else DojoOutlineWarm),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.isNewBest) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DojoGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, DojoGold),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = DojoGoldBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.new_best_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DojoGoldBright,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    Text(
                        text = state.gameOverReason.ifBlank { stringResource(R.string.game_over_default) },
                        style = MaterialTheme.typography.headlineMedium,
                        color = DojoCream,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${state.selectedMode.title} Mode",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DojoSandMuted,
                    )

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = state.score.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 54.sp,
                        color = DojoGoldBright,
                    )
                    Text(
                        text = stringResource(R.string.final_score_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = DojoSandMuted,
                    )

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = DojoOutlineWarm)
                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatMiniColumn(
                            label = stringResource(R.string.stat_sliced),
                            value = state.fruitsSliced.toString(),
                        )
                        StatMiniColumn(
                            label = stringResource(R.string.stat_max_combo),
                            value = if (state.maxCombo >= 3) "${state.maxCombo}x" else "-",
                        )
                        StatMiniColumn(
                            label = stringResource(R.string.stat_best),
                            value = (state.bestScores[state.selectedMode] ?: state.score).toString(),
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("play_again_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DojoGold,
                            contentColor = DojoWalnutDeep,
                        ),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onMainMenu,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("main_menu_button"),
                        border = BorderStroke(1.dp, DojoOutlineWarm),
                    ) {
                        Text(stringResource(R.string.action_change_mode), color = DojoCream)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniColumn(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = DojoCream,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = DojoSandMuted,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DojoSettingsSheet(
    settings: UserSettings,
    onSelectBlade: (BladeStyle) -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DojoWalnutSurface,
        contentColor = DojoCream,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = DojoCream,
            )
            Spacer(Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.blade_armory_label),
                style = MaterialTheme.typography.labelMedium,
                color = DojoSandMuted,
            )
            Spacer(Modifier.height(10.dp))

            BladeStyle.entries.forEach { blade ->
                val selected = blade == settings.selectedBlade
                Surface(
                    onClick = { onSelectBlade(blade) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("blade_option_${blade.name.lowercase()}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) DojoWalnutElevated else DojoWalnutDeep,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) blade.glowColor else DojoOutlineWarm,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(blade.coreColor, blade.glowColor, Color.Transparent)
                                    )
                                )
                                .border(1.dp, blade.glowColor, CircleShape),
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = blade.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = DojoCream,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text(
                                text = stringResource(R.string.equipped_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = DojoGoldBright,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = DojoOutlineWarm)
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSoundChanged(!settings.soundEnabled) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.sound_effects_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.sound_effects_subtitle), style = MaterialTheme.typography.bodyMedium, color = DojoSandMuted)
                }
                Switch(
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundChanged,
                    modifier = Modifier.testTag("sound_switch"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onHapticsChanged(!settings.hapticsEnabled) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.haptics_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.haptics_subtitle), style = MaterialTheme.typography.bodyMedium, color = DojoSandMuted)
                }
                Switch(
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChanged,
                    modifier = Modifier.testTag("haptics_switch"),
                )
            }
        }
    }
}
