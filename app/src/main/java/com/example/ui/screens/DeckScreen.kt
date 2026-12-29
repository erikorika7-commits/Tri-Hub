package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchMode
import com.example.platform.DeviceScanResult
import com.example.platform.MemorySnapshot
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMemoryStrip
import com.example.ui.components.TwinDeckSectionHeader
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.InstanceAccentColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmber

@Composable
fun DeckScreen(
    instances: List<InstanceProfileEntity>,
    deviceScan: DeviceScanResult,
    memory: MemorySnapshot,
    isInMultiWindowMode: Boolean,
    onCreateInstance: () -> Unit,
    onCreateStarterProfiles: () -> Unit,
    onEditInstance: (InstanceProfileEntity) -> Unit,
    onDuplicateInstance: (InstanceProfileEntity) -> Unit,
    onTogglePin: (InstanceProfileEntity) -> Unit,
    onDeleteInstance: (InstanceProfileEntity) -> Unit,
    onLaunchInstance: (InstanceProfileEntity, LaunchMode?) -> Unit,
    onOpenCompanionWeb: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onRefreshScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pinned = remember(instances) { instances.filter { it.isPinned } }
    val unpinned = remember(instances) { instances.filter { !it.isPinned } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner
        item(key = "hero") {
            DeckHeroBanner(
                deviceScan = deviceScan,
                isInMultiWindowMode = isInMultiWindowMode,
                instanceCount = instances.size,
            )
        }

        // Live RAM Telemetry
        item(key = "ram") {
            TelemetryMemoryStrip(memory = memory)
        }

        // Quick Action Row
        item(key = "quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!deviceScan.anyRobloxInstalled) {
                    FilledTonalButton(
                        onClick = onOpenPlayStore,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("get_roblox_button"),
                    ) {
                        Icon(Icons.Rounded.Shop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Get Roblox", maxLines = 1)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onOpenCompanionWeb,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("companion_web_button"),
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Web Alt", maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onRefreshScan,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("refresh_scan_button"),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rescan", maxLines = 1)
                }
            }
        }

        if (instances.isEmpty()) {
            item(key = "empty_state") {
                DeckEmptyStateCard(
                    onCreateStarterProfiles = onCreateStarterProfiles,
                    onCreateCustom = onCreateInstance,
                )
            }
        } else {
            if (pinned.isNotEmpty()) {
                item(key = "pinned_header") {
                    TwinDeckSectionHeader(
                        title = "Pinned Slots",
                        trailingText = "${pinned.size}",
                    )
                }
                items(pinned, key = { "pin_${it.id}" }) { item ->
                    InstanceProfileCard(
                        profile = item,
                        deviceScan = deviceScan,
                        onLaunch = { onLaunchInstance(item, null) },
                        onSplitLaunch = { onLaunchInstance(item, LaunchMode.ADJACENT_SPLIT) },
                        onEdit = { onEditInstance(item) },
                        onDuplicate = { onDuplicateInstance(item) },
                        onTogglePin = { onTogglePin(item) },
                        onDelete = { onDeleteInstance(item) },
                    )
                }
            }

            if (unpinned.isNotEmpty()) {
                item(key = "all_header") {
                    TwinDeckSectionHeader(
                        title = if (pinned.isEmpty()) "Instance Profiles" else "All Slots",
                        trailingText = "${unpinned.size}",
                    )
                }
                items(unpinned, key = { "slot_${it.id}" }) { item ->
                    InstanceProfileCard(
                        profile = item,
                        deviceScan = deviceScan,
                        onLaunch = { onLaunchInstance(item, null) },
                        onSplitLaunch = { onLaunchInstance(item, LaunchMode.ADJACENT_SPLIT) },
                        onEdit = { onEditInstance(item) },
                        onDuplicate = { onDuplicateInstance(item) },
                        onTogglePin = { onTogglePin(item) },
                        onDelete = { onDeleteInstance(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckHeroBanner(
    deviceScan: DeviceScanResult,
    isInMultiWindowMode: Boolean,
    instanceCount: Int,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_deck_1798586022438)
    } else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 8.5f),
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF0B0E14),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_hero_deck_1798586022438,
                contentDescription = stringResource(R.string.cd_hero_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Legibility gradient on left side
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xEC0B0E14),
                            0.55f to Color(0xB80B0E14),
                            1.0f to Color(0x280B0E14),
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        label = if (deviceScan.anyRobloxInstalled) {
                            "${deviceScan.capabilities.totalInstalledRobloxSlots} Roblox Found"
                        } else {
                            "Roblox Not Detected"
                        },
                        accentColor = if (deviceScan.anyRobloxInstalled) Color(0xFF00E5C3) else SignalAmber,
                    )
                    if (isInMultiWindowMode) {
                        StatusPill(
                            label = "Split Active",
                            accentColor = Color(0xFF9B7BFF),
                            icon = Icons.Rounded.Splitscreen,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "TwinDeck",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color(0xFFF3F6FC),
                    )
                    Text(
                        text = "${deviceScan.profiles.size} OS profile${if (deviceScan.profiles.size == 1) "" else "s"} · $instanceCount saved launcher slot${if (instanceCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB3C0D4),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckEmptyStateCard(
    onCreateStarterProfiles: () -> Unit,
    onCreateCustom: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_instances_1798586022553)
    } else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_instances_1798586022553,
                contentDescription = stringResource(R.string.cd_empty_instances),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.medium),
            )
            Text(
                text = stringResource(R.string.empty_instances_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_instances_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCreateStarterProfiles,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("starter_profiles_button"),
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Starter Set", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCreateCustom,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_create_instance_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun InstanceProfileCard(
    profile: InstanceProfileEntity,
    deviceScan: DeviceScanResult,
    onLaunch: () -> Unit,
    onSplitLaunch: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = InstanceAccentColors[profile.accentColorIndex.coerceIn(0, InstanceAccentColors.lastIndex)]
    val mode = runCatching { LaunchMode.valueOf(profile.launchMode) }.getOrDefault(LaunchMode.FULLSCREEN)
    var menuExpanded by remember { mutableStateOf(false) }

    val matchingOsProfile = deviceScan.profiles.firstOrNull {
        profile.profileSerial >= 0L && it.serialNumber == profile.profileSerial
    }
    val pkgInstalled = matchingOsProfile?.installedPackages?.contains(profile.packageName) == true

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("instance_card_${profile.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Color-coded deck rail bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (profile.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = accent,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val subtitle = buildString {
                            if (profile.accountHint.isNotBlank()) {
                                append(profile.accountHint)
                                append(" · ")
                            }
                            append(formatRelativeTime(profile.lastLaunchedAt))
                            if (profile.launchCount > 0) {
                                append(" · ${profile.launchCount}x")
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("instance_menu_${profile.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.cd_instance_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (profile.isPinned) "Unpin" else "Pin to top") },
                                leadingIcon = {
                                    Icon(
                                        if (profile.isPinned) Icons.Outlined.PushPin else Icons.Rounded.PushPin,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }

                // Meta tags row
                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        label = profile.profileLabel,
                        accentColor = accent,
                    )
                    StatusPill(
                        label = mode.shortLabel,
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (profile.placeId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = profile.placeId,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else if (!pkgInstalled && mode != LaunchMode.COMPANION_WEB) {
                        StatusPill(
                            label = "Install App",
                            accentColor = SignalAmber,
                        )
                    }
                }

                // Actions row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onLaunch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF0A0F14),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("launch_instance_${profile.id}"),
                    ) {
                        Icon(
                            imageVector = if (mode == LaunchMode.COMPANION_WEB) Icons.Outlined.Language else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (mode == LaunchMode.COMPANION_WEB) "Open Web" else "Launch",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    if (mode != LaunchMode.COMPANION_WEB) {
                        FilledTonalButton(
                            onClick = onSplitLaunch,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("split_instance_${profile.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Splitscreen,
                                contentDescription = "Launch in split screen",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Split", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
