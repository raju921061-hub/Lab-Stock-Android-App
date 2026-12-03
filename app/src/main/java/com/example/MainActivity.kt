package com.example

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.database.LabStockDatabase
import com.example.data.entities.InventoryEntity
import com.example.data.entities.StudentEntity
import com.example.data.preferences.LabStockPreferences
import com.example.data.preferences.ThemeMode
import com.example.data.repository.LabStockRepository
import com.example.domain.models.IssuedHolding
import com.example.presentation.LabStockViewModel
import com.example.presentation.UiFeedback
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.history.HistoryScreen
import com.example.presentation.inventory.ComponentDetailScreen
import com.example.presentation.inventory.ComponentEditorSheet
import com.example.presentation.inventory.InventoryScreen
import com.example.presentation.issue.CameraReturnSheet
import com.example.presentation.issue.IssueComponentSheet
import com.example.presentation.issue.IssueQrScreen
import com.example.presentation.issue.ReturnComponentSheet
import com.example.presentation.navigation.ComponentDetailRoute
import com.example.presentation.navigation.DashboardRoute
import com.example.presentation.navigation.HistoryRoute
import com.example.presentation.navigation.InventoryRoute
import com.example.presentation.navigation.IssueQrRoute
import com.example.presentation.navigation.ReportsRoute
import com.example.presentation.navigation.SettingsRoute
import com.example.presentation.navigation.StudentDetailRoute
import com.example.presentation.navigation.StudentsRoute
import com.example.presentation.reports.ReportsScreen
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.students.StudentDetailScreen
import com.example.presentation.students.StudentEditorSheet
import com.example.presentation.students.StudentsScreen
import com.example.security.BiometricAuthHelper
import com.example.security.SecureWindowEffect
import com.example.security.SecurityUtils
import com.example.ui.components.AuroraBackground
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.LabStockAnimatedLogo
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.TopDestination
import com.example.ui.glass.obsidianPrismSpotlightOverlay
import com.example.ui.theme.AuroraIceBlue
import com.example.ui.theme.AuroraLavender
import com.example.ui.theme.AuroraPearl
import com.example.ui.theme.LabStockTheme
import com.example.ui.theme.LocalLabStockColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.NeumorphicDarkPalette
import com.example.ui.theme.NeumorphicLightPalette
import com.example.ui.theme.ObsidianPrismPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    splashScreen.setOnExitAnimationListener { splashViewProvider ->
      val splashView = splashViewProvider.view
      val fadeOut = ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f)
      val scaleX = ObjectAnimator.ofFloat(splashView, View.SCALE_X, 1f, 1.04f)
      val scaleY = ObjectAnimator.ofFloat(splashView, View.SCALE_Y, 1f, 1.04f)
      AnimatorSet().apply {
        playTogether(fadeOut, scaleX, scaleY)
        interpolator = AccelerateInterpolator()
        duration = 240L
        doOnEnd { splashViewProvider.remove() }
        start()
      }
    }

    val database = LabStockDatabase.getInstance(applicationContext)
    val repository = LabStockRepository(database)
    val preferences = LabStockPreferences(applicationContext)
    val factory = LabStockViewModel.Factory(repository, preferences)

    setContent {
      val vm: LabStockViewModel = viewModel(factory = factory)
      LabStockAppRoot(viewModel = vm)
    }
  }
}

@Composable
fun LabStockAppRoot(viewModel: LabStockViewModel) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
  val components by viewModel.allComponents.collectAsStateWithLifecycle()
  val lowStockComponents by viewModel.lowStockComponents.collectAsStateWithLifecycle()
  val students by viewModel.allStudents.collectAsStateWithLifecycle()
  val activeHoldings by viewModel.activeHoldings.collectAsStateWithLifecycle()
  val logs by viewModel.allLogs.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
  val undoableAdjustment by viewModel.undoableAdjustment.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.feedback.collect { event ->
      when (event) {
        is UiFeedback.Success -> {
          if (event.triggerHaptic) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          }
          snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Short)
        }
        is UiFeedback.Error -> {
          snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Long)
        }
      }
    }
  }

  LaunchedEffect(undoableAdjustment) {
    val pending = undoableAdjustment ?: return@LaunchedEffect
    val verb = if (pending.deltaQuantity > 0) "+${pending.deltaQuantity}" else "${pending.deltaQuantity}"
    val result =
      snackbarHostState.showSnackbar(
        message = "${pending.componentName} ($verb)",
        actionLabel = "Undo",
        duration = SnackbarDuration.Short,
      )
    if (result == SnackbarResult.ActionPerformed) {
      viewModel.undoLastStockAdjustment()
    } else {
      viewModel.dismissUndoAdjustment()
    }
  }

  var showSplash by remember { mutableStateOf(true) }
  LaunchedEffect(settings.reduceMotion) {
    delay(if (settings.reduceMotion) 180L else 550L)
    showSplash = false
  }

  // Modal Bottom Sheet states
  var showIssueSheet by remember { mutableStateOf(false) }
  var issuePreselectStudentId by remember { mutableStateOf<Long?>(null) }
  var issuePreselectComponentId by remember { mutableStateOf<Long?>(null) }

  var showReturnSheet by remember { mutableStateOf(false) }
  var returnInitialHolding by remember { mutableStateOf<IssuedHolding?>(null) }

  var showCameraReturnSheet by remember { mutableStateOf(false) }

  var showComponentEditor by remember { mutableStateOf(false) }
  var editingComponent by remember { mutableStateOf<InventoryEntity?>(null) }

  var showStudentEditor by remember { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }

  LabStockTheme(
    language = settings.language,
    themeMode = settings.themeMode,
    spotlightIntensity = settings.spotlightIntensity,
    glassQualityTier = settings.glassQualityTier,
    highContrast = settings.highContrastMode,
    reduceMotion = settings.reduceMotion,
  ) {
    val labColors = LocalLabStockColors.current
    val strings = LocalStrings.current
    val integrityReport = remember(context) { SecurityUtils.assessRuntimeIntegrity(context) }
    SecureWindowEffect(enabled = false)

    fun runWithTeacherAuth(onAuthorized: () -> Unit) {
      if (!settings.teacherLockEnabled) {
        onAuthorized()
        return
      }
      val activity = context as? FragmentActivity
      if (activity == null) {
        viewModel.emitSecurityError(strings.biometricUnavailableError)
        return
      }
      BiometricAuthHelper.authenticateTeacher(
        activity = activity,
        title = strings.biometricPromptTitle,
        subtitle = strings.biometricPromptSubtitle,
        unavailableMessage = strings.biometricUnavailableError,
        onSuccess = onAuthorized,
        onError = { msg -> viewModel.emitSecurityError(msg) },
      )
    }

    fun handleToggleTeacherLock(enable: Boolean) {
      val activity = context as? FragmentActivity
      if (enable) {
        if (activity == null || !BiometricAuthHelper.canAuthenticate(activity)) {
          viewModel.emitSecurityError(strings.biometricUnavailableError)
          return
        }
        BiometricAuthHelper.authenticateTeacher(
          activity = activity,
          title = strings.biometricPromptTitle,
          subtitle = strings.biometricPromptSubtitle,
          unavailableMessage = strings.biometricUnavailableError,
          onSuccess = {
            viewModel.updateTeacherLockEnabled(true, strings.teacherLockEnabledMsg)
          },
          onError = { msg -> viewModel.emitSecurityError(msg) },
        )
      } else {
        runWithTeacherAuth {
          viewModel.updateTeacherLockEnabled(false, strings.teacherLockDisabledMsg)
        }
      }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    // Dual HazeState: auroraHazeState blurs Aurora background into cards/search bar;
    // navHazeState blurs Aurora + scrolling NavHost content into FloatingGlassNavBar.
    val auroraHazeState = remember { HazeState() }
    val navHazeState = remember { HazeState() }

    val activeTab: TopDestination? =
      when {
        currentDest?.hasRoute<DashboardRoute>() == true -> TopDestination.HOME
        currentDest?.hasRoute<InventoryRoute>() == true -> TopDestination.INVENTORY
        currentDest?.hasRoute<StudentsRoute>() == true -> TopDestination.STUDENTS
        currentDest?.hasRoute<HistoryRoute>() == true -> TopDestination.HISTORY
        else -> null
      }

    fun navigateTop(tab: TopDestination) {
      val route: Any =
        when (tab) {
          TopDestination.HOME -> DashboardRoute
          TopDestination.INVENTORY -> InventoryRoute
          TopDestination.STUDENTS -> StudentsRoute
          TopDestination.HISTORY -> HistoryRoute
        }
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    Box(modifier = Modifier.fillMaxSize()) {
      Scaffold(
        modifier =
          Modifier.fillMaxSize()
            .obsidianPrismSpotlightOverlay()
            .testTag("obsidian_prism_spotlight_overlay"),
        containerColor = Color.Transparent,
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier =
              Modifier.navigationBarsPadding()
                .padding(bottom = if (activeTab != null) 88.dp else 16.dp, start = 16.dp, end = 16.dp),
          ) { data ->
            Snackbar(
              shape = RoundedCornerShape(18.dp),
              containerColor = if (labColors.isDark) labColors.subCardFill else labColors.inkPrimary,
              contentColor = if (labColors.isDark) labColors.inkPrimary else Color.White,
              action = {
                data.visuals.actionLabel?.let { label ->
                  TextButton(onClick = { data.performAction() }) {
                    Text(label, color = if (labColors.isDark) labColors.cerulean else AuroraIceBlue)
                  }
                }
              },
            ) {
              Text(data.visuals.message)
            }
          }
        },
      ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
          // Everything inside this Box becomes a real blur source for FloatingGlassNavBar
          Box(modifier = Modifier.fillMaxSize().hazeSource(state = navHazeState)) {
            AuroraBackground(modifier = Modifier.hazeSource(state = auroraHazeState))

            NavHost(
              navController = navController,
              startDestination = DashboardRoute,
              modifier = Modifier.fillMaxSize(),
            ) {
              composable<DashboardRoute> {
                DashboardScreen(
                  settings = settings,
                  summary = summary,
                  lowStockComponents = lowStockComponents,
                  recentLogs = logs,
                  searchQuery = searchQuery,
                  searchResults = searchResults,
                  hazeState = auroraHazeState,
                  onSearchQueryChange = viewModel::updateSearchQuery,
                  onSubmitSearch = viewModel::submitSearch,
                  onClearSearchHistory = viewModel::clearSearchHistory,
                  onToggleDarkMode = { enableDark ->
                    viewModel.updateThemeMode(if (enableDark) ThemeMode.DARK else ThemeMode.LIGHT)
                  },
                  onOpenSettings = {
                    runWithTeacherAuth {
                      navController.navigate(SettingsRoute) { launchSingleTop = true }
                    }
                  },
                  onIssueClick = {
                    issuePreselectStudentId = null
                    issuePreselectComponentId = null
                    showIssueSheet = true
                  },
                  onReturnClick = {
                    returnInitialHolding = null
                    showReturnSheet = true
                  },
                  onCameraReturnClick = { showCameraReturnSheet = true },
                  onAddComponentClick = {
                    editingComponent = null
                    showComponentEditor = true
                  },
                  onAddStudentClick = {
                    editingStudent = null
                    showStudentEditor = true
                  },
                  onStudentClick = { id -> navController.navigate(StudentDetailRoute(id)) },
                  onComponentClick = { id -> navController.navigate(ComponentDetailRoute(id)) },
                  onUpdateThreshold = { compId, thresh ->
                    runWithTeacherAuth { viewModel.updateLowStockThreshold(compId, thresh) }
                  },
                  onViewAllHistory = { navigateTop(TopDestination.HISTORY) },
                  onViewInventory = { navigateTop(TopDestination.INVENTORY) },
                )
              }

              composable<InventoryRoute> {
                InventoryScreen(
                  components = components,
                  hazeState = auroraHazeState,
                  onAddComponent = {
                    editingComponent = null
                    showComponentEditor = true
                  },
                  onComponentClick = { id -> navController.navigate(ComponentDetailRoute(id)) },
                  onQuickIncreaseStock = { item ->
                    runWithTeacherAuth { viewModel.adjustStock(item.id, 1, "Quick +1 stock") }
                  },
                )
              }

              composable<StudentsRoute> {
                StudentsScreen(
                  students = students,
                  activeHoldings = activeHoldings,
                  hazeState = auroraHazeState,
                  onAddStudent = {
                    editingStudent = null
                    showStudentEditor = true
                  },
                  onStudentClick = { id -> navController.navigate(StudentDetailRoute(id)) },
                )
              }

              composable<HistoryRoute> {
                HistoryScreen(
                  logs = logs,
                  hazeState = auroraHazeState,
                  onOpenExportCenter = {
                    navController.navigate(ReportsRoute) { launchSingleTop = true }
                  },
                  onStudentClick = { id -> navController.navigate(StudentDetailRoute(id)) },
                  onComponentClick = { id -> navController.navigate(ComponentDetailRoute(id)) },
                  onDeleteReturnPhoto = { logId ->
                    runWithTeacherAuth { viewModel.deleteReturnPhoto(logId) }
                  },
                  onOpenIssueQr = { issueLogId -> navController.navigate(IssueQrRoute(issueLogId)) },
                )
              }

              composable<ComponentDetailRoute> { entry ->
                val route = entry.toRoute<ComponentDetailRoute>()
                val component by
                  viewModel
                    .observeComponent(route.componentId)
                    .collectAsStateWithLifecycle(initialValue = null)
                val holders by
                  viewModel
                    .observeComponentHolders(route.componentId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val compLogs by
                  viewModel
                    .observeComponentLogs(route.componentId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                ComponentDetailScreen(
                  component = component,
                  holders = holders,
                  logs = compLogs,
                  hazeState = auroraHazeState,
                  onBack = { navController.popBackStack() },
                  onEdit = { item ->
                    runWithTeacherAuth {
                      editingComponent = item
                      showComponentEditor = true
                    }
                  },
                  onDelete = { item ->
                    runWithTeacherAuth {
                      viewModel.deleteComponent(item) { navController.popBackStack() }
                    }
                  },
                  onAdjustStock = { compId, delta, notes ->
                    runWithTeacherAuth { viewModel.adjustStock(compId, delta, notes) }
                  },
                  onUpdateThreshold = { compId, thresh ->
                    runWithTeacherAuth { viewModel.updateLowStockThreshold(compId, thresh) }
                  },
                  onIssueComponent = { compId ->
                    issuePreselectStudentId = null
                    issuePreselectComponentId = compId
                    showIssueSheet = true
                  },
                  onReturnHolding = { holding ->
                    returnInitialHolding = holding
                    showReturnSheet = true
                  },
                  onStudentClick = { id -> navController.navigate(StudentDetailRoute(id)) },
                )
              }

              composable<StudentDetailRoute> { entry ->
                val route = entry.toRoute<StudentDetailRoute>()
                val student by
                  viewModel
                    .observeStudent(route.studentId)
                    .collectAsStateWithLifecycle(initialValue = null)
                val issueRecords by
                  viewModel
                    .observeStudentIssueHistory(route.studentId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                StudentDetailScreen(
                  student = student,
                  issueRecords = issueRecords,
                  hazeState = auroraHazeState,
                  onBack = { navController.popBackStack() },
                  onEdit = { s ->
                    runWithTeacherAuth {
                      editingStudent = s
                      showStudentEditor = true
                    }
                  },
                  onDelete = { s ->
                    runWithTeacherAuth {
                      viewModel.deleteStudent(s) { navController.popBackStack() }
                    }
                  },
                  onIssueToStudent = { studId ->
                    issuePreselectStudentId = studId
                    issuePreselectComponentId = null
                    showIssueSheet = true
                  },
                  onReturnHolding = { holding ->
                    returnInitialHolding = holding
                    showReturnSheet = true
                  },
                  onComponentClick = { id -> navController.navigate(ComponentDetailRoute(id)) },
                  onOpenIssueQr = { issueLogId -> navController.navigate(IssueQrRoute(issueLogId)) },
                )
              }

              composable<IssueQrRoute> { entry ->
                val route = entry.toRoute<IssueQrRoute>()
                val holding by
                  viewModel
                    .observeHoldingByIssueLogId(route.issueLogId)
                    .collectAsStateWithLifecycle(initialValue = null)
                IssueQrScreen(
                  issueLogId = route.issueLogId,
                  holding = holding,
                  hazeState = auroraHazeState,
                  onEnsureIssueCode = viewModel::ensureIssueCode,
                  onOpenCameraReturn = { showCameraReturnSheet = true },
                  onBack = { navController.popBackStack() },
                )
              }

              composable<ReportsRoute> {
                ReportsScreen(
                  settings = settings,
                  hazeState = auroraHazeState,
                  onBack = { navController.popBackStack() },
                  onExportXlsxUri = { uri, filter -> viewModel.exportXlsxToUri(context, uri, filter) },
                  onExportPdfUri = { uri, filter -> viewModel.exportPdfToUri(context, uri, filter) },
                  onCreateTempExportFile = { filter, isPdf ->
                    viewModel.createTempExportFile(context, filter, isPdf)
                  },
                  onSaveReportToDownloads = { filter, isPdf ->
                    viewModel.saveReportToDownloads(context, filter, isPdf)
                  },
                  onExportSuccess = viewModel::emitSuccessFeedback,
                  onExportError = viewModel::emitErrorFeedback,
                )
              }

              composable<SettingsRoute> {
                SettingsScreen(
                  settings = settings,
                  hazeState = auroraHazeState,
                  onBack = { navController.popBackStack() },
                  onOpenReports = {
                    navController.navigate(ReportsRoute) { launchSingleTop = true }
                  },
                  onUpdateAppName = viewModel::updateAppName,
                  onUpdateLanguage = viewModel::updateLanguage,
                  onUpdateThemeMode = viewModel::updateThemeMode,
                  onUpdateSpotlightIntensity = viewModel::updateSpotlightIntensity,
                  onUpdateGlassQualityTier = viewModel::updateGlassQualityTier,
                  onUpdateDefaultThreshold = viewModel::updateDefaultLowStockThreshold,
                  onUpdateHighContrast = viewModel::updateHighContrastMode,
                  onUpdateReduceMotion = viewModel::updateReduceMotion,
                  onToggleTeacherLock = ::handleToggleTeacherLock,
                  onRequireAuthForAction = ::runWithTeacherAuth,
                  integrityReport = integrityReport,
                  onExportXlsxUri = { uri, filter -> viewModel.exportXlsxToUri(context, uri, filter) },
                  onExportPdfUri = { uri, filter -> viewModel.exportPdfToUri(context, uri, filter) },
                  onCreateTempExportFile = { filter, isPdf ->
                    viewModel.createTempExportFile(context, filter, isPdf)
                  },
                  onExportDbBackupUri = { uri ->
                    runWithTeacherAuth { viewModel.exportRoomDatabaseToUri(context, uri) }
                  },
                  onExportBackupUri = { uri ->
                    runWithTeacherAuth { viewModel.exportBackupToUri(context, uri) }
                  },
                  onRestoreBackupUri = { uri ->
                    runWithTeacherAuth { viewModel.restoreBackupFromUri(context, uri) }
                  },
                  onSaveGeneralSettings = viewModel::saveGeneralSettings,
                  onSaveReportToDownloads = { filter, isPdf ->
                    viewModel.saveReportToDownloads(context, filter, isPdf)
                  },
                  onFeedbackSuccess = viewModel::emitSuccessFeedback,
                  onFeedbackError = viewModel::emitErrorFeedback,
                )
              }
            }
          }

          if (activeTab != null) {
            FloatingGlassNavBar(
              currentDestination = activeTab,
              onNavigate = ::navigateTop,
              hazeState = navHazeState,
              modifier = Modifier.align(Alignment.BottomCenter),
            )
          }
        }
      }

      // Launch Splash Overlay
      AnimatedVisibility(
        visible = showSplash,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut() + scaleOut(targetScale = 1.03f),
      ) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                if (labColors.isDark) {
                  Brush.verticalGradient(
                    listOf(
                      NeumorphicDarkPalette.CanvasBase,
                      NeumorphicDarkPalette.CanvasDeep,
                    )
                  )
                } else {
                  Brush.verticalGradient(
                    listOf(
                      NeumorphicLightPalette.CanvasTop,
                      NeumorphicLightPalette.CanvasBottom,
                    )
                  )
                }
              ),
          contentAlignment = Alignment.Center,
        ) {
          LiquidGlassSurface(
            cornerRadius = 32.dp,
            elevation = 16.dp,
            modifier = Modifier.padding(32.dp),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 36.dp, vertical = 32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              LabStockAnimatedLogo(
                contentDescription = settings.appName,
                reduceMotion = settings.reduceMotion,
                interactive = false,
                modifier = Modifier.size(86.dp),
              )
              Spacer(modifier = Modifier.height(16.dp))
              Text(
                text = settings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = labColors.cerulean,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Electronics Lab Inventory",
                style = MaterialTheme.typography.bodyMedium,
                color = labColors.inkSecondary,
              )
            }
          }
        }
      }
    }

    // Modal Sheets
    if (showIssueSheet) {
      IssueComponentSheet(
        students = students,
        components = components,
        preselectedStudentId = issuePreselectStudentId,
        preselectedComponentId = issuePreselectComponentId,
        onAddInlineStudent = viewModel::addStudent,
        onIssue = viewModel::issueComponent,
        onOpenQrScreen = { issueLogId -> navController.navigate(IssueQrRoute(issueLogId)) },
        onDismiss = { showIssueSheet = false },
      )
    }

    if (showReturnSheet) {
      ReturnComponentSheet(
        activeHoldings = activeHoldings,
        initialHolding = returnInitialHolding,
        onReturn = viewModel::returnComponent,
        onDismiss = { showReturnSheet = false },
      )
    }

    if (showCameraReturnSheet) {
      CameraReturnSheet(
        onLookupQr = viewModel::findIssueByQrCode,
        onFindPhotoCandidates = viewModel::findPhotoReturnCandidates,
        onConfirmReturn = viewModel::returnComponent,
        onChooseManually = {
          returnInitialHolding = null
          showReturnSheet = true
        },
        onDismiss = { showCameraReturnSheet = false },
      )
    }

    if (showComponentEditor) {
      ComponentEditorSheet(
        editingComponent = editingComponent,
        defaultThreshold = settings.defaultLowStockThreshold,
        onSaveAdd = viewModel::addComponent,
        onSaveEdit = viewModel::updateComponent,
        onClearReferencePhoto = viewModel::clearComponentReferencePhoto,
        onDismiss = { showComponentEditor = false },
      )
    }

    if (showStudentEditor) {
      StudentEditorSheet(
        editingStudent = editingStudent,
        onSaveAdd = viewModel::addStudent,
        onSaveEdit = viewModel::updateStudent,
        onDismiss = { showStudentEditor = false },
      )
    }
  }
}
