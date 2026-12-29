package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.platform.DetectedProfile
import com.example.platform.DeviceScanResult
import com.example.platform.KnownRobloxPackages
import com.example.platform.ProfileKind
import com.example.platform.SystemSettingsTarget
import com.example.ui.components.StatusPill
import com.example.ui.components.TwinDeckSectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseViolet
import com.example.ui.theme.SignalAmber

@Composable
fun ProfilesScreen(
    deviceScan: DeviceScanResult,
    isInMultiWindowMode: Boolean,
    onRefreshScan: () -> Unit,
    onOpenSettings: (SystemSettingsTarget) -> Unit,
    onOpenPlayStore: () -> Unit,
    onOpenCompanionWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val caps = deviceScan.capabilities

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OS Profiles",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Real Android profiles detected via LauncherApps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = onRefreshScan,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("profiles_rescan_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan")
                }
            }
        }

        item(key = "detected_header") {
            TwinDeckSectionHeader(
                title = "Detected User Spaces",
                trailingText = "${deviceScan.profiles.size} found",
            )
        }

        items(deviceScan.profiles, key = { "${it.serialNumber}_${it.label}" }) { profile ->
            DetectedProfileCard(
                profile = profile,
                onOpenPlayStore = onOpenPlayStore,
            )
        }

        item(key = "caps_header") {
            TwinDeckSectionHeader(
                title = "Device Capabilities",
                trailingText = caps.manufacturer,
            )
        }

        item(key = "caps_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CapabilityTile(
                        title = "Android OS",
                        value = "API ${caps.apiLevel} (${caps.osVersionName})",
                        supported = true,
                        modifier = Modifier.weight(1f),
                    )
                    CapabilityTile(
                        title = "CPU Threads",
                        value = "${caps.cpuCores} cores",
                        supported = caps.cpuCores >= 6,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CapabilityTile(
                        title = "Work / Profiles",
                        value = if (caps.supportsManagedProfiles) "Supported" else "Limited",
                        supported = caps.supportsManagedProfiles,
                        modifier = Modifier.weight(1f),
                    )
                    CapabilityTile(
                        title = "Multi-Window",
                        value = when {
                            isInMultiWindowMode -> "Active Now"
                            caps.supportsFreeformWindows -> "Freeform Ready"
                            else -> "Split Ready"
                        },
                        supported = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "methods_header") {
            TwinDeckSectionHeader(
                title = "How to Add a 2nd Instance",
                trailingText = "Official OS",
            )
        }

        item(key = "method_private_space") {
            MethodGuideCard(
                icon = Icons.Rounded.Security,
                title = "Private Space / Work Profile",
                accent = PulseViolet,
                body = "Creates a real, isolated second Roblox install signed into an alt account. TwinDeck automatically detects and launches it.",
                primaryLabel = "Security & Profiles",
                onPrimaryClick = { onOpenSettings(SystemSettingsTarget.SECURITY_PRIVATE_SPACE) },
                secondaryLabel = "Users",
                onSecondaryClick = { onOpenSettings(SystemSettingsTarget.USERS) },
            )
        }

        item(key = "method_split") {
            MethodGuideCard(
                icon = Icons.Rounded.Splitscreen,
                title = "Split-Screen & Dual Apps",
                accent = MaterialTheme.colorScheme.primary,
                body = "Run Personal Roblox beside a cloned/Work Profile Roblox using Android split-screen or your phone maker's built-in app cloner.",
                primaryLabel = "Roblox App Info",
                onPrimaryClick = { onOpenSettings(SystemSettingsTarget.APP_INFO_ROBLOX) },
                secondaryLabel = "Web Alt",
                onSecondaryClick = onOpenCompanionWeb,
            )
        }

        item(key = "oem_chips") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Built-in OEM Multi-Instance Features",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "Samsung Secure Folder",
                            "Xiaomi Second Space",
                            "OnePlus App Cloner",
                            "Oppo System Cloner",
                            "Pixel Private Space",
                        ).forEach { chipLabel ->
                            AssistChip(
                                onClick = { onOpenSettings(SystemSettingsTarget.USERS) },
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "method_companion") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Android blocks apps from secretly cloning another app's APK. TwinDeck only uses official OS profiles, multi-window flags, and validated deep links so your account stays safe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetectedProfileCard(
    profile: DetectedProfile,
    onOpenPlayStore: () -> Unit,
) {
    val accent = if (profile.kind == ProfileKind.PERSONAL) {
        MaterialTheme.colorScheme.primary
    } else {
        PulseViolet
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (profile.kind == ProfileKind.PERSONAL) {
                            Icons.Rounded.AccountCircle
                        } else {
                            Icons.Rounded.Workspaces
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp),
                    )
                    Column {
                        Text(
                            text = profile.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${profile.kind.badge} · Serial #${profile.serialNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                StatusPill(
                    label = if (profile.hasRoblox) "Roblox Ready" else "Empty",
                    accentColor = if (profile.hasRoblox) accent else SignalAmber,
                )
            }

            if (profile.installedPackages.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile.installedPackages.forEach { pkg ->
                        val label = KnownRobloxPackages.firstOrNull { it.packageName == pkg }?.displayLabel ?: pkg
                        StatusPill(
                            label = label,
                            accentColor = Color(0xFF00E5C3),
                            icon = Icons.Rounded.CheckCircle,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Install Roblox inside this profile to launch it independently.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenPlayStore,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Store")
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilityTile(
    title: String,
    value: String,
    supported: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                color = if (supported) MaterialTheme.colorScheme.onSurface else SignalAmber,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MethodGuideCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    body: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPrimaryClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(primaryLabel, maxLines = 1)
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = onSecondaryClick,
                    modifier = Modifier.height(48.dp),
                ) {
                    if (secondaryLabel == "Web Alt") {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(secondaryLabel, maxLines = 1)
                }
            }
        }
    }
}
