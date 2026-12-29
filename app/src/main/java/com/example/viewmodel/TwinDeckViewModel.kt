package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.InstanceProfileEntity
import com.example.data.local.LaunchMode
import com.example.data.local.LaunchPairEntity
import com.example.data.local.LogOutcome
import com.example.data.local.PairLayoutMode
import com.example.data.local.SessionLogEntity
import com.example.data.local.TwinDeckRepository
import com.example.platform.DeviceProfileScanner
import com.example.platform.DeviceScanResult
import com.example.platform.MemorySnapshot
import com.example.platform.MemoryTelemetryProvider
import com.example.platform.RobloxLauncher
import com.example.platform.RobloxUrlParser
import com.example.platform.SystemSettingsTarget
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AfkTimerState(
    val durationMinutes: Int = 18,
    val remainingSeconds: Int = 18 * 60,
    val isRunning: Boolean = false,
    val alertTriggered: Boolean = false,
    val keepScreenOn: Boolean = false,
) {
    val totalSeconds: Int get() = (durationMinutes * 60).coerceAtLeast(60)
    val progress: Float get() = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val isWarningWindow: Boolean get() = remainingSeconds in 1..120
    val formattedTime: String
        get() {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }
}

data class PairLaunchProgress(
    val pairId: Long,
    val pairName: String,
    val stageLabel: String,
    val countdownSeconds: Int,
)

class TwinDeckViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("twindeck_prefs", Context.MODE_PRIVATE)
    private val db = AppDatabase.getInstance(application)
    private val repository = TwinDeckRepository(
        instanceDao = db.instanceProfileDao(),
        pairDao = db.launchPairDao(),
        logDao = db.sessionLogDao(),
    )
    private val scanner = DeviceProfileScanner(application)
    private val memoryProvider = MemoryTelemetryProvider(application)
    private val launcher = RobloxLauncher(application)

    val instances: StateFlow<List<InstanceProfileEntity>> = repository.instances.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val pairs: StateFlow<List<LaunchPairEntity>> = repository.pairs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val logs: StateFlow<List<SessionLogEntity>> = repository.logs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val memory: StateFlow<MemorySnapshot> = memoryProvider.observe(2500L).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = memoryProvider.snapshot(),
    )

    private val _deviceScan = MutableStateFlow(scanner.scan())
    val deviceScan: StateFlow<DeviceScanResult> = _deviceScan.asStateFlow()

    private val _themeMode = MutableStateFlow(
        runCatching {
            ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _defaultPairDelay = MutableStateFlow(prefs.getInt("default_pair_delay", 2).coerceIn(1, 6))
    val defaultPairDelay: StateFlow<Int> = _defaultPairDelay.asStateFlow()

    private val _afkTimer = MutableStateFlow(AfkTimerState(keepScreenOn = prefs.getBoolean("keep_screen_on", false)))
    val afkTimer: StateFlow<AfkTimerState> = _afkTimer.asStateFlow()

    private val _pairLaunchProgress = MutableStateFlow<PairLaunchProgress?>(null)
    val pairLaunchProgress: StateFlow<PairLaunchProgress?> = _pairLaunchProgress.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var timerJob: Job? = null
    private var pairJob: Job? = null

    fun refreshDeviceScan() {
        viewModelScope.launch {
            _deviceScan.value = scanner.scan()
            _snackbarEvents.emit("Device profiles rescanned")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun setDefaultPairDelay(seconds: Int) {
        val clamped = seconds.coerceIn(1, 6)
        _defaultPairDelay.value = clamped
        prefs.edit().putInt("default_pair_delay", clamped).apply()
    }

    fun createStarterProfiles() {
        viewModelScope.launch {
            val scan = _deviceScan.value
            val primaryProfile = scan.profiles.firstOrNull { it.isCurrentProcessProfile }
            val secondaryProfile = scan.profiles.firstOrNull { !it.isCurrentProcessProfile }

            val mainId = repository.saveInstance(
                InstanceProfileEntity(
                    name = "Main Account",
                    accountHint = "Personal",
                    packageName = primaryProfile?.installedPackages?.firstOrNull() ?: "com.roblox.client",
                    profileSerial = primaryProfile?.serialNumber ?: -1L,
                    profileLabel = primaryProfile?.label ?: "Personal",
                    launchMode = LaunchMode.FULLSCREEN.name,
                    accentColorIndex = 0,
                    isPinned = true,
                    notes = "Primary Roblox launcher slot",
                )
            )
            val altId = repository.saveInstance(
                InstanceProfileEntity(
                    name = if (secondaryProfile != null) "Alt Account (Second Space)" else "Alt Companion",
                    accountHint = if (secondaryProfile != null) "Work Profile" else "Split / Web",
                    packageName = secondaryProfile?.installedPackages?.firstOrNull() ?: "com.roblox.client",
                    profileSerial = secondaryProfile?.serialNumber ?: -1L,
                    profileLabel = secondaryProfile?.label ?: "Personal",
                    launchMode = if (secondaryProfile != null) LaunchMode.ADJACENT_SPLIT.name else LaunchMode.COMPANION_WEB.name,
                    accentColorIndex = 1,
                    notes = if (secondaryProfile != null) {
                        "Detected secondary Android profile"
                    } else {
                        "Switch to Work Profile or Private Space once set up"
                    },
                )
            )
            repository.savePair(
                LaunchPairEntity(
                    name = "Main + Alt Pair",
                    primaryInstanceId = mainId,
                    secondaryInstanceId = altId,
                    delaySeconds = _defaultPairDelay.value,
                    layoutMode = PairLayoutMode.SPLIT_ADJACENT.name,
                )
            )
            _snackbarEvents.emit("Starter profiles created")
        }
    }

    fun saveInstance(
        existingId: Long = 0L,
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
    ): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return "Please enter a profile name"

        val parsed = RobloxUrlParser.parseInput(placeOrUrlInput)
        if (!parsed.isValid) return parsed.errorMessage ?: "Invalid Roblox Place ID or URL"

        val entity = InstanceProfileEntity(
            id = existingId,
            name = cleanName,
            accountHint = accountHint.trim(),
            packageName = packageName.ifBlank { "com.roblox.client" },
            profileSerial = profileSerial,
            profileLabel = profileLabel.ifBlank { "Personal" },
            launchMode = launchMode.name,
            placeId = parsed.placeId,
            serverUrl = if (placeOrUrlInput.trim().startsWith("http") || placeOrUrlInput.trim().startsWith("roblox://")) {
                parsed.safeUrl
            } else {
                ""
            },
            jobId = jobId.trim().ifEmpty { parsed.jobId },
            accentColorIndex = accentColorIndex.coerceIn(0, 4),
            notes = notes.trim(),
            isPinned = isPinned,
        )

        viewModelScope.launch {
            repository.saveInstance(entity)
            _snackbarEvents.emit(if (existingId == 0L) "Profile saved" else "Profile updated")
        }
        return null
    }

    fun duplicateInstance(source: InstanceProfileEntity) {
        viewModelScope.launch {
            repository.saveInstance(
                source.copy(
                    id = 0L,
                    name = "${source.name} Copy",
                    launchCount = 0,
                    lastLaunchedAt = null,
                    isPinned = false,
                    createdAt = System.currentTimeMillis(),
                )
            )
            _snackbarEvents.emit("Duplicated ${source.name}")
        }
    }

    fun togglePin(profile: InstanceProfileEntity) {
        viewModelScope.launch {
            repository.setInstancePinned(profile.id, !profile.isPinned)
        }
    }

    fun deleteInstance(profile: InstanceProfileEntity) {
        viewModelScope.launch {
            repository.deleteInstance(profile.id)
            _snackbarEvents.emit("Removed ${profile.name}")
        }
    }

    fun launchInstance(profile: InstanceProfileEntity, modeOverride: LaunchMode? = null) {
        viewModelScope.launch {
            val mode = modeOverride ?: runCatching { LaunchMode.valueOf(profile.launchMode) }
                .getOrDefault(LaunchMode.FULLSCREEN)
            val result = launcher.launchInstance(profile, _deviceScan.value.profiles, modeOverride = mode)
            if (result.success) {
                repository.recordInstanceLaunch(profile.id)
            }
            repository.addLog(
                instanceName = profile.name,
                profileLabel = profile.profileLabel,
                launchMode = mode.shortLabel,
                placeId = profile.placeId,
                outcome = result.outcome,
                detail = result.message,
            )
            _snackbarEvents.emit(result.message)
        }
    }

    fun savePair(
        existingId: Long = 0L,
        name: String,
        primaryInstanceId: Long,
        secondaryInstanceId: Long,
        delaySeconds: Int,
        layoutMode: PairLayoutMode,
    ): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return "Enter a pair name"
        if (primaryInstanceId == secondaryInstanceId) return "Choose two different profiles"
        viewModelScope.launch {
            repository.savePair(
                LaunchPairEntity(
                    id = existingId,
                    name = cleanName,
                    primaryInstanceId = primaryInstanceId,
                    secondaryInstanceId = secondaryInstanceId,
                    delaySeconds = delaySeconds.coerceIn(1, 6),
                    layoutMode = layoutMode.name,
                )
            )
            _snackbarEvents.emit(if (existingId == 0L) "Pair saved" else "Pair updated")
        }
        return null
    }

    fun deletePair(pair: LaunchPairEntity) {
        viewModelScope.launch {
            repository.deletePair(pair.id)
            _snackbarEvents.emit("Removed ${pair.name}")
        }
    }

    fun launchPair(pair: LaunchPairEntity) {
        val currentInstances = instances.value
        val first = currentInstances.firstOrNull { it.id == pair.primaryInstanceId }
        val second = currentInstances.firstOrNull { it.id == pair.secondaryInstanceId }
        if (first == null || second == null) {
            viewModelScope.launch { _snackbarEvents.emit("One of the paired profiles no longer exists") }
            return
        }

        pairJob?.cancel()
        pairJob = viewModelScope.launch {
            val layout = runCatching { PairLayoutMode.valueOf(pair.layoutMode) }
                .getOrDefault(PairLayoutMode.SPLIT_ADJACENT)
            val firstMode = if (layout == PairLayoutMode.FREEFORM_DUAL) LaunchMode.FREEFORM else LaunchMode.FULLSCREEN
            val secondMode = when {
                second.launchMode == LaunchMode.COMPANION_WEB.name -> LaunchMode.COMPANION_WEB
                layout == PairLayoutMode.FREEFORM_DUAL -> LaunchMode.FREEFORM
                else -> LaunchMode.ADJACENT_SPLIT
            }

            _pairLaunchProgress.value = PairLaunchProgress(
                pairId = pair.id,
                pairName = pair.name,
                stageLabel = "Launching ${first.name}…",
                countdownSeconds = pair.delaySeconds,
            )

            val r1 = launcher.launchInstance(first, _deviceScan.value.profiles, modeOverride = firstMode, freeformSlot = 0)
            if (r1.success) repository.recordInstanceLaunch(first.id)

            for (sec in pair.delaySeconds downTo 1) {
                _pairLaunchProgress.value = PairLaunchProgress(
                    pairId = pair.id,
                    pairName = pair.name,
                    stageLabel = "Launching ${second.name} in ${sec}s…",
                    countdownSeconds = sec,
                )
                delay(1000L)
            }

            val r2 = launcher.launchInstance(second, _deviceScan.value.profiles, modeOverride = secondMode, freeformSlot = 1)
            if (r2.success) repository.recordInstanceLaunch(second.id)

            repository.recordPairLaunch(pair.id)
            val combinedOutcome = if (r1.success || r2.success) LogOutcome.PAIR_LAUNCHED else LogOutcome.ERROR
            val detail = "${first.name}: ${if (r1.success) "OK" else "Failed"} · ${second.name}: ${if (r2.success) "OK" else "Failed"}"
            repository.addLog(
                instanceName = pair.name,
                profileLabel = "${first.profileLabel} + ${second.profileLabel}",
                launchMode = layout.label,
                placeId = first.placeId.ifBlank { second.placeId },
                outcome = combinedOutcome,
                detail = detail,
            )
            _pairLaunchProgress.value = null
            _snackbarEvents.emit(detail)
        }
    }

    fun cancelPairLaunch() {
        pairJob?.cancel()
        _pairLaunchProgress.value = null
    }

    fun openCompanionWeb() {
        viewModelScope.launch {
            val result = launcher.openCompanionWeb("", "")
            repository.addLog(
                instanceName = "Roblox Web Companion",
                profileLabel = "Browser",
                launchMode = LaunchMode.COMPANION_WEB.shortLabel,
                placeId = "",
                outcome = result.outcome,
                detail = result.message,
            )
            _snackbarEvents.emit(result.message)
        }
    }

    fun openPlayStore() {
        viewModelScope.launch {
            val result = launcher.openPlayStoreFallback("com.roblox.client")
            _snackbarEvents.emit(result.message)
        }
    }

    fun openSystemSettings(target: SystemSettingsTarget) {
        val opened = launcher.openSystemSettings(target)
        if (!opened) {
            viewModelScope.launch {
                _snackbarEvents.emit("System settings screen isn't available on this device")
            }
        }
    }

    fun setAfkDuration(minutes: Int) {
        timerJob?.cancel()
        val clamped = minutes.coerceIn(5, 19)
        _afkTimer.update {
            it.copy(
                durationMinutes = clamped,
                remainingSeconds = clamped * 60,
                isRunning = false,
                alertTriggered = false,
            )
        }
    }

    fun toggleAfkTimer() {
        if (_afkTimer.value.isRunning) {
            timerJob?.cancel()
            _afkTimer.update { it.copy(isRunning = false) }
        } else {
            if (_afkTimer.value.remainingSeconds <= 0) {
                _afkTimer.update {
                    it.copy(remainingSeconds = it.totalSeconds, alertTriggered = false)
                }
            }
            _afkTimer.update { it.copy(isRunning = true) }
            timerJob = viewModelScope.launch {
                while (_afkTimer.value.isRunning && _afkTimer.value.remainingSeconds > 0) {
                    delay(1000L)
                    _afkTimer.update { state ->
                        val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                        val shouldPulse = (next == 120 || next == 0) && !state.alertTriggered
                        if (shouldPulse) triggerGentleVibration()
                        state.copy(
                            remainingSeconds = next,
                            isRunning = next > 0,
                            alertTriggered = next == 0,
                        )
                    }
                    if (_afkTimer.value.remainingSeconds == 0) {
                        _snackbarEvents.emit("AFK guard alert: tap inside Roblox to avoid 20-min kick!")
                    }
                }
            }
        }
    }

    fun resetAfkTimer() {
        timerJob?.cancel()
        _afkTimer.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false,
                alertTriggered = false,
            )
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _afkTimer.update { it.copy(keepScreenOn = enabled) }
        prefs.edit().putBoolean("keep_screen_on", enabled).apply()
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
            _snackbarEvents.emit("Launch history cleared")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _snackbarEvents.emit("All saved profiles and history cleared")
        }
    }

    private fun triggerGentleVibration() {
        try {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(260L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(260L)
                }
            }
        } catch (_: Exception) {
            // Safe ignore if device lacks vibrator hardware
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        pairJob?.cancel()
    }
}
