package com.bahoz.pomolofi.repository

import android.content.Context
import com.bahoz.pomolofi.data.AppDatabase
import com.bahoz.pomolofi.data.SessionEntity
import com.bahoz.pomolofi.widget.WidgetStateManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class StatisticsRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val sessionDao = database.sessionDao()
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(Dispatchers.IO)

    /**
     * Records a completed focus session locally and triggers sync.
     */
    suspend fun recordSession(durationSeconds: Long, tag: String? = null) {
        val userId = auth.currentUser?.uid ?: "guest"
        val session = SessionEntity(
            userId = userId,
            durationSeconds = durationSeconds,
            tag = tag,
            timestamp = System.currentTimeMillis()
        )
        
        sessionDao.insertSession(session)
        
        // Immediate Widget Update
        refreshWidgets(userId)
        
        // Background Sync
        if (userId != "guest") {
            syncToFirestore(userId)
        }
    }

    /**
     * Calculates and pushes the latest stats to Glance widgets.
     */
    suspend fun refreshWidgets(userId: String?) {
        val id = userId ?: "guest"
        val today = LocalDate.now()
        val weekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        
        val weeklySeconds = sessionDao.getFocusSecondsSince(id, weekStart) ?: 0L
        val weeklyMinutes = (weeklySeconds / 60).toInt()
        val streak = calculateStreak(id)
        
        val weekSessions = sessionDao.getSessionsSince(id, weekStart)
        val weeklyHistory = (0..6).map { i ->
            val date = today.minusDays(today.dayOfWeek.value.toLong() - 1).plusDays(i.toLong())
            weekSessions.any { 
                val d = Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                d == date
            }
        }

        WidgetStateManager.updateStatsState(context, streak, weeklyMinutes, weeklyHistory)
    }

    /**
     * Advanced streak calculation logic (Timezone safe).
     */
    private suspend fun calculateStreak(userId: String): Int {
        val allSessions = sessionDao.getSessionsSince(userId, 0)
        if (allSessions.isEmpty()) return 0
        
        val dates = allSessions.map { 
            Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() 
        }.distinct().sortedDescending()
        
        val today = LocalDate.now()
        var streak = 0
        var currentDate = today
        
        // If no session today, check if streak continued until yesterday
        if (dates.first() != today && dates.first() != today.minusDays(1)) {
            return 0
        }

        if (dates.first() == today) {
            streak = 1
            currentDate = today.minusDays(1)
        } else if (dates.first() == today.minusDays(1)) {
            streak = 0 // Will be incremented in loop
            currentDate = today.minusDays(1)
        }

        // Count backwards
        for (i in (if (dates.first() == today) 1 else 0) until dates.size) {
            if (dates[i] == currentDate) {
                streak++
                currentDate = currentDate.minusDays(1)
            } else {
                break
            }
        }
        
        return streak
    }

    /**
     * Pushes local unsynced data to Firestore.
     */
    private fun syncToFirestore(userId: String) {
        scope.launch {
            try {
                val unsynced = sessionDao.getUnsyncedSessions(userId)
                if (unsynced.isEmpty()) return@launch

                val userRef = firestore.collection("users").document(userId)
                
                unsynced.forEach { session ->
                    val sessionId = session.id
                    val sessionData = mapOf(
                        "durationSeconds" to session.durationSeconds,
                        "timestamp" to session.timestamp,
                        "userId" to userId
                    )
                    
                    userRef.collection("sessions").document(sessionId)
                        .set(sessionData, SetOptions.merge()).await()
                    
                    sessionDao.updateSession(session.copy(isSynced = true))
                }
                
                // Update aggregate stats in Firestore
                val totalSeconds = sessionDao.getFocusSecondsSince(userId, 0) ?: 0L
                val totalMinutes = (totalSeconds / 60).toInt()
                val streak = calculateStreak(userId)
                
                userRef.set(mapOf(
                    "totalFocusMinutes" to totalMinutes,
                    "currentStreak" to streak,
                    "lastActiveDate" to LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                ), SetOptions.merge()).await()
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Reactive stats for the UI.
     */
    fun getStatsData(userId: String, activeTags: List<String>): Flow<StatsData> = flow {
        val allSessions = sessionDao.getSessionsSince(userId, 0)
        val today = LocalDate.now()
        val weekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1)
        val lastWeekStart = weekStart.minusWeeks(1)
        
        val totalSecs = allSessions.sumOf { it.durationSeconds }
        val totalMins = (totalSecs / 60).toInt()
        val streak = calculateStreak(userId)
        val todaySecs = allSessions.filter { 
            Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() == today 
        }.sumOf { it.durationSeconds }
        val todayMins = (todaySecs / 60).toInt()
        
        val weeklySecs = allSessions.filter { 
            val d = Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            !d.isBefore(weekStart)
        }.sumOf { it.durationSeconds }
        val weeklyMins = (weeklySecs / 60).toInt()

        val lastWeeklySecs = allSessions.filter { 
            val d = Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            !d.isBefore(lastWeekStart) && d.isBefore(weekStart)
        }.sumOf { it.durationSeconds }
        val lastWeeklyMins = (lastWeeklySecs / 60).toInt()

        val avgDurationMins = if (allSessions.isNotEmpty()) totalMins / allSessions.size else 0

        // Tag Distribution - Filtered by active tags
        val tagEntities = sessionDao.getTagDistribution(userId)
        val totalSecsLong = tagEntities.sumOf { it.totalSeconds }
        
        val tagDistribution = tagEntities
            .filter { it.tag == null || activeTags.contains(it.tag) }
            .take(5)
            .map { entity ->
                TagTimeRecord(
                    tag = entity.tag ?: "",
                    totalSeconds = entity.totalSeconds,
                    percentage = if (totalSecsLong > 0) entity.totalSeconds.toFloat() / totalSecsLong else 0f
                )
            }

        // Focus Distribution
        val distribution = mutableMapOf("Morning" to 0, "Afternoon" to 0, "Evening" to 0)
        allSessions.forEach { 
            val hour = Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).hour
            when (hour) {
                in 5..11 -> distribution["Morning"] = distribution["Morning"]!! + 1
                in 12..17 -> distribution["Afternoon"] = distribution["Afternoon"]!! + 1
                else -> distribution["Evening"] = distribution["Evening"]!! + 1
            }
        }

        val last30Days = (0..29).map { i ->
            val date = today.minusDays(i.toLong())
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val daySessions = allSessions.filter { 
                Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() == date 
            }
            DaySession(
                date = dateStr,
                focusMinutes = (daySessions.sumOf { it.durationSeconds } / 60).toInt(),
                sessionCount = daySessions.size
            )
        }

        emit(StatsData(
            totalFocusMinutes = totalMins,
            currentStreak = streak,
            longestStreak = streak, // Logic for longest streak can be added to calculation
            totalSessions = allSessions.size,
            todayFocusMinutes = todayMins,
            weeklyFocusMinutes = weeklyMins,
            lastWeeklyFocusMinutes = lastWeeklyMins,
            averageSessionDuration = avgDurationMins,
            focusDistribution = distribution,
            last30Days = last30Days,
            tagDistribution = tagDistribution
        ))
    }.flowOn(Dispatchers.IO)
}
