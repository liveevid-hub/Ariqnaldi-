package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoClipConfig
import com.example.data.model.ClipMode
import com.example.data.model.DownloadQuality
import com.example.data.model.MediaDownloadMode
import com.example.data.model.Sensitivity
import com.example.data.model.SubtitleFont
import com.example.data.model.SubtitleLanguage
import com.example.data.model.SubtitleOutputFormat
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyle
import com.example.data.model.VideoPlatform
import com.example.ui.components.CompactMetricPill
import com.example.ui.components.StudioChipSelectorRow
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.SubtitlePreviewBox
import com.example.ui.state.AutoClipUiState
import com.example.ui.theme.CoralAmber
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    uiState: AutoClipUiState,
    onUpdateConfig: ((AutoClipConfig) -> AutoClipConfig) -> Unit,
    onResetConfig: () -> Unit,
    onShowJsonPreview: () -> Unit,
    onDismissJsonPreview: () -> Unit,
    onShareJsonConfig: () -> Unit,
    onStartClipping: () -> Unit,
    onGoDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.config
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val sections = listOf(
        "A. Sumber" to 1,
        "B. Clipping" to 2,
        "C. Subtitle" to 3,
        "D. Output" to 4,
        "E. Simpan" to 5,
        "F. Lanjutan" to 6,
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Pengaturan Studio", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "Tersimpan otomatis di autoclip_config.json",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CompactMetricPill(
                            text = "${config.aspectRatio.label} • ${config.outputResolution.shortLabel}",
                            color = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sections.forEach { (label, idx) ->
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { scope.launch { listState.animateScrollToItem(idx) } },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // A. Sumber Video
            item {
                StudioSectionCard(
                    title = "A. Sumber Video",
                    subtitle = "Platform, kualitas unduhan & mode media",
                    icon = Icons.Filled.Download,
                ) {
                    Text("Platform Sumber", style = MaterialTheme.typography.titleSmall)
                    StudioChipSelectorRow(
                        items = listOf(
                            VideoPlatform.AUTO,
                            VideoPlatform.YOUTUBE,
                            VideoPlatform.TIKTOK,
                            VideoPlatform.INSTAGRAM,
                        ),
                        selectedItem = config.preferredPlatform,
                        labelProvider = { it.label },
                        onSelect = { p -> onUpdateConfig { it.copy(preferredPlatform = p) } },
                    )

                    Text("Kualitas Download", style = MaterialTheme.typography.titleSmall)
                    StudioChipSelectorRow(
                        items = DownloadQuality.entries,
                        selectedItem = config.downloadQuality,
                        labelProvider = { it.label },
                        onSelect = { q -> onUpdateConfig { it.copy(downloadQuality = q) } },
                    )

                    Text("Opsi Unduhan", style = MaterialTheme.typography.titleSmall)
                    StudioChipSelectorRow(
                        items = MediaDownloadMode.entries,
                        selectedItem = config.mediaDownloadMode,
                        labelProvider = { it.label },
                        onSelect = { m -> onUpdateConfig { it.copy(mediaDownloadMode = m) } },
                    )
                }
            }

            // B. Clipping Otomatis
            item {
                StudioSectionCard(
                    title = "B. Clipping Otomatis",
                    subtitle = "Mode potong, jumlah klip, durasi & sensitivitas",
                    icon = Icons.Filled.ContentCut,
                    accentColor = CoralAmber,
                ) {
                    Text("Mode Clip", style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClipMode.entries.forEach { mode ->
                            val selected = config.clipMode == mode
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateConfig { it.copy(clipMode = mode) } },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CoralAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CoralAmber else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) CoralAmber else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = mode.desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Mode aktif",
                                            tint = CoralAmber,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (config.clipMode == ClipMode.MANUAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = config.manualStartSec.toString(),
                                onValueChange = { raw ->
                                    raw.toIntOrNull()?.let { v -> onUpdateConfig { it.copy(manualStartSec = v.coerceAtLeast(0)) } }
                                },
                                label = { Text("Start (detik)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = config.manualEndSec.toString(),
                                onValueChange = { raw ->
                                    raw.toIntOrNull()?.let { v -> onUpdateConfig { it.copy(manualEndSec = v.coerceAtLeast(5)) } }
                                },
                                label = { Text("End (detik)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    SliderSettingRow(
                        label = "Jumlah Clip Target",
                        valueText = "${config.targetClipCount} klip",
                        value = config.targetClipCount.toFloat(),
                        valueRange = 3f..10f,
                        steps = 6,
                        accent = CoralAmber,
                        onValueChange = { v -> onUpdateConfig { it.copy(targetClipCount = v.toInt()) } },
                    )

                    Text("Durasi Target per Clip", style = MaterialTheme.typography.titleSmall)
                    val presetDurations = listOf(15, 30, 60)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presetDurations.forEach { sec ->
                            val selected = !config.customDurationEnabled && config.targetDurationSec == sec
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdateConfig { it.copy(targetDurationSec = sec, customDurationEnabled = false) }
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CoralAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, if (selected) CoralAmber else MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                    Text("${sec}s", style = MaterialTheme.typography.labelLarge, color = if (selected) CoralAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        val customSelected = config.customDurationEnabled
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateConfig { it.copy(customDurationEnabled = true) } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (customSelected) CoralAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (customSelected) CoralAmber else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text("Custom", style = MaterialTheme.typography.labelLarge, color = if (customSelected) CoralAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if (config.customDurationEnabled) {
                        SliderSettingRow(
                            label = "Durasi Kustom",
                            valueText = "${config.targetDurationSec} detik",
                            value = config.targetDurationSec.toFloat(),
                            valueRange = 10f..120f,
                            accent = CoralAmber,
                            onValueChange = { v -> onUpdateConfig { it.copy(targetDurationSec = v.toInt()) } },
                        )
                    }

                    Text("Sensitivitas Deteksi Highlight", style = MaterialTheme.typography.titleSmall)
                    StudioChipSelectorRow(
                        items = Sensitivity.entries,
                        selectedItem = config.sensitivity,
                        labelProvider = { it.label },
                        accentColor = CoralAmber,
                        onSelect = { s -> onUpdateConfig { it.copy(sensitivity = s) } },
                    )

                    SliderSettingRow(
                        label = "Overlap Antar Clip",
                        valueText = "${config.overlapSec} detik",
                        value = config.overlapSec.toFloat(),
                        valueRange = 0f..5f,
                        steps = 4,
                        accent = CoralAmber,
                        onValueChange = { v -> onUpdateConfig { it.copy(overlapSec = v.toInt()) } },
                    )
                }
            }

            // C. Subtitle
            item {
                SubtitleSettingsCard(
                    config = config,
                    thumbnailUrl = uiState.analyzedVideo?.thumbnailUrl,
                    localThumbPath = uiState.analyzedVideo?.localThumbPath,
                    onUpdateConfig = onUpdateConfig,
                )
            }

            // D. Output & Resolusi
            item {
                OutputSettingsSection(config = config, onUpdateConfig = onUpdateConfig)
            }

            // E. Penyimpanan
            item {
                StorageSettingsSection(
                    config = config,
                    onUpdateConfig = onUpdateConfig,
                    onShowJsonPreview = onShowJsonPreview,
                    onResetConfig = onResetConfig,
                )
            }

            // F. Pengaturan Lanjutan
            item {
                AdvancedSettingsSection(config = config, onUpdateConfig = onUpdateConfig)
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                if (uiState.analyzedVideo != null) {
                    Button(
                        onClick = onStartClipping,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("settings_start_clipping_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralAmber,
                            contentColor = Color(0xFF1F0702),
                        ),
                    ) {
                        Text(
                            text = "Simpan Config & Start Clipping",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = onGoDashboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Pilih Video di Beranda", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (uiState.configSavedJsonPreview != null) {
        JsonConfigPreviewDialog(
            jsonText = uiState.configSavedJsonPreview,
            onDismiss = onDismissJsonPreview,
            onShare = onShareJsonConfig,
        )
    }
}

@Composable
private fun SubtitleSettingsCard(
    config: AutoClipConfig,
    thumbnailUrl: String?,
    localThumbPath: String?,
    onUpdateConfig: ((AutoClipConfig) -> AutoClipConfig) -> Unit,
) {
    var fontDropdownExpanded by remember { mutableStateOf(false) }

    val textColorSwatches = listOf(0xFFFFFFFFL, 0xFF00E5FFL, 0xFFFFE600L, 0xFFFF6B4AL, 0xFF22C55EL)
    val bgColorSwatches = listOf(0xCC080B10L, 0x00000000L, 0xCC1E293BL, 0xCC3F1A12L, 0xCC261E47L)

    StudioSectionCard(
        title = "C. Subtitle (Auto-Caption)",
        subtitle = "Bahasa, font, warna, posisi & format SRT / Burn-in",
        icon = Icons.Filled.ClosedCaption,
        accentColor = StudioViolet,
        trailing = {
            Switch(
                checked = config.subtitleEnabled,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(subtitleEnabled = enabled) } },
                modifier = Modifier.testTag("subtitle_toggle_switch"),
            )
        },
    ) {
        SubtitlePreviewBox(
            config = config,
            captionText = if (config.subtitleLanguage == com.example.data.model.SubtitleLanguage.ENGLISH) {
                "Watch this viral hook moment!"
            } else {
                "Lihat momen hook viral ini!"
            },
            thumbnailUrl = thumbnailUrl,
            localThumbPath = localThumbPath,
            highlightWordIndex = 2,
        )

        if (config.subtitleEnabled) {
            Text("Bahasa Transkripsi", style = MaterialTheme.typography.titleSmall)
            StudioChipSelectorRow(
                items = SubtitleLanguage.entries,
                selectedItem = config.subtitleLanguage,
                labelProvider = { it.label },
                accentColor = StudioViolet,
                onSelect = { lang -> onUpdateConfig { it.copy(subtitleLanguage = lang) } },
            )

            Text("Gaya Subtitle", style = MaterialTheme.typography.titleSmall)
            StudioChipSelectorRow(
                items = SubtitleStyle.entries,
                selectedItem = config.subtitleStyle,
                labelProvider = { it.label },
                accentColor = StudioViolet,
                onSelect = { st -> onUpdateConfig { it.copy(subtitleStyle = st) } },
            )

            Text("Font Family", style = MaterialTheme.typography.titleSmall)
            Box {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { fontDropdownExpanded = true },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(config.subtitleFont.label, style = MaterialTheme.typography.bodyMedium)
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pilih font")
                    }
                }
                DropdownMenu(
                    expanded = fontDropdownExpanded,
                    onDismissRequest = { fontDropdownExpanded = false },
                ) {
                    SubtitleFont.entries.forEach { font ->
                        DropdownMenuItem(
                            text = { Text(font.label) },
                            onClick = {
                                onUpdateConfig { it.copy(subtitleFont = font) }
                                fontDropdownExpanded = false
                            },
                        )
                    }
                }
            }

            SliderSettingRow(
                label = "Ukuran Font",
                valueText = "${config.subtitleFontSizeSp} sp",
                value = config.subtitleFontSizeSp.toFloat(),
                valueRange = 14f..34f,
                accent = StudioViolet,
                onValueChange = { v -> onUpdateConfig { it.copy(subtitleFontSizeSp = v.toInt()) } },
            )

            ColorSwatchPickerRow(
                label = "Warna Teks",
                swatches = textColorSwatches,
                selectedHex = config.subtitleTextColorHex,
                onSelect = { hex -> onUpdateConfig { it.copy(subtitleTextColorHex = hex) } },
            )
            ColorSwatchPickerRow(
                label = "Warna Background",
                swatches = bgColorSwatches,
                selectedHex = config.subtitleBgColorHex,
                onSelect = { hex -> onUpdateConfig { it.copy(subtitleBgColorHex = hex) } },
            )

            Text("Posisi Subtitle", style = MaterialTheme.typography.titleSmall)
            StudioChipSelectorRow(
                items = SubtitlePosition.entries,
                selectedItem = config.subtitlePosition,
                labelProvider = { it.label },
                accentColor = StudioViolet,
                onSelect = { pos -> onUpdateConfig { it.copy(subtitlePosition = pos) } },
            )

            Text("Format Output Subtitle", style = MaterialTheme.typography.titleSmall)
            StudioChipSelectorRow(
                items = SubtitleOutputFormat.entries,
                selectedItem = config.subtitleOutputFormat,
                labelProvider = { it.label },
                accentColor = StudioViolet,
                onSelect = { fmt -> onUpdateConfig { it.copy(subtitleOutputFormat = fmt) } },
            )
        }
    }
}

@Composable
internal fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color = MaterialTheme.colorScheme.primary,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            CompactMetricPill(
                text = valueText,
                color = accent,
                containerColor = accent.copy(alpha = 0.14f),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
            ),
        )
    }
}

@Composable
private fun ColorSwatchPickerRow(
    label: String,
    swatches: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            CompactMetricPill(text = "#${selectedHex.toString(16).uppercase().takeLast(6)}")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.forEach { hex ->
                val selected = hex == selectedHex
                val swatchColor = Color(hex)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (hex == 0x00000000L) Color.DarkGray else swatchColor)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (hex == 0x00000000L) {
                            Text("Ø", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
