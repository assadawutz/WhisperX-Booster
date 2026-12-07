package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CloudProfile
import com.example.data.CounterStrategyRecommendation
import com.example.model.RovHeroRole
import com.example.model.RovProfile
import com.example.ui.AiTaskState
import com.example.ui.CloudStreamState
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors

@Composable
fun ProfilesScreen(
    state: UiState.Ready,
    cloudProfilesState: CloudStreamState<List<CloudProfile>>,
    cloudActionMessage: String?,
    counterStrategyState: AiTaskState<CounterStrategyRecommendation>,
    onActivateProfile: (Long) -> Unit,
    onCreateProfile: (String, String, RovHeroRole) -> Unit,
    onDuplicateProfile: (RovProfile) -> Unit,
    onExportProfile: (RovProfile) -> Unit,
    onExportJsonText: (RovProfile) -> String,
    onImportProfile: (String, (Boolean) -> Unit) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onSyncActiveToCloud: (RovProfile) -> Unit,
    onDeleteCloudProfile: (String) -> Unit,
    onClearCloudMessage: () -> Unit,
    onGenerateCounterStrategy: (String, RovHeroRole) -> Unit,
    onApplyCounterStrategy: (CounterStrategyRecommendation, RovHeroRole) -> Unit,
    onOpenTriggerStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gtColors = LocalGtColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var roleFilter by remember { mutableStateOf<RovHeroRole?>(null) }

    val filteredProfiles = remember(state.profiles, roleFilter) {
        if (roleFilter == null) state.profiles else state.profiles.filter { it.role == roleFilter }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GtPanelCard(accentColor = MaterialTheme.colorScheme.primary) {
                    GtSectionHeader(
                        icon = Icons.Filled.SportsEsports,
                        title = "ROV Competitive Loadouts",
                        subtitle = "Switch GT 50 Pro booster curves, share codes & L/R trigger zones",
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("create_profile_button"),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.new_profile_label), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("import_profile_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import Code", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            SegmentedChoicePill(
                                label = "All (${state.profiles.size})",
                                selected = roleFilter == null,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { roleFilter = null },
                                testTag = "filter_role_all"
                            )
                        }
                        items(RovHeroRole.entries) { role ->
                            SegmentedChoicePill(
                                label = role.label,
                                selected = roleFilter == role,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { roleFilter = role },
                                testTag = "filter_role_${role.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            item {
                CloudSyncLoadoutsCard(
                    cloudProfilesState = cloudProfilesState,
                    activeProfile = state.activeProfile,
                    cloudActionMessage = cloudActionMessage,
                    onSyncActive = { onSyncActiveToCloud(state.activeProfile) },
                    onRestoreCloudProfile = { cloud ->
                        onImportProfile(cloud.payloadJson) { }
                    },
                    onDeleteCloudProfile = onDeleteCloudProfile,
                    onDismissMessage = onClearCloudMessage
                )
            }

            item {
                AiCounterPickCard(
                    counterState = counterStrategyState,
                    onGenerateCounter = onGenerateCounterStrategy,
                    onApplyLoadout = onApplyCounterStrategy
                )
            }

            if (filteredProfiles.isEmpty()) {
                item {
                    GtPanelCard(accentColor = gtColors.hairlineBorder) {
                        Text(
                            text = "No loadouts in ${roleFilter?.label ?: "this"} role yet. Tap 'New Loadout' to create one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredProfiles, key = { it.id }) { profile ->
                    RovProfileCard(
                        profile = profile,
                        canDelete = state.profiles.size > 1,
                        onActivate = { onActivateProfile(profile.id) },
                        onDuplicate = { onDuplicateProfile(profile) },
                        onExport = { onExportProfile(profile) },
                        onShareSystem = {
                            val json = onExportJsonText(profile)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "GT50 ROV Loadout: ${profile.name}")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share GT50 ROV Loadout"))
                            }
                        },
                        onDelete = { onDeleteProfile(profile.id) },
                        onCustomizeTriggers = {
                            onActivateProfile(profile.id)
                            onOpenTriggerStudio()
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, hero, role ->
                onCreateProfile(name, hero, role)
                showCreateDialog = false
            }
        )
    }

    if (showImportDialog) {
        ImportProfileDialog(
            onDismiss = { showImportDialog = false },
            onImport = { code, cb ->
                onImportProfile(code) { ok ->
                    if (ok) showImportDialog = false
                    cb(ok)
                }
            }
        )
    }
}

@Composable
private fun RovProfileCard(
    profile: RovProfile,
    canDelete: Boolean,
    onActivate: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onShareSystem: () -> Unit,
    onDelete: () -> Unit,
    onCustomizeTriggers: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val accent = if (profile.isActive) gtColors.telemetrySuccess else MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onActivate)
            .testTag("profile_card_${profile.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (profile.isActive) 1.5.dp else 1.dp,
            color = if (profile.isActive) gtColors.telemetrySuccess else gtColors.hairlineBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.isActive) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Active loadout",
                                tint = gtColors.telemetrySuccess,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "${profile.heroName} • ${profile.role.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("duplicate_profile_${profile.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Duplicate loadout",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onExport,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("export_profile_${profile.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Copy loadout code",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onShareSystem,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("share_profile_${profile.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.IosShare,
                            contentDescription = "Share loadout via Android",
                            tint = gtColors.telemetrySuccess
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_profile_${profile.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete loadout",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoadoutChip(
                    label = "L1: ${profile.leftTrigger.mappedButton.shortBadge} (${profile.leftTrigger.actionMode.shortCode})",
                    color = gtColors.leftTriggerAccent,
                    modifier = Modifier.weight(1f)
                )
                LoadoutChip(
                    label = "R1: ${profile.rightTrigger.mappedButton.shortBadge} (${profile.rightTrigger.actionMode.shortCode})",
                    color = gtColors.rightTriggerAccent,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${profile.booster.performanceMode.label} • ${profile.booster.performanceMode.fpsCap} FPS • DND ${profile.booster.dndLevel.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onCustomizeTriggers,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("customize_profile_${profile.id}"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = if (profile.isActive) "Edit L/R Map" else "Activate & Edit",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadoutChip(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, RovHeroRole) -> Unit
) {
    var profileName by remember { mutableStateOf("") }
    var heroName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(RovHeroRole.ASSASSIN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Create ROV Loadout",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Clones your current GT 50 Pro booster and L/R trigger settings into a new saved hero profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("Loadout Name") },
                    placeholder = { Text("e.g., Raz Mid Combo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_profile_name")
                )
                OutlinedTextField(
                    value = heroName,
                    onValueChange = { heroName = it },
                    label = { Text("ROV Hero(es)") },
                    placeholder = { Text("e.g., Raz / Tulen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_hero_name")
                )
                Text(
                    text = "Hero Role",
                    style = MaterialTheme.typography.titleSmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RovHeroRole.entries) { role ->
                        SegmentedChoicePill(
                            label = role.label,
                            selected = selectedRole == role,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { selectedRole = role },
                            testTag = "role_option_${role.name.lowercase()}"
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(profileName, heroName, selectedRole) },
                modifier = Modifier.testTag("confirm_create_profile")
            ) {
                Text("Save Loadout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ImportProfileDialog(
    onDismiss: () -> Unit,
    onImport: (String, (Boolean) -> Unit) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("Import ROV Loadout Code", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste a shared GT50 ROV JSON loadout code below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        hasError = false
                    },
                    label = { Text("Loadout JSON Code") },
                    isError = hasError,
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("input_import_json")
                )
                if (hasError) {
                    Text(
                        text = "Invalid loadout code. Copy a valid GT50 ROV JSON export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onImport(code) { ok ->
                        hasError = !ok
                    }
                },
                modifier = Modifier.testTag("confirm_import_profile")
            ) {
                Text("Import & Activate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
