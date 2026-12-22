package com.bahoz.pomolofi.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class UserPreferences(
    val focusDuration: Int = 25,
    val breakDuration: Int = 5,
    val focusGoal: String = "Study",
    val isZenEnabled: Boolean = false,
    val zenStrictness: Int = 0,
    val saveDefaultMix: Boolean = true,
    val autoPlayOnStart: Boolean = true
)

data class DaySession(
    val date: String = "",
    val focusMinutes: Int = 0,
    val sessionCount: Int = 0
)

data class TagTimeRecord(
    val tag: String,
    val totalSeconds: Long,
    val percentage: Float
)

data class StatsData(
    val totalFocusMinutes: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalSessions: Int = 0,
    val todayFocusMinutes: Int = 0,
    val weeklyFocusMinutes: Int = 0,
    val lastWeeklyFocusMinutes: Int = 0,
    val averageSessionDuration: Int = 0,
    val focusDistribution: Map<String, Int> = emptyMap(), // "Morning", "Afternoon", "Evening"
    val recentSessions: List<DaySession> = emptyList(),
    val last30Days: List<DaySession> = emptyList(),
    val tagDistribution: List<TagTimeRecord> = emptyList()
)

class PreferenceRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val usersCollection = firestore.collection("users")

    suspend fun checkUserExists(uid: String): Boolean {
        return try {
            val document = usersCollection.document(uid).get().await()
            document.exists()
        } catch (e: Exception) {
            false
        }
    }

    suspend fun saveUserPreferences(uid: String, preferences: UserPreferences): Boolean {
        return try {
            usersCollection.document(uid).set(preferences, SetOptions.merge()).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getUserPreferences(uid: String): UserPreferences? {
        return try {
            val document = usersCollection.document(uid).get().await()
            if (document.exists()) {
                document.toObject(UserPreferences::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SESSION RECORDING & GAMIFICATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Records a completed focus session.
     * Atomically updates the daily session doc and the aggregate user stats (including streaks).
     */
    suspend fun recordSession(uid: String, focusMinutes: Int): Boolean {
        return try {
            val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val userDoc = usersCollection.document(uid)
            val sessionDoc = userDoc.collection("sessions").document(today)

            firestore.runTransaction { transaction ->
                // 1. Daily Session Doc
                val sessionSnap = transaction.get(sessionDoc)
                var currentTodayMins = 0
                var currentTodayCount = 0
                if (sessionSnap.exists()) {
                    currentTodayMins = sessionSnap.getLong("focusMinutes")?.toInt() ?: 0
                    currentTodayCount = sessionSnap.getLong("sessionCount")?.toInt() ?: 0
                    transaction.update(sessionDoc, mapOf(
                        "focusMinutes" to currentTodayMins + focusMinutes,
                        "sessionCount" to currentTodayCount + 1
                    ))
                } else {
                    transaction.set(sessionDoc, mapOf(
                        "date" to today,
                        "focusMinutes" to focusMinutes,
                        "sessionCount" to 1
                    ))
                }

                // 2. User Aggregate Stats
                val userSnap = transaction.get(userDoc)
                val totalMins = userSnap.getLong("totalFocusMinutes")?.toInt() ?: 0
                val totalSess = userSnap.getLong("totalSessions")?.toInt() ?: 0
                
                // 3. Streak Logic
                val lastActiveStr = userSnap.getString("lastActiveDate")
                var streak = userSnap.getLong("currentStreak")?.toInt() ?: 0
                val longestStreak = userSnap.getLong("longestStreak")?.toInt() ?: 0
                
                if (lastActiveStr != null) {
                    try {
                        val lastActiveDate = LocalDate.parse(lastActiveStr)
                        val daysDiff = ChronoUnit.DAYS.between(lastActiveDate, LocalDate.now())
                        if (daysDiff == 1L) {
                            streak += 1 // Yesterday -> increment
                        } else if (daysDiff > 1L) {
                            streak = 1 // Older -> reset
                        }
                        // if daysDiff == 0 (today) -> do nothing to streak
                    } catch (e: Exception) {
                        streak = 1
                    }
                } else {
                    streak = 1 // First ever session
                }

                val updates = mutableMapOf<String, Any>(
                    "totalFocusMinutes" to totalMins + focusMinutes,
                    "totalSessions" to totalSess + 1,
                    "todayFocusMinutes" to currentTodayMins + focusMinutes,
                    "lastActiveDate" to today,
                    "currentStreak" to streak
                )
                if (streak > longestStreak) {
                    updates["longestStreak"] = streak
                }

                transaction.set(userDoc, updates, SetOptions.merge())
            }.await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Fetches full stats for the statistics screen.
     */
    suspend fun getStats(uid: String): StatsData? {
        return try {
            val userDoc = usersCollection.document(uid).get().await()
            if (!userDoc.exists()) return null

            val totalMins = userDoc.getLong("totalFocusMinutes")?.toInt() ?: 0
            val currentStreak = userDoc.getLong("currentStreak")?.toInt() ?: 0
            val longestStreak = userDoc.getLong("longestStreak")?.toInt() ?: 0
            val totalSessions = userDoc.getLong("totalSessions")?.toInt() ?: 0
            
            // Check if todayFocusMinutes is actually from today, otherwise 0
            val lastActiveDate = userDoc.getString("lastActiveDate")
            val todayDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val todayFocusMinutes = if (lastActiveDate == todayDate) {
                userDoc.getLong("todayFocusMinutes")?.toInt() ?: 0
            } else {
                0
            }

            // Fetch last 30 days of sessions
            val cutoff = LocalDate.now().minusDays(30).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val sessions = usersCollection.document(uid)
                .collection("sessions")
                .whereGreaterThanOrEqualTo("date", cutoff)
                .orderBy("date")
                .get().await()

            val daysList = sessions.documents.map { doc ->
                DaySession(
                    date = doc.getString("date") ?: "",
                    focusMinutes = doc.getLong("focusMinutes")?.toInt() ?: 0,
                    sessionCount = doc.getLong("sessionCount")?.toInt() ?: 0
                )
            }

            StatsData(
                totalFocusMinutes = totalMins,
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                totalSessions = totalSessions,
                todayFocusMinutes = todayFocusMinutes,
                last30Days = daysList
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Provides a real-time reactive flow for full StatsData.
     */
    fun getStatsFlow(uid: String): Flow<StatsData?> = callbackFlow {
        val userDoc = usersCollection.document(uid)
        
        val listener = userDoc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            
            if (snapshot != null && snapshot.exists()) {
                val totalMins = snapshot.getLong("totalFocusMinutes")?.toInt() ?: 0
                val currentStreak = snapshot.getLong("currentStreak")?.toInt() ?: 0
                val longestStreak = snapshot.getLong("longestStreak")?.toInt() ?: 0
                val totalSessions = snapshot.getLong("totalSessions")?.toInt() ?: 0
                
                val lastActiveDate = snapshot.getString("lastActiveDate")
                val todayDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val todayFocusMinutes = if (lastActiveDate == todayDate) {
                    snapshot.getLong("todayFocusMinutes")?.toInt() ?: 0
                } else {
                    0
                }

                firestore.collection("users").document(uid).collection("sessions")
                    .whereGreaterThanOrEqualTo("date", LocalDate.now().minusDays(30).format(DateTimeFormatter.ISO_LOCAL_DATE))
                    .orderBy("date")
                    .get()
                    .addOnSuccessListener { sessions ->
                        val daysList = sessions.documents.map { doc ->
                            DaySession(
                                date = doc.getString("date") ?: "",
                                focusMinutes = doc.getLong("focusMinutes")?.toInt() ?: 0,
                                sessionCount = doc.getLong("sessionCount")?.toInt() ?: 0
                            )
                        }
                        
                        trySend(StatsData(
                            totalFocusMinutes = totalMins,
                            currentStreak = currentStreak,
                            longestStreak = longestStreak,
                            totalSessions = totalSessions,
                            todayFocusMinutes = todayFocusMinutes,
                            last30Days = daysList
                        ))
                    }
                    .addOnFailureListener {
                         trySend(StatsData(
                            totalFocusMinutes = totalMins,
                            currentStreak = currentStreak,
                            longestStreak = longestStreak,
                            totalSessions = totalSessions,
                            todayFocusMinutes = todayFocusMinutes,
                            last30Days = emptyList()
                        ))
                    }
            } else {
                trySend(null)
            }
        }
        
        awaitClose { listener.remove() }
    }

    /**
     * Returns the current streak for widget display.
     */
    suspend fun getCurrentStreak(uid: String): Int {
        return try {
            val doc = usersCollection.document(uid).get().await()

            doc.getLong("currentStreak")?.toInt() ?: 0
        } catch (e: Exception) {
            0
        }
    }

    suspend fun setPremiumStatus(uid: String, isPremium: Boolean): Boolean {
        return try {
            usersCollection.document(uid).set(mapOf("isPremium" to isPremium), SetOptions.merge()).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getPremiumStatusFlow(uid: String): Flow<Boolean> = callbackFlow {
        val listener = usersCollection.document(uid).addSnapshotListener { snapshot, _ ->
            trySend(snapshot?.getBoolean("isPremium") == true)
        }
        awaitClose { listener.remove() }
    }

    suspend fun deleteUserData(uid: String): Boolean {
        return try {
            val userDoc = usersCollection.document(uid)
            val sessionDocs = userDoc.collection("sessions").get().await()
            for (doc in sessionDocs.documents) {
                doc.reference.delete().await()
            }
            userDoc.delete().await()
            true
        } catch (_: Exception) {
            false
        }
    }
}
