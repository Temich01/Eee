package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.AvailableCars
import com.example.game.model.GameScreen
import com.example.game.model.PlayerPreferences
import com.example.game.model.SteeringMode
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboGold

@Composable
fun MainMenuOverlay(
    prefs: PlayerPreferences,
    bestScore: Int,
    onNavigate: (GameScreen) -> Unit,
    onToggleSound: () -> Unit
) {
    val activeCar = AvailableCars.find { it.id == prefs.selectedCarId } ?: AvailableCars.first()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to DeepCarbon.copy(alpha = 0.72f),
                    0.32f to Color.Transparent,
                    0.68f to Color.Transparent,
                    1.0f to DeepCarbon.copy(alpha = 0.90f)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.tagline_shaders),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "NEON APEX",
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary
                )
                if (bestScore > 0) {
                    Text(
                        text = "${stringResource(R.string.hud_best)}: $bestScore",
                        style = MaterialTheme.typography.labelSmall,
                        color = TurboGold
                    )
                }
            }

            Surface(
                color = GlassPanel,
                shape = CircleShape,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("menu_sound_button")
                ) {
                    Icon(
                        imageVector = if (prefs.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Звук",
                        tint = if (prefs.soundEnabled) ElectricCyan else TextSecondary
                    )
                }
            }
        }

        // Bottom asymmetrical motorsport action deck
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active loadout pill
            Surface(
                color = GlassPanel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeCar.name} • ${activeCar.classLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${prefs.selectedTrack.titleRu} • ${prefs.shaderSettings.preset.titleRu}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${activeCar.topSpeedKmh} КМ/Ч",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                }
            }

            // Primary Launch Race CTA
            Button(
                onClick = { onNavigate(GameScreen.RACING) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("race_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = DeepCarbon
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_race),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
            }

            // Secondary navigation row: Garage, Shader Lab, Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTileButton(
                    title = stringResource(R.string.btn_garage),
                    icon = Icons.Default.DirectionsCar,
                    accent = NeonMagenta,
                    testTag = "garage_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GameScreen.GARAGE) }
                )
                MenuTileButton(
                    title = stringResource(R.string.btn_shaders),
                    icon = Icons.Default.AutoAwesome,
                    accent = TurboGold,
                    testTag = "shaders_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GameScreen.SHADER_LAB) }
                )
                MenuTileButton(
                    title = stringResource(R.string.btn_settings),
                    icon = Icons.Default.Tune,
                    accent = PlasmaEmerald,
                    testTag = "settings_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(GameScreen.SETTINGS) }
                )
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    title: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = GlassPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = GlassPanel,
            shape = CircleShape,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    tint = ElectricCyan
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingsScreenOverlay(
    prefs: PlayerPreferences,
    onSelectSteering: (SteeringMode) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCarbon.copy(alpha = 0.68f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            ScreenTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack
            )

            Text(
                text = "УПРАВЛЕНИЕ",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            SteeringMode.entries.forEach { mode ->
                val selected = prefs.steeringMode == mode
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectSteering(mode) }
                        .testTag("steer_mode_${mode.name.lowercase()}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) ElectricCyan.copy(alpha = 0.14f) else GlassPanel
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (selected) ElectricCyan else Color.White.copy(alpha = 0.12f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectSteering(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = ElectricCyan)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.titleRu,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = mode.descRu,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "АУДИО И ОТКЛИК",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = GlassPanel),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Звук двигателя и FX", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Процедурный синтезатор оборотов", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        Switch(
                            checked = prefs.soundEnabled,
                            onCheckedChange = onToggleSound,
                            modifier = Modifier.testTag("sound_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepCarbon, checkedTrackColor = ElectricCyan)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Vibration, contentDescription = null, tint = NeonMagenta)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Виброотклик", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Импульс при нитро и столкновении", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        Switch(
                            checked = prefs.vibrationEnabled,
                            onCheckedChange = onToggleVibration,
                            modifier = Modifier.testTag("vibration_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepCarbon, checkedTrackColor = NeonMagenta)
                        )
                    }
                }
            }
        }
    }
}
