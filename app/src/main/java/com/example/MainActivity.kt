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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checklist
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.PdfExportScope
import com.example.data.configureAppCheck
import com.example.data.local.KrishiDatabase
import com.example.model.CropPlanRecord
import com.example.model.CropSection
import com.example.ui.components.GeminiImpactSheet
import com.example.ui.components.PdfExportDialog
import com.example.ui.components.PdfExportTarget
import com.example.ui.screens.AllNotesScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CropDetailScreen
import com.example.ui.screens.GeminiAdvisorWorkspace
import com.example.ui.screens.HomePlannerScreen
import com.example.ui.screens.MyTasksScreen
import com.example.ui.theme.KrishiPlanTheme
import com.example.viewmodel.AuthUiState
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.GeminiAdvisorViewModel
import com.example.viewmodel.PlannerViewModel
import com.example.viewmodel.PlantDiagnosisViewModel

const val ROUTE_HOME = "home"
const val ROUTE_NOTES = "notes"
const val ROUTE_TASKS = "tasks"
const val ROUTE_GEMINI = "gemini"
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
        route = ROUTE_NOTES,
        labelRes = R.string.nav_notes,
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_notes"
    ),
    TopDestination(
        route = ROUTE_TASKS,
        labelRes = R.string.nav_tasks,
        selectedIcon = Icons.Filled.Checklist,
        unselectedIcon = Icons.Outlined.Checklist,
        testTag = "nav_tasks"
    ),
    TopDestination(
        route = ROUTE_GEMINI,
        labelRes = R.string.nav_gemini,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_gemini"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)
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
                val repo = FarmingRepository(dao = dao)
                PlannerViewModel(repo)
            }
        }
    )

    val geminiViewModel: GeminiAdvisorViewModel = viewModel(
        key = "gemini_${session.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                GeminiAdvisorViewModel(app)
            }
        }
    )

    val plantViewModel: PlantDiagnosisViewModel = viewModel(
        key = "plant_${session.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                PlantDiagnosisViewModel(app)
            }
        }
    )

    val plannerUiState by plannerViewModel.uiState.collectAsStateWithLifecycle()
    val noteSaveState by plannerViewModel.noteSaveState.collectAsStateWithLifecycle()
    val geminiUiState by geminiViewModel.uiState.collectAsStateWithLifecycle()
    val plantUiState by plantViewModel.uiState.collectAsStateWithLifecycle()
    var activePdfTarget by remember { mutableStateOf<PdfExportTarget?>(null) }
    var pendingAdvisorTab by remember { mutableStateOf<Int?>(null) }
    var pendingWebSearchQuery by remember { mutableStateOf<String?>(null) }

    val showTopLevelNav = currentRoute in setOf(ROUTE_HOME, ROUTE_NOTES, ROUTE_TASKS, ROUTE_GEMINI)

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
                                plannerViewModel.clearNoteSaveState()
                                navController.navigate("$ROUTE_CROP_DETAIL/$cropId")
                            },
                            onOpenPlantLab = {
                                pendingAdvisorTab = 1
                                navigateTopLevel(ROUTE_GEMINI)
                            },
                            onExportCompletePdf = { scope ->
                                activePdfTarget = PdfExportTarget.FarmOverview(scope)
                            },
                            onPersistPickedLogo = plannerViewModel::persistLogoUri,
                            onAddCustomCrop = { name, localName, season, logoPath, initialNote ->
                                plannerViewModel.addCustomCrop(
                                    name = name,
                                    localName = localName,
                                    season = season,
                                    logoPath = logoPath,
                                    initialNote = initialNote
                                )
                            },
                            onDismissError = plannerViewModel::clearSyncError
                        )
                    }
                    composable(ROUTE_NOTES) {
                        AllNotesScreen(
                            session = session,
                            uiState = plannerUiState,
                            onOpenCrop = { cropId ->
                                plannerViewModel.clearNoteSaveState()
                                navController.navigate("$ROUTE_CROP_DETAIL/$cropId")
                            },
                            onAskGemini = { crop, note ->
                                val sec = CropSection.entries.firstOrNull { it.name == note.sectionName }
                                    ?: CropSection.FULL_CYCLE
                                geminiViewModel.inspectPointInSheet(
                                    crop = crop,
                                    section = sec,
                                    pointText = note.pointText,
                                    plan = plannerUiState.plansByCropId[crop.id]
                                )
                            },
                            onExportCompletePdf = { scope ->
                                activePdfTarget = PdfExportTarget.FarmOverview(scope)
                            },
                            onUpdateNoteStatus = plannerViewModel::updateNoteStatus,
                            onEditNote = plannerViewModel::editMindNote,
                            onDeleteNote = plannerViewModel::deleteNote,
                            onLogout = onLogout
                        )
                    }
                    composable(ROUTE_TASKS) {
                        MyTasksScreen(
                            uiState = plannerUiState,
                            onSelectSeasonFilter = plannerViewModel::selectTaskSeasonFilter,
                            onOpenCrop = { cropId ->
                                plannerViewModel.clearNoteSaveState()
                                navController.navigate("$ROUTE_CROP_DETAIL/$cropId")
                            },
                            onAskGemini = { crop, note ->
                                val sec = CropSection.entries.firstOrNull { it.name == note.sectionName }
                                    ?: CropSection.FULL_CYCLE
                                geminiViewModel.inspectPointInSheet(
                                    crop = crop,
                                    section = sec,
                                    pointText = note.pointText,
                                    plan = plannerUiState.plansByCropId[crop.id]
                                )
                            },
                            onExportTasksPdf = {
                                activePdfTarget = PdfExportTarget.FarmOverview(PdfExportScope.TASKS_ONLY)
                            },
                            onUpdateNoteStatus = plannerViewModel::updateNoteStatus,
                            onEditNote = plannerViewModel::editMindNote,
                            onDeleteNote = plannerViewModel::deleteNote
                        )
                    }
                    composable(ROUTE_GEMINI) {
                        GeminiAdvisorWorkspace(
                            crops = plannerUiState.crops,
                            plansByCropId = plannerUiState.plansByCropId,
                            savedNotes = plannerUiState.notes,
                            geminiUiState = geminiUiState,
                            plantUiState = plantUiState,
                            initialAdvisorTab = pendingAdvisorTab,
                            onConsumeInitialAdvisorTab = { pendingAdvisorTab = null },
                            initialWebQuery = pendingWebSearchQuery,
                            onConsumeInitialWebQuery = { pendingWebSearchQuery = null },
                            onAskGemini = geminiViewModel::askPointImpact,
                            onSendFollowUp = geminiViewModel::sendFollowUp,
                            onClearConversation = geminiViewModel::clearConversation,
                            onSelectPlantPhoto = plantViewModel::setSelectedPhoto,
                            onAnalyzePlantPhoto = plantViewModel::analyzePlantPhoto,
                            onSendPlantFollowUp = plantViewModel::sendFollowUp,
                            onClearPlantDiagnosis = plantViewModel::clearDiagnosis
                        )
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
                                sowingDateMillis = 0L,
                                sown = false
                            )
                        val cropNotes = plannerUiState.notes.filter { it.cropId == crop.id }
                        CropDetailScreen(
                            crop = crop,
                            plan = plan,
                            notes = cropNotes,
                            noteSaveState = noteSaveState,
                            geminiUiState = geminiUiState,
                            plantUiState = plantUiState,
                            onBack = { navController.popBackStack() },
                            onSaveSowing = { millis, sown, acres, note ->
                                plannerViewModel.saveSowingDetails(crop.id, millis, sown, acres, note)
                            },
                            onSaveNote = { section, text, status, onSuccess ->
                                plannerViewModel.saveMindNote(crop.id, section, text, status, onSuccess)
                            },
                            onEditNote = plannerViewModel::editMindNote,
                            onUpdateNoteStatus = plannerViewModel::updateNoteStatus,
                            onDeleteNote = plannerViewModel::deleteNote,
                            onAskGeminiSheet = { sec, text ->
                                geminiViewModel.inspectPointInSheet(
                                    crop = crop,
                                    section = sec,
                                    pointText = text,
                                    plan = plan
                                )
                            },
                            onAskGeminiInTab = { sec, text ->
                                geminiViewModel.askPointImpact(
                                    crop = crop,
                                    section = sec,
                                    pointText = text,
                                    plan = plan
                                )
                            },
                            onSendGeminiFollowUp = { q, sec ->
                                geminiViewModel.sendFollowUp(
                                    followUpQuestion = q,
                                    crop = crop,
                                    section = sec,
                                    plan = plan
                                )
                            },
                            onClearGeminiConversation = geminiViewModel::clearConversation,
                            onSelectPlantPhoto = plantViewModel::setSelectedPhoto,
                            onAnalyzePlantPhoto = plantViewModel::analyzePlantPhoto,
                            onSendPlantFollowUp = plantViewModel::sendFollowUp,
                            onClearPlantDiagnosis = plantViewModel::clearDiagnosis,
                            onExportCropPdf = {
                                activePdfTarget = PdfExportTarget.SingleCrop(crop)
                            },
                            onClearSaveState = plannerViewModel::clearNoteSaveState,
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

        val currentPdfTarget = activePdfTarget
        if (currentPdfTarget != null) {
            PdfExportDialog(
                target = currentPdfTarget,
                session = session,
                crops = plannerUiState.crops,
                plansByCropId = plannerUiState.plansByCropId,
                allNotes = plannerUiState.notes,
                onDismiss = { activePdfTarget = null }
            )
        }

        if (geminiUiState.isImpactSheetOpen) {
            GeminiImpactSheet(
                uiState = geminiUiState,
                onDismiss = geminiViewModel::closeImpactSheet,
                onRetry = {
                    val crop = geminiUiState.activeCrop
                    if (crop != null && geminiUiState.activePointText.isNotBlank()) {
                        geminiViewModel.askPointImpact(
                            crop = crop,
                            section = geminiUiState.activeSection,
                            pointText = geminiUiState.activePointText,
                            plan = plannerUiState.plansByCropId[crop.id]
                        )
                    }
                },
                onSearchInternet = { query ->
                    geminiViewModel.closeImpactSheet()
                    pendingWebSearchQuery = query
                    navigateTopLevel(ROUTE_GEMINI)
                },
                onSendFollowUp = { question ->
                    val crop = geminiUiState.activeCrop
                    geminiViewModel.sendFollowUp(
                        followUpQuestion = question,
                        crop = crop,
                        section = geminiUiState.activeSection,
                        plan = crop?.let { plannerUiState.plansByCropId[it.id] }
                    )
                }
            )
        }
    }
}
