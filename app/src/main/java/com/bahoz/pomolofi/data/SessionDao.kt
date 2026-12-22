package com.bahoz.pomolofi.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllSessions(userId: String): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE userId = :userId AND isSynced = 0")
    suspend fun getUnsyncedSessions(userId: String): List<SessionEntity>

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("SELECT SUM(durationSeconds) FROM sessions WHERE userId = :userId AND timestamp >= :since")
    suspend fun getFocusSecondsSince(userId: String, since: Long): Long?

    @Query("SELECT * FROM sessions WHERE userId = :userId AND timestamp >= :since ORDER BY timestamp ASC")
    suspend fun getSessionsSince(userId: String, since: Long): List<SessionEntity>

    @Query("SELECT tag, SUM(durationSeconds) as totalSeconds FROM sessions WHERE userId = :userId GROUP BY tag ORDER BY totalSeconds DESC")
    suspend fun getTagDistribution(userId: String): List<TagTimeEntity>
}

data class TagTimeEntity(
    val tag: String?,
    val totalSeconds: Long
)
