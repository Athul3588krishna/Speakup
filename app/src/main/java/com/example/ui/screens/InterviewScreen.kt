package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CurriculumData
import com.example.data.model.ExplanationLanguage
import com.example.data.model.SavedPrepPlan
import com.example.data.model.SavedResumeAnalysis
import com.example.data.model.UserProfile
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScoreBadgePill
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpeakUpCard
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoPrimary
import com.example.utils.VoiceController
import com.example.viewmodel.InterviewViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterviewScreen(
    profile: UserProfile,
    savedResumes: List<SavedResumeAnalysis>,
    savedPrepPlans: List<SavedPrepPlan>,
    interviewViewModel: InterviewViewModel,
    voiceController: VoiceController,
    onDeleteResume: (String) -> Unit,
    onTogglePrepTopic: (SavedPrepPlan, String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Roadmap, 1 = Mock Interview, 2 = Resume, 3 = Job Desc
    val tabs = listOf("Roadmap", "Mock", "Resume", "JD Prep")

    val selectedRole by interviewViewModel.selectedRole.collectAsStateWithLifecycle()
    val customRole by interviewViewModel.customRole.collectAsStateWithLifecycle()
    val expLevel by interviewViewModel.experienceLevel.collectAsStateWithLifecycle()
    val difficulty by interviewViewModel.difficulty.collectAsStateWithLifecycle()
    val interviewType by interviewViewModel.interviewType.collectAsStateWithLifecycle()
    val targetCompany by interviewViewModel.targetCompany.collectAsStateWithLifecycle()
    val isLoading by interviewViewModel.isLoading.collectAsStateWithLifecycle()
    val errorMsg by interviewViewModel.errorMessage.collectAsStateWithLifecycle()

    val prepPlan by interviewViewModel.prepPlan.collectAsStateWithLifecycle()
    val sessionActive by interviewViewModel.sessionActive.collectAsStateWithLifecycle()
    val currentQuestion by interviewViewModel.currentQuestion.collectAsStateWithLifecycle()
    val turns by interviewViewModel.turns.collectAsStateWithLifecycle()
    val finalReport by interviewViewModel.finalReport.collectAsStateWithLifecycle()
    val latestResume by interviewViewModel.latestResume.collectAsStateWithLifecycle()
    val latestJd by interviewViewModel.latestJd.collectAsStateWithLifecycle()

    val isListening by voiceController.listening.collectAsStateWithLifecycle()
    val includeMalayalam = profile.languageEnum() == ExplanationLanguage.MALAYALAM

    var mockAnswerText by remember { mutableStateOf("") }
    var resumePasteText by remember { mutableStateOf("") }
    var jdCompany by remember { mutableStateOf("") }
    var jdText by remember { mutableStateOf("") }
    var pendingVoiceCb by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingVoiceCb?.let { voiceController.startListening(it) }
        pendingVoiceCb = null
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val fileName = resolveFileName(context, uri) ?: "resume.pdf"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    interviewViewModel.analyzeResumePdfBytes(bytes, fileName)
                }
            } catch (e: Exception) {
                // Handled gracefully
            }
        }
    }

    val jdFilePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    jdText = content.take(8000)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun captureVoice(onResult: (String) -> Unit) {
        if (isListening) {
            voiceController.stopListening()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            voiceController.startListening(onResult)
        } else {
            pendingVoiceCb = onResult
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            SectionHeader(
                title = "Career Interview Studio",
                subtitle = "Role: ${interviewViewModel.effectiveRole()} • $expLevel"
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("interview_tab_$idx")
                    ) { Text(label, maxLines = 1) }
                }
            }
        }

        if (errorMsg != null) {
            ErrorBanner(
                message = errorMsg!!,
                onDismiss = { interviewViewModel.clearError() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (subTab) {
                0 -> {
                    // ROLE SELECTION + TAILORED PREP ROADMAP
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_interview_coach_1795724080767),
                                contentDescription = "Career interview preparation",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    item {
                        SpeakUpCard {
                            Text("1. Target Job Role", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CurriculumData.jobRoles) { role ->
                                    FilterChip(
                                        selected = customRole.isBlank() && selectedRole == role,
                                        onClick = { interviewViewModel.setRole(role) },
                                        label = { Text(role) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customRole,
                                onValueChange = { interviewViewModel.setCustomRole(it.take(80)) },
                                label = { Text("Or enter custom job role (optional)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_job_role_input")
                            )

                            Spacer(Modifier.height(12.dp))
                            Text("2. Experience & Difficulty", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CurriculumData.experienceLevels.forEach { exp ->
                                    FilterChip(
                                        selected = expLevel == exp,
                                        onClick = { interviewViewModel.setExperienceLevel(exp) },
                                        label = { Text(exp) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CurriculumData.interviewDifficulties.forEach { diff ->
                                    FilterChip(
                                        selected = difficulty == diff,
                                        onClick = { interviewViewModel.setDifficulty(diff) },
                                        label = { Text(diff) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text("3. Interview Type", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CurriculumData.interviewTypes) { t ->
                                    FilterChip(
                                        selected = interviewType == t,
                                        onClick = { interviewViewModel.setInterviewType(t) },
                                        label = { Text(t) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = targetCompany,
                                onValueChange = { interviewViewModel.setTargetCompany(it.take(80)) },
                                label = { Text("Target Company (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(14.dp))
                            PrimaryButton(
                                text = if (isLoading) "Generating Roadmap..." else "Generate AI Prep Roadmap",
                                icon = Icons.Rounded.AutoAwesome,
                                loading = isLoading,
                                testTag = "generate_prep_plan_button",
                                onClick = { interviewViewModel.generateRolePrepPlan() }
                            )
                        }
                    }

                    prepPlan?.let { plan ->
                        item {
                            SpeakUpCard {
                                Text("AI Roadmap: ${plan.jobRole}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(plan.summary, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    plan.requiredSkills.forEach { sk ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                sk,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        items(plan.topics) { t ->
                            SpeakUpCard {
                                Text(t.topic, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(t.objectives, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(6.dp))
                                t.keyConcepts.forEach { c ->
                                    Text("• $c", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Q: ${t.sampleQuestion}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Model Answer: ${t.modelAnswer}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    if (savedPrepPlans.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Saved Study Checklists", subtitle = "Tap topics to track your progress (+15 XP)")
                        }
                        items(savedPrepPlans, key = { it.id }) { plan ->
                            SpeakUpCard {
                                Text(
                                    text = "${plan.jobRole}${if (plan.companyName.isNotBlank()) " • ${plan.companyName}" else ""}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${plan.completedTopics.size}/${plan.topics.size} topics completed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent
                                )
                                Spacer(Modifier.height(8.dp))
                                plan.topics.forEach { topic ->
                                    val checked = plan.completedTopics.contains(topic)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onTogglePrepTopic(plan, topic) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                            contentDescription = topic,
                                            tint = if (checked) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(topic, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // AI MOCK INTERVIEW LIVE SESSION
                    item {
                        SpeakUpCard {
                            Text("AI Mock Interviewer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${interviewViewModel.effectiveRole()} • $expLevel • $interviewType ($difficulty)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Educational Practice Feedback: Technical accuracy and English communication are scored separately.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            if (!sessionActive) {
                                PrimaryButton(
                                    text = if (isLoading) "Preparing Interview..." else "Start AI Mock Interview",
                                    icon = Icons.Rounded.PlayArrow,
                                    loading = isLoading,
                                    testTag = "start_mock_interview_button",
                                    onClick = {
                                        interviewViewModel.startMockInterview { q ->
                                            voiceController.speak(q)
                                        }
                                    }
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Question ${turns.size + 1} of ${interviewViewModel.totalQuestions}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(onClick = { voiceController.speak(currentQuestion) }) {
                                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read question aloud")
                                            }
                                        }
                                        Text(currentQuestion, style = MaterialTheme.typography.titleMedium)
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = mockAnswerText,
                                    onValueChange = { mockAnswerText = it.take(1500) },
                                    label = { Text("Speak or type your interview answer") },
                                    minLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mock_answer_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SecondaryButton(
                                        text = if (isListening) "Listening..." else "Voice Answer",
                                        icon = Icons.Rounded.Mic,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            captureVoice { spoken ->
                                                mockAnswerText = if (mockAnswerText.isBlank()) spoken else "$mockAnswerText $spoken"
                                            }
                                        }
                                    )
                                    PrimaryButton(
                                        text = if (isLoading) "Evaluating..." else "Submit Answer",
                                        loading = isLoading,
                                        enabled = mockAnswerText.isNotBlank(),
                                        testTag = "submit_mock_answer_button",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val ans = mockAnswerText
                                            mockAnswerText = ""
                                            interviewViewModel.submitInterviewAnswer(ans, includeMalayalam) { nextQ ->
                                                voiceController.speak(nextQ)
                                            }
                                        }
                                    )
                                }
                                if (turns.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    SecondaryButton(
                                        text = "Finish & Generate Report",
                                        onClick = { interviewViewModel.finishInterviewEarly() }
                                    )
                                }
                            }
                        }
                    }

                    // Per-turn evaluations
                    items(turns.reversed()) { t ->
                        SpeakUpCard {
                            Text("Q: ${t.question}", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScoreBadgePill("Technical", t.evaluation.technicalScore, IndigoPrimary, Modifier.weight(1f))
                                ScoreBadgePill("Clarity", t.evaluation.communicationScore, BlueSecondary, Modifier.weight(1f))
                                ScoreBadgePill("Grammar", t.evaluation.grammarScore, EmeraldAccent, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Corrected Answer:", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                            Text(t.evaluation.correctedAnswer, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            Text("Improved Professional Answer:", style = MaterialTheme.typography.labelMedium, color = IndigoPrimary)
                            Text(t.evaluation.improvedAnswer, style = MaterialTheme.typography.bodySmall)
                            if (t.evaluation.missingTechnicalPoints.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Missing Technical Points:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                                t.evaluation.missingTechnicalPoints.forEach { pt ->
                                    Text("• $pt", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (includeMalayalam && t.evaluation.explanationMl.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("മലയാളം: ${t.evaluation.explanationMl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Final Report
                    finalReport?.let { rep ->
                        item {
                            SpeakUpCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                                Text("Mock Interview Practice Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Educational practice score — saved to your Profile history (+60 XP)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ScoreBadgePill("Technical", rep.technicalScore, IndigoPrimary, Modifier.weight(1f))
                                    ScoreBadgePill("Communication", rep.communicationScore, BlueSecondary, Modifier.weight(1f))
                                    ScoreBadgePill("Grammar", rep.grammarScore, EmeraldAccent, Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(rep.overallSummary, style = MaterialTheme.typography.bodyMedium)
                                if (rep.strengths.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Strengths", style = MaterialTheme.typography.titleSmall, color = EmeraldAccent)
                                    rep.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (rep.improvements.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Areas to Improve", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                                    rep.improvements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (rep.recommendedTopics.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Recommended Study Topics", style = MaterialTheme.typography.titleSmall, color = IndigoPrimary)
                                    rep.recommendedTopics.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // RESUME PDF UPLOAD & ANALYSIS
                    item {
                        SpeakUpCard {
                            Text("Resume-Based Interview Prep", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Upload your PDF resume or paste key resume sections. SpeakUp extracts only what is in your resume to create personalized project & skill questions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = if (isLoading) "Analyzing Resume..." else "Upload Resume PDF",
                                icon = Icons.Rounded.UploadFile,
                                loading = isLoading,
                                testTag = "upload_resume_pdf_button",
                                onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = resumePasteText,
                                onValueChange = { resumePasteText = it.take(8000) },
                                label = { Text("Or paste resume skills & projects here") },
                                minLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("resume_paste_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            SecondaryButton(
                                text = "Analyze Pasted Resume",
                                enabled = resumePasteText.isNotBlank() && !isLoading,
                                onClick = {
                                    interviewViewModel.analyzeResumePlainText(resumePasteText, "Pasted Resume")
                                    resumePasteText = ""
                                }
                            )
                        }
                    }

                    items(savedResumes, key = { it.id }) { res ->
                        SpeakUpCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = IndigoPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text(res.fileName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onDeleteResume(res.id) },
                                    modifier = Modifier.testTag("delete_resume_${res.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete resume", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text(res.summary, style = MaterialTheme.typography.bodySmall)
                            if (res.skills.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    res.skills.forEach { sk ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(sk, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                            if (res.projects.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Detected Projects", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                                res.projects.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (res.tailoredQuestions.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Personalized Resume Interview Questions", style = MaterialTheme.typography.labelMedium, color = IndigoPrimary)
                                res.tailoredQuestions.forEachIndexed { idx, q ->
                                    Text("${idx + 1}. $q", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // JOB DESCRIPTION ANALYSIS
                    item {
                        SpeakUpCard {
                            Text("Job Description Analyzer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Paste or load a job description to get skill-gap analysis, study roadmap, and AI practice questions (educational practice, not verified company questions).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = jdCompany,
                                onValueChange = { jdCompany = it.take(80) },
                                label = { Text("Company Name (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = jdText,
                                onValueChange = { jdText = it.take(8000) },
                                label = { Text("Paste Job Description") },
                                minLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("jd_paste_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryButton(
                                    text = "Load .txt File",
                                    icon = Icons.Rounded.UploadFile,
                                    modifier = Modifier.weight(1f),
                                    onClick = { jdFilePickerLauncher.launch(arrayOf("text/plain")) }
                                )
                                PrimaryButton(
                                    text = if (isLoading) "Analyzing..." else "Analyze JD",
                                    icon = Icons.Rounded.WorkOutline,
                                    loading = isLoading,
                                    enabled = jdText.isNotBlank(),
                                    testTag = "analyze_jd_button",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val userSkills = savedResumes.firstOrNull()?.skills.orEmpty()
                                        interviewViewModel.analyzeJobDescription(jdCompany, jdText, userSkills)
                                    }
                                )
                            }
                        }
                    }

                    latestJd?.let { jd ->
                        item {
                            SpeakUpCard {
                                Text("Skill-Gap & Roadmap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(jd.roadmapSummary, style = MaterialTheme.typography.bodySmall)
                                if (jd.requiredSkills.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Required Skills", style = MaterialTheme.typography.labelMedium, color = IndigoPrimary)
                                    Text(jd.requiredSkills.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                                }
                                if (jd.skillGaps.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Focus Skill Gaps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                                    jd.skillGaps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (jd.technicalQuestions.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("AI Technical Practice Questions", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                                    jd.technicalQuestions.forEachIndexed { i, q -> Text("${i + 1}. $q", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (jd.hrQuestions.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("AI HR Practice Questions", style = MaterialTheme.typography.labelMedium, color = BlueSecondary)
                                    jd.hrQuestions.forEachIndexed { i, q -> Text("${i + 1}. $q", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (jd.scenarioQuestions.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Scenario-Based Questions", style = MaterialTheme.typography.labelMedium, color = IndigoPrimary)
                                    jd.scenarioQuestions.forEachIndexed { i, q -> Text("${i + 1}. $q", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveFileName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx >= 0) cursor.getString(nameIdx) else null
        }
    } catch (_: Exception) {
        null
    }
}
