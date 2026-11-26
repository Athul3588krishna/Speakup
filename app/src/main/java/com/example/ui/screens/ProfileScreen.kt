package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CorrectionMode
import com.example.data.model.CurriculumData
import com.example.data.model.ExplanationLanguage
import com.example.data.model.GrammarMistakeRecord
import com.example.data.model.InterviewReportRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SavedVocabItem
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScoreBadgePill
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpeakUpCard
import com.example.ui.components.StreakBadge
import com.example.ui.components.WeeklyXpChart
import com.example.ui.components.XPBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    vocab: List<SavedVocabItem>,
    mistakes: List<GrammarMistakeRecord>,
    interviews: List<InterviewReportRecord>,
    leaderboard: List<LeaderboardEntry>,
    darkThemeEnabled: Boolean,
    busyAction: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSaveSettings: (
        fullName: String,
        proficiency: ProficiencyLevel,
        language: ExplanationLanguage,
        learningGoal: String,
        targetJobRole: String,
        dailyMinutes: Int,
        correctionMode: CorrectionMode,
        dailyReminderEnabled: Boolean,
        streakReminderEnabled: Boolean
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Analytics, 1 = Leaderboard, 2 = Settings
    val tabs = listOf("Analytics", "Leaderboard", "Settings")
    var selectedReport by remember { mutableStateOf<InterviewReportRecord?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Preference stored regardless; Android 13+ grants notification permission if approved */ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${profile.proficiencyEnum().label} • ${profile.targetJobRole ?: "Career Ready"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StreakBadge(days = profile.streakDays)
                Spacer(Modifier.width(6.dp))
                XPBadge(xp = profile.xp)
            }
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("profile_tab_$idx")
                    ) { Text(label) }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (subTab) {
                0 -> {
                    // ENGLISH LEARNING + CAREER READINESS ANALYTICS
                    item {
                        SpeakUpCard {
                            Text("English Communication Stats", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ScoreBadgePill("Grammar", profile.grammarAccuracyPercent(), EmeraldAccent, Modifier.weight(1f))
                                StatCountPill("Vocab", "${vocab.size}", IndigoPrimary, Modifier.weight(1f))
                                StatCountPill("Speaking", "${profile.speakingMinutes}m", BlueSecondary, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatCountPill("Lessons", "${profile.completedLessonIds.size}", IndigoPrimary, Modifier.weight(1f))
                                StatCountPill("Challenges", "${profile.completedChallengeKeys.size}", AmberGold, Modifier.weight(1f))
                                StatCountPill("Interviews", "${interviews.size}", EmeraldAccent, Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        SpeakUpCard {
                            SectionHeader(title = "Weekly XP Activity", subtitle = "${profile.weeklyXp.sum()} XP this week")
                            Spacer(Modifier.height(12.dp))
                            WeeklyXpChart(weeklyXp = profile.weeklyXp)
                        }
                    }

                    // Weak Grammar Areas
                    val weakAreas = mistakes.groupingBy { it.category }.eachCount()
                        .entries.sortedByDescending { it.value }.take(4)
                    if (weakAreas.isNotEmpty()) {
                        item {
                            SpeakUpCard {
                                Text("Top Grammar Focus Areas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    weakAreas.forEach { (cat, count) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.errorContainer
                                        ) {
                                            Text(
                                                "$cat ($count)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Past Mock Interview Reports
                    item {
                        SectionHeader(
                            title = "Mock Interview Reports",
                            subtitle = "Separate Technical & Communication practice scores"
                        )
                    }
                    if (interviews.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.EmojiEvents,
                                title = "No mock interviews yet",
                                subtitle = "Complete an AI Mock Interview in the Interview tab to view your detailed report here."
                            )
                        }
                    } else {
                        items(interviews, key = { it.id }) { rep ->
                            SpeakUpCard(onClick = { selectedReport = rep }) {
                                Text("${rep.jobRole} • ${rep.interviewType}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${rep.experienceLevel} • ${rep.difficulty}${if (rep.targetCompany.isNotBlank()) " • ${rep.targetCompany}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ScoreBadgePill("Tech", rep.technicalScore.toInt(), IndigoPrimary, Modifier.weight(1f))
                                    ScoreBadgePill("Comm", rep.communicationScore.toInt(), BlueSecondary, Modifier.weight(1f))
                                    ScoreBadgePill("Grammar", rep.grammarScore.toInt(), EmeraldAccent, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Achievements Gallery
                    item {
                        SectionHeader(
                            title = "Achievement Badges",
                            subtitle = "${profile.unlockedAchievements.size}/${CurriculumData.achievements.size} unlocked"
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurriculumData.achievements.forEach { badge ->
                                val unlocked = profile.unlockedAchievements.contains(badge.id)
                                SpeakUpCard(
                                    containerColor = if (unlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surface
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.EmojiEvents,
                                            contentDescription = badge.title,
                                            tint = if (unlocked) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(badge.title, style = MaterialTheme.typography.titleSmall)
                                            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            if (unlocked) "Unlocked" else "Locked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unlocked) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // DAILY & WEEKLY LEADERBOARD
                    item {
                        var weeklyMode by remember { mutableStateOf(false) }
                        val sorted = remember(leaderboard, weeklyMode) {
                            if (weeklyMode) leaderboard.sortedByDescending { it.weeklyXpTotal }
                            else leaderboard.sortedByDescending { it.xp }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !weeklyMode,
                                    onClick = { weeklyMode = false },
                                    label = { Text("All-Time XP") }
                                )
                                FilterChip(
                                    selected = weeklyMode,
                                    onClick = { weeklyMode = true },
                                    label = { Text("Weekly XP") }
                                )
                            }
                            if (sorted.isEmpty()) {
                                EmptyStateView(
                                    icon = Icons.Rounded.Leaderboard,
                                    title = "Leaderboard loading",
                                    subtitle = "Earn XP from lessons, daily challenges, and speaking sessions to climb the ranks!"
                                )
                            } else {
                                sorted.forEachIndexed { idx, entry ->
                                    val isMe = entry.userId == profile.userId
                                    SpeakUpCard(
                                        containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when (idx) {
                                                            0 -> AmberGold
                                                            1 -> Color(0xFF94A3B8)
                                                            2 -> Color(0xFFD97706)
                                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "#${idx + 1}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (idx < 3) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    "${ProficiencyLevel.fromRaw(entry.proficiencyLevel).label} • ${entry.streakDays}d streak",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            XPBadge(xp = if (weeklyMode) entry.weeklyXpTotal else entry.xp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // SETTINGS & PREFERENCES
                    item {
                        var editName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
                        var editProf by remember(profile.proficiencyLevel) { mutableStateOf(profile.proficiencyEnum()) }
                        var editLang by remember(profile.explanationLanguage) { mutableStateOf(profile.languageEnum()) }
                        var editGoal by remember(profile.learningGoal) { mutableStateOf(profile.learningGoal ?: "") }
                        var editRole by remember(profile.targetJobRole) { mutableStateOf(profile.targetJobRole ?: "") }
                        var editMinutes by remember(profile.dailyGoalMinutes) { mutableIntStateOf(profile.dailyGoalMinutes.toInt()) }
                        var editCorrMode by remember(profile.correctionMode) { mutableStateOf(profile.correctionModeEnum()) }
                        var editDailyRem by remember(profile.dailyReminderEnabled) { mutableStateOf(profile.dailyReminderEnabled) }
                        var editStreakRem by remember(profile.streakReminderEnabled) { mutableStateOf(profile.streakReminderEnabled) }

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SpeakUpCard {
                                Text("Appearance & Reminders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.DarkMode, contentDescription = null)
                                        Spacer(Modifier.width(10.dp))
                                        Text("Dark Theme", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(
                                        checked = darkThemeEnabled,
                                        onCheckedChange = onToggleDarkTheme,
                                        modifier = Modifier.testTag("dark_mode_switch")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                                        Spacer(Modifier.width(10.dp))
                                        Text("Daily Practice Reminders", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(
                                        checked = editDailyRem,
                                        onCheckedChange = { enabled ->
                                            editDailyRem = enabled
                                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Streak & Interview Reminders", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = editStreakRem,
                                        onCheckedChange = { editStreakRem = it }
                                    )
                                }
                            }

                            SpeakUpCard {
                                Text("Learning Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it.take(80) },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = editRole,
                                    onValueChange = { editRole = it.take(100) },
                                    label = { Text("Target Job Role") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("Explanation Language", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExplanationLanguage.entries.forEach { l ->
                                        FilterChip(
                                            selected = editLang == l,
                                            onClick = { editLang = l },
                                            label = { Text(l.label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("English Level", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ProficiencyLevel.entries.forEach { lvl ->
                                        FilterChip(
                                            selected = editProf == lvl,
                                            onClick = { editProf = lvl },
                                            label = { Text(lvl.label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Default Grammar Correction Mode", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CorrectionMode.entries.forEach { cm ->
                                        FilterChip(
                                            selected = editCorrMode == cm,
                                            onClick = { editCorrMode = cm },
                                            label = { Text(cm.label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                PrimaryButton(
                                    text = if (busyAction) "Saving..." else "Save Profile Settings",
                                    icon = Icons.Rounded.Save,
                                    loading = busyAction,
                                    testTag = "save_settings_button",
                                    onClick = {
                                        onSaveSettings(
                                            editName,
                                            editProf,
                                            editLang,
                                            editGoal,
                                            editRole,
                                            editMinutes,
                                            editCorrMode,
                                            editDailyRem,
                                            editStreakRem
                                        )
                                    }
                                )
                            }

                            SecondaryButton(
                                text = "Sign Out",
                                icon = Icons.AutoMirrored.Rounded.Logout,
                                testTag = "sign_out_button",
                                onClick = onSignOut
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }

    selectedReport?.let { rep ->
        AlertDialog(
            onDismissRequest = { selectedReport = null },
            title = { Text("${rep.jobRole} Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rep.overallSummary, style = MaterialTheme.typography.bodyMedium)
                    if (rep.strengths.isNotEmpty()) {
                        Text("Strengths:", style = MaterialTheme.typography.titleSmall, color = EmeraldAccent)
                        rep.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (rep.improvements.isNotEmpty()) {
                        Text("Improvements:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                        rep.improvements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (rep.recommendedTopics.isNotEmpty()) {
                        Text("Recommended Topics:", style = MaterialTheme.typography.titleSmall, color = IndigoPrimary)
                        rep.recommendedTopics.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedReport = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun StatCountPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
