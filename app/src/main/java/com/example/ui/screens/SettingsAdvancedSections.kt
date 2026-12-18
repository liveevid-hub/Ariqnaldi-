package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.media.SrtGenerator
import com.example.data.model.AspectRatioOption
import com.example.data.model.AutoClipConfig
import com.example.data.model.BitrateMode
import com.example.data.model.FramerateOption
import com.example.data.model.HardwareAccel
import com.example.data.model.OutputFormat
import com.example.data.model.OutputResolution
import com.example.data.model.VerticalFitMode
import com.example.data.model.WatermarkPosition
import com.example.ui.components.CompactMetricPill
import com.example.ui.components.StudioChipSelectorRow
import com.example.ui.components.StudioSectionCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusSuccess

@Composable
fun OutputSettingsSection(
    config: AutoClipConfig,
    onUpdateConfig: ((AutoClipConfig) -> AutoClipConfig) -> Unit,
) {
    StudioSectionCard(
        title = "D. Output & Resolusi",
        subtitle = "Aspect ratio, resolusi HD/4K, bitrate & FPS",
        icon = Icons.Filled.AspectRatio,
    ) {
        Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AspectRatioOption.entries.forEach { option ->
                val selected = config.aspectRatio == option
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onUpdateConfig { it.copy(aspectRatio = option) } },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val boxW = when (option) {
                            AspectRatioOption.LANDSCAPE_16_9 -> 36.dp
                            AspectRatioOption.VERTICAL_9_16 -> 20.dp
                            AspectRatioOption.SQUARE_1_1 -> 26.dp
                        }
                        val boxH = when (option) {
                            AspectRatioOption.LANDSCAPE_16_9 -> 20.dp
                            AspectRatioOption.VERTICAL_9_16 -> 34.dp
                            AspectRatioOption.SQUARE_1_1 -> 26.dp
                        }
                        Box(
                            modifier = Modifier
                                .size(width = boxW, height = boxH)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (option) {
                                AspectRatioOption.LANDSCAPE_16_9 -> "YouTube"
                                AspectRatioOption.VERTICAL_9_16 -> "Reels/TT"
                                AspectRatioOption.SQUARE_1_1 -> "IG Feed"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Text("Resolusi", style = MaterialTheme.typography.titleSmall)
        StudioChipSelectorRow(
            items = OutputResolution.entries,
            selectedItem = config.outputResolution,
            labelProvider = { it.label },
            onSelect = { res -> onUpdateConfig { it.copy(outputResolution = res) } },
        )

        Text("Format File", style = MaterialTheme.typography.titleSmall)
        StudioChipSelectorRow(
            items = OutputFormat.entries,
            selectedItem = config.outputFormat,
            labelProvider = { it.label },
            onSelect = { fmt -> onUpdateConfig { it.copy(outputFormat = fmt) } },
        )

        Text("Bitrate", style = MaterialTheme.typography.titleSmall)
        StudioChipSelectorRow(
            items = BitrateMode.entries,
            selectedItem = config.bitrateMode,
            labelProvider = { it.label },
            onSelect = { bm -> onUpdateConfig { it.copy(bitrateMode = bm) } },
        )

        if (config.bitrateMode == BitrateMode.CUSTOM) {
            SliderSettingRow(
                label = "Custom Bitrate",
                valueText = "${config.customBitrateMbps} Mbps",
                value = config.customBitrateMbps.toFloat(),
                valueRange = 2f..35f,
                onValueChange = { v -> onUpdateConfig { it.copy(customBitrateMbps = v.toInt()) } },
            )
        }

        Text("Framerate", style = MaterialTheme.typography.titleSmall)
        StudioChipSelectorRow(
            items = FramerateOption.entries,
            selectedItem = config.framerate,
            labelProvider = { it.label },
            onSelect = { fps -> onUpdateConfig { it.copy(framerate = fps) } },
        )

        Text("Padding / Crop Vertical", style = MaterialTheme.typography.titleSmall)
        StudioChipSelectorRow(
            items = VerticalFitMode.entries,
            selectedItem = config.verticalFitMode,
            labelProvider = { it.label },
            onSelect = { mode -> onUpdateConfig { it.copy(verticalFitMode = mode) } },
        )
    }
}

@Composable
fun StorageSettingsSection(
    config: AutoClipConfig,
    onUpdateConfig: ((AutoClipConfig) -> AutoClipConfig) -> Unit,
    onShowJsonPreview: () -> Unit,
    onResetConfig: () -> Unit,
) {
    StudioSectionCard(
        title = "E. Penyimpanan",
        subtitle = "Folder output, template nama file & JSON config",
        icon = Icons.Filled.Folder,
        accentColor = StatusSuccess,
    ) {
        OutlinedTextField(
            value = config.outputFolder,
            onValueChange = { value -> onUpdateConfig { it.copy(outputFolder = value) } },
            label = { Text("Folder Output Default") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = config.filenameTemplate,
            onValueChange = { value -> onUpdateConfig { it.copy(filenameTemplate = value) } },
            label = { Text("Template Nama File") },
            supportingText = {
                Text(
                    text = "Preview: ${SrtGenerator.previewTemplate(config)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusSuccess,
                )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-delete source video", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Hapus video sumber sementara setelah export selesai",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = config.autoDeleteSource,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(autoDeleteSource = enabled) } },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onShowJsonPreview,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Lihat JSON", maxLines = 1)
            }
            OutlinedButton(
                onClick = onResetConfig,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Default", maxLines = 1)
            }
        }
    }
}

@Composable
fun AdvancedSettingsSection(
    config: AutoClipConfig,
    onUpdateConfig: ((AutoClipConfig) -> AutoClipConfig) -> Unit,
) {
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUpdateConfig { it.copy(watermarkEnabled = true, watermarkUri = uri.toString()) }
        }
    }
    val introPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUpdateConfig { it.copy(introUri = uri.toString()) }
        }
    }
    val outroPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUpdateConfig { it.copy(outroUri = uri.toString()) }
        }
    }

    StudioSectionCard(
        title = "F. Pengaturan Lanjutan",
        subtitle = "Watermark, intro/outro, akselerasi HW & thread",
        icon = Icons.Filled.Memory,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Watermark / Logo Overlay", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (config.watermarkUri != null) "Logo kustom terpilih" else "Gunakan badge default atau unggah logo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = config.watermarkEnabled,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(watermarkEnabled = enabled) } },
            )
        }

        if (config.watermarkEnabled) {
            OutlinedButton(
                onClick = {
                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (config.watermarkUri != null) "Ganti Gambar Logo" else "Upload Gambar Watermark")
            }

            Text("Posisi Watermark", style = MaterialTheme.typography.titleSmall)
            StudioChipSelectorRow(
                items = WatermarkPosition.entries,
                selectedItem = config.watermarkPosition,
                labelProvider = { it.label },
                onSelect = { pos -> onUpdateConfig { it.copy(watermarkPosition = pos) } },
            )

            SliderSettingRow(
                label = "Opacity Watermark",
                valueText = "${(config.watermarkOpacity * 100).toInt()}%",
                value = config.watermarkOpacity,
                valueRange = 0.2f..1f,
                onValueChange = { op -> onUpdateConfig { it.copy(watermarkOpacity = op) } },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    introPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (config.introUri != null) "Intro ✓" else "Pilih Intro", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    outroPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (config.outroUri != null) "Outro ✓" else "Pilih Outro", maxLines = 1)
            }
        }

        Text("Hardware Acceleration", style = MaterialTheme.typography.titleSmall)
        StudioChipSelectorRow(
            items = HardwareAccel.entries,
            selectedItem = config.hardwareAccel,
            labelProvider = { it.label },
            onSelect = { hw -> onUpdateConfig { it.copy(hardwareAccel = hw) } },
        )

        SliderSettingRow(
            label = "Jumlah Thread Processing",
            valueText = "${config.processingThreads} thread",
            value = config.processingThreads.toFloat(),
            valueRange = 1f..8f,
            steps = 6,
            onValueChange = { v -> onUpdateConfig { it.copy(processingThreads = v.toInt()) } },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Flag Cookies (--cookies cookies.txt)", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Aktifkan di catatan perintah yt-dlp untuk video age-restricted",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = config.useCookiesNote,
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(useCookiesNote = enabled) } },
            )
        }
    }
}

@Composable
fun JsonConfigPreviewDialog(
    jsonText: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("autoclip_config.json")
                CompactMetricPill(text = "JSON", color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                Text(
                    text = jsonText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
        confirmButton = {
            Button(onClick = onShare) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan")
            }
        },
    )
}
