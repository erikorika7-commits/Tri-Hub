package com.example.data.local

import kotlinx.coroutines.flow.Flow

class TwinDeckRepository(
    private val instanceDao: InstanceProfileDao,
    private val pairDao: LaunchPairDao,
    private val logDao: SessionLogDao,
) {
    val instances: Flow<List<InstanceProfileEntity>> = instanceDao.observeAll()
    val pairs: Flow<List<LaunchPairEntity>> = pairDao.observeAll()
    val logs: Flow<List<SessionLogEntity>> = logDao.observeRecent()

    suspend fun saveInstance(entity: InstanceProfileEntity): Long {
        return if (entity.id == 0L) {
            instanceDao.insert(entity)
        } else {
            instanceDao.update(entity)
            entity.id
        }
    }

    suspend fun deleteInstance(id: Long) {
        pairDao.deleteReferencing(id)
        instanceDao.deleteById(id)
    }

    suspend fun setInstancePinned(id: Long, pinned: Boolean) {
        instanceDao.setPinned(id, pinned)
    }

    suspend fun recordInstanceLaunch(id: Long) {
        instanceDao.recordLaunch(id, System.currentTimeMillis())
    }

    suspend fun savePair(entity: LaunchPairEntity): Long {
        return if (entity.id == 0L) {
            pairDao.insert(entity)
        } else {
            pairDao.update(entity)
            entity.id
        }
    }

    suspend fun deletePair(id: Long) {
        pairDao.deleteById(id)
    }

    suspend fun recordPairLaunch(id: Long) {
        pairDao.recordLaunch(id, System.currentTimeMillis())
    }

    suspend fun addLog(
        instanceName: String,
        profileLabel: String,
        launchMode: String,
        placeId: String,
        outcome: LogOutcome,
        detail: String,
    ) {
        logDao.insert(
            SessionLogEntity(
                instanceName = instanceName,
                profileLabel = profileLabel,
                launchMode = launchMode,
                placeId = placeId,
                outcome = outcome.name,
                detail = detail,
                timestamp = System.currentTimeMillis(),
            )
        )
    }

    suspend fun clearLogs() {
        logDao.clearAll()
    }

    suspend fun clearAllData() {
        pairDao.clearAll()
        instanceDao.clearAll()
        logDao.clearAll()
    }
}
