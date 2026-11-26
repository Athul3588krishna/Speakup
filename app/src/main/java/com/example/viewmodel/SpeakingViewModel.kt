package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.SpeakUpAiService
import com.example.data.model.ConversationMessage
import com.example.data.model.CorrectionMode
import com.example.data.model.CurriculumData
import com.example.data.model.GrammarCorrectionResult
import com.example.data.model.ProficiencyLevel
import com.example.data.repository.SpeakUpRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SpeakingViewModel(
    private val repository: SpeakUpRepository,
    private val aiService: SpeakUpAiService,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedScenario = MutableStateFlow(CurriculumData.speakingScenarios.first())
    val selectedScenario: StateFlow<String> = _selectedScenario.asStateFlow()

    private val _selectedMode = MutableStateFlow(CurriculumData.conversationModes[1])
    val selectedMode: StateFlow<String> = _selectedMode.asStateFlow()

    private val _correctionMode = MutableStateFlow(CorrectionMode.AFTER_SENTENCE)
    val correctionMode: StateFlow<CorrectionMode> = _correctionMode.asStateFlow()

    private val _includeMalayalam = MutableStateFlow(true)
    val includeMalayalam: StateFlow<Boolean> = _includeMalayalam.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _latestCorrection = MutableStateFlow<GrammarCorrectionResult?>(null)
    val latestCorrection: StateFlow<GrammarCorrectionResult?> = _latestCorrection.asStateFlow()

    private val _reviewMistakes = MutableStateFlow<List<GrammarCorrectionResult>>(emptyList())
    val reviewMistakes: StateFlow<List<GrammarCorrectionResult>> = _reviewMistakes.asStateFlow()

    private val _showReviewSummary = MutableStateFlow(false)
    val showReviewSummary: StateFlow<Boolean> = _showReviewSummary.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val activeMessages: StateFlow<UiState<List<ConversationMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, convId)
                    .map<List<ConversationMessage>, UiState<List<ConversationMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load conversation messages"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    fun selectScenario(scenario: String) {
        _selectedScenario.value = scenario
    }

    fun selectMode(mode: String) {
        _selectedMode.value = mode
        if (mode == "English-Only") _includeMalayalam.value = false
        if (mode == "English + Malayalam") _includeMalayalam.value = true
    }

    fun selectCorrectionMode(mode: CorrectionMode) {
        _correctionMode.value = mode
    }

    fun setIncludeMalayalam(enabled: Boolean) {
        _includeMalayalam.value = enabled
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun dismissLatestCorrection() {
        _latestCorrection.value = null
    }

    fun openConversationReview() {
        _showReviewSummary.value = true
    }

    fun closeConversationReview() {
        _showReviewSummary.value = false
    }

    fun resumeConversation(conversationId: String, scenario: String, mode: String, correctionMode: CorrectionMode) {
        _activeConversationId.value = conversationId
        _selectedScenario.value = scenario
        _selectedMode.value = mode
        _correctionMode.value = correctionMode
        _latestCorrection.value = null
        _reviewMistakes.value = emptyList()
        _showReviewSummary.value = false
    }

    fun startNewConversation(proficiency: ProficiencyLevel, onGreetingReady: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            _isSending.value = true
            _errorMessage.value = null
            _latestCorrection.value = null
            _reviewMistakes.value = emptyList()
            _showReviewSummary.value = false

            val scenario = _selectedScenario.value
            val mode = _selectedMode.value
            val corrMode = _correctionMode.value
            val createRes = repository.createConversation(
                title = "$scenario • $mode",
                scenario = scenario,
                mode = mode,
                proficiency = proficiency,
                correctionMode = corrMode
            )
            createRes.onSuccess { convId ->
                _activeConversationId.value = convId
                val greeting = "Hi! I'm your SpeakUp AI partner. Let's practice '$scenario' together. Whenever you're ready, tap the mic or type a sentence to begin!"
                repository.addConversationMessage(
                    conversationId = convId,
                    sender = "ai",
                    text = greeting
                )
                repository.recordLearningProgress(
                    xpGain = 10,
                    achievementIdsToUnlock = listOf("speaking_starter")
                )
                onGreetingReady?.invoke(greeting)
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Failed to start conversation."
            }
            _isSending.value = false
        }
    }

    fun sendUtterance(
        text: String,
        proficiency: ProficiencyLevel,
        onAiReply: ((String) -> Unit)? = null
    ) {
        val cleaned = text.trim()
        if (cleaned.isBlank() || _isSending.value) return

        viewModelScope.launch {
            _isSending.value = true
            _errorMessage.value = null
            try {
                var convId = _activeConversationId.value
                if (convId == null) {
                    val created = repository.createConversation(
                        title = "${_selectedScenario.value} • ${_selectedMode.value}",
                        scenario = _selectedScenario.value,
                        mode = _selectedMode.value,
                        proficiency = proficiency,
                        correctionMode = _correctionMode.value
                    )
                    convId = created.getOrThrow()
                    _activeConversationId.value = convId
                }

                val currentMessages = (activeMessages.value as? UiState.Success)?.data.orEmpty()
                val historyPairs = currentMessages.map { it.sender to it.text }

                val aiResult = aiService.sendConversationTurn(
                    recentHistory = historyPairs,
                    userMessage = cleaned,
                    scenario = _selectedScenario.value,
                    mode = _selectedMode.value,
                    proficiency = proficiency,
                    includeMalayalam = _includeMalayalam.value,
                    correctionMode = _correctionMode.value
                )

                val corr = aiResult.correction
                repository.addConversationMessage(
                    conversationId = convId,
                    sender = "user",
                    text = cleaned,
                    hasMistake = corr.hasMistake,
                    correctedSentence = if (corr.hasMistake) corr.correctSentence else null,
                    explanationEn = if (corr.hasMistake) corr.explanationEn else null,
                    explanationMl = if (corr.hasMistake) corr.explanationMl else null,
                    betterSentence = if (corr.hasMistake) corr.betterSentence else null,
                    mistakeCategory = if (corr.hasMistake) corr.mistakeCategory else null
                )

                val fullAiText = "${aiResult.aiReply}\n\n${aiResult.followUpQuestion}".trim()
                repository.addConversationMessage(
                    conversationId = convId,
                    sender = "ai",
                    text = fullAiText
                )

                if (corr.hasMistake) {
                    repository.saveGrammarMistake(
                        original = corr.incorrectSentence,
                        corrected = corr.correctSentence,
                        explanationEn = corr.explanationEn,
                        explanationMl = corr.explanationMl,
                        betterSentence = corr.betterSentence,
                        category = corr.mistakeCategory
                    )
                    _reviewMistakes.value = _reviewMistakes.value + corr
                }

                if (_correctionMode.value != CorrectionMode.CONVERSATION_REVIEW) {
                    _latestCorrection.value = corr
                }

                repository.recordLearningProgress(
                    xpGain = 15,
                    speakingMinutesDelta = 1,
                    grammarCheckDelta = 1,
                    grammarAccurateDelta = if (!corr.hasMistake) 1 else 0,
                    achievementIdsToUnlock = listOf("speaking_starter")
                )

                onAiReply?.invoke(fullAiText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "sendUtterance failed", e)
                _errorMessage.value = e.localizedMessage ?: "AI tutor could not respond. Please try again."
            } finally {
                _isSending.value = false
            }
        }
    }

    fun runStandaloneGrammarCheck(sentence: String, proficiency: ProficiencyLevel) {
        val cleaned = sentence.trim()
        if (cleaned.isBlank() || _isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            _errorMessage.value = null
            try {
                val result = aiService.correctEnglishSentence(
                    sentence = cleaned,
                    proficiency = proficiency,
                    includeMalayalam = _includeMalayalam.value
                )
                _latestCorrection.value = result
                if (result.hasMistake) {
                    repository.saveGrammarMistake(
                        original = result.incorrectSentence,
                        corrected = result.correctSentence,
                        explanationEn = result.explanationEn,
                        explanationMl = result.explanationMl,
                        betterSentence = result.betterSentence,
                        category = result.mistakeCategory
                    )
                }
                repository.recordLearningProgress(
                    xpGain = 10,
                    grammarCheckDelta = 1,
                    grammarAccurateDelta = if (!result.hasMistake) 1 else 0
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Grammar check failed."
            } finally {
                _isSending.value = false
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            repository.deleteConversation(conversationId).onFailure {
                _errorMessage.value = it.localizedMessage ?: "Failed to delete conversation."
            }
        }
    }

    private companion object {
        const val TAG = "SpeakingVM"
    }
}
