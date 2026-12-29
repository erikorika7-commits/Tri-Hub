package com.example.platform

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

data class RobloxPackageOption(
    val packageName: String,
    val displayLabel: String,
    val regionTag: String,
)

val KnownRobloxPackages: List<RobloxPackageOption> = listOf(
    RobloxPackageOption("com.roblox.client", "Roblox Global", "Global"),
    RobloxPackageOption("com.roblox.client.vnggames", "Roblox VNG", "VN"),
    RobloxPackageOption("com.roblox.client.tencent", "Roblox Tencent", "CN"),
)

data class DetectedProfile(
    val serialNumber: Long,
    val userHandle: UserHandle,
    val label: String,
    val kind: ProfileKind,
    val isCurrentProcessProfile: Boolean,
    val installedPackages: List<String>,
) {
    val hasRoblox: Boolean get() = installedPackages.isNotEmpty()
}

enum class ProfileKind(val badge: String) {
    PERSONAL("Personal"),
    SECONDARY("Work / Isolated"),
}

data class DeviceCapabilities(
    val apiLevel: Int,
    val osVersionName: String,
    val deviceModel: String,
    val manufacturer: String,
    val cpuCores: Int,
    val supportsManagedProfiles: Boolean,
    val supportsFreeformWindows: Boolean,
    val supportsSecondaryDisplays: Boolean,
    val hasMultipleOsProfiles: Boolean,
    val totalInstalledRobloxSlots: Int,
)

data class DeviceScanResult(
    val profiles: List<DetectedProfile> = emptyList(),
    val capabilities: DeviceCapabilities = DeviceCapabilities(
        apiLevel = Build.VERSION.SDK_INT,
        osVersionName = Build.VERSION.RELEASE ?: "Android",
        deviceModel = Build.MODEL ?: "Device",
        manufacturer = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() } ?: "Android",
        cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
        supportsManagedProfiles = false,
        supportsFreeformWindows = false,
        supportsSecondaryDisplays = false,
        hasMultipleOsProfiles = false,
        totalInstalledRobloxSlots = 0,
    ),
    val scannedAtMillis: Long = System.currentTimeMillis(),
) {
    val anyRobloxInstalled: Boolean get() = profiles.any { it.hasRoblox }
}

class DeviceProfileScanner(private val context: Context) {

    fun scan(): DeviceScanResult {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val userManager = context.getSystemService(UserManager::class.java)
        val packageManager = context.packageManager
        val myUser = Process.myUserHandle()

        val rawHandles: List<UserHandle> = try {
            val fromLauncher = launcherApps?.profiles.orEmpty()
            if (fromLauncher.isNotEmpty()) fromLauncher else listOf(myUser)
        } catch (_: Exception) {
            listOf(myUser)
        }

        var secondaryIndex = 1
        val detectedProfiles = rawHandles.map { handle ->
            val serial = try {
                userManager?.getSerialNumberForUser(handle) ?: -1L
            } catch (_: Exception) {
                -1L
            }
            val isMine = handle == myUser
            val label = if (isMine) {
                "Personal"
            } else {
                val idx = secondaryIndex++
                if (idx == 1) "Work / Second Space" else "Isolated Space $idx"
            }

            val installed = KnownRobloxPackages.mapNotNull { option ->
                val foundViaLauncher = try {
                    launcherApps?.getActivityList(option.packageName, handle)?.isNotEmpty() == true
                } catch (_: Exception) {
                    false
                }
                val foundViaPm = if (isMine && !foundViaLauncher) {
                    try {
                        packageManager.getLaunchIntentForPackage(option.packageName) != null
                    } catch (_: Exception) {
                        false
                    }
                } else {
                    false
                }
                if (foundViaLauncher || foundViaPm) option.packageName else null
            }

            DetectedProfile(
                serialNumber = serial,
                userHandle = handle,
                label = label,
                kind = if (isMine) ProfileKind.PERSONAL else ProfileKind.SECONDARY,
                isCurrentProcessProfile = isMine,
                installedPackages = installed,
            )
        }

        val supportsManaged = packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)
        val supportsFreeform = packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        val supportsSecondary = packageManager.hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)
        val totalSlots = detectedProfiles.sumOf { it.installedPackages.size }

        return DeviceScanResult(
            profiles = detectedProfiles,
            capabilities = DeviceCapabilities(
                apiLevel = Build.VERSION.SDK_INT,
                osVersionName = Build.VERSION.RELEASE ?: "Android",
                deviceModel = Build.MODEL ?: "Device",
                manufacturer = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() } ?: "Android",
                cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                supportsManagedProfiles = supportsManaged,
                supportsFreeformWindows = supportsFreeform,
                supportsSecondaryDisplays = supportsSecondary,
                hasMultipleOsProfiles = detectedProfiles.size > 1,
                totalInstalledRobloxSlots = totalSlots,
            ),
            scannedAtMillis = System.currentTimeMillis(),
        )
    }
}
