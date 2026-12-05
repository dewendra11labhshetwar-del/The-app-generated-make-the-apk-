package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ActiveFarmerSession
import com.example.data.CropCatalog
import com.example.data.FarmingRepository
import com.example.data.FirebaseAiPlantRepository
import com.example.data.configureAppCheck
import com.example.data.local.KrishiDatabase
import com.example.model.CropPlanRecord
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CropDetailScreen
import com.example.ui.screens.GuidanceBookScreen
import com.example.ui.screens.HomePlannerScreen
import com.example.ui.screens.PlantScanScreen
import com.example.ui.screens.SprayHubScreen
import com.example.ui.theme.KrishiPlanTheme
import com.example.viewmodel.AuthUiState
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.DiagnosisHistoryUiState
import com.example.viewmodel.PlannerViewModel
import com.example.viewmodel.ScannerViewModel

const val ROUTE_HOME = "home"
const val ROUTE_SPRAYS = "sprays"
const val ROUTE_GUIDE = "guide"
const val ROUTE_SCANNER = "scanner"
const val ROUTE_CROP_DETAIL = "crop_detail"

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_DESTINATIONS = listOf(
    TopDestination(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Agriculture,
        unselectedIcon = Icons.Outlined.Agriculture,
        testTag = "nav_planner"
    ),
    TopDestination(
        route = ROUTE_SPRAYS,
        labelRes = R.string.nav_spray,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_sprays"
    ),
    TopDestination(
        route = ROUTE_GUIDE,
        labelRes = R.string.nav_guide,
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_guide"
    ),
    TopDestination(
        route = ROUTE_SCANNER,
        labelRes = R.string.nav_scanner,
        selectedIcon = Icons.Filled.DocumentScanner,
        unselectedIcon = Icons.Outlined.DocumentScanner,
        testTag = "nav_scanner"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or AI Logic calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge & compose 4-digit PIN gated UI
        enableEdgeToEdge()
        setContent {
            KrishiPlanTheme {
                KrishiPlanRoot()
            }
        }
    }
}

@Composable
fun KrishiPlanRoot() {
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val isSubmitting by authViewModel.isSubmitting.collectAsStateWithLifecycle()

    when (val state = authState) {
        is AuthUiState.Loading -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
        is AuthUiState.SetupRequired, is AuthUiState.PinRequired -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                AuthScreen(
                    authState = state,
                    isSubmitting = isSubmitting,
                    onSetupProfile = authViewModel::setupProfile,
                    onUnlockPin = authViewModel::unlockWithPin,
                    onSwitchToSetup = authViewModel::switchToSetup,
                    onReturnToPin = authViewModel::returnToPinUnlock,
                    onClearError = authViewModel::clearError,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
        is AuthUiState.Authenticated -> {
            key(state.session.uid) {
                KrishiPlanApp(
                    session = state.session,
                    onLogout = authViewModel::logout
                )
            }
        }
    }
}

@Composable
fun KrishiPlanApp(
    session: ActiveFarmerSession,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val plannerViewModel: PlannerViewModel = viewModel(
        key = "planner_${session.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = KrishiDatabase.getInstance(app).cropPlanDao()
                val repo = FarmingRepository(
                    dao = dao,
                    aiRepository = FirebaseAiPlantRepository(app)
                )
                PlannerViewModel(repo)
            }
        }
    )

    val scannerViewModel: ScannerViewModel = viewModel(
        key = "scanner_${session.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = KrishiDatabase.getInstance(app).cropPlanDao()
                val repo = FarmingRepository(
                    dao = dao,
                    aiRepository = FirebaseAiPlantRepository(app)
                )
                ScannerViewModel(repo)
            }
        }
    )

    val plannerUiState by plannerViewModel.uiState.collectAsStateWithLifecycle()
    val actionImpactState by plannerViewModel.actionImpactState.collectAsStateWithLifecycle()
    val cropSearchState by plannerViewModel.cropSearchState.collectAsStateWithLifecycle()
    val historyState by scannerViewModel.historyState.collectAsStateWithLifecycle()
    val savedDiagnosisCount = (historyState as? DiagnosisHistoryUiState.Success)?.records?.size ?: 0

    val showTopLevelNav = currentRoute in setOf(ROUTE_HOME, ROUTE_SPRAYS, ROUTE_GUIDE, ROUTE_SCANNER)

    val navigateTopLevel: (String) -> Unit = { route ->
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
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (showTopLevelNav && useRail) {
                    NavigationRail {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomePlannerScreen(
                            session = session,
                            uiState = plannerUiState,
                            onSelectSeason = plannerViewModel::selectSeason,
                            onOpenCrop = { cropId ->
                                navController.navigate("$ROUTE_CROP_DETAIL/$cropId")
                            },
                            onOpenScanner = { navigateTopLevel(ROUTE_SCANNER) },
                            onPersistPickedLogo = plannerViewModel::persistLogoUri,
                            onAddCustomCrop = { name, localName, season, days, window, varieties, seedRate, spacing, npk, logoPath, notes ->
                                plannerViewModel.addCustomCrop(
                                    name = name,
                                    localName = localName,
                                    season = season,
                                    durationDays = days,
                                    sowingWindow = window,
                                    recommendedVarieties = varieties,
                                    seedRatePerAcre = seedRate,
                                    spacing = spacing,
                                    npkRatioPerAcre = npk,
                                    logoPath = logoPath,
                                    notes = notes
                                )
                            },
                            onDismissError = plannerViewModel::clearSyncError
                        )
                    }
                    composable(ROUTE_SPRAYS) {
                        SprayHubScreen(
                            uiState = plannerUiState,
                            onSelectFilter = plannerViewModel::selectSpraySeasonFilter,
                            onToggleSpray = { cropId, sprayId ->
                                plannerViewModel.toggleStepCompletion(cropId, sprayId, "SPRAY")
                            },
                            onOpenCrop = { cropId ->
                                navController.navigate("$ROUTE_CROP_DETAIL/$cropId")
                            }
                        )
                    }
                    composable(ROUTE_GUIDE) {
                        GuidanceBookScreen(
                            session = session,
                            uiState = plannerUiState,
                            savedDiagnosisCount = savedDiagnosisCount,
                            cropSearchState = cropSearchState,
                            onOpenCrop = { cropId ->
                                navController.navigate("$ROUTE_CROP_DETAIL/$cropId")
                            },
                            onSearchCropInfo = plannerViewModel::searchCropInfo,
                            onPromoteSearchToPlan = plannerViewModel::promoteSearchToPlan,
                            onDeleteSearch = plannerViewModel::deleteSearchHistory,
                            onClearSearchState = plannerViewModel::clearSearchResult,
                            onLogout = onLogout
                        )
                    }
                    composable(ROUTE_SCANNER) {
                        PlantScanScreen(viewModel = scannerViewModel)
                    }
                    composable(
                        route = "$ROUTE_CROP_DETAIL/{cropId}",
                        arguments = listOf(navArgument("cropId") { type = NavType.StringType })
                    ) { entry ->
                        val cropId = entry.arguments?.getString("cropId") ?: "soybean"
                        val crop = CropCatalog.byId(cropId, plannerUiState.crops)
                        val plan = plannerUiState.plansByCropId[crop.id]
                            ?: CropPlanRecord(
                                id = crop.id,
                                cropId = crop.id,
                                sowingDateMillis = CropCatalog.defaultSowingMillis(crop),
                                sown = false
                            )
                        val cropPoints = plannerUiState.actionPoints.filter { it.cropId == crop.id }
                        val cropSearches = plannerUiState.searchHistory.filter { it.cropId == crop.id }
                        CropDetailScreen(
                            crop = crop,
                            plan = plan,
                            completedStepKeys = plannerUiState.completedStepKeys,
                            actionPoints = cropPoints,
                            searchRecords = cropSearches,
                            actionImpactState = actionImpactState,
                            cropSearchState = cropSearchState,
                            onBack = { navController.popBackStack() },
                            onSaveSowing = { millis, sown, acres, note ->
                                plannerViewModel.saveSowingDetails(crop.id, millis, sown, acres, note)
                            },
                            onToggleStep = { stepId, stepType ->
                                plannerViewModel.toggleStepCompletion(crop.id, stepId, stepType)
                            },
                            onAddActionPoint = { section, text ->
                                plannerViewModel.addAndAnalyzeActionPoint(crop.id, section, text)
                            },
                            onUpdateActionDecision = plannerViewModel::updateActionPointDecision,
                            onDeleteActionPoint = plannerViewModel::deleteActionPoint,
                            onClearImpactPreview = plannerViewModel::clearImpactPreview,
                            onSearchCrop = { query ->
                                plannerViewModel.searchCropInfo(crop.id, query)
                            },
                            onPromoteSearchToPlan = plannerViewModel::promoteSearchToPlan,
                            onDeleteSearch = plannerViewModel::deleteSearchHistory,
                            onClearSearchState = plannerViewModel::clearSearchResult,
                            onDeleteCustomCrop = if (crop.isCustom) {
                                {
                                    plannerViewModel.deleteCustomCrop(crop.id) {
                                        navController.popBackStack()
                                    }
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}
