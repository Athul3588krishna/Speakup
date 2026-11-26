package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CurriculumData
import com.example.data.model.DailyChallenge
import com.example.data.model.GrammarCorrectionResult
import com.example.data.model.InterviewReportRecord
import com.example.data.model.ProficiencyLevel
import com.example.data.model.UserProfile
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpeakUpCard
import com.example.ui.components.StreakBadge
import com.example.ui.components.WeeklyXpChart
import com.example.ui.components.XPBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoPrimaryDark

@Composable
fun HomeScreen(
    profile: UserProfile,
    interviews: List<InterviewReportRecord>,
    busyAction: Boolean,
    challengeFeedback: GrammarCorrectionResult?,
    onNavigateTab: (Int) -> Unit,
    onSubmitChallenge: (DailyChallenge, String) -> Unit,
    onDismissChallengeFeedback: () -> Unit
) {
    val todaysChallenges = remember { CurriculumData.todaysChallenges() }
    val today = remember { CurriculumData.todayIsoDate() }
    var activeChallenge by remember { mutableStateOf<DailyChallenge?>(null) }

    val completedTodayCount = todaysChallenges.count { ch ->
        profile.completedChallengeKeys.contains("${today}_${ch.id}")
    }
    val totalLessons = CurriculumData.lessons.size
    val lessonProgress = (profile.completedLessonIds.size.toFloat() / totalLessons.coerceAtLeast(1)).coerceIn(0f, 1f)
    val currentLevel = profile.proficiencyEnum()
    val nextLevel = ProficiencyLevel.entries.firstOrNull { it.levelNumber == currentLevel.levelNumber + 1 }
    val levelProgress = if (nextLevel == null) 1f else {
        val span = (nextLevel.minXp - currentLevel.minXp).coerceAtLeast(1)
        ((profile.xp - currentLevel.minXp).toFloat() / span).coerceIn(0f, 1f)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Welcome Header + Avatar + XP/Streak
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!profile.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = profile.photoUrl,
                        contentDescription = "Profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(IndigoPrimaryDark, IndigoPrimary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.fullName.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome back,",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StreakBadge(days = profile.streakDays)
                Spacer(Modifier.width(6.dp))
                XPBadge(xp = profile.xp)
            }
        }

        // 2. Hero Level & Progress Gradient Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(IndigoPrimaryDark, IndigoPrimary, BlueSecondary)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "LEVEL ${currentLevel.levelNumber} • ${currentLevel.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = profile.learningGoal?.ifBlank { "Speak English Confidently" }
                                        ?: "Speak English Confidently",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Target: ${profile.targetJobRole?.ifBlank { "Career Readiness" } ?: "Career Readiness"} • ${profile.dailyGoalMinutes}m/day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            ProgressRing(
                                progress = (completedTodayCount / 4f).coerceIn(0f, 1f),
                                label = "Daily",
                                valueText = "$completedTodayCount/4",
                                ringColor = EmeraldAccent
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            color = EmeraldAccent,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (nextLevel != null) {
                                "${(nextLevel.minXp - profile.xp).coerceAtLeast(0)} XP to unlock ${nextLevel.label}"
                            } else {
                                "Maximum fluency tier unlocked!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // 3. Progress Snapshot Row (Learning / Speaking / Interview)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    title = "Lessons",
                    value = "${profile.completedLessonIds.size}/$totalLessons",
                    accent = IndigoPrimary,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    title = "Speaking",
                    value = "${profile.speakingMinutes}m",
                    accent = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    title = "Interviews",
                    value = "${interviews.size}",
                    accent = BlueSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Quick Access Grid (6 cards in 2 rows of 3)
        item {
            SectionHeader(title = "Quick Practice", subtitle = "Jump straight into today's training")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "Continue\nLearning",
                        icon = Icons.Rounded.School,
                        tint = IndigoPrimary,
                        testTag = "quick_continue_learning",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) }
                    )
                    QuickActionTile(
                        title = "Start\nSpeaking",
                        icon = Icons.Rounded.Mic,
                        tint = EmeraldAccent,
                        testTag = "quick_start_speaking",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) }
                    )
                    QuickActionTile(
                        title = "AI Mock\nInterview",
                        icon = Icons.Rounded.WorkOutline,
                        tint = BlueSecondary,
                        testTag = "quick_mock_interview",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(3) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "Daily\nChallenge",
                        icon = Icons.Rounded.Flag,
                        tint = AmberGold,
                        testTag = "quick_daily_challenge",
                        modifier = Modifier.weight(1f),
                        onClick = { activeChallenge = todaysChallenges.first() }
                    )
                    QuickActionTile(
                        title = "Vocabulary\nBuilder",
                        icon = Icons.Rounded.Book,
                        tint = Color(0xFF8B5CF6),
                        testTag = "quick_vocabulary",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) }
                    )
                    QuickActionTile(
                        title = "Grammar\nLab",
                        icon = Icons.Rounded.Spellcheck,
                        tint = Color(0xFF0EA5E9),
                        testTag = "quick_grammar",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) }
                    )
                }
            }
        }

        // 5. Today's Rotating Daily Challenges
        item {
            SectionHeader(
                title = "Today's Daily Challenges",
                subtitle = "$completedTodayCount of ${todaysChallenges.size} completed today"
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                todaysChallenges.forEach { ch ->
                    val done = profile.completedChallengeKeys.contains("${today}_${ch.id}")
                    SpeakUpCard(
                        onClick = { activeChallenge = ch },
                        modifier = Modifier.testTag("challenge_card_${ch.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (done) EmeraldAccent.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (done) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                    contentDescription = ch.category,
                                    tint = if (done) EmeraldAccent else MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ch.category} • ${ch.difficulty}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = ch.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (done) EmeraldAccent.copy(alpha = 0.15f) else AmberGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (done) "Done" else "+${ch.xpReward} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) EmeraldAccent else AmberGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Weekly Activity Chart
        item {
            SpeakUpCard {
                SectionHeader(
                    title = "Weekly Learning XP",
                    subtitle = "${profile.weeklyXp.sum()} XP earned this week"
                )
                Spacer(Modifier.height(14.dp))
                WeeklyXpChart(weeklyXp = profile.weeklyXp)
            }
        }

        // 7. Recent Achievements Carousel
        item {
            SectionHeader(
                title = "Achievements",
                subtitle = "${profile.unlockedAchievements.size}/${CurriculumData.achievements.size} unlocked",
                actionLabel = "View all",
                onActionClick = { onNavigateTab(4) }
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(CurriculumData.achievements) { badge ->
                    val unlocked = profile.unlockedAchievements.contains(badge.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (unlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.width(148.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = badge.title,
                                tint = if (unlocked) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (unlocked) "Unlocked" else badge.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // Daily Challenge Interactive Modal
    activeChallenge?.let { ch ->
        var answer by remember(ch.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                activeChallenge = null
                onDismissChallengeFeedback()
            },
            title = { Text("${ch.category}: ${ch.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(ch.instructions, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Example: ${ch.samplePrompt}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it.take(400) },
                        label = { Text("Your English response") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challenge_answer_input")
                    )
                    if (challengeFeedback != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (challengeFeedback.hasMistake) MaterialTheme.colorScheme.errorContainer
                            else EmeraldAccent.copy(alpha = 0.14f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (challengeFeedback.hasMistake) "AI Correction: ${challengeFeedback.correctSentence}" else "Great English!",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(challengeFeedback.explanationEn, style = MaterialTheme.typography.bodySmall)
                                if (challengeFeedback.explanationMl.isNotBlank()) {
                                    Text(
                                        text = "മലയാളം: ${challengeFeedback.explanationMl}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Polished: ${challengeFeedback.betterSentence}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = if (busyAction) "Checking with AI..." else "Submit & Earn +${ch.xpReward} XP",
                    loading = busyAction,
                    testTag = "challenge_submit_button",
                    onClick = { onSubmitChallenge(ch, answer) }
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    activeChallenge = null
                    onDismissChallengeFeedback()
                }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun MiniStatCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    SpeakUpCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SpeakUpCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2
        )
    }
}
