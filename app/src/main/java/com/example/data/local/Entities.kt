package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LaunchMode(val label: String, val shortLabel: String) {
    FULLSCREEN("Full Screen", "Full"),
    ADJACENT_SPLIT("Split Screen", "Split"),
    FREEFORM("Freeform Window", "Window"),
    COMPANION_WEB("Companion Web", "Web"),
}

enum class PairLayoutMode(val label: String) {
    SPLIT_ADJACENT("Side-by-Side Split"),
    FREEFORM_DUAL("Dual Freeform"),
}

enum class LogOutcome(val label: String) {
    LAUNCHED("Launched"),
    PAIR_LAUNCHED("Pair Launched"),
    FALLBACK_STORE("Store Opened"),
    WEB_OPENED("Web Opened"),
    ERROR("Failed"),
}

@Entity(tableName = "instance_profiles")
data class InstanceProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accountHint: String = "",
    val packageName: String = "com.roblox.client",
    val profileSerial: Long = -1L,
    val profileLabel: String = "Personal",
    val launchMode: String = LaunchMode.FULLSCREEN.name,
    val placeId: String = "",
    val serverUrl: String = "",
    val jobId: String = "",
    val accentColorIndex: Int = 0,
    val notes: String = "",
    val launchCount: Int = 0,
    val lastLaunchedAt: Long? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "launch_pairs")
data class LaunchPairEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val primaryInstanceId: Long,
    val secondaryInstanceId: Long,
    val delaySeconds: Int = 2,
    val layoutMode: String = PairLayoutMode.SPLIT_ADJACENT.name,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "session_logs")
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instanceName: String,
    val profileLabel: String,
    val launchMode: String,
    val placeId: String = "",
    val outcome: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis(),
)
