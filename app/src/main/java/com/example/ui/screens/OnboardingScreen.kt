package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurriculumData
import com.example.data.model.ExplanationLanguage
import com.example.data.model.ProficiencyLevel
import com.example.data.model.UserProfile
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    busy: Boolean,
    onComplete: (
        fullName: String,
        proficiency: ProficiencyLevel,
        language: ExplanationLanguage,
        learningGoal: String,
        targetJobRole: String,
        dailyMinutes: Int
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0..4 (5 screens)
    var fullName by remember { mutableStateOf(initialProfile.fullName) }
    var proficiency by remember { mutableStateOf(initialProfile.proficiencyEnum()) }
    var language by remember { mutableStateOf(initialProfile.languageEnum()) }
    var learningGoal by remember { mutableStateOf(initialProfile.learningGoal ?: CurriculumData.learningGoals.first()) }
    var targetJobRole by remember { mutableStateOf(initialProfile.targetJobRole ?: CurriculumData.jobRoles.first()) }
    var dailyMinutes by remember { mutableIntStateOf(initialProfile.dailyGoalMinutes.toInt().coerceIn(5, 60)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .padding(horizontal = 22.dp, vertical = 16.dp)
        ) {
            // Top bar with progress + skip optional steps
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Step ${step + 1} of 5",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (step < 4) {
                    TextButton(
                        onClick = { step = 4 },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("Skip to Setup")
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 5f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (step) {
                    0 -> OnboardingShowcaseStep(
                        imageRes = R.drawable.img_hero_speakup_1795724079304,
                        badge = "WELCOME TO SPEAKUP",
                        title = "Learn English. Speak Confidently. Get Career Ready.",
                        description = "Your personal AI English communication coach and career interview mentor — designed for students, graduates, and job seekers."
                    )

                    1 -> OnboardingShowcaseStep(
                        imageRes = R.drawable.img_hero_speakup_1795724079304,
                        badge = "STRUCTURED LEARNING",
                        title = "Improve your English communication step by step",
                        description = "Progress through 5 structured levels from Beginner to Advanced with daily challenges, grammar drills, vocabulary flashcards, and Malayalam explanations."
                    )

                    2 -> OnboardingShowcaseStep(
                        imageRes = R.drawable.img_interview_coach_1795724080767,
                        badge = "INSTANT GRAMMAR CORRECTION",
                        title = "Practise speaking with AI & fix mistakes immediately",
                        description = "Speak using your microphone or type naturally. SpeakUp detects tense, article, and phrasing mistakes with clear English and Malayalam explanations."
                    )

                    3 -> OnboardingShowcaseStep(
                        imageRes = R.drawable.img_interview_coach_1795724080767,
                        badge = "CAREER INTERVIEW PREP",
                        title = "Prepare for your dream job with AI Mock Interviews",
                        description = "Select your target job role, follow a custom preparation roadmap, upload your resume PDF, analyze job descriptions, and receive detailed practice reports."
                    )

                    4 -> {
                        Text(
                            text = "Personalize your learning path",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "You can change any of these anytime in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it.take(80) },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Explanation Language",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExplanationLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = language == lang,
                                    onClick = { language = lang },
                                    label = { Text(lang.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Current English Proficiency",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProficiencyLevel.entries.forEach { level ->
                                FilterChip(
                                    selected = proficiency == level,
                                    onClick = { proficiency = level },
                                    label = { Text(level.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Primary Learning Goal",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CurriculumData.learningGoals.forEach { goal ->
                                FilterChip(
                                    selected = learningGoal == goal,
                                    onClick = { learningGoal = goal },
                                    label = { Text(goal) }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Target Job Role (Optional)",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CurriculumData.jobRoles.take(8).forEach { role ->
                                FilterChip(
                                    selected = targetJobRole == role,
                                    onClick = { targetJobRole = role },
                                    label = { Text(role) }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Daily Learning Target",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(10, 15, 20, 30).forEach { mins ->
                                FilterChip(
                                    selected = dailyMinutes == mins,
                                    onClick = { dailyMinutes = mins },
                                    label = { Text("${mins}m") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (step < 4) {
                PrimaryButton(
                    text = "Next",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    testTag = "onboarding_next_button",
                    onClick = { step++ }
                )
            } else {
                PrimaryButton(
                    text = if (busy) "Saving..." else "Start Learning with SpeakUp",
                    icon = Icons.Rounded.Check,
                    loading = busy,
                    testTag = "onboarding_finish_button",
                    onClick = {
                        onComplete(
                            fullName.ifBlank { "SpeakUp Learner" },
                            proficiency,
                            language,
                            learningGoal,
                            targetJobRole,
                            dailyMinutes
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingShowcaseStep(
    imageRes: Int,
    badge: String,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        shadowElevation = 4.dp
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
    Spacer(Modifier.height(24.dp))
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
    Spacer(Modifier.height(14.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = description,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}
