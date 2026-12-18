package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.FitnessDatabase
import com.example.data.local.FitnessRepository
import com.example.data.local.PreferencesStore
import com.example.model.BodyProfile
import com.example.ui.screens.ActiveWorkoutScreen
import com.example.ui.screens.AiPlannerScreen
import com.example.ui.screens.BodyTwinScreen
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.PlanCustomizerSheet
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.ThreeDArchitectureNotesSheet
import com.example.ui.screens.UnifiedSettingsSheet
import com.example.ui.theme.QawamTheme
import com.example.viewmodel.QawamViewModel

private const val ROUTE_PLANS = "plans"
private const val ROUTE_TWIN = "body_twin"
private const val ROUTE_PLANNER = "ai_planner"

private data class NavTab(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val appTabs = listOf(
    NavTab(ROUTE_PLANS, "الخطط", "Plans", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavTab(ROUTE_TWIN, "المجسم الثلاثي", "3D Twin", Icons.Filled.AccessibilityNew, Icons.Outlined.AccessibilityNew),
    NavTab(ROUTE_PLANNER, "مصمم الخطط", "Planner", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = FitnessDatabase.getInstance(applicationContext)
        val repository = FitnessRepository(db.fitnessDao())
        val prefs = PreferencesStore(applicationContext)

        setContent {
            val viewModel: QawamViewModel = viewModel(
                factory = QawamViewModel.Factory(repository, prefs)
            )
            QawamAppRoot(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QawamAppRoot(viewModel: QawamViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bodyEntity by viewModel.bodyProfileEntity.collectAsStateWithLifecycle()
    val gymProfiles by viewModel.gymProfiles.collectAsStateWithLifecycle()
    val activeGym by viewModel.activeGymProfile.collectAsStateWithLifecycle()
    val activeEquipment by viewModel.activeEquipment.collectAsStateWithLifecycle()
    val selectedPreviewExercise by viewModel.selectedPreviewExercise.collectAsStateWithLifecycle()
    val savedPlans by viewModel.savedPlans.collectAsStateWithLifecycle()
    val workoutHistory by viewModel.workoutHistory.collectAsStateWithLifecycle()
    val planSwaps by viewModel.planSwaps.collectAsStateWithLifecycle()
    val aiPlannerState by viewModel.aiPlannerState.collectAsStateWithLifecycle()
    val apiKeyTestResult by viewModel.apiKeyTestResult.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()

    val isArabic = settings.isArabic
    var showUnifiedSettingsSheet by remember { mutableStateOf(false) }
    var show3dNotesSheet by remember { mutableStateOf(false) }
    var showPlanCustomizerSheet by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        QawamTheme(darkTheme = settings.darkTheme, isArabic = isArabic) {
            val activeSession = activeWorkout
            if (!settings.onboardingCompleted) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    OnboardingWizardScreen(
                        initialGoal = settings.selectedGoal,
                        initialBody = BodyProfile(
                            heightCm = bodyEntity.heightCm,
                            weightKg = bodyEntity.weightKg,
                            muscleFactor = bodyEntity.muscleFactor,
                            fatFactor = bodyEntity.fatFactor
                        ),
                        isArabic = isArabic,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onComplete = viewModel::completeOnboarding,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            } else if (activeSession != null) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    ActiveWorkoutScreen(
                        session = activeSession,
                        bodyProfile = BodyProfile(
                            bodyEntity.heightCm,
                            bodyEntity.weightKg,
                            bodyEntity.muscleFactor,
                            bodyEntity.fatFactor
                        ),
                        activeEquipment = activeEquipment,
                        isArabic = isArabic,
                        onSelectExerciseIndex = viewModel::selectActiveExerciseIndex,
                        onUpdateWeight = viewModel::updateSetWeight,
                        onUpdateReps = viewModel::updateSetReps,
                        onToggleSetCompleted = viewModel::toggleSetCompleted,
                        onAddSet = viewModel::addSetToActiveExercise,
                        onAdjustRest = viewModel::adjustRestTimer,
                        onSkipRest = viewModel::skipRestTimer,
                        onSwapExercise = viewModel::swapExerciseInActiveSession,
                        onFinishWorkout = viewModel::finishActiveWorkout,
                        onDismissSession = viewModel::dismissActiveWorkout,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            } else {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_PLANS

                fun navigateToTab(route: String) {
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
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            TopAppBar(
                                title = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "قوام 3D" else "Qawam 3D",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (bodyEntity.activeModeIsHome) {
                                                    if (isArabic) "منزلي" else "HOME"
                                                } else {
                                                    if (isArabic) "نادي" else "GYM"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { showUnifiedSettingsSheet = true },
                                        modifier = Modifier.testTag("single_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = if (isArabic) "الإعدادات" else "Settings",
                                            tint = if (settings.apiKey.isNotBlank() || settings.googleFitConnected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                )
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    appTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = if (isArabic) tab.labelAr else tab.labelEn
                                                )
                                            },
                                            label = { Text(if (isArabic) tab.labelAr else tab.labelEn) },
                                            modifier = Modifier.testTag("nav_${tab.route}")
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
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    appTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = if (isArabic) tab.labelAr else tab.labelEn
                                                )
                                            },
                                            label = { Text(if (isArabic) tab.labelAr else tab.labelEn) }
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_PLANS,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(ROUTE_PLANS) {
                                    PlansScreen(
                                        readyMadePlans = viewModel.getAvailablePlans(),
                                        savedAiPlans = savedPlans,
                                        activeEquipment = activeEquipment,
                                        isHomeMode = bodyEntity.activeModeIsHome,
                                        planSwaps = planSwaps,
                                        history = workoutHistory,
                                        isArabic = isArabic,
                                        onSwapExercise = viewModel::swapPlanExercise,
                                        onStartDay = { plan, day ->
                                            viewModel.startWorkout(plan, day, isArabic)
                                        },
                                        onInspectExercise = { ex ->
                                            viewModel.selectPreviewExercise(ex)
                                            navigateToTab(ROUTE_TWIN)
                                        },
                                        onDeleteSavedPlan = viewModel::deleteSavedPlan,
                                        onOpenCustomizer = { showPlanCustomizerSheet = true }
                                    )
                                }
                                composable(ROUTE_TWIN) {
                                    BodyTwinScreen(
                                        bodyEntity = bodyEntity,
                                        gymProfiles = gymProfiles,
                                        activeGym = activeGym,
                                        activeEquipment = activeEquipment,
                                        selectedExercise = selectedPreviewExercise,
                                        isArabic = isArabic,
                                        onUpdateBody = viewModel::updateBodyProfile,
                                        onApplyPreset = viewModel::applyBuildPreset,
                                        onSelectExercise = viewModel::selectPreviewExercise,
                                        onSetEnvironmentMode = viewModel::setEnvironmentMode,
                                        onToggleEquipment = viewModel::toggleEquipmentOnActiveProfile,
                                        onCreateGymProfile = viewModel::createNewGymProfile,
                                        onDeleteGymProfile = viewModel::deleteGymProfile,
                                        onStartQuickExercise = { ex ->
                                            viewModel.startQuickExerciseWorkout(ex, isArabic)
                                        },
                                        onOpenArchitectureNotes = { show3dNotesSheet = true }
                                    )
                                }
                                composable(ROUTE_PLANNER) {
                                    AiPlannerScreen(
                                        plannerState = aiPlannerState,
                                        settings = settings,
                                        activeEquipment = activeEquipment,
                                        isHomeMode = bodyEntity.activeModeIsHome,
                                        isArabic = isArabic,
                                        onUpdateGoal = viewModel::updateAiGoal,
                                        onUpdateDays = viewModel::updateAiDays,
                                        onToggleFocusMuscle = viewModel::toggleAiFocusMuscle,
                                        onOpenSettings = { showUnifiedSettingsSheet = true },
                                        onOpenCustomizer = { showPlanCustomizerSheet = true },
                                        onGenerateWithByoApi = { viewModel.generateWithByoApi() },
                                        onGenerateOfflineSmart = { viewModel.generateOfflineEquipmentPlan() },
                                        onStartDay = { plan, day ->
                                            viewModel.startWorkout(plan, day, isArabic)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (showUnifiedSettingsSheet) {
                        UnifiedSettingsSheet(
                            settings = settings,
                            testResult = apiKeyTestResult,
                            isArabic = isArabic,
                            onDismiss = { showUnifiedSettingsSheet = false },
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onToggleGoogleFit = viewModel::toggleGoogleFit,
                            onJumpTo3dTwin = { navigateToTab(ROUTE_TWIN) },
                            onOpen3dNotesAndGlossary = { show3dNotesSheet = true },
                            onSaveApiConfig = viewModel::saveApiConfig,
                            onTestApiKey = viewModel::testApiKey,
                            onClearApiKey = viewModel::clearApiKey
                        )
                    }

                    if (showPlanCustomizerSheet) {
                        PlanCustomizerSheet(
                            initialGoal = aiPlannerState.goal,
                            initialCapacity = settings.capacity,
                            activeEquipment = activeEquipment,
                            hasApiKey = settings.apiKey.isNotBlank(),
                            isArabic = isArabic,
                            onDismiss = { showPlanCustomizerSheet = false },
                            onInspectExercise = { ex ->
                                viewModel.selectPreviewExercise(ex)
                                navigateToTab(ROUTE_TWIN)
                            },
                            onBuildWithAi = { cap, goal ->
                                viewModel.saveCapacityProfile(cap, syncDays = true)
                                viewModel.updateAiGoal(goal)
                                navigateToTab(ROUTE_PLANNER)
                                if (settings.apiKey.isNotBlank()) {
                                    viewModel.generateWithByoApi(overrideCapacity = cap, overrideGoal = goal)
                                }
                            },
                            onBuildLocalCalibrated = { cap, goal ->
                                viewModel.generateOfflineEquipmentPlan(overrideCapacity = cap, overrideGoal = goal)
                                navigateToTab(ROUTE_PLANNER)
                            }
                        )
                    }

                    if (show3dNotesSheet) {
                        ThreeDArchitectureNotesSheet(
                            isArabic = isArabic,
                            onDismiss = { show3dNotesSheet = false }
                        )
                    }
                }
            }
        }
    }
}
