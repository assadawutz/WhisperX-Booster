package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BoosterSettings
import com.example.model.GtAccentTheme
import com.example.model.GtShapeStyle
import com.example.model.VoicePreset
import com.example.system.ApkPackageExporter
import com.example.system.PackageExportResult
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.LocalGtColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ApkAndXapkExportCard(
    isTh: Boolean,
    onBuildLoadoutsBundleJson: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gtColors = LocalGtColors.current
    val appName = stringResource(R.string.app_name)
    val pkgSummary = remember(context) { ApkPackageExporter.inspectInstalledPackage(context) }

    var isExporting by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<PackageExportResult?>(null) }

    val apkCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            isExporting = true
            scope.launch {
                exportResult = ApkPackageExporter.exportApkToUri(context, uri)
                isExporting = false
            }
        }
    }

    val xapkCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            isExporting = true
            val loadoutsJson = onBuildLoadoutsBundleJson()
            scope.launch {
                exportResult = ApkPackageExporter.exportXapkToUri(
                    context = context,
                    destinationUri = uri,
                    appName = appName,
                    loadoutsJson = loadoutsJson
                )
                isExporting = false
            }
        }
    }

    GtPanelCard(
        modifier = modifier,
        accentColor = gtColors.rightTriggerAccent,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Download,
            title = if (isTh) "ดาวน์โหลดไฟล์ติดตั้ง APK / XAPK" else "Download APK / XAPK Package",
            subtitle = if (isTh) {
                "บันทึกไฟล์ติดตั้ง base.apk หรือแพ็กเกจ .xapk พร้อมโปรไฟล์ L/R ลงเครื่อง"
            } else {
                "Save installed APK or XAPK bundle (APK + manifest + GT50 loadouts) to Downloads"
            },
            accentColor = gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryPill(
                label = "VERSION",
                value = "v${pkgSummary.versionName}",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "BASE APK",
                value = pkgSummary.formattedSizeMb,
                accentColor = gtColors.rightTriggerAccent,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "SPLITS",
                value = if (pkgSummary.splitCount > 0) "${pkgSummary.splitCount} splits" else "Universal",
                accentColor = gtColors.telemetrySuccess,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    apkCreateLauncher.launch("GT50_Booster_v${pkgSummary.versionName}.apk")
                },
                enabled = !isExporting,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("download_apk_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.background
                    )
                } else {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTh) "โหลด APK" else "Download APK",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    xapkCreateLauncher.launch("GT50_Booster_Bundle_v${pkgSummary.versionName}.xapk")
                },
                enabled = !isExporting,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("download_xapk_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = gtColors.rightTriggerAccent,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTh) "โหลด XAPK" else "Download XAPK",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                val bundleJson = onBuildLoadoutsBundleJson()
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "GT 50 Pro All ROV Loadouts Bundle")
                    putExtra(Intent.EXTRA_TEXT, bundleJson)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Share GT50 Loadout Bundle"))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("share_loadouts_bundle_button"),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isTh) "แชร์ชุดการตั้งค่า L/R ทั้งหมด (.json)" else "Share All ROV Loadouts (.json)",
                style = MaterialTheme.typography.labelLarge
            )
        }

        exportResult?.let { result ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apk_export_result_banner"),
                shape = MaterialTheme.shapes.small,
                color = if (result.success) gtColors.telemetrySuccessContainer else MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(
                    1.dp,
                    if (result.success) gtColors.telemetrySuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error
                ),
                onClick = { exportResult = null }
            ) {
                Text(
                    text = result.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (result.success) gtColors.telemetrySuccess else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
fun AppCustomizationSuiteCard(
    booster: BoosterSettings,
    isTh: Boolean,
    onUpdateCommanderIgn: (String) -> Unit,
    onSelectAccentTheme: (GtAccentTheme) -> Unit,
    onSelectShapeStyle: (GtShapeStyle) -> Unit,
    onUpdateOverlayOpacity: (Float) -> Unit,
    onToggleOverlayGridSnap: (Boolean) -> Unit,
    onToggleSwipeToSwitch: (Boolean) -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onToggleThaiMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var ignDraft by remember(booster.commanderIgn) { mutableStateOf(booster.commanderIgn) }

    GtPanelCard(
        modifier = modifier,
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Palette,
            title = if (isTh) "การปรับแต่งขั้นสูง & ดีไซน์ GT 50 Pro" else "Granular HUD & Theme Customization",
            subtitle = if (isTh) {
                "ปรับชื่อในเกม, สีไฟ RGB, ทรงกรอบการ์ด, ความโปร่งใส Overlay และเสียงไมค์"
            } else {
                "Customize callsign, LED accent palette, card geometry, overlay opacity & voice EQ"
            },
            accentColor = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = ignDraft,
            onValueChange = {
                ignDraft = it
                onUpdateCommanderIgn(it)
            },
            label = { Text(if (isTh) "ชื่อในเกม (ROV IGN)" else "Commander Callsign / IGN") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_commander_ign")
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (isTh) "ธีมสีแสงไฟ GT 50 Pro" else "GT 50 Pro Signature Accent",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GtAccentTheme.entries.take(2).forEach { theme ->
                    SegmentedChoicePill(
                        label = theme.label,
                        sublabel = theme.tag,
                        selected = booster.accentTheme == theme,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = { onSelectAccentTheme(theme) },
                        testTag = "accent_theme_${theme.name.lowercase()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GtAccentTheme.entries.drop(2).forEach { theme ->
                    SegmentedChoicePill(
                        label = theme.label,
                        sublabel = theme.tag,
                        selected = booster.accentTheme == theme,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = { onSelectAccentTheme(theme) },
                        testTag = "accent_theme_${theme.name.lowercase()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (isTh) "รูปทรงกรอบการ์ด & HUD" else "HUD Card Corner Geometry",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GtShapeStyle.entries.forEach { style ->
                SegmentedChoicePill(
                    label = style.label,
                    sublabel = "${style.cardRadiusDp}dp",
                    selected = booster.shapeStyle == style,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectShapeStyle(style) },
                    testTag = "shape_style_${style.name.lowercase()}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isTh) "ความทึบ Overlay HUD" else "Overlay HUD Opacity",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(booster.overlayOpacity * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = booster.overlayOpacity,
            onValueChange = { onUpdateOverlayOpacity(it) },
            valueRange = 0.35f..1.0f,
            modifier = Modifier.testTag("slider_custom_overlay_opacity"),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isTh) "พรีเซ็ตเสียงไมค์ & การสื่อสาร" else "Voice Comms EQ Preset",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VoicePreset.entries) { preset ->
                SegmentedChoicePill(
                    label = preset.label,
                    selected = booster.voicePreset == preset,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectVoicePreset(preset) },
                    testTag = "custom_voice_${preset.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        GtToggleRow(
            title = if (isTh) "ดูดจุด L1/R1 ลงกึ่งกลางปุ่มสกิลอัตโนมัติ" else "Auto-Snap Triggers to Skill Anchors",
            subtitle = if (isTh) "ช่วยให้จัดตำแหน่งปุ่มบนหน้าจอแม่นยำขึ้น" else "Snaps dragged trigger zones onto nearest ROV button",
            checked = booster.overlayGridSnap,
            onCheckedChange = onToggleOverlayGridSnap,
            testTag = "toggle_custom_grid_snap",
            accentColor = MaterialTheme.colorScheme.primary
        )

        GtToggleRow(
            title = if (isTh) "ปัดเพื่อสลับโปรไฟล์ Strategy" else "Swipe Gesture Strategy Switch",
            subtitle = if (isTh) "สลับโปรไฟล์ปุ่มไหล่แบบรวดเร็วในหน้าจอลอย" else "Enables rapid cycling between GT 50 Pro trigger presets",
            checked = booster.swipeToSwitchStrategy,
            onCheckedChange = onToggleSwipeToSwitch,
            testTag = "toggle_custom_swipe_strategy",
            accentColor = MaterialTheme.colorScheme.primary
        )

        GtToggleRow(
            title = "ภาษาไทย / Thai Tactical Labels",
            subtitle = "Switch key Match Lab diagnostics, export & customization labels to Thai",
            checked = isTh,
            onCheckedChange = onToggleThaiMode,
            testTag = "toggle_thai_mode",
            accentColor = MaterialTheme.colorScheme.primary
        )
    }
}
