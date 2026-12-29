package com.example.platform

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.provider.Settings
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchMode
import com.example.data.local.LogOutcome

data class LaunchResult(
    val success: Boolean,
    val outcome: LogOutcome,
    val message: String,
)

class RobloxLauncher(private val context: Context) {

    fun launchInstance(
        profile: InstanceProfileEntity,
        detectedProfiles: List<DetectedProfile>,
        modeOverride: LaunchMode? = null,
        freeformSlot: Int = 0, // 0 = left/top, 1 = right/bottom
    ): LaunchResult {
        val mode = modeOverride ?: runCatching { LaunchMode.valueOf(profile.launchMode) }
            .getOrDefault(LaunchMode.FULLSCREEN)

        // Companion Web mode always opens validated Roblox URL in browser
        if (mode == LaunchMode.COMPANION_WEB) {
            return openCompanionWeb(profile.placeId, profile.serverUrl)
        }

        val targetProfile = detectedProfiles.firstOrNull {
            profile.profileSerial >= 0L && it.serialNumber == profile.profileSerial
        } ?: detectedProfiles.firstOrNull { it.isCurrentProcessProfile }

        val targetPackage = profile.packageName.ifBlank { "com.roblox.client" }
        val launcherApps = context.getSystemService(LauncherApps::class.java)

        // Build deep link if Place ID or validated URL is present
        val hasDeepLink = profile.placeId.isNotBlank() || profile.serverUrl.isNotBlank()
        val deepLinkUri: Uri? = if (hasDeepLink) {
            val parsed = if (profile.serverUrl.isNotBlank()) {
                RobloxUrlParser.parseInput(profile.serverUrl)
            } else {
                null
            }
            when {
                parsed != null && parsed.isValid && parsed.safeUrl.isNotEmpty() -> {
                    Uri.parse(parsed.safeUrl)
                }
                profile.placeId.isNotBlank() -> {
                    RobloxUrlParser.buildExperienceUri(profile.placeId, profile.jobId)
                }
                else -> null
            }
        } else {
            null
        }

        val options = buildActivityOptions(mode, freeformSlot)

        // Cross-profile launch using LauncherApps (Work Profile / Private Space / Second Space)
        if (targetProfile != null && !targetProfile.isCurrentProcessProfile) {
            val activities = try {
                launcherApps?.getActivityList(targetPackage, targetProfile.userHandle).orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            val component = activities.firstOrNull()?.componentName
            if (component != null && launcherApps != null) {
                return try {
                    launcherApps.startMainActivity(
                        component,
                        targetProfile.userHandle,
                        null,
                        options?.toBundle(),
                    )
                    LaunchResult(
                        success = true,
                        outcome = LogOutcome.LAUNCHED,
                        message = "Launched ${profile.name} in ${targetProfile.label}",
                    )
                } catch (e: SecurityException) {
                    LaunchResult(false, LogOutcome.ERROR, "Android blocked cross-profile launch: ${e.message ?: "permission denied"}")
                } catch (e: Exception) {
                    LaunchResult(false, LogOutcome.ERROR, "Could not launch in ${targetProfile.label}: ${e.localizedMessage ?: "unknown error"}")
                }
            }
            return LaunchResult(
                success = false,
                outcome = LogOutcome.ERROR,
                message = "Roblox ($targetPackage) isn't installed inside ${targetProfile.label}. Install it there first.",
            )
        }

        // Current profile launch: prefer deep link if provided, else standard launch intent
        val intent: Intent? = if (deepLinkUri != null) {
            Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                setPackage(targetPackage)
            }
        } else {
            context.packageManager.getLaunchIntentForPackage(targetPackage)
        }

        if (intent != null && intent.resolveActivity(context.packageManager) != null) {
            applyLaunchFlags(intent, mode)
            return try {
                context.startActivity(intent, options?.toBundle())
                val modeNote = when (mode) {
                    LaunchMode.ADJACENT_SPLIT -> " (split-screen requested)"
                    LaunchMode.FREEFORM -> " (freeform window requested)"
                    else -> ""
                }
                LaunchResult(
                    success = true,
                    outcome = LogOutcome.LAUNCHED,
                    message = "Launched ${profile.name}$modeNote",
                )
            } catch (e: ActivityNotFoundException) {
                openPlayStoreFallback(targetPackage)
            } catch (e: Exception) {
                LaunchResult(false, LogOutcome.ERROR, "Launch failed: ${e.localizedMessage ?: "unknown error"}")
            }
        }

        // If deep link didn't resolve specifically on targetPackage, fall back to base app launch
        if (deepLinkUri != null) {
            val baseIntent = context.packageManager.getLaunchIntentForPackage(targetPackage)
            if (baseIntent != null) {
                applyLaunchFlags(baseIntent, mode)
                return try {
                    context.startActivity(baseIntent, options?.toBundle())
                    LaunchResult(
                        success = true,
                        outcome = LogOutcome.LAUNCHED,
                        message = "Opened ${profile.name} (deep link skipped — open target place inside app)",
                    )
                } catch (_: Exception) {
                    openPlayStoreFallback(targetPackage)
                }
            }
        }

        return openPlayStoreFallback(targetPackage)
    }

    fun openCompanionWeb(placeId: String, serverUrl: String): LaunchResult {
        val uri = RobloxUrlParser.buildCompanionWebUri(placeId, serverUrl)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            LaunchResult(true, LogOutcome.WEB_OPENED, "Opened Roblox companion page in browser")
        } catch (_: ActivityNotFoundException) {
            LaunchResult(false, LogOutcome.ERROR, "No browser available to open companion web link")
        }
    }

    fun openPlayStoreFallback(packageName: String = "com.roblox.client"): LaunchResult {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(marketIntent)
            LaunchResult(
                success = false,
                outcome = LogOutcome.FALLBACK_STORE,
                message = "Roblox isn't installed in this profile — opened store listing",
            )
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(webIntent)
                LaunchResult(
                    success = false,
                    outcome = LogOutcome.FALLBACK_STORE,
                    message = "Roblox isn't installed — opened Play Store web page",
                )
            } catch (_: ActivityNotFoundException) {
                LaunchResult(
                    success = false,
                    outcome = LogOutcome.ERROR,
                    message = "Roblox ($packageName) is not installed on this device",
                )
            }
        }
    }

    fun openSystemSettings(target: SystemSettingsTarget): Boolean {
        val intents = when (target) {
            SystemSettingsTarget.USERS -> listOf(
                Intent("android.settings.USER_SETTINGS"),
                Intent(Settings.ACTION_SETTINGS),
            )
            SystemSettingsTarget.SECURITY_PRIVATE_SPACE -> listOf(
                Intent(Settings.ACTION_SECURITY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
            SystemSettingsTarget.APP_INFO_ROBLOX -> listOf(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:com.roblox.client")),
                Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
            )
            SystemSettingsTarget.ACCOUNTS -> listOf(
                Intent(Settings.ACTION_SYNC_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
        }
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
        return false
    }

    private fun applyLaunchFlags(intent: Intent, mode: LaunchMode) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        when (mode) {
            LaunchMode.ADJACENT_SPLIT -> {
                intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                intent.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            }
            LaunchMode.FREEFORM -> {
                intent.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            }
            else -> Unit
        }
    }

    private fun buildActivityOptions(mode: LaunchMode, freeformSlot: Int): ActivityOptions? {
        if (mode != LaunchMode.FREEFORM) return null
        val metrics = context.resources.displayMetrics
        val w = metrics.widthPixels.coerceAtLeast(720)
        val h = metrics.heightPixels.coerceAtLeast(1280)
        val halfW = w / 2
        val bounds = if (freeformSlot == 0) {
            Rect(24, 96, (halfW - 12).coerceAtLeast(360), (h * 0.78f).toInt())
        } else {
            Rect((halfW + 12).coerceAtMost(w - 360), 96, w - 24, (h * 0.78f).toInt())
        }
        return ActivityOptions.makeBasic().apply {
            setLaunchBounds(bounds)
        }
    }
}

enum class SystemSettingsTarget {
    USERS,
    SECURITY_PRIVATE_SPACE,
    APP_INFO_ROBLOX,
    ACCOUNTS,
}
