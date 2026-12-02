package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AiCoachRepository
import com.example.data.FitnessRepository
import com.example.data.GuestFitnessRepository
import com.example.firebase.configureAppCheck
import com.example.ui.DataUiState
import com.example.ui.StrideViewModel
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.MembershipPassScreen
import com.example.ui.screens.MileTrackerScreen
import com.example.ui.screens.Onboarding16PlusScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StrideCoachTheme
import com.example.ui.theme.VoltLime
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class StrideTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    WORKOUTS(R.string.nav_home, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_tab_train"),
    MILES(R.string.nav_run, Icons.AutoMirrored.Filled.DirectionsRun, Icons.AutoMirrored.Outlined.DirectionsRun, "nav_tab_miles"),
    COACH(R.string.nav_coach, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_tab_coach"),
    PASS(R.string.nav_pass, Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium, "nav_tab_pass")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before setContent, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            StrideCoachTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val user = currentUser
    val sessionKey = user?.uid ?: "guest"
    val displayName = user?.displayName ?: "Guest Athlete"

    key(sessionKey) {
        StrideAppRoot(
            sessionKey = sessionKey,
            isGuestMode = user == null,
            defaultDisplayName = displayName,
            onUserChanged = { currentUser = Firebase.auth.currentUser }
        )
    }
}

@Composable
private fun StrideAppRoot(
    sessionKey: String,
    isGuestMode: Boolean,
    defaultDisplayName: String,
    onUserChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authBannerError by remember { mutableStateOf<String?>(null) }

    val viewModel: StrideViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isGuestMode) {
                    GuestFitnessRepository()
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FitnessRepository(db)
                }
                StrideViewModel(
                    fitnessRepository = dataSource,
                    aiCoachRepository = AiCoachRepository(),
                    currentUserId = sessionKey,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val runsState by viewModel.runsState.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val activeTemplate by viewModel.activeTemplate.collectAsStateWithLifecycle()
    val liveRunState by viewModel.liveRunState.collectAsStateWithLifecycle()
    val analyzingRunId by viewModel.analyzingRunId.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val coachError by viewModel.coachError.collectAsStateWithLifecycle()
    val aiPlanState by viewModel.aiPlanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionBanner, authBannerError) {
        val msg = authBannerError ?: actionBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            authBannerError = null
            viewModel.clearBanner()
        }
    }

    val launchGoogleSignIn = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onUserChanged,
            onAuthError = { msg -> authBannerError = msg },
            scope = scope,
            onAuthCancelled = {}
        )
    }

    when (val state = profileState) {
        is DataUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VoltLime)
            }
        }
        is DataUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is DataUiState.Success -> {
            val profile = state.data
            if (profile == null) {
                Onboarding16PlusScreen(
                    initialDisplayName = defaultDisplayName,
                    isSaving = isSavingProfile,
                    errorBanner = actionBanner,
                    onSaveProfile = viewModel::createProfile
                )
            } else {
                var selectedTab by rememberSaveable { mutableStateOf(StrideTab.WORKOUTS) }

                if (selectedTab != StrideTab.WORKOUTS) {
                    BackHandler {
                        selectedTab = StrideTab.WORKOUTS
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(containerColor = ObsidianSurface) {
                                    StrideTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ObsidianBg,
                                                selectedTextColor = VoltLime,
                                                indicatorColor = VoltLime
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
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
                                NavigationRail(containerColor = ObsidianSurface) {
                                    StrideTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                                if (isGuestMode) {
                                    Surface(
                                        color = ObsidianSurface,
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Test Mode (16+) • Local session",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            TextButton(
                                                onClick = launchGoogleSignIn,
                                                modifier = Modifier.testTag("banner_sign_in_button")
                                            ) {
                                                Text("Sign In", color = ElectricCyan)
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (selectedTab) {
                                        StrideTab.WORKOUTS -> WorkoutsScreen(
                                            profile = profile,
                                            workoutsState = workoutsState,
                                            runsState = runsState,
                                            activeTemplate = activeTemplate,
                                            onOpenTemplate = viewModel::openWorkoutSession,
                                            onCloseTemplate = viewModel::closeWorkoutSession,
                                            onSaveWorkout = viewModel::saveWorkoutSession,
                                            onCompleteWorkout = viewModel::completeSavedWorkout,
                                            onDeleteWorkout = viewModel::deleteWorkout,
                                            onNavigateToRun = { selectedTab = StrideTab.MILES },
                                            onNavigateToCoach = { selectedTab = StrideTab.COACH }
                                        )
                                        StrideTab.MILES -> MileTrackerScreen(
                                            profile = profile,
                                            liveRunState = liveRunState,
                                            runsState = runsState,
                                            analyzingRunId = analyzingRunId,
                                            onStartLiveRun = viewModel::startLiveRun,
                                            onPauseLiveRun = viewModel::pauseLiveRun,
                                            onResumeLiveRun = viewModel::resumeLiveRun,
                                            onFinishAndSaveLiveRun = viewModel::finishAndSaveLiveRun,
                                            onDiscardLiveRun = viewModel::discardLiveRun,
                                            onSaveManualRun = viewModel::saveManualRun,
                                            onAnalyzeRun = viewModel::analyzeRunWithAi,
                                            onDeleteRun = viewModel::deleteRun
                                        )
                                        StrideTab.COACH -> AiCoachScreen(
                                            profile = profile,
                                            chatMessages = chatMessages,
                                            isChatStreaming = isChatStreaming,
                                            coachError = coachError,
                                            aiPlanState = aiPlanState,
                                            onSendChatMessage = viewModel::sendCoachMessage,
                                            onGenerateWorkoutPlan = viewModel::generateAiWorkoutPlan,
                                            onStartGeneratedWorkout = { plan ->
                                                viewModel.openWorkoutSession(plan)
                                                selectedTab = StrideTab.WORKOUTS
                                            },
                                            onOpenMembershipPass = { selectedTab = StrideTab.PASS },
                                            onDismissCoachError = viewModel::clearCoachError
                                        )
                                        StrideTab.PASS -> MembershipPassScreen(
                                            profile = profile,
                                            isGuestMode = isGuestMode,
                                            onActivateProPass = viewModel::activateProPass,
                                            onCancelProPass = viewModel::cancelProPass,
                                            onUpdateGoals = viewModel::updateGoals,
                                            onSignInWithGoogle = launchGoogleSignIn,
                                            onSignOut = {
                                                signOut(credentialManager = credentialManager, scope = scope)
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
    }
}
