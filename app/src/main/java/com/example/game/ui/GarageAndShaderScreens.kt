package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.AvailableCars
import com.example.game.model.CarPaintSwatches
import com.example.game.model.PlayerPreferences
import com.example.game.model.ShaderPreset
import com.example.game.model.TrackTheme
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboGold

@Composable
fun GarageScreenOverlay(
    prefs: PlayerPreferences,
    onSelectCar: (String) -> Unit,
    onSelectPaint: (String) -> Unit,
    onSelectUnderglow: (String) -> Unit,
    onSelectTrack: (TrackTheme) -> Unit,
    onStartRace: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val selectedCar = AvailableCars.find { it.id == prefs.selectedCarId } ?: AvailableCars.first()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to DeepCarbon.copy(alpha = 0.65f),
                    0.35f to Color.Transparent,
                    0.50f to DeepCarbon.copy(alpha = 0.55f),
                    1.0f to DeepCarbon.copy(alpha = 0.94f)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
        ) {
            ScreenTopBar(
                title = stringResource(R.string.garage_title),
                onBack = onBack
            )

            // Leave upper viewport open so user sees live 3D car & track shaders!
            Spacer(modifier = Modifier.weight(0.28f))

            Column(
                modifier = Modifier
                    .weight(0.72f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ВЫБОР БОЛИДА",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AvailableCars, key = { it.id }) { car ->
                        val active = car.id == selectedCar.id
                        Card(
                            modifier = Modifier
                                .width(196.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectCar(car.id) }
                                .testTag("car_card_${car.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) ElectricCyan.copy(alpha = 0.16f) else GlassPanel
                            ),
                            border = BorderStroke(1.5.dp, if (active) ElectricCyan else Color.White.copy(alpha = 0.14f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(car.classLabel, style = MaterialTheme.typography.labelSmall, color = TurboGold)
                                    Text("${car.topSpeedKmh} КМ/Ч", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                }
                                Text(car.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                StatBar("УСКОР.", car.accelerationRating, ElectricCyan)
                                StatBar("УПРАВЛ.", car.handlingRating, PlasmaEmerald)
                                StatBar("НИТРО", car.nitroRating, NeonMagenta)
                            }
                        }
                    }
                }

                // Paint & Underglow Swatches
                Card(
                    colors = CardDefaults.cardColors(containerColor = GlassPanel),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ОКРАСКА КУЗОВА (МЕТАЛЛИК)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CarPaintSwatches.forEach { swatch ->
                                ColorSwatchCircle(
                                    color = swatch.color,
                                    selected = prefs.selectedPaintId == swatch.id,
                                    testTag = "paint_${swatch.id}",
                                    onClick = { onSelectPaint(swatch.id) }
                                )
                            }
                        }

                        Text("НЕОНОВАЯ ПОДСВЕТКА ДНИЩА", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CarPaintSwatches.forEach { swatch ->
                                ColorSwatchCircle(
                                    color = swatch.color,
                                    selected = prefs.selectedUnderglowId == swatch.id,
                                    testTag = "underglow_${swatch.id}",
                                    onClick = { onSelectUnderglow(swatch.id) }
                                )
                            }
                        }
                    }
                }

                // Track Theme Selection
                Text(
                    text = "ТРАССА И АТМОСФЕРА",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(TrackTheme.entries, key = { it.id }) { track ->
                        val active = prefs.selectedTrack == track
                        Surface(
                            modifier = Modifier
                                .width(205.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTrack(track) }
                                .testTag("track_card_${track.id}"),
                            color = if (active) track.primaryColor.copy(alpha = 0.18f) else GlassPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, if (active) track.primaryColor else Color.White.copy(alpha = 0.14f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = track.titleRu,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = track.subtitleRu,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onStartRace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("garage_race_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCarbon)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_race), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(58.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Color.White.copy(alpha = 0.10f)
        )
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .padding(4.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Выбрано",
                tint = DeepCarbon,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ShaderLabScreenOverlay(
    prefs: PlayerPreferences,
    onApplyPreset: (ShaderPreset) -> Unit,
    onUpdateSliders: (bloom: Float?, wetness: Float?, chromatic: Float?, rain: Float?, scanlines: Float?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = prefs.shaderSettings

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to DeepCarbon.copy(alpha = 0.58f),
                    0.35f to Color.Transparent,
                    0.50f to DeepCarbon.copy(alpha = 0.65f),
                    1.0f to DeepCarbon.copy(alpha = 0.94f)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
        ) {
            ScreenTopBar(
                title = stringResource(R.string.shader_lab_title),
                onBack = onBack
            )

            // Upper preview area stays transparent so user sees shaders live!
            Spacer(modifier = Modifier.weight(0.28f))

            Column(
                modifier = Modifier
                    .weight(0.72f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ПРЕСЕТЫ ШЕЙДЕРОВ (LIVE GLSL)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TurboGold
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ShaderPreset.entries, key = { it.id }) { preset ->
                        val active = s.preset == preset
                        Surface(
                            modifier = Modifier
                                .width(176.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onApplyPreset(preset) }
                                .testTag("shader_preset_${preset.id}"),
                            color = if (active) TurboGold.copy(alpha = 0.18f) else GlassPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, if (active) TurboGold else Color.White.copy(alpha = 0.14f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(preset.titleRu, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(preset.subtitleRu, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = GlassPanel),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShaderSliderRow(
                            label = "Bloom / Неоновое свечение",
                            value = s.bloomIntensity,
                            accent = ElectricCyan,
                            onValueChange = { onUpdateSliders(it, null, null, null, null) }
                        )
                        ShaderSliderRow(
                            label = "Мокрый асфальт и лужи",
                            value = s.wetness,
                            accent = PlasmaEmerald,
                            onValueChange = { onUpdateSliders(null, it, null, null, null) }
                        )
                        ShaderSliderRow(
                            label = "Хроматическая аберрация",
                            value = s.chromaticAberration,
                            accent = NeonMagenta,
                            onValueChange = { onUpdateSliders(null, null, it, null, null) }
                        )
                        ShaderSliderRow(
                            label = "Капли дождя на камере",
                            value = s.rainIntensity,
                            accent = ElectricCyan,
                            onValueChange = { onUpdateSliders(null, null, null, it, null) }
                        )
                        ShaderSliderRow(
                            label = "CRT / Визор-сканлайны",
                            value = s.scanlines,
                            accent = TurboGold,
                            onValueChange = { onUpdateSliders(null, null, null, null, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShaderSliderRow(
    label: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}
