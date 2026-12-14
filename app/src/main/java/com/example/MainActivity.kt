package com.example

import android.os.Bundle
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.CuRepository
import com.example.data.FirestoreProvider
import com.example.data.PreferencesRepository
import com.example.data.ThemeMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.InsightsSettingsScreen
import com.example.ui.screens.ShuttleScreen
import com.example.ui.screens.StudyHubScreen
import com.example.ui.screens.TodayDashboardScreen
import com.example.ui.theme.CuRoutineTheme
import com.example.util.BiometricHelper
import com.example.util.NetworkMonitor
import com.example.util.ReminderManager
import com.example.util.authStateFlow
import com.example.util.signOutUser
import com.example.viewmodel.CuMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.collectLatest

private enum class CuNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
    TRANSIT("transit", R.string.nav_transit, Icons.Filled.DirectionsTransit, Icons.Outlined.DirectionsTransit),
    STUDY("study", R.string.nav_study, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    COMMUNITY("community", R.string.nav_community, Icons.Filled.Forum, Icons.Outlined.Forum),
    INSIGHTS("insights", R.string.nav_insights, Icons.Filled.Analytics, Icons.Outlined.Analytics)
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderManager.ensureChannel(applicationContext)

        setContent {
            val appContext = applicationContext
            val preferencesRepo = remember { PreferencesRepository(appContext) }
            val themeMode by preferencesRepo.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val biometricEnabled by preferencesRepo.biometricLockEnabled.collectAsStateWithLifecycle(initialValue = false)

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            CuRoutineTheme(darkTheme = darkTheme) {
                CuAppRoot(
                    preferencesRepository = preferencesRepo,
                    biometricEnabled = biometricEnabled
                )
            }
        }
    }
}

@Composable
private fun CuAppRoot(
    preferencesRepository: PreferencesRepository,
    biometricEnabled: Boolean
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            val mainViewModel: CuMainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirestoreProvider.getDatabase(app)
                        CuMainViewModel(
                            repository = CuRepository(db, auth),
                            preferencesRepository = preferencesRepository,
                            currentUserId = uid,
                            initialDisplayName = user.displayName ?: "CU Scholar"
                        )
                    }
                }
            )

            val context = LocalContext.current
            var biometricUnlocked by rememberSaveable(uid) { mutableStateOf(false) }
            var biometricError by remember { mutableStateOf<String?>(null) }

            val needsUnlock = biometricEnabled && !biometricUnlocked && BiometricHelper.canAuthenticate(context)

            LaunchedEffect(needsUnlock) {
                if (needsUnlock) {
                    BiometricHelper.promptUnlock(
                        context = context,
                        onSuccess = {
                            biometricUnlocked = true
                            biometricError = null
                        },
                        onError = { err ->
                            biometricError = err
                        }
                    )
                }
            }

            if (needsUnlock) {
                BiometricLockScreen(
                    errorMessage = biometricError,
                    onUnlockClick = {
                        BiometricHelper.promptUnlock(
                            context = context,
                            onSuccess = {
                                biometricUnlocked = true
                                biometricError = null
                            },
                            onError = { err -> biometricError = err }
                        )
                    }
                )
            } else {
                CuAuthenticatedShell(
                    currentUserId = uid,
                    viewModel = mainViewModel
                )
            }
        }
    }
}

@Composable
private fun CuAuthenticatedShell(
    currentUserId: String,
    viewModel: CuMainViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val routinesState by viewModel.routinesState.collectAsStateWithLifecycle()
    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val studyLogsState by viewModel.studyLogsState.collectAsStateWithLifecycle()
    val customQuizzesState by viewModel.customQuizzesState.collectAsStateWithLifecycle()
    val communityPostsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val postCommentsState by viewModel.postCommentsState.collectAsStateWithLifecycle()
    val selectedPostIdForComments by viewModel.selectedPostIdForComments.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val biometricLockEnabled by viewModel.biometricLockEnabled.collectAsStateWithLifecycle()
    val offlineModeOnly by viewModel.offlineModeOnly.collectAsStateWithLifecycle()
    val isOnline by remember(context) { NetworkMonitor.observeIsOnline(context) }.collectAsStateWithLifecycle(initialValue = true)

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(offlineModeOnly) {
        viewModel.applyOfflinePreferenceSilently(offlineModeOnly)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: CuNavDestination.TODAY.route

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = if (useRail) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        CuNavDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                    NavigationRail {
                        CuNavDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = CuNavDestination.TODAY.route
                    ) {
                        composable(CuNavDestination.TODAY.route) {
                            TodayDashboardScreen(
                                profileState = profileState,
                                routinesState = routinesState,
                                isOnline = isOnline,
                                offlineModeOnly = offlineModeOnly,
                                onToggleComplete = viewModel::toggleRoutineCompleted,
                                onDeleteRoutine = viewModel::deleteRoutineItem,
                                onSeedStarter = viewModel::seedStarterRoutines,
                                onAddRoutine = { title, cat, loc, day, mins, dur, rem, notes ->
                                    viewModel.addRoutineItem(title, cat, loc, day, mins, dur, rem, notes)
                                },
                                onShowMessage = viewModel::emitMessage,
                                onNavigateToShuttle = { navigateTo(CuNavDestination.TRANSIT.route) }
                            )
                        }

                        composable(CuNavDestination.TRANSIT.route) {
                            ShuttleScreen(
                                onPinShuttleToRoutine = { title, cat, loc, day, mins, dur, rem, notes ->
                                    viewModel.addRoutineItem(title, cat, loc, day, mins, dur, rem, notes)
                                },
                                onShowMessage = viewModel::emitMessage
                            )
                        }

                        composable(CuNavDestination.STUDY.route) {
                            StudyHubScreen(
                                timerState = timerState,
                                examsState = examsState,
                                notesState = notesState,
                                customQuizzesState = customQuizzesState,
                                onSetTimer = viewModel::setTimerDurationMinutes,
                                onToggleTimer = viewModel::toggleTimer,
                                onResetTimer = viewModel::resetTimer,
                                onCompleteTimerNow = viewModel::completeStudySessionNow,
                                onAddExam = { code, title, millis, room, syllabus, rem ->
                                    viewModel.addExam(code, title, millis, room, syllabus, rem)
                                },
                                onUpdateExamProgress = viewModel::updateExamProgress,
                                onDeleteExam = viewModel::deleteExam,
                                onSaveNote = viewModel::saveNote,
                                onDeleteNote = viewModel::deleteNote,
                                onLogQuizScore = viewModel::logQuizAttempt,
                                onAddCustomQuiz = viewModel::addCustomQuizQuestion,
                                onShowMessage = viewModel::emitMessage
                            )
                        }

                        composable(CuNavDestination.COMMUNITY.route) {
                            CommunityScreen(
                                currentUserId = currentUserId,
                                profileState = profileState,
                                postsState = communityPostsState,
                                commentsState = postCommentsState,
                                selectedPostIdForComments = selectedPostIdForComments,
                                onSelectPostForComments = viewModel::selectPostForComments,
                                onCreatePost = viewModel::createCommunityPost,
                                onToggleUpvote = viewModel::toggleUpvotePost,
                                onAddComment = viewModel::addComment,
                                onDeletePost = viewModel::deleteCommunityPost
                            )
                        }

                        composable(CuNavDestination.INSIGHTS.route) {
                            InsightsSettingsScreen(
                                profileState = profileState,
                                routinesState = routinesState,
                                studyLogsState = studyLogsState,
                                themeMode = themeMode,
                                biometricLockEnabled = biometricLockEnabled,
                                offlineModeOnly = offlineModeOnly,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetBiometricLock = viewModel::setBiometricLockEnabled,
                                onSetOfflineModeOnly = viewModel::setOfflineModeOnly,
                                onUpdateProfile = viewModel::updateProfile,
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                                onShowMessage = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
