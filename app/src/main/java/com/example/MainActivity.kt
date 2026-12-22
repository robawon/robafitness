package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.RobaAiService
import com.example.core.LocalSession
import com.example.core.ThemePreferences
import com.example.core.configureAppCheck
import com.example.core.onGoogleSignInClicked
import com.example.core.signOutUser
import com.example.data.LocalRobaStore
import com.example.data.RobaRepository
import com.example.data.UiState
import com.google.firebase.auth.FirebaseAuth
import com.example.ui.RobaViewModel
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GroceryPlannerScreen
import com.example.ui.screens.LocalFoodDiscoveryScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.RecoveryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.RobaFitnessTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Step 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val prefs = remember(applicationContext) { ThemePreferences(applicationContext) }
            val darkTheme by prefs.darkThemeEnabled.collectAsStateWithLifecycle(initialValue = true)
            val affordableMode by prefs.affordableModeEnabled.collectAsStateWithLifecycle(initialValue = true)
            val localSession by prefs.localSession.collectAsStateWithLifecycle(initialValue = LocalSession())
            val scope = rememberCoroutineScope()
            val ctx = LocalContext.current
            var cameraPrompted by rememberSaveable { mutableStateOf(false) }
            val cameraPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* App continues smoothly whether camera access is granted or denied */ }

            LaunchedEffect(Unit) {
                if (!cameraPrompted &&
                    ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    cameraPrompted = true
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }

            RobaFitnessTheme(darkTheme = darkTheme) {
                RobaAppRoot(
                    darkTheme = darkTheme,
                    affordableMode = affordableMode,
                    localSession = localSession,
                    onSaveLocalSession = { name, email -> scope.launch { prefs.saveLocalSession(name, email) } },
                    onClearLocalSession = { scope.launch { prefs.clearLocalSession() } },
                    onToggleDarkTheme = { enabled -> scope.launch { prefs.setDarkTheme(enabled) } },
                    onToggleAffordableMode = { enabled -> scope.launch { prefs.setAffordableMode(enabled) } }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
private fun RobaAppRoot(
    darkTheme: Boolean,
    affordableMode: Boolean,
    localSession: LocalSession,
    onSaveLocalSession: (String, String) -> Unit,
    onClearLocalSession: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleAffordableMode: (Boolean) -> Unit
) {
    val auth = remember { Firebase.auth }
    var currentUser by remember(auth) { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    val user = currentUser

    when {
        user != null -> {
            key("cloud_${user.uid}") {
                AuthenticatedRobaApp(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: "Athlete",
                    accountEmail = user.email.orEmpty(),
                    isCloudSynced = true,
                    darkTheme = darkTheme,
                    affordableMode = affordableMode,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onToggleAffordableMode = onToggleAffordableMode,
                    onLocalSignOut = onClearLocalSession,
                    onGoogleConnected = { currentUser = auth.currentUser }
                )
            }
        }
        localSession.active -> {
            key("local_${localSession.id}") {
                AuthenticatedRobaApp(
                    currentUserId = localSession.id,
                    userDisplayName = localSession.displayName.ifBlank { "Athlete" },
                    accountEmail = localSession.email,
                    isCloudSynced = false,
                    darkTheme = darkTheme,
                    affordableMode = affordableMode,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onToggleAffordableMode = onToggleAffordableMode,
                    onLocalSignOut = onClearLocalSession,
                    onGoogleConnected = { currentUser = auth.currentUser }
                )
            }
        }
        else -> {
            AuthScreen(
                defaultName = localSession.displayName,
                defaultEmail = localSession.email,
                onLocalAuthSuccess = onSaveLocalSession,
                onGoogleAuthSuccess = { currentUser = auth.currentUser }
            )
        }
    }
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedRobaApp(
    currentUserId: String,
    userDisplayName: String,
    accountEmail: String,
    isCloudSynced: Boolean,
    darkTheme: Boolean,
    affordableMode: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleAffordableMode: (Boolean) -> Unit,
    onLocalSignOut: () -> Unit,
    onGoogleConnected: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: RobaViewModel = viewModel(
        key = "${if (isCloudSynced) "cloud" else "local"}_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dataSource = if (isCloudSynced) {
                    val dbId = app.getString(R.string.firestore_database_id)
                    RobaRepository(FirebaseFirestore.getInstance(dbId))
                } else {
                    LocalRobaStore(app, currentUserId)
                }
                RobaViewModel(dataSource, RobaAiService(), currentUserId)
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val workoutsState by vm.workoutsState.collectAsStateWithLifecycle()
    val prsState by vm.prsState.collectAsStateWithLifecycle()
    val foodLogsState by vm.foodLogsState.collectAsStateWithLifecycle()
    val hydrationState by vm.hydrationState.collectAsStateWithLifecycle()
    val mealPlansState by vm.mealPlansState.collectAsStateWithLifecycle()
    val groceryState by vm.groceryState.collectAsStateWithLifecycle()
    val measurementsState by vm.measurementsState.collectAsStateWithLifecycle()
    val recoveryState by vm.recoveryState.collectAsStateWithLifecycle()
    val aiMessagesState by vm.aiMessagesState.collectAsStateWithLifecycle()
    val customFoodsState by vm.customFoodsState.collectAsStateWithLifecycle()
    val remindersState by vm.remindersState.collectAsStateWithLifecycle()
    val challengeProgressState by vm.challengeProgressState.collectAsStateWithLifecycle()
    val publicChallengesState by vm.publicChallengesState.collectAsStateWithLifecycle()
    val publicPostsState by vm.publicPostsState.collectAsStateWithLifecycle()

    val activeWorkout by vm.activeWorkout.collectAsStateWithLifecycle()
    val lastSummary by vm.lastSummary.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val coachLoading by vm.aiCoachLoading.collectAsStateWithLifecycle()
    val streamingReply by vm.aiStreamingReply.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val lastFailedCoachMessage by vm.lastFailedCoachMessage.collectAsStateWithLifecycle()
    val activeCoachSessionId by vm.activeCoachSessionId.collectAsStateWithLifecycle()
    val foodAnalysisState by vm.foodAnalysisState.collectAsStateWithLifecycle()
    val mealPlanGenState by vm.mealPlanGenState.collectAsStateWithLifecycle()
    val progressReportState by vm.progressReportState.collectAsStateWithLifecycle()
    val dashboardTipState by vm.dashboardInsightState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val m = toastMsg
        if (m != null) {
            snackbarHostState.showSnackbar(m)
            vm.clearToast()
        }
    }

    var currentRoute by remember { mutableStateOf("dashboard") }
    var editingProfile by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        if (currentRoute == "coach") {
            vm.startNewCoachSession()
        }
    }

    val bottomTabs = listOf(
        BottomTab("dashboard", "Home", Icons.Outlined.Home, Icons.Rounded.Home),
        BottomTab("workouts", "Train", Icons.Outlined.FitnessCenter, Icons.Rounded.FitnessCenter),
        BottomTab("coach", "Coach", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome),
        BottomTab("nutrition", "Fuel", Icons.Outlined.Restaurant, Icons.Rounded.Restaurant),
        BottomTab("more", "More", Icons.Outlined.GridView, Icons.Rounded.GridView)
    )
    val secondaryRoutes = setOf("discovery", "groceries", "progress", "recovery", "community", "settings")

    val isSavingProfile by vm.isSavingProfile.collectAsStateWithLifecycle()
    val profileSaveError by vm.profileSaveError.collectAsStateWithLifecycle()
    var bypassProfileError by remember { mutableStateOf(false) }
    var isConnectingGoogle by remember { mutableStateOf(false) }
    var googleConnectError by remember { mutableStateOf<String?>(null) }

    val performSignOut: () -> Unit = {
        if (isCloudSynced) {
            signOutUser(credentialManager, scope, onComplete = onLocalSignOut)
        } else {
            onLocalSignOut()
        }
    }

    val loadedProfile = (profileState as? UiState.Success)?.data
    if (profileState is UiState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (isCloudSynced) "Syncing your RobaFitness profile..." else "Loading your local profile...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = performSignOut) {
                    Text("Sign out")
                }
            }
        }
        return
    }

    if (profileState is UiState.Error && !bypassProfileError && !editingProfile) {
        val errMsg = (profileState as UiState.Error).message
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Could not load your profile",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = errMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = vm::retryProfileLoad,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Retry")
                }
                OutlinedButton(
                    onClick = { bypassProfileError = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continue to App")
                }
                TextButton(onClick = performSignOut) {
                    Text("Sign out")
                }
            }
        }
        return
    }

    if (editingProfile || (profileState is UiState.Success && (loadedProfile == null || !loadedProfile.onboardingComplete))) {
        OnboardingScreen(
            existingProfile = loadedProfile,
            defaultName = userDisplayName,
            isEditing = editingProfile,
            isSaving = isSavingProfile,
            errorMessage = profileSaveError,
            onDismissError = vm::clearProfileSaveError,
            onSave = { prof, isNew ->
                vm.saveProfile(prof, isNew) { editingProfile = false }
            },
            onCancel = if (editingProfile) ({ editingProfile = false }) else null,
            onSignOut = performSignOut
        )
        return
    }

    if (currentRoute in secondaryRoutes) {
        BackHandler { currentRoute = "more" }
    } else if (currentRoute != "dashboard") {
        BackHandler { currentRoute = "dashboard" }
    }

    val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
    val prs = (prsState as? UiState.Success)?.data.orEmpty()
    val foodLogs = (foodLogsState as? UiState.Success)?.data.orEmpty()
    val hydrationLogs = (hydrationState as? UiState.Success)?.data.orEmpty()
    val mealPlans = (mealPlansState as? UiState.Success)?.data.orEmpty()
    val groceries = (groceryState as? UiState.Success)?.data.orEmpty()
    val measurements = (measurementsState as? UiState.Success)?.data.orEmpty()
    val recoveryLogs = (recoveryState as? UiState.Success)?.data.orEmpty()
    val aiMessages = (aiMessagesState as? UiState.Success)?.data.orEmpty()
    val customFoods = (customFoodsState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val challengeProgress = (challengeProgressState as? UiState.Success)?.data.orEmpty()
    val publicChallenges = (publicChallengesState as? UiState.Success)?.data.orEmpty()
    val publicPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()

    val screenTitle = when (currentRoute) {
        "dashboard" -> "RobaFitness"
        "workouts" -> "Workouts"
        "coach" -> "AI Coach"
        "nutrition" -> "Nutrition"
        "more" -> "Ecosystem"
        "discovery" -> "Food Discovery"
        "groceries" -> "Grocery Planner"
        "progress" -> "Progress Analytics"
        "recovery" -> "Recovery & Sleep"
        "community" -> "Community"
        "settings" -> "Settings"
        else -> "RobaFitness"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (currentRoute != "dashboard") {
                TopAppBar(
                    title = { Text(screenTitle, style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        if (currentRoute in secondaryRoutes) {
                            IconButton(onClick = { currentRoute = "more" }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                bottomTabs.forEach { tab ->
                    val isSelected = currentRoute == tab.route ||
                        (tab.route == "more" && currentRoute in secondaryRoutes)
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentRoute = tab.route },
                        icon = { Icon(if (isSelected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentRoute) {
                "dashboard" -> DashboardScreen(
                    profile = loadedProfile,
                    workouts = workouts,
                    prs = prs,
                    foodLogs = foodLogs,
                    hydrationLogs = hydrationLogs,
                    recoveryLogs = recoveryLogs,
                    dashboardTip = dashboardTipState,
                    onRequestTip = vm::generateDashboardTip,
                    onQuickWater = vm::logWater,
                    onNavigate = { currentRoute = it }
                )
                "workouts" -> WorkoutsScreen(
                    workouts = workouts,
                    prs = prs,
                    activeWorkout = activeWorkout,
                    lastSummary = lastSummary,
                    onStartTemplate = vm::startWorkoutFromTemplate,
                    onStartCustom = vm::startCustomWorkout,
                    onUpdateSet = vm::updateActiveSet,
                    onAddSet = vm::addSetToExercise,
                    onSubstituteExercise = vm::substituteExercise,
                    onUpdateNotes = vm::updateActiveNotes,
                    onClearRest = vm::clearRestTimer,
                    onCancelWorkout = vm::cancelActiveWorkout,
                    onFinishWorkout = vm::finishActiveWorkout,
                    onDismissSummary = vm::dismissSummary
                )
                "coach" -> AiCoachScreen(
                    messages = aiMessages,
                    activeSessionId = activeCoachSessionId,
                    streamingReply = streamingReply,
                    isLoading = coachLoading,
                    errorMessage = aiError,
                    canRetry = lastFailedCoachMessage != null,
                    onSendMessage = vm::sendCoachMessage,
                    onRetryLastMessage = vm::retryLastCoachMessage,
                    onNewChat = vm::startNewCoachSession,
                    onSelectSession = vm::selectCoachSession,
                    onDeleteSession = vm::deleteCoachSession,
                    onClearChat = vm::clearAiChat,
                    onDismissError = vm::clearAiError
                )
                "nutrition" -> NutritionScreen(
                    profile = loadedProfile,
                    foodLogs = foodLogs,
                    hydrationLogs = hydrationLogs,
                    savedPlans = mealPlans,
                    affordableMode = affordableMode,
                    foodAnalysisState = foodAnalysisState,
                    mealPlanGenState = mealPlanGenState,
                    onLogFood = vm::logFood,
                    onDeleteFood = vm::deleteFood,
                    onLogWater = vm::logWater,
                    onAnalyzePhoto = vm::analyzeFoodPhoto,
                    onClearPhotoAnalysis = vm::clearFoodAnalysis,
                    onGenerateMealPlan = vm::generateAiMealPlan,
                    onSendGroceries = {
                        vm.addGeneratedGroceriesToList(it)
                        currentRoute = "groceries"
                    }
                )
                "more" -> MoreHubScreen(onNavigate = { currentRoute = it })
                "discovery" -> LocalFoodDiscoveryScreen(
                    profile = loadedProfile,
                    customFoods = customFoods,
                    onLogFood = vm::logFood,
                    onAddToGroceries = vm::addGroceryItem,
                    onAddCustomFood = vm::addCustomLocalFood
                )
                "groceries" -> GroceryPlannerScreen(
                    items = groceries,
                    affordableMode = affordableMode,
                    onToggleAffordableMode = onToggleAffordableMode,
                    onAddItem = vm::addGroceryItem,
                    onTogglePurchased = vm::toggleGrocery,
                    onDeleteItem = vm::deleteGrocery
                )
                "progress" -> ProgressScreen(
                    measurements = measurements,
                    workouts = workouts,
                    foodLogs = foodLogs,
                    prs = prs,
                    progressReport = progressReportState,
                    onLogMeasurement = vm::logMeasurement,
                    onGenerateReport = vm::generateProgressReport
                )
                "recovery" -> RecoveryScreen(
                    recoveryLogs = recoveryLogs,
                    hydrationLogs = hydrationLogs,
                    onSaveRecovery = vm::logRecovery
                )
                "community" -> CommunityScreen(
                    workouts = workouts,
                    prs = prs,
                    challenges = publicChallenges,
                    progressList = challengeProgress,
                    posts = publicPosts,
                    isCloudSynced = isCloudSynced,
                    onCreateChallenge = vm::createChallenge,
                    onJoinOrCheckIn = vm::joinOrCheckInChallenge,
                    onSharePost = vm::shareAchievement
                )
                "settings" -> SettingsScreen(
                    profile = loadedProfile,
                    darkTheme = darkTheme,
                    affordableMode = affordableMode,
                    reminders = reminders,
                    isCloudSynced = isCloudSynced,
                    accountEmail = accountEmail,
                    isConnectingGoogle = isConnectingGoogle,
                    googleConnectError = googleConnectError,
                    onConnectGoogle = if (!isCloudSynced) {
                        {
                            googleConnectError = null
                            isConnectingGoogle = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isConnectingGoogle = false
                                    onGoogleConnected()
                                },
                                onAuthError = { msg ->
                                    isConnectingGoogle = false
                                    googleConnectError = msg
                                },
                                onAuthCancelled = { msg ->
                                    isConnectingGoogle = false
                                    googleConnectError = msg
                                }
                            )
                        }
                    } else null,
                    onToggleTheme = onToggleDarkTheme,
                    onToggleAffordable = onToggleAffordableMode,
                    onEditProfile = { editingProfile = true },
                    onToggleReminder = vm::toggleReminder,
                    onAddDefaultReminders = {
                        vm.createReminder("Morning Hydration", "WATER", "08:00")
                        vm.createReminder("Daily Training Session", "WORKOUT", "17:30")
                        vm.createReminder("Protein & Dinner Check", "MEAL", "19:30")
                        vm.createReminder("Sleep Wind-Down", "SLEEP", "22:30")
                        vm.createReminder("Weekly Progress Check-In", "PROGRESS", "Sun 09:00")
                    },
                    onSignOut = performSignOut
                )
            }
        }
    }
}
