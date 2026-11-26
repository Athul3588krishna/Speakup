package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProficiencyLevel(val label: String, val levelNumber: Int, val minXp: Int) {
    BEGINNER("Beginner", 1, 0),
    ELEMENTARY("Elementary", 2, 150),
    INTERMEDIATE("Intermediate", 3, 350),
    UPPER_INTERMEDIATE("Upper Intermediate", 4, 650),
    ADVANCED("Advanced", 5, 1000);

    companion object {
        fun fromRaw(raw: String?): ProficiencyLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class ExplanationLanguage(val label: String) {
    ENGLISH("English"),
    MALAYALAM("English + Malayalam");

    companion object {
        fun fromRaw(raw: String?): ExplanationLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class CorrectionMode(val label: String, val subtitle: String) {
    INSTANT("Instant", "Correct right after each sentence"),
    AFTER_SENTENCE("After-Sentence", "Let you finish speaking, then show feedback"),
    CONVERSATION_REVIEW("Review", "Show all grammar feedback at the end");

    companion object {
        fun fromRaw(raw: String?): CorrectionMode =
            entries.firstOrNull { it.name == raw } ?: AFTER_SENTENCE
    }
}

// ---- Firestore Models (@Keep, @IgnoreExtraProperties, @DocumentId, default values, no `is` Booleans) ----

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "Learner",
    val email: String? = null,
    val photoUrl: String? = null,
    val proficiencyLevel: String = ProficiencyLevel.BEGINNER.name,
    val explanationLanguage: String = ExplanationLanguage.ENGLISH.name,
    val learningGoal: String? = "Speak Confidently",
    val targetJobRole: String? = "Software Engineer",
    val dailyGoalMinutes: Long = 15L,
    val correctionMode: String = CorrectionMode.AFTER_SENTENCE.name,
    val onboardingCompleted: Boolean = false,
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val lastActiveDate: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val completedChallengeKeys: List<String> = emptyList(),
    val unlockedAchievements: List<String> = emptyList(),
    val speakingMinutes: Long = 0L,
    val grammarChecksCount: Long = 0L,
    val grammarAccurateCount: Long = 0L,
    val weeklyXp: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
    val dailyReminderEnabled: Boolean = true,
    val streakReminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun proficiencyEnum(): ProficiencyLevel = ProficiencyLevel.fromRaw(proficiencyLevel)
    fun languageEnum(): ExplanationLanguage = ExplanationLanguage.fromRaw(explanationLanguage)
    fun correctionModeEnum(): CorrectionMode = CorrectionMode.fromRaw(correctionMode)
    fun grammarAccuracyPercent(): Int =
        if (grammarChecksCount <= 0L) 100
        else ((grammarAccurateCount * 100) / grammarChecksCount).toInt().coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val proficiencyLevel: String = ProficiencyLevel.BEGINNER.name,
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val weeklyXpTotal: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedVocabItem(
    @DocumentId val id: String = "",
    val word: String = "",
    val meaning: String = "",
    val malayalamMeaning: String = "",
    val exampleSentence: String = "",
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val favorite: Boolean = false,
    val masteryLevel: Long = 0L,
    val nextReviewDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpeakingConversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val scenario: String = "",
    val mode: String = "",
    val proficiency: String = ProficiencyLevel.BEGINNER.name,
    val correctionMode: String = CorrectionMode.AFTER_SENTENCE.name,
    val messageCount: Long = 0L,
    val mistakeCount: Long = 0L,
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationMessage(
    @DocumentId val id: String = "",
    val sender: String = "ai",
    val text: String = "",
    val hasMistake: Boolean = false,
    val correctedSentence: String? = null,
    val explanationEn: String? = null,
    val explanationMl: String? = null,
    val betterSentence: String? = null,
    val mistakeCategory: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GrammarMistakeRecord(
    @DocumentId val id: String = "",
    val originalSentence: String = "",
    val correctedSentence: String = "",
    val explanationEn: String = "",
    val explanationMl: String = "",
    val betterSentence: String = "",
    val category: String = "Grammar",
    val practiced: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InterviewReportRecord(
    @DocumentId val id: String = "",
    val jobRole: String = "",
    val experienceLevel: String = "",
    val interviewType: String = "",
    val difficulty: String = "",
    val targetCompany: String = "",
    val status: String = "in_progress",
    val technicalScore: Long = 0L,
    val communicationScore: Long = 0L,
    val grammarScore: Long = 0L,
    val overallSummary: String = "",
    val strengths: List<String> = emptyList(),
    val improvements: List<String> = emptyList(),
    val recommendedTopics: List<String> = emptyList(),
    val questionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedResumeAnalysis(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val summary: String = "",
    val skills: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val education: String = "",
    val experience: String = "",
    val tailoredQuestions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPrepPlan(
    @DocumentId val id: String = "",
    val planType: String = "role",
    val jobRole: String = "",
    val companyName: String = "",
    val experienceLevel: String = "",
    val difficulty: String = "",
    val requiredSkills: List<String> = emptyList(),
    val skillGaps: List<String> = emptyList(),
    val topics: List<String> = emptyList(),
    val completedTopics: List<String> = emptyList(),
    val roadmapSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---- Local Curriculum & AI Structured Response Models ----

data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationMl: String
)

data class LessonItem(
    val id: String,
    val level: ProficiencyLevel,
    val title: String,
    val subtitle: String,
    val xpReward: Int,
    val durationMinutes: Int,
    val keyPoints: List<String>,
    val examples: List<Pair<String, String>>, // English -> Malayalam explanation
    val quiz: List<QuizQuestion>
)

data class GrammarTopic(
    val id: String,
    val title: String,
    val summaryEn: String,
    val summaryMl: String,
    val examples: List<Pair<String, String>>, // Incorrect -> Correct
    val quiz: List<QuizQuestion>
)

data class DailyChallenge(
    val id: String,
    val category: String,
    val title: String,
    val description: String,
    val instructions: String,
    val difficulty: String,
    val xpReward: Int,
    val samplePrompt: String
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String
)

data class GrammarCorrectionResult(
    val hasMistake: Boolean,
    val incorrectSentence: String,
    val correctSentence: String,
    val explanationEn: String,
    val explanationMl: String,
    val betterSentence: String,
    val mistakeCategory: String,
    val encouragement: String
)

data class AiConversationTurnResult(
    val aiReply: String,
    val followUpQuestion: String,
    val correction: GrammarCorrectionResult
)

data class PrepTopicDetail(
    val topic: String,
    val objectives: String,
    val keyConcepts: List<String>,
    val sampleQuestion: String,
    val modelAnswer: String
)

data class RolePrepPlanResult(
    val jobRole: String,
    val summary: String,
    val requiredSkills: List<String>,
    val topics: List<PrepTopicDetail>
)

data class InterviewAnswerEvaluation(
    val technicalScore: Int,
    val communicationScore: Int,
    val grammarScore: Int,
    val originalAnswer: String,
    val correctedAnswer: String,
    val improvedAnswer: String,
    val missingTechnicalPoints: List<String>,
    val explanationEn: String,
    val explanationMl: String,
    val recommendedTopics: List<String>
)

data class InterviewFinalReportResult(
    val technicalScore: Int,
    val communicationScore: Int,
    val grammarScore: Int,
    val overallSummary: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val recommendedTopics: List<String>
)

data class ResumeAnalysisResult(
    val summary: String,
    val skills: List<String>,
    val projects: List<String>,
    val education: String,
    val experience: String,
    val tailoredQuestions: List<String>
)

data class JdAnalysisResult(
    val requiredSkills: List<String>,
    val preferredSkills: List<String>,
    val skillGaps: List<String>,
    val roadmapSummary: String,
    val topics: List<String>,
    val technicalQuestions: List<String>,
    val hrQuestions: List<String>,
    val scenarioQuestions: List<String>
)

data class GeneratedVocabResult(
    val word: String,
    val meaning: String,
    val malayalamMeaning: String,
    val exampleSentence: String,
    val synonyms: List<String>,
    val antonyms: List<String>
)
