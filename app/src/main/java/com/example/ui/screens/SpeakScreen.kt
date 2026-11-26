package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ConversationMessage
import com.example.data.model.CorrectionMode
import com.example.data.model.CurriculumData
import com.example.data.model.GrammarCorrectionResult
import com.example.data.model.GrammarMistakeRecord
import com.example.data.model.SpeakingConversation
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpeakUpCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoPrimary
import com.example.utils.VoiceController
import com.example.viewmodel.SpeakingViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakScreen(
    profile: UserProfile,
    conversations: List<SpeakingConversation>,
    mistakes: List<GrammarMistakeRecord>,
    speakingViewModel: SpeakingViewModel,
    voiceController: VoiceController,
    onMarkMistakePracticed: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = AI Partner, 1 = Grammar Check, 2 = History & Mistakes
    val tabs = listOf("AI Partner", "Grammar", "History")

    val selectedScenario by speakingViewModel.selectedScenario.collectAsStateWithLifecycle()
    val selectedMode by speakingViewModel.selectedMode.collectAsStateWithLifecycle()
    val correctionMode by speakingViewModel.correctionMode.collectAsStateWithLifecycle()
    val includeMalayalam by speakingViewModel.includeMalayalam.collectAsStateWithLifecycle()
    val activeConvId by speakingViewModel.activeConversationId.collectAsStateWithLifecycle()
    val messagesState by speakingViewModel.activeMessages.collectAsStateWithLifecycle()
    val isSending by speakingViewModel.isSending.collectAsStateWithLifecycle()
    val latestCorrection by speakingViewModel.latestCorrection.collectAsStateWithLifecycle()
    val reviewMistakes by speakingViewModel.reviewMistakes.collectAsStateWithLifecycle()
    val showReviewSummary by speakingViewModel.showReviewSummary.collectAsStateWithLifecycle()
    val aiError by speakingViewModel.errorMessage.collectAsStateWithLifecycle()

    val isListening by voiceController.listening.collectAsStateWithLifecycle()
    val partialText by voiceController.partialText.collectAsStateWithLifecycle()
    val voiceError by voiceController.voiceError.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var ttsAutoSpeak by remember { mutableStateOf(true) }
    var pendingVoiceAction by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingVoiceAction?.let { cb -> voiceController.startListening(cb) }
        }
        pendingVoiceAction = null
    }

    fun triggerVoiceCapture(onResult: (String) -> Unit) {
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
            pendingVoiceAction = onResult
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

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
                    Text("AI Speaking Studio", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Grammar & fluency coaching (text/voice)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = includeMalayalam,
                    onClick = { speakingViewModel.setIncludeMalayalam(!includeMalayalam) },
                    label = { Text(if (includeMalayalam) "മലയാളം ON" else "EN Only") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("speak_malayalam_toggle")
                )
            }
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("speak_subtab_$idx")
                    ) { Text(label) }
                }
            }
        }

        if (aiError != null) {
            ErrorBanner(
                message = aiError!!,
                onDismiss = { speakingViewModel.clearError() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (voiceError != null) {
            ErrorBanner(
                message = voiceError!!,
                onDismiss = { voiceController.clearError() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        when (subTab) {
            0 -> {
                // AI CONVERSATION PARTNER + INSTANT CORRECTION
                val messages = (messagesState as? UiState.Success)?.data.orEmpty()
                Column(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Scenario & Correction Mode Bar
                        item {
                            SpeakUpCard(contentPadding = PaddingValues(12.dp)) {
                                Text("Scenario", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(CurriculumData.speakingScenarios) { sc ->
                                        FilterChip(
                                            selected = selectedScenario == sc,
                                            onClick = { speakingViewModel.selectScenario(sc) },
                                            label = { Text(sc) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Correction Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CorrectionMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = correctionMode == mode,
                                            onClick = { speakingViewModel.selectCorrectionMode(mode) },
                                            label = { Text(mode.label, maxLines = 1) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SecondaryButton(
                                        text = "New Session",
                                        icon = Icons.Rounded.AddComment,
                                        testTag = "new_conversation_button",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            speakingViewModel.startNewConversation(profile.proficiencyEnum()) { greet ->
                                                if (ttsAutoSpeak) voiceController.speak(greet)
                                            }
                                        }
                                    )
                                    if (correctionMode == CorrectionMode.CONVERSATION_REVIEW && reviewMistakes.isNotEmpty()) {
                                        PrimaryButton(
                                            text = "Review (${reviewMistakes.size})",
                                            modifier = Modifier.weight(1f),
                                            onClick = { speakingViewModel.openConversationReview() }
                                        )
                                    }
                                }
                            }
                        }

                        // Instant Grammar Correction Card (if active)
                        latestCorrection?.let { corr ->
                            item(key = "latest_correction") {
                                GrammarCorrectionCard(
                                    correction = corr,
                                    showMalayalam = includeMalayalam,
                                    onListen = { voiceController.speak(corr.correctSentence) },
                                    onRepeatPractice = {
                                        inputText = corr.correctSentence
                                        voiceController.speak(corr.correctSentence)
                                    }
                                )
                            }
                        }

                        if (messages.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "Ready to Speak in English?",
                                    subtitle = "Tap the mic or type a sentence below. Example: \"I am go to college yesterday.\" SpeakUp corrects grammar with English & Malayalam tips!"
                                )
                            }
                        } else {
                            items(messages, key = { it.id.ifBlank { it.text.hashCode().toString() } }) { msg ->
                                ChatBubbleItem(
                                    message = msg,
                                    showMalayalam = includeMalayalam,
                                    showInlineCorrection = correctionMode != CorrectionMode.CONVERSATION_REVIEW,
                                    onSpeak = { voiceController.speak(msg.text) }
                                )
                            }
                        }

                        if (isSending) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "AI Coach is checking grammar & replying...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Voice + Text Composer
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (isListening || partialText.isNotBlank()) {
                                Text(
                                    text = if (partialText.isNotBlank()) "Listening: \"$partialText\"" else "Listening... finish your sentence naturally",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        triggerVoiceCapture { spoken ->
                                            if (correctionMode == CorrectionMode.INSTANT) {
                                                speakingViewModel.sendUtterance(spoken, profile.proficiencyEnum()) { reply ->
                                                    if (ttsAutoSpeak) voiceController.speak(reply)
                                                }
                                            } else {
                                                inputText = spoken
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isListening) CoralError else IndigoPrimary)
                                        .testTag("speak_mic_button")
                                ) {
                                    Icon(
                                        if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = if (isListening) "Stop listening" else "Start voice input",
                                        tint = Color.White
                                    )
                                }

                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it.take(500) },
                                    placeholder = { Text("Speak or type an English sentence...") },
                                    maxLines = 3,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("speak_message_input")
                                )

                                IconButton(
                                    enabled = inputText.isNotBlank() && !isSending,
                                    onClick = {
                                        val msg = inputText.trim()
                                        inputText = ""
                                        speakingViewModel.sendUtterance(msg, profile.proficiencyEnum()) { reply ->
                                            if (ttsAutoSpeak) voiceController.speak(reply)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .testTag("speak_send_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send sentence",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = "Note: Feedback focuses on grammar, tense & phrasing clarity (speech transcript alone does not score acoustic accent).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }

            1 -> {
                // DEDICATED INSTANT GRAMMAR CORRECTION LAB
                var sentenceToCheck by remember { mutableStateOf("") }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SpeakUpCard {
                            Text("Instant Grammar Corrector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Speak or type any English sentence to get instant correction, English + Malayalam explanations, and a more natural phrasing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = sentenceToCheck,
                                onValueChange = { sentenceToCheck = it.take(500) },
                                label = { Text("e.g. I am go to college yesterday.") },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("grammar_check_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryButton(
                                    text = if (isListening) "Listening..." else "Speak",
                                    icon = Icons.Rounded.Mic,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        triggerVoiceCapture { spoken ->
                                            sentenceToCheck = spoken
                                            speakingViewModel.runStandaloneGrammarCheck(spoken, profile.proficiencyEnum())
                                        }
                                    }
                                )
                                PrimaryButton(
                                    text = "Check Now",
                                    icon = Icons.Rounded.Spellcheck,
                                    loading = isSending,
                                    enabled = sentenceToCheck.isNotBlank(),
                                    testTag = "grammar_check_submit",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        speakingViewModel.runStandaloneGrammarCheck(sentenceToCheck, profile.proficiencyEnum())
                                    }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "I am go to college yesterday.",
                                    "She didn't went to office.",
                                    "Myself Arjun from Kerala."
                                ).forEach { sample ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { sentenceToCheck = sample },
                                        label = { Text(sample, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }

                    latestCorrection?.let { corr ->
                        item {
                            GrammarCorrectionCard(
                                correction = corr,
                                showMalayalam = includeMalayalam,
                                onListen = { voiceController.speak(corr.correctSentence) },
                                onRepeatPractice = {
                                    sentenceToCheck = corr.correctSentence
                                    voiceController.speak(corr.correctSentence)
                                }
                            )
                        }
                    }
                }
            }

            2 -> {
                // CONVERSATION HISTORY & RECURRING GRAMMAR MISTAKES
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Recurring Grammar Mistakes",
                            subtitle = "${mistakes.size} tracked for repeat practice"
                        )
                    }
                    if (mistakes.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.CheckCircle,
                                title = "No mistakes logged yet",
                                subtitle = "As you practice speaking, any grammar corrections are saved here so you can repeat and master them."
                            )
                        }
                    } else {
                        items(mistakes.take(10), key = { it.id }) { m ->
                            SpeakUpCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            m.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (m.practiced) {
                                        Text("Practiced ✓", style = MaterialTheme.typography.labelSmall, color = EmeraldAccent)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("✗ ${m.originalSentence}", style = MaterialTheme.typography.bodySmall, color = CoralError)
                                Text("✓ ${m.correctedSentence}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = EmeraldAccent)
                                if (includeMalayalam && m.explanationMl.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("മലയാളം: ${m.explanationMl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { voiceController.speak(m.correctedSentence) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Listen")
                                    }
                                    if (!m.practiced) {
                                        TextButton(onClick = { onMarkMistakePracticed(m.id) }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("I Repeated It (+10 XP)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        SectionHeader(
                            title = "Conversation History",
                            subtitle = "${conversations.size} saved sessions"
                        )
                    }
                    if (conversations.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.History,
                                title = "No past conversations",
                                subtitle = "Start an AI conversation in the AI Partner tab to save your speaking history."
                            )
                        }
                    } else {
                        items(conversations, key = { it.id }) { conv ->
                            SpeakUpCard(
                                onClick = {
                                    speakingViewModel.resumeConversation(
                                        conv.id,
                                        conv.scenario,
                                        conv.mode,
                                        CorrectionMode.fromRaw(conv.correctionMode)
                                    )
                                    subTab = 0
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(conv.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            conv.lastMessagePreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                        Text(
                                            "${conv.messageCount} messages • ${conv.mistakeCount} corrections",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { speakingViewModel.deleteConversation(conv.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete conversation",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReviewSummary) {
        AlertDialog(
            onDismissRequest = { speakingViewModel.closeConversationReview() },
            title = { Text("Conversation Grammar Review") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(reviewMistakes) { item ->
                        GrammarCorrectionCard(
                            correction = item,
                            showMalayalam = includeMalayalam,
                            onListen = { voiceController.speak(item.correctSentence) },
                            onRepeatPractice = { voiceController.speak(item.betterSentence) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { speakingViewModel.closeConversationReview() }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun GrammarCorrectionCard(
    correction: GrammarCorrectionResult,
    showMalayalam: Boolean,
    onListen: () -> Unit,
    onRepeatPractice: () -> Unit
) {
    SpeakUpCard(
        containerColor = if (correction.hasMistake) MaterialTheme.colorScheme.surface
        else EmeraldAccent.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (correction.hasMistake) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (correction.hasMistake) IndigoPrimary else EmeraldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (correction.hasMistake) "Grammar Tip • ${correction.mistakeCategory}" else "Perfect Grammar!",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (correction.hasMistake) IndigoPrimary else EmeraldAccent
                )
            }
            IconButton(onClick = onListen) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen to corrected sentence")
            }
        }
        Spacer(Modifier.height(6.dp))
        if (correction.hasMistake) {
            Text(
                text = "You said: \"${correction.incorrectSentence}\"",
                style = MaterialTheme.typography.bodySmall,
                color = CoralError
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Correct: \"${correction.correctSentence}\"",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = EmeraldAccent
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(correction.explanationEn, style = MaterialTheme.typography.bodySmall)
        if (showMalayalam && correction.explanationMl.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "മലയാളം: ${correction.explanationMl}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        if (correction.betterSentence.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "More natural: \"${correction.betterSentence}\"",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = correction.encouragement,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRepeatPractice) {
                Text("Repeat Now")
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ConversationMessage,
    showMalayalam: Boolean,
    showInlineCorrection: Boolean,
    onSpeak: () -> Unit
) {
    val isUser = message.sender == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (!isUser) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onSpeak)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Listen to AI reply",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Listen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (isUser && showInlineCorrection && message.hasMistake && !message.correctedSentence.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.2f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "✓ ${message.correctedSentence}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFA7F3D0)
                            )
                            if (showMalayalam && !message.explanationMl.isNullOrBlank()) {
                                Text(
                                    text = message.explanationMl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
