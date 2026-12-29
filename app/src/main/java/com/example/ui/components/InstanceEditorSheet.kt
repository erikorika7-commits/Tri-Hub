package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchMode
import com.example.platform.DetectedProfile
import com.example.platform.KnownRobloxPackages
import com.example.platform.RobloxUrlParser
import com.example.ui.theme.InstanceAccentColors
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstanceEditorSheet(
    existing: InstanceProfileEntity?,
    detectedProfiles: List<DetectedProfile>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        name: String,
        accountHint: String,
        packageName: String,
        profileSerial: Long,
        profileLabel: String,
        launchMode: LaunchMode,
        placeOrUrlInput: String,
        jobId: String,
        accentColorIndex: Int,
        notes: String,
        isPinned: Boolean,
    ) -> String?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var accountHint by remember(existing) { mutableStateOf(existing?.accountHint.orEmpty()) }
    var packageName by remember(existing) { mutableStateOf(existing?.packageName ?: "com.roblox.client") }

    val defaultProfile = detectedProfiles.firstOrNull {
        existing != null && it.serialNumber == existing.profileSerial
    } ?: detectedProfiles.firstOrNull()

    var selectedSerial by remember(existing) { mutableLongStateOf(defaultProfile?.serialNumber ?: -1L) }
    var selectedProfileLabel by remember(existing) { mutableStateOf(existing?.profileLabel ?: defaultProfile?.label ?: "Personal") }
    var launchMode by remember(existing) {
        mutableStateOf(
            runCatching { LaunchMode.valueOf(existing?.launchMode ?: LaunchMode.FULLSCREEN.name) }
                .getOrDefault(LaunchMode.FULLSCREEN)
        )
    }
    var placeOrUrl by remember(existing) {
        mutableStateOf(
            when {
                !existing?.serverUrl.isNullOrBlank() -> existing!!.serverUrl
                !existing?.placeId.isNullOrBlank() -> existing!!.placeId
                else -> ""
            }
        )
    }
    var jobId by remember(existing) { mutableStateOf(existing?.jobId.orEmpty()) }
    var accentIndex by remember(existing) { mutableIntStateOf(existing?.accentColorIndex ?: 0) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var isPinned by remember(existing) { mutableStateOf(existing?.isPinned ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedPreview = remember(placeOrUrl) { RobloxUrlParser.parseInput(placeOrUrl) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (existing == null) "New Instance Profile" else "Edit Instance Profile",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Profile Name") },
                placeholder = { Text("e.g. Main Grind, Alt Trade, VIP Server") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("instance_name_input"),
            )

            OutlinedTextField(
                value = accountHint,
                onValueChange = { accountHint = it },
                label = { Text("Account Tag (optional)") },
                placeholder = { Text("Label only — e.g. @AltFarmer (no password)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("instance_account_input"),
            )

            // OS Profile selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Target Android Profile",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (detectedProfiles.isEmpty()) {
                        FilterChip(
                            selected = true,
                            onClick = { },
                            label = { Text("Personal") },
                        )
                    } else {
                        detectedProfiles.forEach { profile ->
                            val selected = selectedSerial == profile.serialNumber
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedSerial = profile.serialNumber
                                    selectedProfileLabel = profile.label
                                },
                                label = {
                                    Text(
                                        if (profile.hasRoblox) "${profile.label} • Ready"
                                        else profile.label
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else null,
                            )
                        }
                    }
                }
            }

            // Launch Mode selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Default Launch Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LaunchMode.entries.forEach { mode ->
                        FilterChip(
                            selected = launchMode == mode,
                            onClick = { launchMode = mode },
                            label = { Text(mode.shortLabel) },
                        )
                    }
                }
            }

            // Package Variant selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Roblox Client Variant",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KnownRobloxPackages.forEach { pkg ->
                        FilterChip(
                            selected = packageName == pkg.packageName,
                            onClick = { packageName = pkg.packageName },
                            label = { Text(pkg.regionTag) },
                        )
                    }
                }
            }

            // Place ID / Private Server Link
            OutlinedTextField(
                value = placeOrUrl,
                onValueChange = {
                    placeOrUrl = it
                    errorText = null
                },
                label = { Text("Place ID or Roblox URL (optional)") },
                placeholder = { Text("2753915549 or https://www.roblox.com/games/...") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                singleLine = true,
                isError = placeOrUrl.isNotBlank() && !parsedPreview.isValid,
                supportingText = {
                    when {
                        placeOrUrl.isBlank() -> Text("Leave blank to open Roblox Home")
                        !parsedPreview.isValid -> Text(parsedPreview.errorMessage ?: "Invalid link")
                        parsedPreview.placeId.isNotBlank() -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Detected Place ID: ${parsedPreview.placeId}",
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        else -> Text("Validated Roblox share link ready")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("instance_url_input"),
            )

            OutlinedTextField(
                value = jobId,
                onValueChange = { jobId = it },
                label = { Text("Server Job ID (optional)") },
                placeholder = { Text("Specific server instance UUID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // Accent Color picker with 48dp minimum touch target
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Deck Accent",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    InstanceAccentColors.forEachIndexed { index, color ->
                        val isSelected = accentIndex == index
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { accentIndex = index },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(BorderStroke(2.5.dp, Color.White), CircleShape)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected accent color",
                                        tint = Color(0xFF0B0E14),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Server rules, trade list, AFK spot...") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pin to top of Deck",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(checked = isPinned, onCheckedChange = { isPinned = it })
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val err = onSave(
                            existing?.id ?: 0L,
                            name,
                            accountHint,
                            packageName,
                            selectedSerial,
                            selectedProfileLabel,
                            launchMode,
                            placeOrUrl,
                            jobId,
                            accentIndex,
                            notes,
                            isPinned,
                        )
                        if (err != null) {
                            errorText = err
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_instance_button"),
                ) {
                    Text(if (existing == null) "Create Profile" else "Save Changes")
                }
            }
        }
    }
}
