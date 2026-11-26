package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.SpeakUpAiService
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.model.UserProfile
import com.example.data.repository.SpeakUpRepository
import com.example.ui.components.ErrorBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InterviewScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpeakScreen
import com.example.ui.theme.SpeakUpTheme
import com.example.ui.theme.ThemePreferenceStore
import com.example.utils.VoiceController
import com.example.viewmodel.InterviewViewModel
import com.example.viewmodel.SpeakUpViewModel
import com.example.viewmodel.SpeakingViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE UI / ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val systemDark = isSystemInDarkTheme()
            val storedDark by ThemePreferenceStore.observeDarkMode(context)
                .collectAsStateWithLifecycle(initialValue = null)
            val isDark = storedDark ?: systemDark
            val scope = rememberCoroutineScope()

            SpeakUpTheme(darkTheme = isDark) {
                SpeakUpAppRoot(
                    darkThemeEnabled = isDark,
                    onToggleDarkTheme = { enabled ->
                        scope.launch { ThemePreferenceStore.setDarkMode(context, enabled) }
                    }
                )
            }
        }
    }
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val mainTabs = listOf(
    NavTab("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab("Learn", Icons.Filled.School, Icons.Outlined.School, "nav_learn"),
    NavTab("Speak", Icons.Filled.Mic, Icons.Outlined.MicNone, "nav_speak"),
    NavTab("Interview", Icons.Filled.Work, Icons.Outlined.WorkOutline, "nav_interview"),
    NavTab("Profile", Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

@Composable
private fun SpeakUpAppRoot(
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow reacts automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedSpeakUpShell(
                currentUserId = user.uid,
                darkThemeEnabled = darkThemeEnabled,
                onToggleDarkTheme = onToggleDarkTheme
            )
        }
    }
}

@Composable
private fun AuthenticatedSpeakUpShell(
    currentUserId: String,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val speakUpViewModel: SpeakUpViewModel = viewModel(
        key = "speakup_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SpeakUpViewModel(SpeakUpRepository(db), SpeakUpAiService(), currentUserId)
            }
        }
    )

    val speakingViewModel: SpeakingViewModel = viewModel(
        key = "speaking_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SpeakingViewModel(SpeakUpRepository(db), SpeakUpAiService(), currentUserId)
            }
        }
    )

    val interviewViewModel: InterviewViewModel = viewModel(
        key = "interview_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                InterviewViewModel(SpeakUpRepository(db), SpeakUpAiService())
            }
        }
    )

    val profileState by speakUpViewModel.profileState.collectAsStateWithLifecycle()
    val leaderboardState by speakUpViewModel.leaderboardState.collectAsStateWithLifecycle()
    val vocabState by speakUpViewModel.vocabState.collectAsStateWithLifecycle()
    val mistakesState by speakUpViewModel.mistakesState.collectAsStateWithLifecycle()
    val conversationsState by speakUpViewModel.conversationsState.collectAsStateWithLifecycle()
    val interviewsState by speakUpViewModel.interviewsState.collectAsStateWithLifecycle()
    val resumesState by speakUpViewModel.resumesState.collectAsStateWithLifecycle()
    val prepPlansState by speakUpViewModel.prepPlansState.collectAsStateWithLifecycle()
    val statusBanner by speakUpViewModel.statusBanner.collectAsStateWithLifecycle()
    val busyAction by speakUpViewModel.busyAction.collectAsStateWithLifecycle()
    val challengeFeedback by speakUpViewModel.challengeFeedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            speakUpViewModel.clearBanner()
        }
    }

    when (val state = profileState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ErrorBanner(message = state.message, onDismiss = {})
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (!profile.onboardingCompleted) {
                OnboardingScreen(
                    initialProfile = profile,
                    busy = busyAction,
                    onComplete = { name, prof, lang, goal, role, mins ->
                        speakUpViewModel.completeOnboarding(name, prof, lang, goal, role, mins)
                    }
                )
            } else {
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }

                val vocab = (vocabState as? UiState.Success)?.data.orEmpty()
                val mistakes = (mistakesState as? UiState.Success)?.data.orEmpty()
                val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
                val interviews = (interviewsState as? UiState.Success)?.data.orEmpty()
                val resumes = (resumesState as? UiState.Success)?.data.orEmpty()
                val prepPlans = (prepPlansState as? UiState.Success)?.data.orEmpty()
                val leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty()

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    mainTabs.forEachIndexed { idx, tab ->
                                        val selected = selectedTab == idx
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { selectedTab = idx },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    mainTabs.forEachIndexed { idx, tab ->
                                        val selected = selectedTab == idx
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { selectedTab = idx },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                MainTabContent(
                                    selectedTab = selectedTab,
                                    profile = profile,
                                    vocab = vocab,
                                    mistakes = mistakes,
                                    conversations = conversations,
                                    interviews = interviews,
                                    resumes = resumes,
                                    prepPlans = prepPlans,
                                    leaderboard = leaderboard,
                                    busyAction = busyAction,
                                    challengeFeedback = challengeFeedback,
                                    darkThemeEnabled = darkThemeEnabled,
                                    onToggleDarkTheme = onToggleDarkTheme,
                                    onNavigateTab = { selectedTab = it },
                                    speakUpViewModel = speakUpViewModel,
                                    speakingViewModel = speakingViewModel,
                                    interviewViewModel = interviewViewModel,
                                    voiceController = voiceController,
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    selectedTab: Int,
    profile: UserProfile,
    vocab: List<com.example.data.model.SavedVocabItem>,
    mistakes: List<com.example.data.model.GrammarMistakeRecord>,
    conversations: List<com.example.data.model.SpeakingConversation>,
    interviews: List<com.example.data.model.InterviewReportRecord>,
    resumes: List<com.example.data.model.SavedResumeAnalysis>,
    prepPlans: List<com.example.data.model.SavedPrepPlan>,
    leaderboard: List<com.example.data.model.LeaderboardEntry>,
    busyAction: Boolean,
    challengeFeedback: com.example.data.model.GrammarCorrectionResult?,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onNavigateTab: (Int) -> Unit,
    speakUpViewModel: SpeakUpViewModel,
    speakingViewModel: SpeakingViewModel,
    interviewViewModel: InterviewViewModel,
    voiceController: VoiceController,
    onSignOut: () -> Unit
) {
    when (selectedTab) {
        0 -> HomeScreen(
            profile = profile,
            interviews = interviews,
            busyAction = busyAction,
            challengeFeedback = challengeFeedback,
            onNavigateTab = onNavigateTab,
            onSubmitChallenge = { ch, text -> speakUpViewModel.submitDailyChallenge(ch, text) },
            onDismissChallengeFeedback = { speakUpViewModel.clearChallengeFeedback() }
        )

        1 -> LearnScreen(
            profile = profile,
            savedVocab = vocab,
            busyAction = busyAction,
            onCompleteLesson = { speakUpViewModel.completeLesson(it) },
            onCompleteGrammarQuiz = { title, c, t -> speakUpViewModel.completeGrammarQuiz(title, c, t) },
            onSaveVocab = { speakUpViewModel.saveVocabItem(it) },
            onToggleFavoriteVocab = { speakUpViewModel.toggleFavoriteVocab(it) },
            onReviewVocab = { item, knew -> speakUpViewModel.reviewVocabMastery(item, knew) },
            onGenerateAiVocab = { speakUpViewModel.generateNewAiVocabularyWord() },
            onSpeakText = { voiceController.speak(it) }
        )

        2 -> SpeakScreen(
            profile = profile,
            conversations = conversations,
            mistakes = mistakes,
            speakingViewModel = speakingViewModel,
            voiceController = voiceController,
            onMarkMistakePracticed = { speakUpViewModel.markMistakePracticed(it) }
        )

        3 -> InterviewScreen(
            profile = profile,
            savedResumes = resumes,
            savedPrepPlans = prepPlans,
            interviewViewModel = interviewViewModel,
            voiceController = voiceController,
            onDeleteResume = { speakUpViewModel.deleteResume(it) },
            onTogglePrepTopic = { plan, topic -> speakUpViewModel.togglePrepPlanTopic(plan, topic) }
        )

        4 -> ProfileScreen(
            profile = profile,
            vocab = vocab,
            mistakes = mistakes,
            interviews = interviews,
            leaderboard = leaderboard,
            darkThemeEnabled = darkThemeEnabled,
            busyAction = busyAction,
            onToggleDarkTheme = onToggleDarkTheme,
            onSaveSettings = { name, prof, lang, goal, role, mins, cm, dailyR, streakR ->
                speakUpViewModel.updateSettings(name, prof, lang, goal, role, mins, cm, dailyR, streakR)
            },
            onSignOut = onSignOut
        )
    }
}
