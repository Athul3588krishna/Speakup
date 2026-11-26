package com.example.data.ai

import android.util.Log
import com.example.data.model.AiConversationTurnResult
import com.example.data.model.CorrectionMode
import com.example.data.model.GeneratedVocabResult
import com.example.data.model.GrammarCorrectionResult
import com.example.data.model.InterviewAnswerEvaluation
import com.example.data.model.InterviewFinalReportResult
import com.example.data.model.JdAnalysisResult
import com.example.data.model.PrepTopicDetail
import com.example.data.model.ProficiencyLevel
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.RolePrepPlanResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SpeakUpAiService"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

class SpeakUpAiService {

    private val grammarCorrectionSchema = Schema.obj(
        properties = mapOf(
            "hasMistake" to Schema.boolean(description = "True if the English sentence has grammar, tense, article, preposition, or phrasing errors."),
            "incorrectSentence" to Schema.string(description = "The exact user sentence."),
            "correctSentence" to Schema.string(description = "Grammatically correct version of the sentence."),
            "explanationEn" to Schema.string(description = "Clear, encouraging English explanation of the grammar rule."),
            "explanationMl" to Schema.string(description = "Clear explanation in natural Malayalam script (മലയാളം)."),
            "betterSentence" to Schema.string(description = "A more natural, polished native-like phrasing."),
            "mistakeCategory" to Schema.string(description = "Short grammar category such as Tenses, Articles, Prepositions, Subject-Verb Agreement, Word Order, or None."),
            "encouragement" to Schema.string(description = "Brief encouraging note asking the learner to repeat the corrected sentence.")
        )
    )

    private val conversationTurnSchema = Schema.obj(
        properties = mapOf(
            "aiReply" to Schema.string(description = "Warm, natural conversational response adapted to the learner's proficiency level."),
            "followUpQuestion" to Schema.string(description = "One engaging follow-up question to keep the learner speaking."),
            "hasMistake" to Schema.boolean(description = "True if the learner's latest message had a grammar or phrasing mistake."),
            "correctSentence" to Schema.string(description = "Corrected version of the learner's sentence."),
            "explanationEn" to Schema.string(description = "Short clear English grammar explanation."),
            "explanationMl" to Schema.string(description = "Clear Malayalam explanation (മലയാളം)."),
            "betterSentence" to Schema.string(description = "More natural sentence suggestion."),
            "mistakeCategory" to Schema.string(description = "Short grammar category or None."),
            "encouragement" to Schema.string(description = "Short encouraging prompt to repeat the corrected sentence.")
        )
    )

    private val rolePrepSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Tailored roadmap overview for the selected job role and experience."),
            "requiredSkills" to Schema.array(items = Schema.string(), description = "Key skills required for this role."),
            "topics" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "topic" to Schema.string(),
                        "objectives" to Schema.string(),
                        "keyConcepts" to Schema.array(items = Schema.string()),
                        "sampleQuestion" to Schema.string(),
                        "modelAnswer" to Schema.string()
                    )
                ),
                description = "6 to 8 role-specific interview preparation topics."
            )
        )
    )

    private val interviewEvalSchema = Schema.obj(
        properties = mapOf(
            "technicalScore" to Schema.integer(description = "Educational practice score 0-100 for technical accuracy and completeness."),
            "communicationScore" to Schema.integer(description = "Educational practice score 0-100 for clarity, structure, and vocabulary."),
            "grammarScore" to Schema.integer(description = "Educational practice score 0-100 for English grammar accuracy."),
            "correctedAnswer" to Schema.string(description = "Grammar-corrected version of the candidate's answer."),
            "improvedAnswer" to Schema.string(description = "Polished professional interview-ready version of the answer."),
            "missingTechnicalPoints" to Schema.array(items = Schema.string()),
            "explanationEn" to Schema.string(description = "Actionable English feedback keeping technical and language feedback distinct."),
            "explanationMl" to Schema.string(description = "Helpful Malayalam explanation (മലയാളം)."),
            "recommendedTopics" to Schema.array(items = Schema.string())
        )
    )

    private val interviewReportSchema = Schema.obj(
        properties = mapOf(
            "technicalScore" to Schema.integer(description = "Overall technical practice score 0-100."),
            "communicationScore" to Schema.integer(description = "Overall communication practice score 0-100."),
            "grammarScore" to Schema.integer(description = "Overall grammar practice score 0-100."),
            "overallSummary" to Schema.string(description = "Constructive educational practice summary (not an actual hiring decision)."),
            "strengths" to Schema.array(items = Schema.string()),
            "improvements" to Schema.array(items = Schema.string()),
            "recommendedTopics" to Schema.array(items = Schema.string())
        )
    )

    private val resumeAnalysisSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Factual summary strictly based on what is present in the resume."),
            "skills" to Schema.array(items = Schema.string()),
            "projects" to Schema.array(items = Schema.string()),
            "education" to Schema.string(),
            "experience" to Schema.string(),
            "tailoredQuestions" to Schema.array(items = Schema.string(), description = "6 to 8 personalized interview questions strictly grounded in the uploaded resume.")
        )
    )

    private val jdAnalysisSchema = Schema.obj(
        properties = mapOf(
            "requiredSkills" to Schema.array(items = Schema.string()),
            "preferredSkills" to Schema.array(items = Schema.string()),
            "skillGaps" to Schema.array(items = Schema.string()),
            "roadmapSummary" to Schema.string(),
            "topics" to Schema.array(items = Schema.string()),
            "technicalQuestions" to Schema.array(items = Schema.string()),
            "hrQuestions" to Schema.array(items = Schema.string()),
            "scenarioQuestions" to Schema.array(items = Schema.string())
        )
    )

    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "word" to Schema.string(),
            "meaning" to Schema.string(),
            "malayalamMeaning" to Schema.string(description = "Meaning in natural Malayalam script."),
            "exampleSentence" to Schema.string(),
            "synonyms" to Schema.array(items = Schema.string()),
            "antonyms" to Schema.array(items = Schema.string())
        )
    )

    private val grammarModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = grammarCorrectionSchema
            }
        )
    }

    private val conversationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = conversationTurnSchema
            }
        )
    }

    private val rolePrepModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = rolePrepSchema
            }
        )
    }

    private val interviewEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interviewEvalSchema
            }
        )
    }

    private val interviewReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interviewReportSchema
            }
        )
    }

    private val resumeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = resumeAnalysisSchema
            }
        )
    }

    private val jdModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = jdAnalysisSchema
            }
        )
    }

    private val vocabModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = vocabSchema
            }
        )
    }

    private val interviewerQuestionModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    suspend fun correctEnglishSentence(
        sentence: String,
        proficiency: ProficiencyLevel,
        includeMalayalam: Boolean
    ): GrammarCorrectionResult = runWithAiHandling("Grammar correction") {
        val prompt = """
            You are SpeakUp, an encouraging English communication tutor.
            Analyze ONLY grammar, verb tenses, articles, prepositions, sentence structure, and phrasing of this learner's sentence.
            IMPORTANT: Never claim to evaluate acoustic pronunciation from text alone.
            Learner proficiency: ${proficiency.label}
            Include natural Malayalam explanation (മലയാളം): $includeMalayalam (always fill explanationMl concisely in Malayalam).
            Learner sentence: "${sentence.trim()}"
        """.trimIndent()

        val text = grammarModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        GrammarCorrectionResult(
            hasMistake = json.optBoolean("hasMistake", false),
            incorrectSentence = json.optString("incorrectSentence", sentence.trim()),
            correctSentence = json.optString("correctSentence", sentence.trim()),
            explanationEn = json.optString("explanationEn", "Great job!"),
            explanationMl = json.optString("explanationMl", ""),
            betterSentence = json.optString("betterSentence", sentence.trim()),
            mistakeCategory = json.optString("mistakeCategory", "None"),
            encouragement = json.optString("encouragement", "Try repeating the corrected sentence out loud!")
        )
    }

    suspend fun sendConversationTurn(
        recentHistory: List<Pair<String, String>>,
        userMessage: String,
        scenario: String,
        mode: String,
        proficiency: ProficiencyLevel,
        includeMalayalam: Boolean,
        correctionMode: CorrectionMode
    ): AiConversationTurnResult = runWithAiHandling("AI conversation") {
        val historyBlock = recentHistory.takeLast(8).joinToString("\n") { (role, msg) ->
            "${if (role == "user") "Learner" else "Tutor"}: $msg"
        }
        val prompt = """
            You are SpeakUp, a warm, professional AI English conversation partner.
            Scenario: $scenario
            Mode: $mode
            Learner proficiency: ${proficiency.label}
            Correction mode: ${correctionMode.label}
            Provide natural Malayalam grammar explanation in explanationMl (especially helpful when Malayalam mode is $includeMalayalam).
            Do NOT claim pronunciation accuracy from text alone.
            Keep aiReply concise (2-3 sentences), natural, and adapted to ${proficiency.label}, plus one engaging followUpQuestion.

            Recent conversation:
            $historyBlock
            Learner: ${userMessage.trim()}
        """.trimIndent()

        val text = conversationModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        val hasMistake = json.optBoolean("hasMistake", false)
        AiConversationTurnResult(
            aiReply = json.optString("aiReply", "That's interesting! Tell me more."),
            followUpQuestion = json.optString("followUpQuestion", "What happened next?"),
            correction = GrammarCorrectionResult(
                hasMistake = hasMistake,
                incorrectSentence = userMessage.trim(),
                correctSentence = json.optString("correctSentence", userMessage.trim()),
                explanationEn = json.optString("explanationEn", ""),
                explanationMl = json.optString("explanationMl", ""),
                betterSentence = json.optString("betterSentence", userMessage.trim()),
                mistakeCategory = json.optString("mistakeCategory", if (hasMistake) "Grammar" else "None"),
                encouragement = json.optString("encouragement", "Try repeating the improved sentence!")
            )
        )
    }

    suspend fun generateRolePrepPlan(
        jobRole: String,
        experienceLevel: String,
        difficulty: String,
        interviewType: String,
        targetCompany: String
    ): RolePrepPlanResult = runWithAiHandling("Role preparation roadmap") {
        val companyLine = if (targetCompany.isNotBlank()) "Target company context (practice only, not verified leaked questions): $targetCompany" else ""
        val prompt = """
            Create a tailored career interview preparation roadmap for:
            Role: $jobRole
            Experience level: $experienceLevel
            Difficulty: $difficulty
            Interview type: $interviewType
            $companyLine
            Generate 6 distinct, role-specific topics (never generic filler), each with clear learning objectives, 3-4 key concepts, 1 realistic practice question tailored to $jobRole ($difficulty), and a crisp model answer.
        """.trimIndent()

        val text = rolePrepModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        val topicsArr = json.optJSONArray("topics") ?: JSONArray()
        val topics = (0 until topicsArr.length()).map { idx ->
            val obj = topicsArr.getJSONObject(idx)
            PrepTopicDetail(
                topic = obj.optString("topic"),
                objectives = obj.optString("objectives"),
                keyConcepts = obj.optJSONArray("keyConcepts").toStringList(),
                sampleQuestion = obj.optString("sampleQuestion"),
                modelAnswer = obj.optString("modelAnswer")
            )
        }
        RolePrepPlanResult(
            jobRole = jobRole,
            summary = json.optString("summary"),
            requiredSkills = json.optJSONArray("requiredSkills").toStringList(),
            topics = topics
        )
    }

    suspend fun generateInterviewQuestion(
        jobRole: String,
        experienceLevel: String,
        difficulty: String,
        interviewType: String,
        targetCompany: String,
        previousQa: List<Pair<String, String>>,
        questionNumber: Int,
        totalQuestions: Int
    ): String = runWithAiHandling("Mock interview question") {
        val prevBlock = previousQa.joinToString("\n") { (q, a) -> "Q: $q\nA: $a" }
        val prompt = """
            You are a professional interviewer conducting question $questionNumber of $totalQuestions for a $jobRole ($experienceLevel, $difficulty, $interviewType).
            ${if (targetCompany.isNotBlank()) "Optional context: preparing for a company like $targetCompany (educational practice)." else ""}
            Previous Q&A:
            $prevBlock
            Ask ONLY ONE clear, realistic interview question (or contextual follow-up based on the candidate's last answer). Return plain question text with no numbering prefix.
        """.trimIndent()
        interviewerQuestionModel.generateContent(prompt).text?.trim()
            ?: throw IllegalStateException("Empty AI response.")
    }

    suspend fun evaluateInterviewAnswer(
        jobRole: String,
        experienceLevel: String,
        question: String,
        answer: String,
        includeMalayalam: Boolean
    ): InterviewAnswerEvaluation = runWithAiHandling("Answer evaluation") {
        val prompt = """
            Evaluate this candidate's practice interview answer for $jobRole ($experienceLevel).
            CRITICAL: Keep technical evaluation and English communication/grammar evaluation separate. Frame scores as educational practice feedback, NOT an actual hiring decision.
            Include Malayalam explanation in explanationMl (especially when Malayalam mode is $includeMalayalam).
            Question: $question
            Candidate Answer: $answer
        """.trimIndent()

        val text = interviewEvalModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        InterviewAnswerEvaluation(
            technicalScore = json.optInt("technicalScore", 70).coerceIn(0, 100),
            communicationScore = json.optInt("communicationScore", 70).coerceIn(0, 100),
            grammarScore = json.optInt("grammarScore", 75).coerceIn(0, 100),
            originalAnswer = answer.trim(),
            correctedAnswer = json.optString("correctedAnswer", answer.trim()),
            improvedAnswer = json.optString("improvedAnswer", answer.trim()),
            missingTechnicalPoints = json.optJSONArray("missingTechnicalPoints").toStringList(),
            explanationEn = json.optString("explanationEn"),
            explanationMl = json.optString("explanationMl"),
            recommendedTopics = json.optJSONArray("recommendedTopics").toStringList()
        )
    }

    suspend fun generateInterviewReport(
        jobRole: String,
        experienceLevel: String,
        interviewType: String,
        transcript: String
    ): InterviewFinalReportResult = runWithAiHandling("Interview report") {
        val prompt = """
            Generate a comprehensive educational mock interview practice report for:
            Role: $jobRole ($experienceLevel, $interviewType)
            Reminder: Clearly frame this as educational practice feedback, not an actual hiring assessment.
            Keep technical readiness and English communication feedback distinct.
            Session Transcript:
            $transcript
        """.trimIndent()

        val text = interviewReportModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        InterviewFinalReportResult(
            technicalScore = json.optInt("technicalScore", 72).coerceIn(0, 100),
            communicationScore = json.optInt("communicationScore", 75).coerceIn(0, 100),
            grammarScore = json.optInt("grammarScore", 78).coerceIn(0, 100),
            overallSummary = json.optString("overallSummary"),
            strengths = json.optJSONArray("strengths").toStringList(),
            improvements = json.optJSONArray("improvements").toStringList(),
            recommendedTopics = json.optJSONArray("recommendedTopics").toStringList()
        )
    }

    suspend fun analyzeResumePdf(
        pdfBytes: ByteArray,
        fileName: String,
        targetRole: String
    ): ResumeAnalysisResult = runWithAiHandling("Resume PDF analysis") {
        require(pdfBytes.size <= 18 * 1024 * 1024) { "Resume PDF must be smaller than 18 MB." }
        val response = resumeModel.generateContent(
            content {
                inlineData(pdfBytes, "application/pdf")
                text(
                    """
                    Analyze this uploaded resume ($fileName) for target role: $targetRole.
                    CRITICAL RULE: Extract ONLY skills, projects, education, and experience actually stated in the document. NEVER invent projects, companies, or skills missing from the resume.
                    Generate 6 to 8 tailored interview questions grounded strictly in the candidate's actual projects and skills.
                    """.trimIndent()
                )
            }
        )
        parseResumeJson(response.text ?: throw IllegalStateException("Empty AI response."))
    }

    suspend fun analyzeResumeText(
        resumeText: String,
        fileName: String,
        targetRole: String
    ): ResumeAnalysisResult = runWithAiHandling("Resume analysis") {
        val prompt = """
            Analyze this resume text ($fileName) for target role: $targetRole.
            CRITICAL RULE: Extract ONLY skills, projects, education, and experience actually stated in the text. NEVER invent missing details.
            Generate 6 to 8 tailored interview questions grounded strictly in the candidate's actual projects and skills.
            Resume Text:
            ${resumeText.take(12000)}
        """.trimIndent()
        val response = resumeModel.generateContent(prompt)
        parseResumeJson(response.text ?: throw IllegalStateException("Empty AI response."))
    }

    suspend fun analyzeJobDescription(
        companyName: String,
        targetRole: String,
        userSkills: List<String>,
        jdText: String
    ): JdAnalysisResult = runWithAiHandling("Job description analysis") {
        val prompt = """
            Analyze this Job Description for $targetRole ${if (companyName.isNotBlank()) "at $companyName" else ""}.
            Candidate's known skills (if any): ${userSkills.joinToString(", ").ifBlank { "Not specified" }}
            NOTE: Generated questions are AI educational practice questions based on the JD, NOT verified actual company interview questions.
            Extract required skills, preferred skills, realistic skill gaps, a study roadmap, 6 key preparation topics, 4 technical questions, 3 HR questions, and 3 scenario questions.
            Job Description:
            ${jdText.take(12000)}
        """.trimIndent()

        val text = jdModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        JdAnalysisResult(
            requiredSkills = json.optJSONArray("requiredSkills").toStringList(),
            preferredSkills = json.optJSONArray("preferredSkills").toStringList(),
            skillGaps = json.optJSONArray("skillGaps").toStringList(),
            roadmapSummary = json.optString("roadmapSummary"),
            topics = json.optJSONArray("topics").toStringList(),
            technicalQuestions = json.optJSONArray("technicalQuestions").toStringList(),
            hrQuestions = json.optJSONArray("hrQuestions").toStringList(),
            scenarioQuestions = json.optJSONArray("scenarioQuestions").toStringList()
        )
    }

    suspend fun generateVocabularyWord(
        proficiency: ProficiencyLevel,
        existingWords: List<String>
    ): GeneratedVocabResult = runWithAiHandling("Vocabulary generation") {
        val prompt = """
            Generate ONE high-value English vocabulary word useful for ${proficiency.label} learners preparing for communication and job interviews.
            Avoid these existing words: ${existingWords.take(25).joinToString(", ")}.
            Include clear English meaning, accurate Malayalam meaning (മലയാളം), a natural example sentence, 3 synonyms, and 2 antonyms.
        """.trimIndent()
        val text = vocabModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty AI response.")
        val json = JSONObject(text)
        GeneratedVocabResult(
            word = json.optString("word"),
            meaning = json.optString("meaning"),
            malayalamMeaning = json.optString("malayalamMeaning"),
            exampleSentence = json.optString("exampleSentence"),
            synonyms = json.optJSONArray("synonyms").toStringList(),
            antonyms = json.optJSONArray("antonyms").toStringList()
        )
    }

    private fun parseResumeJson(raw: String): ResumeAnalysisResult {
        val json = JSONObject(raw)
        return ResumeAnalysisResult(
            summary = json.optString("summary"),
            skills = json.optJSONArray("skills").toStringList(),
            projects = json.optJSONArray("projects").toStringList(),
            education = json.optString("education"),
            experience = json.optString("experience"),
            tailoredQuestions = json.optJSONArray("tailoredQuestions").toStringList()
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx).takeIf { it.isNotBlank() }
        }
    }

    private suspend fun <T> runWithAiHandling(
        label: String,
        block: suspend () -> T
    ): T {
        return try {
            withTimeout(AI_TIMEOUT_MS) { block() }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$label timed out after 60s", e)
            throw IllegalStateException("$label timed out after 60 seconds. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$label failed", e)
            throw IllegalStateException(e.localizedMessage ?: "$label failed. Please check connection.", e)
        }
    }
}
