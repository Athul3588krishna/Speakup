package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.SpeakUpAiService
import com.example.data.model.CurriculumData
import com.example.data.model.InterviewAnswerEvaluation
import com.example.data.model.InterviewFinalReportResult
import com.example.data.model.JdAnalysisResult
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.RolePrepPlanResult
import com.example.data.repository.SpeakUpRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MockInterviewTurn(
    val question: String,
    val answer: String,
    val evaluation: InterviewAnswerEvaluation
)

class InterviewViewModel(
    private val repository: SpeakUpRepository,
    private val aiService: SpeakUpAiService
) : ViewModel() {

    private val _selectedRole = MutableStateFlow(CurriculumData.jobRoles.first())
    val selectedRole: StateFlow<String> = _selectedRole.asStateFlow()

    private val _customRole = MutableStateFlow("")
    val customRole: StateFlow<String> = _customRole.asStateFlow()

    private val _experienceLevel = MutableStateFlow(CurriculumData.experienceLevels.first())
    val experienceLevel: StateFlow<String> = _experienceLevel.asStateFlow()

    private val _difficulty = MutableStateFlow(CurriculumData.interviewDifficulties[1])
    val difficulty: StateFlow<String> = _difficulty.asStateFlow()

    private val _interviewType = MutableStateFlow(CurriculumData.interviewTypes[1])
    val interviewType: StateFlow<String> = _interviewType.asStateFlow()

    private val _targetCompany = MutableStateFlow("")
    val targetCompany: StateFlow<String> = _targetCompany.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Prep Roadmap
    private val _prepPlan = MutableStateFlow<RolePrepPlanResult?>(null)
    val prepPlan: StateFlow<RolePrepPlanResult?> = _prepPlan.asStateFlow()

    // Mock Interview Live Session
    private val _sessionActive = MutableStateFlow(false)
    val sessionActive: StateFlow<Boolean> = _sessionActive.asStateFlow()

    private val _currentQuestion = MutableStateFlow("")
    val currentQuestion: StateFlow<String> = _currentQuestion.asStateFlow()

    private val _turns = MutableStateFlow<List<MockInterviewTurn>>(emptyList())
    val turns: StateFlow<List<MockInterviewTurn>> = _turns.asStateFlow()

    private val _finalReport = MutableStateFlow<InterviewFinalReportResult?>(null)
    val finalReport: StateFlow<InterviewFinalReportResult?> = _finalReport.asStateFlow()

    // Resume Analysis
    private val _latestResume = MutableStateFlow<ResumeAnalysisResult?>(null)
    val latestResume: StateFlow<ResumeAnalysisResult?> = _latestResume.asStateFlow()

    // JD Analysis
    private val _latestJd = MutableStateFlow<JdAnalysisResult?>(null)
    val latestJd: StateFlow<JdAnalysisResult?> = _latestJd.asStateFlow()

    val totalQuestions = 4

    fun effectiveRole(): String =
        _customRole.value.trim().ifBlank { _selectedRole.value }

    fun setRole(role: String) {
        _selectedRole.value = role
        _customRole.value = ""
    }

    fun setCustomRole(custom: String) {
        _customRole.value = custom
    }

    fun setExperienceLevel(exp: String) {
        _experienceLevel.value = exp
    }

    fun setDifficulty(diff: String) {
        _difficulty.value = diff
    }

    fun setInterviewType(type: String) {
        _interviewType.value = type
    }

    fun setTargetCompany(company: String) {
        _targetCompany.value = company
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun generateRolePrepPlan() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val role = effectiveRole()
                val result = aiService.generateRolePrepPlan(
                    jobRole = role,
                    experienceLevel = _experienceLevel.value,
                    difficulty = _difficulty.value,
                    interviewType = _interviewType.value,
                    targetCompany = _targetCompany.value.trim()
                )
                _prepPlan.value = result
                repository.savePrepPlan(
                    planType = "role",
                    jobRole = role,
                    companyName = _targetCompany.value.trim(),
                    experienceLevel = _experienceLevel.value,
                    difficulty = _difficulty.value,
                    requiredSkills = result.requiredSkills,
                    skillGaps = emptyList(),
                    topics = result.topics.map { it.topic },
                    roadmapSummary = result.summary
                )
                repository.recordLearningProgress(xpGain = 20)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "generateRolePrepPlan failed", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to generate preparation roadmap."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun startMockInterview(onQuestionReady: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _turns.value = emptyList()
            _finalReport.value = null
            try {
                val q1 = aiService.generateInterviewQuestion(
                    jobRole = effectiveRole(),
                    experienceLevel = _experienceLevel.value,
                    difficulty = _difficulty.value,
                    interviewType = _interviewType.value,
                    targetCompany = _targetCompany.value.trim(),
                    previousQa = emptyList(),
                    questionNumber = 1,
                    totalQuestions = totalQuestions
                )
                _currentQuestion.value = q1
                _sessionActive.value = true
                onQuestionReady?.invoke(q1)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to start mock interview."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun submitInterviewAnswer(
        answer: String,
        includeMalayalam: Boolean,
        onNextQuestion: ((String) -> Unit)? = null
    ) {
        val cleaned = answer.trim()
        if (cleaned.isBlank() || _isLoading.value) return

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val question = _currentQuestion.value
                val evaluation = aiService.evaluateInterviewAnswer(
                    jobRole = effectiveRole(),
                    experienceLevel = _experienceLevel.value,
                    question = question,
                    answer = cleaned,
                    includeMalayalam = includeMalayalam
                )
                val updatedTurns = _turns.value + MockInterviewTurn(
                    question = question,
                    answer = cleaned,
                    evaluation = evaluation
                )
                _turns.value = updatedTurns

                if (updatedTurns.size >= totalQuestions) {
                    finishMockInterviewInternal(updatedTurns)
                } else {
                    val nextQ = aiService.generateInterviewQuestion(
                        jobRole = effectiveRole(),
                        experienceLevel = _experienceLevel.value,
                        difficulty = _difficulty.value,
                        interviewType = _interviewType.value,
                        targetCompany = _targetCompany.value.trim(),
                        previousQa = updatedTurns.map { it.question to it.answer },
                        questionNumber = updatedTurns.size + 1,
                        totalQuestions = totalQuestions
                    )
                    _currentQuestion.value = nextQ
                    onNextQuestion?.invoke(nextQ)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Could not evaluate your answer."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun finishInterviewEarly() {
        val currentTurns = _turns.value
        if (currentTurns.isEmpty()) {
            _sessionActive.value = false
            _currentQuestion.value = ""
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                finishMockInterviewInternal(currentTurns)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to generate report."
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun finishMockInterviewInternal(completedTurns: List<MockInterviewTurn>) {
        val transcript = completedTurns.mapIndexed { idx, t ->
            "Q${idx + 1}: ${t.question}\nA${idx + 1}: ${t.answer}\nTech Score: ${t.evaluation.technicalScore}, Comm Score: ${t.evaluation.communicationScore}"
        }.joinToString("\n\n")

        val report = aiService.generateInterviewReport(
            jobRole = effectiveRole(),
            experienceLevel = _experienceLevel.value,
            interviewType = _interviewType.value,
            transcript = transcript
        )
        _finalReport.value = report
        _sessionActive.value = false

        repository.saveCompletedInterviewReport(
            jobRole = effectiveRole(),
            experienceLevel = _experienceLevel.value,
            interviewType = _interviewType.value,
            difficulty = _difficulty.value,
            targetCompany = _targetCompany.value.trim(),
            technicalScore = report.technicalScore,
            communicationScore = report.communicationScore,
            grammarScore = report.grammarScore,
            overallSummary = report.overallSummary,
            strengths = report.strengths,
            improvements = report.improvements,
            recommendedTopics = report.recommendedTopics,
            questionCount = completedTurns.size
        )
        repository.recordLearningProgress(
            xpGain = 60,
            achievementIdsToUnlock = listOf("interview_ready")
        )
    }

    fun analyzeResumePdfBytes(bytes: ByteArray, fileName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val result = aiService.analyzeResumePdf(
                    pdfBytes = bytes,
                    fileName = fileName,
                    targetRole = effectiveRole()
                )
                _latestResume.value = result
                repository.saveResumeAnalysis(
                    fileName = fileName,
                    summary = result.summary,
                    skills = result.skills,
                    projects = result.projects,
                    education = result.education,
                    experience = result.experience,
                    tailoredQuestions = result.tailoredQuestions
                )
                repository.recordLearningProgress(xpGain = 25)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Resume PDF analysis failed."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun analyzeResumePlainText(text: String, fileName: String) {
        if (text.trim().length < 20) {
            _errorMessage.value = "Please paste or upload your resume details (at least 20 characters)."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val result = aiService.analyzeResumeText(
                    resumeText = text,
                    fileName = fileName,
                    targetRole = effectiveRole()
                )
                _latestResume.value = result
                repository.saveResumeAnalysis(
                    fileName = fileName,
                    summary = result.summary,
                    skills = result.skills,
                    projects = result.projects,
                    education = result.education,
                    experience = result.experience,
                    tailoredQuestions = result.tailoredQuestions
                )
                repository.recordLearningProgress(xpGain = 25)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Resume analysis failed."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun analyzeJobDescription(companyName: String, jdText: String, knownSkills: List<String>) {
        if (jdText.trim().length < 25) {
            _errorMessage.value = "Please paste a job description (at least 25 characters)."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val role = effectiveRole()
                val result = aiService.analyzeJobDescription(
                    companyName = companyName.trim(),
                    targetRole = role,
                    userSkills = knownSkills,
                    jdText = jdText
                )
                _latestJd.value = result
                repository.savePrepPlan(
                    planType = "job_description",
                    jobRole = role,
                    companyName = companyName.trim(),
                    experienceLevel = _experienceLevel.value,
                    difficulty = _difficulty.value,
                    requiredSkills = result.requiredSkills,
                    skillGaps = result.skillGaps,
                    topics = result.topics,
                    roadmapSummary = result.roadmapSummary
                )
                repository.recordLearningProgress(xpGain = 25)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Job description analysis failed."
            } finally {
                _isLoading.value = false
            }
        }
    }

    private companion object {
        const val TAG = "InterviewVM"
    }
}
