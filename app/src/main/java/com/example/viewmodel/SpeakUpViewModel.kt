package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.SpeakUpAiService
import com.example.data.model.CorrectionMode
import com.example.data.model.CurriculumData
import com.example.data.model.DailyChallenge
import com.example.data.model.ExplanationLanguage
import com.example.data.model.GrammarCorrectionResult
import com.example.data.model.GrammarMistakeRecord
import com.example.data.model.InterviewReportRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LessonItem
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SavedPrepPlan
import com.example.data.model.SavedResumeAnalysis
import com.example.data.model.SavedVocabItem
import com.example.data.model.SpeakingConversation
import com.example.data.model.UserProfile
import com.example.data.repository.SpeakUpRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class SpeakUpViewModel(
    private val repository: SpeakUpRepository,
    private val aiService: SpeakUpAiService,
    val currentUserId: String
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _challengeFeedback = MutableStateFlow<GrammarCorrectionResult?>(null)
    val challengeFeedback: StateFlow<GrammarCorrectionResult?> = _challengeFeedback.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Failed to load profile")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId)
            .toUiStateFlow("Failed to load leaderboard")

    val vocabState: StateFlow<UiState<List<SavedVocabItem>>> =
        repository.observeVocab(currentUserId)
            .toUiStateFlow("Failed to load vocabulary")

    val mistakesState: StateFlow<UiState<List<GrammarMistakeRecord>>> =
        repository.observeGrammarMistakes(currentUserId)
            .toUiStateFlow("Failed to load grammar mistakes")

    val conversationsState: StateFlow<UiState<List<SpeakingConversation>>> =
        repository.observeConversations(currentUserId)
            .toUiStateFlow("Failed to load conversations")

    val interviewsState: StateFlow<UiState<List<InterviewReportRecord>>> =
        repository.observeInterviewReports(currentUserId)
            .toUiStateFlow("Failed to load interview reports")

    val resumesState: StateFlow<UiState<List<SavedResumeAnalysis>>> =
        repository.observeResumes(currentUserId)
            .toUiStateFlow("Failed to load resumes")

    val prepPlansState: StateFlow<UiState<List<SavedPrepPlan>>> =
        repository.observePrepPlans(currentUserId)
            .toUiStateFlow("Failed to load prep plans")

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists().onFailure { err ->
                Log.w(TAG, "Profile bootstrap failed", err)
                _statusBanner.value = err.localizedMessage ?: "Unable to initialize user profile."
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearChallengeFeedback() {
        _challengeFeedback.value = null
    }

    fun completeOnboarding(
        fullName: String,
        proficiency: ProficiencyLevel,
        language: ExplanationLanguage,
        learningGoal: String,
        targetJobRole: String,
        dailyMinutes: Int
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.updateProfileSettings(
                fullName = fullName,
                proficiencyLevel = proficiency,
                explanationLanguage = language,
                learningGoal = learningGoal,
                targetJobRole = targetJobRole,
                dailyGoalMinutes = dailyMinutes,
                correctionMode = CorrectionMode.AFTER_SENTENCE,
                onboardingCompleted = true
            )
            _busyAction.value = false
            result.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save onboarding settings."
            }
        }
    }

    fun updateSettings(
        fullName: String,
        proficiency: ProficiencyLevel,
        language: ExplanationLanguage,
        learningGoal: String,
        targetJobRole: String,
        dailyMinutes: Int,
        correctionMode: CorrectionMode,
        dailyReminderEnabled: Boolean,
        streakReminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.updateProfileSettings(
                fullName = fullName,
                proficiencyLevel = proficiency,
                explanationLanguage = language,
                learningGoal = learningGoal,
                targetJobRole = targetJobRole,
                dailyGoalMinutes = dailyMinutes,
                correctionMode = correctionMode,
                onboardingCompleted = true,
                dailyReminderEnabled = dailyReminderEnabled,
                streakReminderEnabled = streakReminderEnabled
            )
            _busyAction.value = false
            result.onSuccess {
                _statusBanner.value = "Profile & learning preferences saved."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not save settings."
            }
        }
    }

    fun completeLesson(lesson: LessonItem) {
        viewModelScope.launch {
            val res = repository.recordLearningProgress(
                xpGain = lesson.xpReward,
                completedLessonId = lesson.id,
                achievementIdsToUnlock = listOf("first_step")
            )
            res.onSuccess { gained ->
                _statusBanner.value = "Lesson completed! +$gained XP earned."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to record lesson completion."
            }
        }
    }

    fun completeGrammarQuiz(topicTitle: String, correctCount: Int, totalCount: Int) {
        viewModelScope.launch {
            val xp = (correctCount * 15).coerceAtLeast(10)
            val res = repository.recordLearningProgress(
                xpGain = xp,
                grammarCheckDelta = totalCount,
                grammarAccurateDelta = correctCount
            )
            res.onSuccess { gained ->
                _statusBanner.value = "$topicTitle quiz done! $correctCount/$totalCount correct (+$gained XP)."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not save quiz progress."
            }
        }
    }

    fun submitDailyChallenge(challenge: DailyChallenge, responseText: String) {
        if (responseText.trim().length < 5) {
            _statusBanner.value = "Please enter at least one full English sentence."
            return
        }
        viewModelScope.launch {
            _busyAction.value = true
            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val proficiency = profile?.proficiencyEnum() ?: ProficiencyLevel.BEGINNER
                val includeMl = profile?.languageEnum() == ExplanationLanguage.MALAYALAM
                val correction = aiService.correctEnglishSentence(
                    sentence = responseText,
                    proficiency = proficiency,
                    includeMalayalam = includeMl
                )
                _challengeFeedback.value = correction

                val key = "${CurriculumData.todayIsoDate()}_${challenge.id}"
                val xpRes = repository.recordLearningProgress(
                    xpGain = challenge.xpReward,
                    completedChallengeKey = key,
                    grammarCheckDelta = 1,
                    grammarAccurateDelta = if (!correction.hasMistake) 1 else 0
                )
                if (correction.hasMistake) {
                    repository.saveGrammarMistake(
                        original = correction.incorrectSentence,
                        corrected = correction.correctSentence,
                        explanationEn = correction.explanationEn,
                        explanationMl = correction.explanationMl,
                        betterSentence = correction.betterSentence,
                        category = correction.mistakeCategory
                    )
                }
                xpRes.onSuccess { gained ->
                    _statusBanner.value = if (gained > 0) {
                        "Challenge completed! +$gained XP added."
                    } else {
                        "Already claimed today's XP for this challenge — great extra practice!"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Challenge evaluation failed."
            } finally {
                _busyAction.value = false
            }
        }
    }

    fun saveVocabItem(item: SavedVocabItem) {
        viewModelScope.launch {
            val res = repository.saveVocabWord(item)
            res.onSuccess {
                val currentSaved = (vocabState.value as? UiState.Success)?.data?.size ?: 0
                val badges = if (currentSaved + 1 >= 5) listOf("vocab_master") else emptyList()
                repository.recordLearningProgress(xpGain = 10, achievementIdsToUnlock = badges)
                _statusBanner.value = "Saved '${item.word}' to your vocabulary deck (+10 XP)."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save word."
            }
        }
    }

    fun toggleFavoriteVocab(item: SavedVocabItem) {
        viewModelScope.launch {
            repository.updateVocabReview(
                wordId = item.id,
                favorite = !item.favorite,
                masteryLevel = item.masteryLevel
            ).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not update word."
            }
        }
    }

    fun reviewVocabMastery(item: SavedVocabItem, knewIt: Boolean) {
        viewModelScope.launch {
            val nextLevel = if (knewIt) (item.masteryLevel + 1).coerceAtMost(5) else 0L
            repository.updateVocabReview(
                wordId = item.id,
                favorite = item.favorite,
                masteryLevel = nextLevel
            ).onSuccess {
                if (knewIt) {
                    repository.recordLearningProgress(xpGain = 10)
                    _statusBanner.value = "Great recall! '${item.word}' mastery increased (+10 XP)."
                } else {
                    _statusBanner.value = "'${item.word}' scheduled for revision tomorrow."
                }
            }
        }
    }

    fun generateNewAiVocabularyWord() {
        viewModelScope.launch {
            _busyAction.value = true
            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val level = profile?.proficiencyEnum() ?: ProficiencyLevel.INTERMEDIATE
                val existing = ((vocabState.value as? UiState.Success)?.data.orEmpty().map { it.word } +
                    CurriculumData.starterVocabulary.map { it.word }).distinct()
                val generated = aiService.generateVocabularyWord(level, existing)
                val item = SavedVocabItem(
                    word = generated.word,
                    meaning = generated.meaning,
                    malayalamMeaning = generated.malayalamMeaning,
                    exampleSentence = generated.exampleSentence,
                    synonyms = generated.synonyms,
                    antonyms = generated.antonyms,
                    favorite = false,
                    masteryLevel = 1L,
                    nextReviewDate = CurriculumData.datePlusDays(1)
                )
                repository.saveVocabWord(item).onSuccess {
                    val savedCount = (vocabState.value as? UiState.Success)?.data?.size ?: 0
                    val badges = if (savedCount + 1 >= 5) listOf("vocab_master") else emptyList()
                    repository.recordLearningProgress(xpGain = 15, achievementIdsToUnlock = badges)
                    _statusBanner.value = "Added new AI word: '${generated.word}' (+15 XP)!"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to generate vocabulary word."
            } finally {
                _busyAction.value = false
            }
        }
    }

    fun markMistakePracticed(mistakeId: String) {
        viewModelScope.launch {
            repository.markMistakePracticed(mistakeId).onSuccess {
                repository.recordLearningProgress(xpGain = 10)
                _statusBanner.value = "Nice repetition! +10 XP earned."
            }
        }
    }

    fun deleteResume(resumeId: String) {
        viewModelScope.launch {
            repository.deleteResume(resumeId).onSuccess {
                _statusBanner.value = "Resume deleted securely."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not delete resume."
            }
        }
    }

    fun togglePrepPlanTopic(plan: SavedPrepPlan, topic: String) {
        viewModelScope.launch {
            repository.togglePrepPlanTopic(plan.id, plan.completedTopics, topic).onSuccess {
                if (!plan.completedTopics.contains(topic)) {
                    repository.recordLearningProgress(xpGain = 15)
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMsg: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMsg, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "SpeakUpVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
