package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.model.CurriculumData
import com.example.data.model.ExplanationLanguage
import com.example.data.model.GrammarTopic
import com.example.data.model.LessonItem
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SavedVocabItem
import com.example.data.model.UserProfile
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpeakUpCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnScreen(
    profile: UserProfile,
    savedVocab: List<SavedVocabItem>,
    busyAction: Boolean,
    onCompleteLesson: (LessonItem) -> Unit,
    onCompleteGrammarQuiz: (String, Int, Int) -> Unit,
    onSaveVocab: (SavedVocabItem) -> Unit,
    onToggleFavoriteVocab: (SavedVocabItem) -> Unit,
    onReviewVocab: (SavedVocabItem, Boolean) -> Unit,
    onGenerateAiVocab: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Path, 1 = Vocab, 2 = Grammar
    val segments = listOf("Levels", "Vocabulary", "Grammar")

    var activeLesson by remember { mutableStateOf<LessonItem?>(null) }
    var activeGrammarTopic by remember { mutableStateOf<GrammarTopic?>(null) }
    var showRevisionFlashcard by remember { mutableStateOf(false) }

    val showMalayalam = profile.languageEnum() == ExplanationLanguage.MALAYALAM

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            SectionHeader(
                title = "Learn English",
                subtitle = "5 progressive levels, vocabulary builder & grammar lab"
            )
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                segments.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedSegment == idx,
                        onClick = { selectedSegment = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = segments.size),
                        modifier = Modifier.testTag("learn_tab_$idx")
                    ) {
                        Text(label)
                    }
                }
            }
        }

        when (selectedSegment) {
            0 -> LearningJourneyList(
                profile = profile,
                onOpenLesson = { activeLesson = it }
            )

            1 -> VocabularyBuilderList(
                savedVocab = savedVocab,
                busyAction = busyAction,
                onSaveVocab = onSaveVocab,
                onToggleFavorite = onToggleFavoriteVocab,
                onGenerateAiVocab = onGenerateAiVocab,
                onOpenRevision = { showRevisionFlashcard = true },
                onSpeakText = onSpeakText
            )

            2 -> GrammarLabList(
                showMalayalam = showMalayalam,
                onOpenTopic = { activeGrammarTopic = it }
            )
        }
    }

    // Lesson Detail + Quiz Dialog
    activeLesson?.let { lesson ->
        LessonDetailDialog(
            lesson = lesson,
            showMalayalam = showMalayalam,
            alreadyDone = profile.completedLessonIds.contains(lesson.id),
            onSpeakText = onSpeakText,
            onFinish = {
                onCompleteLesson(lesson)
                activeLesson = null
            },
            onDismiss = { activeLesson = null }
        )
    }

    // Grammar Topic Detail + Quiz Dialog
    activeGrammarTopic?.let { topic ->
        GrammarTopicDialog(
            topic = topic,
            showMalayalam = showMalayalam,
            onFinishQuiz = { correct, total ->
                onCompleteGrammarQuiz(topic.title, correct, total)
                activeGrammarTopic = null
            },
            onDismiss = { activeGrammarTopic = null }
        )
    }

    // Spaced Repetition Flashcard Revision Dialog
    if (showRevisionFlashcard && savedVocab.isNotEmpty()) {
        VocabRevisionDialog(
            words = savedVocab,
            onSpeakText = onSpeakText,
            onAnswer = onReviewVocab,
            onDismiss = { showRevisionFlashcard = false }
        )
    }
}

@Composable
private fun LearningJourneyList(
    profile: UserProfile,
    onOpenLesson: (LessonItem) -> Unit
) {
    val userLevelNum = profile.proficiencyEnum().levelNumber
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ProficiencyLevel.entries.forEach { level ->
            val levelLessons = CurriculumData.lessons.filter { it.level == level }
            val unlocked = level.levelNumber <= userLevelNum || profile.xp >= level.minXp || level.levelNumber == 1
            val completedInLevel = levelLessons.count { profile.completedLessonIds.contains(it.id) }

            item(key = "header_${level.name}") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (unlocked) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (unlocked) {
                                Text(
                                    text = "${level.levelNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Level ${level.levelNumber}: ${level.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (unlocked) "$completedInLevel/${levelLessons.size} lessons done"
                                else "Reach ${level.minXp} XP to unlock",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(levelLessons, key = { it.id }) { lesson ->
                val done = profile.completedLessonIds.contains(lesson.id)
                SpeakUpCard(
                    onClick = if (unlocked) ({ onOpenLesson(lesson) }) else null,
                    containerColor = if (unlocked) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.testTag("lesson_card_${lesson.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        done -> EmeraldAccent.copy(alpha = 0.16f)
                                        unlocked -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when {
                                    done -> Icons.Rounded.CheckCircle
                                    unlocked -> Icons.Rounded.PlayArrow
                                    else -> Icons.Rounded.Lock
                                },
                                contentDescription = lesson.title,
                                tint = when {
                                    done -> EmeraldAccent
                                    unlocked -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                lesson.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${lesson.durationMinutes} min • +${lesson.xpReward} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) EmeraldAccent else AmberGold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabularyBuilderList(
    savedVocab: List<SavedVocabItem>,
    busyAction: Boolean,
    onSaveVocab: (SavedVocabItem) -> Unit,
    onToggleFavorite: (SavedVocabItem) -> Unit,
    onGenerateAiVocab: () -> Unit,
    onOpenRevision: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    val savedWordMap = remember(savedVocab) { savedVocab.associateBy { it.word.lowercase() } }
    val mergedWords = remember(savedVocab) {
        val extras = CurriculumData.starterVocabulary.filter { starter ->
            savedVocab.none { it.word.equals(starter.word, ignoreCase = true) }
        }
        savedVocab + extras
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = if (busyAction) "Generating..." else "AI New Word",
                    icon = Icons.Rounded.AutoAwesome,
                    loading = busyAction,
                    testTag = "generate_ai_vocab_button",
                    modifier = Modifier.weight(1f),
                    onClick = onGenerateAiVocab
                )
                SecondaryButton(
                    text = "Revise (${savedVocab.size})",
                    enabled = savedVocab.isNotEmpty(),
                    testTag = "revise_vocab_button",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenRevision
                )
            }
        }

        items(mergedWords, key = { it.word }) { item ->
            val savedDoc = savedWordMap[item.word.lowercase()]
            val isSaved = savedDoc != null
            SpeakUpCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.word,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (item.malayalamMeaning.isNotBlank()) {
                            Text(
                                text = item.malayalamMeaning,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = { onSpeakText("${item.word}. ${item.exampleSentence}") }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Pronounce ${item.word}"
                        )
                    }
                    if (isSaved && savedDoc != null) {
                        IconButton(onClick = { onToggleFavorite(savedDoc) }) {
                            Icon(
                                if (savedDoc.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = if (savedDoc.favorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        IconButton(onClick = { onSaveVocab(item) }) {
                            Icon(
                                Icons.Rounded.BookmarkBorder,
                                contentDescription = "Save word to deck"
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(item.meaning, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "\"${item.exampleSentence}\"",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (item.synonyms.isNotEmpty() || item.antonyms.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.synonyms.forEach { syn ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldAccent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "Syn: $syn",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        item.antonyms.forEach { ant ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    "Ant: $ant",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                if (isSaved && savedDoc != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Mastery ${savedDoc.masteryLevel}/5 • Next review: ${savedDoc.nextReviewDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarLabList(
    showMalayalam: Boolean,
    onOpenTopic: (GrammarTopic) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(CurriculumData.grammarTopics, key = { it.id }) { topic ->
            SpeakUpCard(
                onClick = { onOpenTopic(topic) },
                modifier = Modifier.testTag("grammar_topic_${topic.id}")
            ) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    topic.summaryEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showMalayalam) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        topic.summaryMl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap to study examples & take quiz →",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LessonDetailDialog(
    lesson: LessonItem,
    showMalayalam: Boolean,
    alreadyDone: Boolean,
    onSpeakText: (String) -> Unit,
    onFinish: () -> Unit,
    onDismiss: () -> Unit
) {
    val selectedAnswers = remember(lesson.id) { mutableStateMapOf<Int, Int>() }
    var checked by remember(lesson.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lesson.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Key Takeaways", style = MaterialTheme.typography.titleSmall)
                lesson.keyPoints.forEach { pt ->
                    Text("• $pt", style = MaterialTheme.typography.bodySmall)
                }

                Text("Examples", style = MaterialTheme.typography.titleSmall)
                lesson.examples.forEach { (en, ml) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(en, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                if (showMalayalam) {
                                    Text(ml, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = { onSpeakText(en) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen")
                            }
                        }
                    }
                }

                Text("Quick Quiz", style = MaterialTheme.typography.titleSmall)
                lesson.quiz.forEachIndexed { qIdx, q ->
                    Text("${qIdx + 1}. ${q.prompt}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    q.options.forEachIndexed { oIdx, opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedAnswers[qIdx] = oIdx }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = selectedAnswers[qIdx] == oIdx,
                                onClick = { selectedAnswers[qIdx] = oIdx }
                            )
                            Text(opt, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (checked) {
                        val isCorrect = selectedAnswers[qIdx] == q.correctIndex
                        Text(
                            text = if (isCorrect) "Correct! ${q.explanationEn}" else "Correct answer: ${q.options[q.correctIndex]}. ${q.explanationEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCorrect) EmeraldAccent else MaterialTheme.colorScheme.error
                        )
                        if (showMalayalam) {
                            Text(q.explanationMl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!checked) {
                PrimaryButton(
                    text = "Check Quiz",
                    testTag = "check_lesson_quiz_button",
                    onClick = { checked = true }
                )
            } else {
                PrimaryButton(
                    text = if (alreadyDone) "Practice Complete (+10 XP)" else "Complete Lesson (+${lesson.xpReward} XP)",
                    testTag = "complete_lesson_button",
                    onClick = onFinish
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun GrammarTopicDialog(
    topic: GrammarTopic,
    showMalayalam: Boolean,
    onFinishQuiz: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val selected = remember(topic.id) { mutableStateMapOf<Int, Int>() }
    var checked by remember(topic.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(topic.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(topic.summaryEn, style = MaterialTheme.typography.bodyMedium)
                if (showMalayalam) {
                    Text(topic.summaryMl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Text("Common Mistake → Correction", style = MaterialTheme.typography.titleSmall)
                topic.examples.forEach { (wrong, right) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("✗ $wrong", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            Text("✓ $right", style = MaterialTheme.typography.bodySmall, color = EmeraldAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                topic.quiz.forEachIndexed { qIdx, q ->
                    Text("Practice: ${q.prompt}", style = MaterialTheme.typography.titleSmall)
                    q.options.forEachIndexed { oIdx, opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected[qIdx] = oIdx }
                        ) {
                            RadioButton(selected = selected[qIdx] == oIdx, onClick = { selected[qIdx] = oIdx })
                            Text(opt, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (checked) {
                        val ok = selected[qIdx] == q.correctIndex
                        Text(
                            text = if (ok) "Correct! ${q.explanationEn}" else "Answer: ${q.options[q.correctIndex]}. ${q.explanationEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ok) EmeraldAccent else MaterialTheme.colorScheme.error
                        )
                        if (showMalayalam) {
                            Text(q.explanationMl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!checked) {
                PrimaryButton(text = "Check Answer", onClick = { checked = true })
            } else {
                val score = topic.quiz.indices.count { selected[it] == topic.quiz[it].correctIndex }
                PrimaryButton(
                    text = "Claim XP",
                    onClick = { onFinishQuiz(score, topic.quiz.size) }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun VocabRevisionDialog(
    words: List<SavedVocabItem>,
    onSpeakText: (String) -> Unit,
    onAnswer: (SavedVocabItem, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val current = words[index % words.size]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Spaced Repetition (${(index % words.size) + 1}/${words.size})") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(current.word, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = { onSpeakText(current.word) }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen")
                }
                if (revealed) {
                    Text(current.meaning, style = MaterialTheme.typography.bodyMedium)
                    if (current.malayalamMeaning.isNotBlank()) {
                        Text(current.malayalamMeaning, style = MaterialTheme.typography.bodySmall, color = EmeraldAccent)
                    }
                    Text("\"${current.exampleSentence}\"", style = MaterialTheme.typography.bodySmall)
                } else {
                    SecondaryButton(text = "Reveal Meaning", onClick = { revealed = true })
                }
            }
        },
        confirmButton = {
            if (revealed) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        onAnswer(current, false)
                        revealed = false
                        index++
                    }) { Text("Need Practice") }
                    TextButton(onClick = {
                        onAnswer(current, true)
                        revealed = false
                        index++
                    }) { Text("I Knew It!") }
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    )
}
