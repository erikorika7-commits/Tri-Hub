package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InstanceProfileDao {
    @Query("SELECT * FROM instance_profiles ORDER BY isPinned DESC, lastLaunchedAt DESC, createdAt DESC")
    fun observeAll(): Flow<List<InstanceProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: InstanceProfileEntity): Long

    @Update
    suspend fun update(entity: InstanceProfileEntity)

    @Query("DELETE FROM instance_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM instance_profiles")
    suspend fun clearAll()

    @Query("UPDATE instance_profiles SET launchCount = launchCount + 1, lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun recordLaunch(id: Long, timestamp: Long)

    @Query("UPDATE instance_profiles SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)
}

@Dao
interface LaunchPairDao {
    @Query("SELECT * FROM launch_pairs ORDER BY lastLaunchedAt DESC, createdAt DESC")
    fun observeAll(): Flow<List<LaunchPairEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LaunchPairEntity): Long

    @Update
    suspend fun update(entity: LaunchPairEntity)

    @Query("DELETE FROM launch_pairs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM launch_pairs WHERE primaryInstanceId = :instanceId OR secondaryInstanceId = :instanceId")
    suspend fun deleteReferencing(instanceId: Long)

    @Query("DELETE FROM launch_pairs")
    suspend fun clearAll()

    @Query("UPDATE launch_pairs SET launchCount = launchCount + 1, lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun recordLaunch(id: Long, timestamp: Long)
}

@Dao
interface SessionLogDao {
    @Query("SELECT * FROM session_logs ORDER BY timestamp DESC LIMIT 120")
    fun observeRecent(): Flow<List<SessionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SessionLogEntity)

    @Query("DELETE FROM session_logs")
    suspend fun clearAll()
}
