package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PreferencesStore
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.AiAssistantRepository
import com.example.data.GoalTrackRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.components.SectionCard
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VisionBoardScreen
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoalTrackTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppDestination(val icon: ImageVector, val testTag: String) {
    DASHBOARD(Icons.Filled.Dashboard, "nav_dashboard"),
    GOALS(Icons.Filled.Flag, "nav_goals"),
    PLANNER(Icons.Filled.TaskAlt, "nav_planner"),
    HABITS(Icons.Filled.Repeat, "nav_habits"),
    CALENDAR(Icons.Filled.CalendarMonth, "nav_calendar"),
    ANALYTICS(Icons.Filled.Analytics, "nav_analytics"),
    AI_ASSISTANT(Icons.Filled.AutoAwesome, "nav_ai"),
    ACHIEVEMENTS(Icons.Filled.EmojiEvents, "nav_achievements"),
    VISION_BOARD(Icons.Filled.PhotoLibrary, "nav_vision"),
    JOURNAL(Icons.Filled.AutoStories, "nav_journal"),
    SETTINGS(Icons.Filled.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefs = remember { PreferencesStore(context.applicationContext) }
            val prefLangCode by prefs.language.collectAsStateWithLifecycle(initialValue = "en")
            val prefTheme by prefs.themeMode.collectAsStateWithLifecycle(initialValue = "system")
            val scope = rememberCoroutineScope()

            var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val localLang = AppLanguage.fromCode(prefLangCode)
            CompositionLocalProvider(
                LocalAppLanguage provides localLang,
                LocalAppStrings provides stringsFor(localLang),
            ) {
                GoalTrackTheme(themeMode = prefTheme) {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            selectedLanguage = localLang,
                            onLanguageChange = { lang ->
                                scope.launch { prefs.setLanguage(lang.code) }
                            },
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                        )
                    } else {
                        // Key by uid so switching accounts disposes old listeners & state cleanly
                        key(user.uid) {
                            GoalTrackAuthenticatedRoot(
                                user = user,
                                prefs = prefs,
                                fallbackLang = localLang,
                                fallbackTheme = prefTheme,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalTrackAuthenticatedRoot(
    user: FirebaseUser,
    prefs: PreferencesStore,
    fallbackLang: AppLanguage,
    fallbackTheme: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(
                    repository = GoalTrackRepository(db),
                    aiRepository = AiAssistantRepository(),
                    preferencesStore = prefs,
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName.orEmpty(),
                    initialEmail = user.email.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString().orEmpty(),
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val journalState by viewModel.journalState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val achievementsState by viewModel.achievementsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val aiMessagesState by viewModel.aiMessagesState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val profile = (profileState as? UiState.Success)?.data
    val activeLang = AppLanguage.fromCode(profile?.language ?: fallbackLang.code)
    val activeTheme = profile?.themeMode ?: fallbackTheme

    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val habits = (habitsState as? UiState.Success)?.data.orEmpty()
    val journal = (journalState as? UiState.Success)?.data.orEmpty()
    val vision = (visionState as? UiState.Success)?.data.orEmpty()
    val achievements = (achievementsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val aiMessages = (aiMessagesState as? UiState.Success)?.data.orEmpty()

    var currentDest by remember { mutableStateOf(AppDestination.DASHBOARD) }
    var openGoalCreate by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showNotifSheet by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalAppLanguage provides activeLang,
        LocalAppStrings provides stringsFor(activeLang),
    ) {
        val s = LocalAppStrings.current
        GoalTrackTheme(themeMode = activeTheme) {
            if (profileState is UiState.Loading) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                return@GoalTrackTheme
            }

            if (profile != null && !profile.onboardingDone) {
                OnboardingScreen(
                    initialName = profile.fullName.ifBlank { user.displayName.orEmpty() },
                    initialPhotoUrl = profile.photoUrl.ifBlank { user.photoUrl?.toString().orEmpty() },
                    selectedLanguage = activeLang,
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onComplete = { name, photo, lang, tz, priorities, shortG, longG, mins, style ->
                        viewModel.completeOnboarding(name, photo, lang, tz, priorities, shortG, longG, mins, style)
                    },
                )
                return@GoalTrackTheme
            }

            if (currentDest != AppDestination.DASHBOARD) {
                BackHandler { currentDest = AppDestination.DASHBOARD }
            }

            val labelFor: (AppDestination) -> String = { dest ->
                when (dest) {
                    AppDestination.DASHBOARD -> s.navDashboard
                    AppDestination.GOALS -> s.navGoals
                    AppDestination.PLANNER -> s.navPlanner
                    AppDestination.HABITS -> s.navHabits
                    AppDestination.CALENDAR -> s.navCalendar
                    AppDestination.ANALYTICS -> s.navAnalytics
                    AppDestination.AI_ASSISTANT -> s.navAiAssistant
                    AppDestination.ACHIEVEMENTS -> s.navAchievements
                    AppDestination.VISION_BOARD -> s.navVisionBoard
                    AppDestination.JOURNAL -> s.navJournal
                    AppDestination.SETTINGS -> s.navSettings
                }
            }

            val primaryTabs = listOf(
                AppDestination.DASHBOARD,
                AppDestination.GOALS,
                AppDestination.PLANNER,
                AppDestination.AI_ASSISTANT,
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 700.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWide) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp),
                        ) {
                            AppDestination.entries.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDest = dest },
                                    icon = { Icon(dest.icon, contentDescription = labelFor(dest)) },
                                    label = { Text(labelFor(dest), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                        VerticalDivider()
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!isWide) {
                                NavigationBar(
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                ) {
                                    primaryTabs.forEach { dest ->
                                        NavigationBarItem(
                                            selected = currentDest == dest,
                                            onClick = { currentDest = dest },
                                            icon = { Icon(dest.icon, contentDescription = labelFor(dest)) },
                                            label = { Text(labelFor(dest), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.testTag(dest.testTag),
                                        )
                                    }
                                    NavigationBarItem(
                                        selected = currentDest !in primaryTabs,
                                        onClick = { showMoreSheet = true },
                                        icon = { Icon(Icons.Filled.GridView, contentDescription = s.navMore) },
                                        label = { Text(s.navMore, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_more"),
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = if (isWide) 920.dp else 640.dp),
                            ) {
                                when (currentDest) {
                                    AppDestination.DASHBOARD -> DashboardScreen(
                                        profile = profile,
                                        goals = goals,
                                        categories = categories,
                                        tasks = tasks,
                                        habits = habits,
                                        notifications = notifications,
                                        onQuickAddGoal = {
                                            openGoalCreate = true
                                            currentDest = AppDestination.GOALS
                                        },
                                        onOpenNotifications = { showNotifSheet = true },
                                        onOpenGoals = { currentDest = AppDestination.GOALS },
                                        onOpenPlanner = { currentDest = AppDestination.PLANNER },
                                        onOpenAi = { currentDest = AppDestination.AI_ASSISTANT },
                                        onToggleTask = { viewModel.toggleTaskDone(it) },
                                    )
                                    AppDestination.GOALS -> GoalsScreen(
                                        goals = goals,
                                        customCategories = categories,
                                        openCreateInitially = openGoalCreate,
                                        onCreateDialogConsumed = { openGoalCreate = false },
                                        onSaveGoal = { viewModel.saveGoal(it) },
                                        onDuplicateGoal = { viewModel.duplicateGoal(it) },
                                        onDeleteGoal = { viewModel.deleteGoal(it) },
                                        onShareGoal = { g, cb -> viewModel.shareGoal(g, cb) },
                                        onAddCategory = { n, c -> viewModel.addCustomCategory(n, c) },
                                    )
                                    AppDestination.PLANNER -> PlannerScreen(
                                        tasks = tasks,
                                        goals = goals,
                                        onSaveTask = { viewModel.saveTask(it) },
                                        onToggleTask = { viewModel.toggleTaskDone(it) },
                                        onDeleteTask = { viewModel.deleteTask(it) },
                                        onMoveOrder = { t, d, dayList -> viewModel.moveTaskOrder(t, d, dayList) },
                                        onRescheduleOpen = { from, msg -> viewModel.rescheduleOpenTasksToTomorrow(from, msg) },
                                        onCreateFinanceGoal = { viewModel.saveGoal(it) },
                                    )
                                    AppDestination.HABITS -> HabitsScreen(
                                        habits = habits,
                                        onSaveHabit = { viewModel.saveHabit(it) },
                                        onToggleToday = { h, d -> viewModel.toggleHabitDate(h, d) },
                                        onDeleteHabit = { viewModel.deleteHabit(it) },
                                    )
                                    AppDestination.CALENDAR -> CalendarScreen(
                                        goals = goals,
                                        tasks = tasks,
                                        habits = habits,
                                    )
                                    AppDestination.ANALYTICS -> AnalyticsScreen(
                                        goals = goals,
                                        categories = categories,
                                        tasks = tasks,
                                        habits = habits,
                                        onBuildCsv = { viewModel.buildCsvExport() },
                                        onBuildJson = { viewModel.buildJsonExport() },
                                    )
                                    AppDestination.AI_ASSISTANT -> AiAssistantScreen(
                                        messages = aiMessages,
                                        aiState = aiState,
                                        onSendPrompt = { p, l -> viewModel.sendAiMessage(p, l) },
                                        onGeneratePlan = { idea, l -> viewModel.generateGoalRoadmap(idea, l) },
                                        onApplyPlan = { plan, msg -> viewModel.applyGeneratedPlan(plan, msg) },
                                        onDismissPlan = { viewModel.dismissAiPlan() },
                                        onClearChat = { viewModel.clearAiChat() },
                                    )
                                    AppDestination.ACHIEVEMENTS -> AchievementsScreen(
                                        profile = profile,
                                        unlocked = achievements,
                                        isEligible = { viewModel.isAchievementEligible(it) },
                                        onClaim = { viewModel.claimAchievement(it) },
                                    )
                                    AppDestination.VISION_BOARD -> VisionBoardScreen(
                                        items = vision,
                                        onSaveItem = { viewModel.saveVisionItem(it) },
                                        onDeleteItem = { viewModel.deleteVisionItem(it) },
                                    )
                                    AppDestination.JOURNAL -> JournalScreen(
                                        entries = journal,
                                        onSaveEntry = { viewModel.saveJournalEntry(it) },
                                        onDeleteEntry = { viewModel.deleteJournalEntry(it) },
                                    )
                                    AppDestination.SETTINGS -> SettingsScreen(
                                        profile = profile,
                                        selectedLanguage = activeLang,
                                        themeMode = activeTheme,
                                        onLanguageChange = { viewModel.setLanguage(it) },
                                        onThemeChange = { viewModel.setThemeMode(it) },
                                        onSaveProfile = { n, tz, p, notif, hr, da, msg ->
                                            viewModel.updateProfile(n, tz, p, notif, hr, da, msg)
                                        },
                                        onBuildCsv = { viewModel.buildCsvExport() },
                                        onBuildJson = { viewModel.buildJsonExport() },
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        },
                                        onResetData = { viewModel.resetAllData() },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // "More" drawer sheet giving access to ALL 11 sections cleanly on mobile
            if (showMoreSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showMoreSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(s.appName, style = MaterialTheme.typography.headlineSmall)
                        val secondary = AppDestination.entries.filter { it !in primaryTabs }
                        secondary.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { dest ->
                                    val selected = currentDest == dest
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                currentDest = dest
                                                showMoreSheet = false
                                            }
                                            .testTag(dest.testTag),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                dest.icon,
                                                contentDescription = labelFor(dest),
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                labelFor(dest),
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }

            // Notifications Inbox Sheet
            if (showNotifSheet) {
                ModalBottomSheet(onDismissRequest = { showNotifSheet = false }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.notifications, style = MaterialTheme.typography.headlineSmall)
                            if (notifications.any { !it.read }) {
                                TextButton(onClick = { viewModel.markAllNotificationsRead(notifications) }) {
                                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.markAllRead)
                                }
                            }
                        }
                        if (notifications.isEmpty()) {
                            Text(s.noNotifications, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            notifications.forEach { n ->
                                SectionCard(
                                    modifier = Modifier.clickable { viewModel.markNotificationRead(n.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = if (n.read) MaterialTheme.colorScheme.onSurfaceVariant else EmeraldSuccess,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold))
                                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
