package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CorrectionMode
import com.example.data.model.ConversationMessage
import com.example.data.model.CurriculumData
import com.example.data.model.ExplanationLanguage
import com.example.data.model.GrammarMistakeRecord
import com.example.data.model.InterviewReportRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SavedPrepPlan
import com.example.data.model.SavedResumeAnalysis
import com.example.data.model.SavedVocabItem
import com.example.data.model.SpeakingConversation
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class SpeakUpRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // ---- 1. User Profile ----

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = uid, userId = uid)
                Result.success(existing)
            } else {
                val today = CurriculumData.todayIsoDate()
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "SpeakUp Learner").take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to user.email?.take(120),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "proficiencyLevel" to ProficiencyLevel.BEGINNER.name,
                    "explanationLanguage" to ExplanationLanguage.ENGLISH.name,
                    "learningGoal" to "Speak English Confidently",
                    "targetJobRole" to "Software Engineer",
                    "dailyGoalMinutes" to 15L,
                    "correctionMode" to CorrectionMode.AFTER_SENTENCE.name,
                    "onboardingCompleted" to false,
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "lastActiveDate" to today,
                    "completedLessonIds" to emptyList<String>(),
                    "completedChallengeKeys" to emptyList<String>(),
                    "unlockedAchievements" to emptyList<String>(),
                    "speakingMinutes" to 0L,
                    "grammarChecksCount" to 0L,
                    "grammarAccurateCount" to 0L,
                    "weeklyXp" to listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
                    "dailyReminderEnabled" to true,
                    "streakReminderEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                docRef.set(payload).await()
                syncLeaderboardEntry(
                    uid = uid,
                    displayName = safeName,
                    proficiencyLevel = ProficiencyLevel.BEGINNER.name,
                    xp = 0L,
                    streakDays = 1L,
                    weeklyXpTotal = 0L
                )
                val created = docRef.get().await().toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = uid, userId = uid, fullName = safeName)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        fullName: String,
        proficiencyLevel: ProficiencyLevel,
        explanationLanguage: ExplanationLanguage,
        learningGoal: String,
        targetJobRole: String,
        dailyGoalMinutes: Int,
        correctionMode: CorrectionMode,
        onboardingCompleted: Boolean,
        dailyReminderEnabled: Boolean = true,
        streakReminderEnabled: Boolean = true
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = fullName.trim().ifBlank { "SpeakUp Learner" }.take(80)
            val safeGoal = learningGoal.trim().take(120)
            val safeRole = targetJobRole.trim().take(100)
            val safeMinutes = dailyGoalMinutes.coerceIn(5, 180).toLong()

            val updateMap = mapOf(
                "fullName" to trimmedName,
                "proficiencyLevel" to proficiencyLevel.name,
                "explanationLanguage" to explanationLanguage.name,
                "learningGoal" to safeGoal,
                "targetJobRole" to safeRole,
                "dailyGoalMinutes" to safeMinutes,
                "correctionMode" to correctionMode.name,
                "onboardingCompleted" to onboardingCompleted,
                "dailyReminderEnabled" to dailyReminderEnabled,
                "streakReminderEnabled" to streakReminderEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updateMap).await()

            val snap = db.collection("users").document(uid).get().await()
            val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (profile != null) {
                syncLeaderboardEntry(
                    uid = uid,
                    displayName = trimmedName,
                    proficiencyLevel = proficiencyLevel.name,
                    xp = profile.xp,
                    streakDays = profile.streakDays,
                    weeklyXpTotal = profile.weeklyXp.sum()
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordLearningProgress(
        xpGain: Int,
        completedLessonId: String? = null,
        completedChallengeKey: String? = null,
        speakingMinutesDelta: Int = 0,
        grammarCheckDelta: Int = 0,
        grammarAccurateDelta: Int = 0,
        achievementIdsToUnlock: List<String> = emptyList()
    ): Result<Int> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val current = snap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("User profile not initialized"))

            // Duplicate reward protection
            if (completedChallengeKey != null && current.completedChallengeKeys.contains(completedChallengeKey)) {
                return Result.success(0)
            }
            val alreadyCompletedLesson = completedLessonId != null && current.completedLessonIds.contains(completedLessonId)
            val effectiveXpGain = if (alreadyCompletedLesson) 10 else xpGain.coerceAtLeast(0)

            val newXp = (current.xp + effectiveXpGain).coerceAtMost(10_000_000L)
            val today = CurriculumData.todayIsoDate()
            val yesterday = CurriculumData.datePlusDays(-1)
            val newStreak = when (current.lastActiveDate) {
                today -> current.streakDays.coerceAtLeast(1L)
                yesterday -> current.streakDays + 1L
                else -> 1L
            }

            val dayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0 .. Sun=6
            val updatedWeekly = MutableList(7) { idx -> current.weeklyXp.getOrElse(idx) { 0L } }
            updatedWeekly[dayIndex] = (updatedWeekly[dayIndex] + effectiveXpGain).coerceAtMost(50_000L)

            val updatedLessons = if (completedLessonId != null && !current.completedLessonIds.contains(completedLessonId)) {
                (current.completedLessonIds + completedLessonId).takeLast(100)
            } else current.completedLessonIds

            val updatedChallenges = if (completedChallengeKey != null) {
                (current.completedChallengeKeys + completedChallengeKey).takeLast(365)
            } else current.completedChallengeKeys

            val newGrammarChecks = current.grammarChecksCount + grammarCheckDelta
            val newGrammarAccurate = current.grammarAccurateCount + grammarAccurateDelta
            val newSpeakingMinutes = current.speakingMinutes + speakingMinutesDelta

            val earnedBadges = current.unlockedAchievements.toMutableSet()
            earnedBadges.addAll(achievementIdsToUnlock)
            if (updatedLessons.isNotEmpty()) earnedBadges.add("first_step")
            if (newGrammarChecks >= 10) earnedBadges.add("grammar_champ")
            if (newStreak >= 7) earnedBadges.add("seven_day_streak")
            if (newXp >= 500) earnedBadges.add("english_master")

            val computedLevel = ProficiencyLevel.entries
                .lastOrNull { newXp >= it.minXp }
                ?.let { target ->
                    if (target.levelNumber > current.proficiencyEnum().levelNumber) target.name
                    else current.proficiencyLevel
                } ?: current.proficiencyLevel

            val updatePayload = mapOf(
                "xp" to newXp,
                "streakDays" to newStreak,
                "lastActiveDate" to today,
                "completedLessonIds" to updatedLessons,
                "completedChallengeKeys" to updatedChallenges,
                "unlockedAchievements" to earnedBadges.toList().take(30),
                "speakingMinutes" to newSpeakingMinutes,
                "grammarChecksCount" to newGrammarChecks,
                "grammarAccurateCount" to newGrammarAccurate,
                "weeklyXp" to updatedWeekly,
                "proficiencyLevel" to computedLevel,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updatePayload).await()

            syncLeaderboardEntry(
                uid = uid,
                displayName = current.fullName,
                proficiencyLevel = computedLevel,
                xp = newXp,
                streakDays = newStreak,
                weeklyXpTotal = updatedWeekly.sum()
            )
            Result.success(effectiveXpGain)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(
        uid: String,
        displayName: String,
        proficiencyLevel: String,
        xp: Long,
        streakDays: Long,
        weeklyXpTotal: Long
    ) {
        val path = "leaderboard/$uid"
        try {
            val docRef = db.collection("leaderboard").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Learner" }.take(60)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "proficiencyLevel" to proficiencyLevel,
                        "xp" to xp,
                        "streakDays" to streakDays,
                        "weeklyXpTotal" to weeklyXpTotal,
                        "publicVisible" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "proficiencyLevel" to proficiencyLevel,
                        "xp" to xp,
                        "streakDays" to streakDays,
                        "weeklyXpTotal" to weeklyXpTotal,
                        "publicVisible" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    // ---- 2. Public Leaderboard (Aligned with allow list: resource.data.publicVisible == true) ----

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.xp }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // ---- 3. Vocabulary Subcollection ----

    fun observeVocab(userId: String): Flow<List<SavedVocabItem>> = flow {
        val path = "users/$userId/vocab"
        emitAll(
            db.collection("users").document(userId).collection("vocab")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedVocabItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveVocabWord(item: SavedVocabItem): Result<Unit> {
        var path = "users/unauthenticated/vocab"
        return try {
            val uid = requireUserId()
            val safeId = item.word.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(50)
                .ifBlank { "word_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("vocab").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "favorite" to item.favorite,
                        "masteryLevel" to item.masteryLevel.coerceIn(0, 5),
                        "nextReviewDate" to item.nextReviewDate.ifBlank { CurriculumData.datePlusDays(1) },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "word" to item.word.trim().take(60),
                        "meaning" to item.meaning.trim().take(300),
                        "malayalamMeaning" to item.malayalamMeaning.trim().take(300),
                        "exampleSentence" to item.exampleSentence.trim().take(300),
                        "synonyms" to item.synonyms.take(10),
                        "antonyms" to item.antonyms.take(10),
                        "favorite" to item.favorite,
                        "masteryLevel" to item.masteryLevel.coerceIn(0, 5),
                        "nextReviewDate" to item.nextReviewDate.ifBlank { CurriculumData.datePlusDays(1) },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVocabReview(wordId: String, favorite: Boolean, masteryLevel: Long): Result<Unit> {
        var path = "users/unauthenticated/vocab/$wordId"
        return try {
            val uid = requireUserId()
            require(wordId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("vocab").document(wordId)
            path = docRef.path
            val daysUntilNext = when (masteryLevel.coerceIn(0, 5)) {
                0L -> 1
                1L -> 2
                2L -> 4
                3L -> 7
                4L -> 14
                else -> 30
            }
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "masteryLevel" to masteryLevel.coerceIn(0, 5),
                    "nextReviewDate" to CurriculumData.datePlusDays(daysUntilNext),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- 4. Speaking Conversations & Messages ----

    fun observeConversations(userId: String): Flow<List<SpeakingConversation>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            db.collection("users").document(userId).collection("conversations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SpeakingConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ConversationMessage>> = flow {
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConversationMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createConversation(
        title: String,
        scenario: String,
        mode: String,
        proficiency: ProficiencyLevel,
        correctionMode: CorrectionMode
    ): Result<String> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("conversations").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "title" to title.trim().ifBlank { scenario }.take(120),
                    "scenario" to scenario.trim().take(80),
                    "mode" to mode.trim().take(40),
                    "proficiency" to proficiency.name,
                    "correctionMode" to correctionMode.name,
                    "messageCount" to 0L,
                    "mistakeCount" to 0L,
                    "lastMessagePreview" to "Session started",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addConversationMessage(
        conversationId: String,
        sender: String,
        text: String,
        hasMistake: Boolean = false,
        correctedSentence: String? = null,
        explanationEn: String? = null,
        explanationMl: String? = null,
        betterSentence: String? = null,
        mistakeCategory: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path

            val payload = mapOf(
                "sender" to sender,
                "text" to text.trim().take(4000),
                "hasMistake" to hasMistake,
                "correctedSentence" to correctedSentence?.take(1000),
                "explanationEn" to explanationEn?.take(1500),
                "explanationMl" to explanationMl?.take(1500),
                "betterSentence" to betterSentence?.take(1000),
                "mistakeCategory" to mistakeCategory?.take(80),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            msgRef.set(payload).await()

            convRef.update(
                mapOf(
                    "messageCount" to FieldValue.increment(1),
                    "mistakeCount" to FieldValue.increment(if (hasMistake) 1L else 0L),
                    "lastMessagePreview" to text.trim().take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            path = convRef.path
            val messages = convRef.collection("messages").get().await()
            for (doc in messages.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 5. Recurring Grammar Mistakes ----

    fun observeGrammarMistakes(userId: String): Flow<List<GrammarMistakeRecord>> = flow {
        val path = "users/$userId/grammar_mistakes"
        emitAll(
            db.collection("users").document(userId).collection("grammar_mistakes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GrammarMistakeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveGrammarMistake(
        original: String,
        corrected: String,
        explanationEn: String,
        explanationMl: String,
        betterSentence: String,
        category: String
    ): Result<Unit> {
        var path = "users/unauthenticated/grammar_mistakes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("grammar_mistakes").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "originalSentence" to original.trim().take(500),
                    "correctedSentence" to corrected.trim().take(500),
                    "explanationEn" to explanationEn.trim().take(1000),
                    "explanationMl" to explanationMl.trim().take(1000),
                    "betterSentence" to betterSentence.trim().take(500),
                    "category" to category.trim().ifBlank { "Grammar" }.take(80),
                    "practiced" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMistakePracticed(mistakeId: String): Result<Unit> {
        var path = "users/unauthenticated/grammar_mistakes/$mistakeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("grammar_mistakes").document(mistakeId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "practiced" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- 6. Interview Reports, Resumes, & Prep Plans ----

    fun observeInterviewReports(userId: String): Flow<List<InterviewReportRecord>> = flow {
        val path = "users/$userId/interviews"
        emitAll(
            db.collection("users").document(userId).collection("interviews")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InterviewReportRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveCompletedInterviewReport(
        jobRole: String,
        experienceLevel: String,
        interviewType: String,
        difficulty: String,
        targetCompany: String,
        technicalScore: Int,
        communicationScore: Int,
        grammarScore: Int,
        overallSummary: String,
        strengths: List<String>,
        improvements: List<String>,
        recommendedTopics: List<String>,
        questionCount: Int
    ): Result<String> {
        var path = "users/unauthenticated/interviews"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("interviews").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "jobRole" to jobRole.trim().ifBlank { "Software Engineer" }.take(100),
                    "experienceLevel" to experienceLevel.trim().ifBlank { "Fresher" }.take(40),
                    "interviewType" to interviewType.trim().ifBlank { "Mock Interview" }.take(40),
                    "difficulty" to difficulty.trim().ifBlank { "Intermediate" }.take(30),
                    "targetCompany" to targetCompany.trim().take(100),
                    "status" to "completed",
                    "technicalScore" to technicalScore.coerceIn(0, 100).toLong(),
                    "communicationScore" to communicationScore.coerceIn(0, 100).toLong(),
                    "grammarScore" to grammarScore.coerceIn(0, 100).toLong(),
                    "overallSummary" to overallSummary.trim().take(2500),
                    "strengths" to strengths.take(15),
                    "improvements" to improvements.take(15),
                    "recommendedTopics" to recommendedTopics.take(15),
                    "questionCount" to questionCount.coerceIn(0, 30).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeResumes(userId: String): Flow<List<SavedResumeAnalysis>> = flow {
        val path = "users/$userId/resumes"
        emitAll(
            db.collection("users").document(userId).collection("resumes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedResumeAnalysis::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveResumeAnalysis(
        fileName: String,
        summary: String,
        skills: List<String>,
        projects: List<String>,
        education: String,
        experience: String,
        tailoredQuestions: List<String>
    ): Result<Unit> {
        var path = "users/unauthenticated/resumes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("resumes").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "fileName" to fileName.trim().ifBlank { "resume.pdf" }.take(150),
                    "summary" to summary.trim().take(2000),
                    "skills" to skills.take(30),
                    "projects" to projects.take(15),
                    "education" to education.trim().take(500),
                    "experience" to experience.trim().take(1000),
                    "tailoredQuestions" to tailoredQuestions.take(20),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteResume(resumeId: String): Result<Unit> {
        var path = "users/unauthenticated/resumes/$resumeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("resumes").document(resumeId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePrepPlans(userId: String): Flow<List<SavedPrepPlan>> = flow {
        val path = "users/$userId/prep_plans"
        emitAll(
            db.collection("users").document(userId).collection("prep_plans")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedPrepPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun savePrepPlan(
        planType: String,
        jobRole: String,
        companyName: String,
        experienceLevel: String,
        difficulty: String,
        requiredSkills: List<String>,
        skillGaps: List<String>,
        topics: List<String>,
        roadmapSummary: String
    ): Result<String> {
        var path = "users/unauthenticated/prep_plans"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("prep_plans").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "planType" to if (planType == "job_description") "job_description" else "role",
                    "jobRole" to jobRole.trim().ifBlank { "Software Engineer" }.take(100),
                    "companyName" to companyName.trim().take(100),
                    "experienceLevel" to experienceLevel.trim().take(40),
                    "difficulty" to difficulty.trim().take(30),
                    "requiredSkills" to requiredSkills.take(25),
                    "skillGaps" to skillGaps.take(20),
                    "topics" to topics.take(25),
                    "completedTopics" to emptyList<String>(),
                    "roadmapSummary" to roadmapSummary.trim().take(3000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePrepPlanTopic(planId: String, currentCompleted: List<String>, topic: String): Result<Unit> {
        var path = "users/unauthenticated/prep_plans/$planId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("prep_plans").document(planId)
            path = docRef.path
            val updated = if (currentCompleted.contains(topic)) {
                currentCompleted - topic
            } else {
                (currentCompleted + topic).take(25)
            }
            docRef.update(
                mapOf(
                    "completedTopics" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        userId: String,
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
