package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.AiAdvisorRepository
import com.example.data.firebase.HealthRepository
import com.example.data.firebase.signOut
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.Medication
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.trainer.TrainerAnalyticsEngine
import com.example.notifications.ReminderScheduler
import com.example.sensors.StepSensorManager
import com.example.ui.components.AddActivitySheet
import com.example.ui.components.AddCycleSheet
import com.example.ui.components.AddExtendedBodyMetricSheet
import com.example.ui.components.AddLabResultSheet
import com.example.ui.components.AddMealSheet
import com.example.ui.components.AddMedicationSheet
import com.example.ui.components.AddMoodSheet
import com.example.ui.components.AddSleepSheet
import com.example.ui.components.AddWellnessLogSheet
import com.example.ui.components.AiPlanGeneratorSheet
import com.example.ui.components.CustomWorkoutBuilderSheet
import com.example.ui.components.ExerciseDetailSheet
import com.example.ui.components.ExerciseSwapSheet
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.AppScrollStateHolder
import com.example.ui.components.adaptiveRefreshRateVelocityBridge
import com.example.ui.components.rememberAppScrollStateHolder
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.HealthViewModel
import com.example.ui.viewmodel.TrainerViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.DateUtils
import com.example.util.HealthExportUtil
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTabItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabItem("Сегодня", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem("Дневник", Icons.Filled.Book, Icons.Outlined.Book),
    NavTabItem("Медкарта", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
    NavTabItem("Баланс", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement),
    NavTabItem("ИИ", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthAppShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val stepSensorManager = remember(context) { StepSensorManager(context) }

    val healthViewModel: HealthViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                HealthViewModel(
                    repository = HealthRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    hardwareStepsFlow = stepSensorManager.observeTodayHardwareSteps()
                )
            }
        }
    )

    val aiViewModel: AiCoachViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                AiCoachViewModel(
                    aiRepository = AiAdvisorRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val trainerViewModel: TrainerViewModel = viewModel(
        key = "trainer_$currentUserId",
        factory = viewModelFactory {
            initializer {
                TrainerViewModel(aiRepository = AiAdvisorRepository())
            }
        }
    )

    val uiState by healthViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(healthViewModel) {
        healthViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var medicalCategoryIndex by rememberSaveable { mutableIntStateOf(0) }
    var metricSheetInitialTab by remember { mutableIntStateOf(0) }
    var exportPeriod by remember { mutableStateOf<AnalyticsPeriod?>(null) }
    var openTrainerSignal by rememberSaveable { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<QuickSheetTarget?>(null) }
    var editingMedication by remember { mutableStateOf<Medication?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showPlanGeneratorSheet by remember { mutableStateOf(false) }
    var builderState by remember { mutableStateOf<Pair<WorkoutPlan?, Boolean>?>(null) }
    var swappingExercise by remember { mutableStateOf<Pair<WorkoutExercise, WorkoutCategory>?>(null) }
    var inspectingExercise by remember { mutableStateOf<Pair<WorkoutExercise, WorkoutCategory>?>(null) }

    val scrollStates = rememberAppScrollStateHolder()

    val onResetToday = remember(healthViewModel) {
        { healthViewModel.selectDate(DateUtils.todayKey()) }
    }
    val onOpenSheet = remember {
        { target: QuickSheetTarget -> activeSheet = target }
    }
    val onNavigateTab = remember {
        { tab: Int -> selectedTab = tab }
    }
    val onOpenMedicalCategory = remember {
        { cat: Int ->
            medicalCategoryIndex = cat
            selectedTab = 2
        }
    }
    val onRecordDoseSimple = remember(healthViewModel) {
        { dose: com.example.ui.viewmodel.ScheduledDoseItem, status: com.example.data.model.IntakeStatus ->
            healthViewModel.recordDoseStatus(dose, status, null)
        }
    }
    val onStartWorkoutOfTheDay = remember(trainerViewModel) {
        { plan: WorkoutPlan -> trainerViewModel.startWorkout(plan) }
    }
    val onOpenTrainer = remember {
        {
            selectedTab = 1
            openTrainerSignal++
            Unit
        }
    }
    val onOpenTrainerGenerator = remember(trainerViewModel) {
        {
            trainerViewModel.clearPlanGenerationState()
            showPlanGeneratorSheet = true
        }
    }
    val onOpenCustomBuilder = remember {
        { builderState = null to false }
    }
    val onEditWorkoutPlan = remember {
        { plan: WorkoutPlan -> builderState = plan to true }
    }
    val onDuplicateWorkoutPlan = remember {
        { plan: WorkoutPlan ->
            val copy = plan.copy(
                id = "",
                title = "${plan.title} (копия)",
                source = "CUSTOM",
                completedCount = 0L
            )
            builderState = copy to false
        }
    }
    val onInspectExercise = remember {
        { ex: WorkoutExercise, cat: WorkoutCategory -> inspectingExercise = ex to cat }
    }
    val onSelectMedicalCategory = remember {
        { cat: Int -> medicalCategoryIndex = cat }
    }
    val onOpenAddMetric = remember {
        { initialTab: Int ->
            metricSheetInitialTab = initialTab
            activeSheet = QuickSheetTarget.METRIC
        }
    }
    val onOpenExport = remember {
        { period: AnalyticsPeriod -> exportPeriod = period }
    }
    val onEditMedication = remember {
        { med: Medication -> editingMedication = med }
    }
    val onToggleMedicationReminder = remember(healthViewModel) {
        { med: Medication, enabled: Boolean ->
            healthViewModel.toggleMedicationReminder(med.id, enabled)
        }
    }
    val onDeleteMedicalEntry = remember(healthViewModel, context) {
        { collection: String, docId: String ->
            if (collection == "medications") {
                ReminderScheduler.cancelMedicationReminder(context, docId)
            }
            healthViewModel.deleteEntry(collection, docId)
        }
    }
    val onOpenMoodSheet = remember {
        { activeSheet = QuickSheetTarget.MOOD }
    }
    val onSaveBreathingSession = remember(healthViewModel) {
        { tech: String, mins: Long ->
            healthViewModel.addMoodLog(
                moodScore = 4L,
                stressLevel = 2L,
                emotionTags = listOf("Спокойствие", "Дыхание"),
                breathingTechnique = tech,
                breathingMinutes = mins,
                note = "Завершена дыхательная практика"
            )
        }
    }

    // Support BackHandler when on secondary tab or when modal is open
    BackHandler(
        enabled = selectedTab != 0 ||
            activeSheet != null ||
            exportPeriod != null ||
            editingMedication != null ||
            showProfileSheet ||
            showPlanGeneratorSheet ||
            builderState != null ||
            swappingExercise != null ||
            inspectingExercise != null
    ) {
        when {
            inspectingExercise != null -> inspectingExercise = null
            swappingExercise != null -> swappingExercise = null
            builderState != null -> builderState = null
            showPlanGeneratorSheet -> {
                showPlanGeneratorSheet = false
                trainerViewModel.clearPlanGenerationState()
            }
            exportPeriod != null -> exportPeriod = null
            showProfileSheet -> showProfileSheet = false
            editingMedication != null -> editingMedication = null
            activeSheet != null -> activeSheet = null
            selectedTab != 0 -> selectedTab = 0
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = NAV_TABS[selectedTab].title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        IconButton(
                            onClick = { showProfileSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = "Профиль и цели",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_TABS.forEachIndexed { idx, item ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title, maxLines = 1) },
                                modifier = Modifier.testTag("bottom_nav_$idx")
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_TABS.forEachIndexed { idx, item ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title) },
                                modifier = Modifier.testTag("rail_nav_$idx")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator()
                                    Text("Синхронизация профиля здоровья...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 780.dp)
                                    .fillMaxSize()
                                    .adaptiveRefreshRateVelocityBridge()
                            ) {
                                when (selectedTab) {
                                    0 -> DashboardScreen(
                                        data = data,
                                        onShiftDate = healthViewModel::shiftSelectedDate,
                                        onResetToday = onResetToday,
                                        onQuickAddWater = healthViewModel::quickAddWater,
                                        onRecordDoseStatus = onRecordDoseSimple,
                                        onOpenSheet = onOpenSheet,
                                        onNavigateTab = onNavigateTab,
                                        onOpenMedicalCategory = onOpenMedicalCategory,
                                        onStartWorkoutOfTheDay = onStartWorkoutOfTheDay,
                                        onOpenTrainer = onOpenTrainer,
                                        listState = scrollStates.dashboard,
                                        highlightsRowState = scrollStates.dashboardHighlightsRow
                                    )
                                    1 -> DiaryTrainerHost(
                                        data = data,
                                        trainerViewModel = trainerViewModel,
                                        healthViewModel = healthViewModel,
                                        scrollStates = scrollStates,
                                        openTrainerSignal = openTrainerSignal,
                                        onOpenTrainerGenerator = onOpenTrainerGenerator,
                                        onOpenCustomBuilder = onOpenCustomBuilder,
                                        onEditWorkoutPlan = onEditWorkoutPlan,
                                        onDuplicateWorkoutPlan = onDuplicateWorkoutPlan,
                                        onInspectExercise = onInspectExercise,
                                        onOpenSheet = onOpenSheet,
                                        onResetToday = onResetToday
                                    )
                                    2 -> MedicalScreen(
                                        data = data,
                                        selectedCategory = medicalCategoryIndex,
                                        onSelectCategory = onSelectMedicalCategory,
                                        onOpenSheet = onOpenSheet,
                                        onOpenAddMetric = onOpenAddMetric,
                                        onOpenExport = onOpenExport,
                                        onEditMedication = onEditMedication,
                                        onRecordDoseStatus = healthViewModel::recordDoseStatus,
                                        onRecordAsNeededIntake = healthViewModel::recordAsNeededIntake,
                                        onToggleMedicationReminder = onToggleMedicationReminder,
                                        onSetMedicationPaused = healthViewModel::setMedicationPaused,
                                        onRestockMedication = healthViewModel::restockMedication,
                                        onDeleteEntry = onDeleteMedicalEntry,
                                        bioListState = scrollStates.medicalBio,
                                        bodyListState = scrollStates.medicalBody,
                                        labListState = scrollStates.medicalLabs,
                                        wellnessListState = scrollStates.medicalWellness,
                                        medsListState = scrollStates.medicalMeds,
                                        cycleListState = scrollStates.medicalCycle,
                                        tabsRowState = scrollStates.medicalTabsRow,
                                        labCategoriesRowState = scrollStates.labCategoriesRow
                                    )
                                    3 -> BalanceScreen(
                                        data = data,
                                        onOpenMoodSheet = onOpenMoodSheet,
                                        onSaveBreathingSession = onSaveBreathingSession,
                                        onDeleteEntry = healthViewModel::deleteEntry,
                                        listState = scrollStates.balance
                                    )
                                    4 -> AiCoachTabHost(
                                        data = data,
                                        aiViewModel = aiViewModel,
                                        healthViewModel = healthViewModel,
                                        scrollStates = scrollStates
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Entry Modal Bottom Sheets
        when (activeSheet) {
            QuickSheetTarget.ACTIVITY -> AddActivitySheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addActivity
            )
            QuickSheetTarget.SLEEP -> AddSleepSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addSleep
            )
            QuickSheetTarget.MEAL -> AddMealSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addMeal
            )
            QuickSheetTarget.MEDICATION -> AddMedicationSheet(
                existingMedication = null,
                defaultDateKey = (uiState as? UiState.Success)?.data?.selectedDateKey ?: DateUtils.todayKey(),
                onDismiss = { activeSheet = null },
                onSave = { input ->
                    healthViewModel.addMedication(
                        name = input.name,
                        dosage = input.dosage,
                        form = input.form,
                        mealTiming = input.mealTiming,
                        scheduleType = input.scheduleType,
                        doseTimes = input.doseTimes,
                        doseUnitsPerIntake = input.doseUnitsPerIntake,
                        courseDays = input.courseDays,
                        startDateKey = input.startDateKey,
                        stockRemaining = input.stockRemaining,
                        lowStockThreshold = input.lowStockThreshold,
                        reminderEnabled = input.reminderEnabled,
                        note = input.note
                    ) { medId ->
                        ReminderScheduler.scheduleMedicationReminders(
                            context = context,
                            medicationId = medId,
                            medicationName = input.name,
                            dosage = input.dosage,
                            unitsLabel = "${Medication.formatQuantity(input.doseUnitsPerIntake)} ${input.form.unitLabelRu}",
                            mealTimingLabel = input.mealTiming.labelRu,
                            doseTimes = input.doseTimes,
                            enabled = input.reminderEnabled
                        )
                    }
                }
            )
            QuickSheetTarget.METRIC -> AddExtendedBodyMetricSheet(
                initialTab = metricSheetInitialTab,
                heightCm = (uiState as? UiState.Success)?.data?.profile?.heightCm,
                onDismiss = {
                    activeSheet = null
                    metricSheetInitialTab = 0
                },
                onSave = healthViewModel::addExtendedBodyMetric
            )
            QuickSheetTarget.LAB -> AddLabResultSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addLabResult
            )
            QuickSheetTarget.WELLNESS -> AddWellnessLogSheet(
                onDismiss = { activeSheet = null },
                onSave = healthViewModel::addWellnessLog
            )
            QuickSheetTarget.MOOD -> AddMoodSheet(
                onDismiss = { activeSheet = null },
                onSave = { mood, stress, tags, note ->
                    healthViewModel.addMoodLog(mood, stress, tags, null, null, note)
                }
            )
            QuickSheetTarget.CYCLE -> {
                val defaultPhase = (uiState as? UiState.Success)?.data?.cyclePrediction?.currentPhase
                    ?: com.example.data.model.CyclePhase.FOLLICULAR
                AddCycleSheet(
                    defaultPhase = defaultPhase,
                    onDismiss = { activeSheet = null },
                    onSave = healthViewModel::addCycleLog
                )
            }
            null -> Unit
        }

        exportPeriod?.let { initPeriod ->
            val currentData = (uiState as? UiState.Success)?.data
            ExportReportSheet(
                initialPeriod = initPeriod,
                onDismiss = { exportPeriod = null },
                onExportText = { period ->
                    if (currentData != null) {
                        val report = HealthExportUtil.buildTextReport(currentData, period)
                        HealthExportUtil.shareText(
                            context = context,
                            subject = "Отчёт о здоровье (${period.labelRu})",
                            body = report
                        )
                    }
                },
                onExportCsv = { period ->
                    if (currentData != null) {
                        val csv = HealthExportUtil.buildCsv(
                            bodyMetrics = currentData.allBodyMetrics,
                            labResults = currentData.allLabResults,
                            wellnessLogs = currentData.allWellnessLogs,
                            sleepLogs = currentData.allSleepLogs,
                            mealLogs = currentData.allMealLogs,
                            endDateKey = currentData.selectedDateKey,
                            period = period
                        )
                        HealthExportUtil.shareText(
                            context = context,
                            subject = "health_export_${period.days}d.csv",
                            body = csv
                        )
                    }
                }
            )
        }

        editingMedication?.let { medToEdit ->
            AddMedicationSheet(
                existingMedication = medToEdit,
                defaultDateKey = (uiState as? UiState.Success)?.data?.selectedDateKey ?: DateUtils.todayKey(),
                onDismiss = { editingMedication = null },
                onSave = { input ->
                    healthViewModel.updateMedication(
                        medicationId = medToEdit.id,
                        name = input.name,
                        dosage = input.dosage,
                        form = input.form,
                        mealTiming = input.mealTiming,
                        scheduleType = input.scheduleType,
                        doseTimes = input.doseTimes,
                        doseUnitsPerIntake = input.doseUnitsPerIntake,
                        courseDays = input.courseDays,
                        startDateKey = input.startDateKey,
                        stockRemaining = input.stockRemaining,
                        lowStockThreshold = input.lowStockThreshold,
                        reminderEnabled = input.reminderEnabled,
                        note = input.note
                    ) {
                        ReminderScheduler.scheduleMedicationReminders(
                            context = context,
                            medicationId = medToEdit.id,
                            medicationName = input.name,
                            dosage = input.dosage,
                            unitsLabel = "${Medication.formatQuantity(input.doseUnitsPerIntake)} ${input.form.unitLabelRu}",
                            mealTimingLabel = input.mealTiming.labelRu,
                            doseTimes = input.doseTimes,
                            enabled = input.reminderEnabled && !medToEdit.paused
                        )
                    }
                }
            )
        }

        if (showProfileSheet && uiState is UiState.Success) {
            val profile = (uiState as UiState.Success).data.profile
            ProfileSettingsSheet(
                profile = profile,
                userEmail = userEmail,
                isStepSensorAvailable = stepSensorManager.isHardwareSensorAvailable,
                onDismiss = { showProfileSheet = false },
                onSaveProfile = healthViewModel::updateProfile,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }

        // Full-screen Active Guided Workout Player (isolated collector so ticks never recompose Scaffold)
        WorkoutPlayerOverlay(
            trainerViewModel = trainerViewModel,
            healthViewModel = healthViewModel,
            currentDashboardData = (uiState as? UiState.Success)?.data,
            onInspectExercise = { ex, cat -> inspectingExercise = ex to cat },
            onOpenSwapSheet = { ex, cat -> swappingExercise = ex to cat }
        )

        if (showPlanGeneratorSheet) {
            PlanGeneratorOverlay(
                trainerViewModel = trainerViewModel,
                healthViewModel = healthViewModel,
                onDismiss = {
                    showPlanGeneratorSheet = false
                    trainerViewModel.clearPlanGenerationState()
                },
                onCloseAfterStart = {
                    showPlanGeneratorSheet = false
                }
            )
        }

        builderState?.let { (initialPlan, isEditing) ->
            CustomWorkoutBuilderSheet(
                initialPlan = initialPlan,
                isEditingExisting = isEditing,
                onSave = { planToSave ->
                    if (isEditing && planToSave.id.isNotBlank()) {
                        healthViewModel.updateWorkoutPlan(planToSave) {
                            builderState = null
                        }
                    } else {
                        healthViewModel.saveWorkoutPlan(planToSave) {
                            builderState = null
                            trainerViewModel.selectSection(com.example.data.model.TrainerTabSection.MINE)
                        }
                    }
                },
                onDismiss = { builderState = null }
            )
        }

        swappingExercise?.let { (ex, cat) ->
            ExerciseSwapSheet(
                currentExercise = ex,
                category = cat,
                onSelectReplacement = { replacement ->
                    trainerViewModel.swapCurrentExercise(replacement)
                    swappingExercise = null
                },
                onDismiss = { swappingExercise = null }
            )
        }

        inspectingExercise?.let { (exercise, cat) ->
            ExerciseDetailOverlay(
                exercise = exercise,
                category = cat,
                trainerViewModel = trainerViewModel,
                healthViewModel = healthViewModel,
                onDismiss = { inspectingExercise = null }
            )
        }
    }
}

@Composable
private fun DiaryTrainerHost(
    data: com.example.ui.viewmodel.HealthDashboardData,
    trainerViewModel: TrainerViewModel,
    healthViewModel: HealthViewModel,
    scrollStates: AppScrollStateHolder,
    openTrainerSignal: Int,
    onOpenTrainerGenerator: () -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onEditWorkoutPlan: (WorkoutPlan) -> Unit,
    onDuplicateWorkoutPlan: (WorkoutPlan) -> Unit,
    onInspectExercise: (WorkoutExercise, WorkoutCategory) -> Unit,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onResetToday: () -> Unit
) {
    val context = LocalContext.current
    val activeTrainerSection by trainerViewModel.activeSection.collectAsStateWithLifecycle()
    val selectedTrainerCategory by trainerViewModel.selectedCategory.collectAsStateWithLifecycle()
    val trainerSearchQuery by trainerViewModel.searchQuery.collectAsStateWithLifecycle()
    val trainerDurationFilter by trainerViewModel.durationFilter.collectAsStateWithLifecycle()
    val trainerDifficultyFilter by trainerViewModel.difficultyFilter.collectAsStateWithLifecycle()
    val trainerFavoritesOnly by trainerViewModel.favoritesOnly.collectAsStateWithLifecycle()

    val onSaveReminders = remember(healthViewModel, context) {
        { enabled: Boolean, hour: Long, minute: Long, days: List<Long> ->
            healthViewModel.saveWorkoutReminderPrefs(enabled, hour, minute, days) {
                ReminderScheduler.scheduleWorkoutReminders(
                    context = context,
                    enabled = enabled,
                    hour = hour.toInt(),
                    minute = minute.toInt(),
                    daysOfWeek = days.map { it.toInt() }
                )
            }
        }
    }

    DiaryScreen(
        data = data,
        activeTrainerSection = activeTrainerSection,
        selectedTrainerCategory = selectedTrainerCategory,
        trainerSearchQuery = trainerSearchQuery,
        trainerDurationFilter = trainerDurationFilter,
        trainerDifficultyFilter = trainerDifficultyFilter,
        trainerFavoritesOnly = trainerFavoritesOnly,
        onSelectTrainerSection = trainerViewModel::selectSection,
        onSelectTrainerCategory = trainerViewModel::selectCategory,
        onTrainerSearchChange = trainerViewModel::updateSearchQuery,
        onSelectTrainerDurationFilter = trainerViewModel::selectDurationFilter,
        onSelectTrainerDifficultyFilter = trainerViewModel::selectDifficultyFilter,
        onToggleTrainerFavoritesOnly = trainerViewModel::toggleFavoritesOnly,
        onResetTrainerFilters = trainerViewModel::resetFilters,
        onOpenTrainerGenerator = onOpenTrainerGenerator,
        onOpenCustomBuilder = onOpenCustomBuilder,
        onEditWorkoutPlan = onEditWorkoutPlan,
        onDuplicateWorkoutPlan = onDuplicateWorkoutPlan,
        onToggleFavoritePlan = healthViewModel::toggleFavoritePlan,
        onToggleCourseDay = healthViewModel::toggleCourseDayCompleted,
        onStartWorkout = trainerViewModel::startWorkout,
        onInspectExercise = onInspectExercise,
        onAddScheduledSlot = healthViewModel::addScheduledWorkoutSlot,
        onRemoveScheduledSlot = healthViewModel::removeScheduledWorkoutSlot,
        onSaveReminders = onSaveReminders,
        onSaveIntervalTimerSession = healthViewModel::completeIntervalTimerSession,
        openTrainerSignal = openTrainerSignal,
        onShiftDate = healthViewModel::shiftSelectedDate,
        onResetToday = onResetToday,
        onQuickAddWater = healthViewModel::quickAddWater,
        onOpenSheet = onOpenSheet,
        onDeleteEntry = healthViewModel::deleteEntry,
        mealsListState = scrollStates.diaryMeals,
        waterListState = scrollStates.diaryWater,
        sleepListState = scrollStates.diarySleep,
        activityLogListState = scrollStates.diaryActivityLog,
        trainerListState = scrollStates.diaryTrainer,
        trainerSectionsRowState = scrollStates.trainerSectionsRow,
        trainerCategoriesRowState = scrollStates.trainerCategoriesRow,
        trainerExtraFiltersRowState = scrollStates.trainerExtraFiltersRow,
        calendarDaysRowState = scrollStates.calendarDaysRow
    )
}

@Composable
private fun AiCoachTabHost(
    data: com.example.ui.viewmodel.HealthDashboardData,
    aiViewModel: AiCoachViewModel,
    healthViewModel: HealthViewModel,
    scrollStates: AppScrollStateHolder
) {
    val reportState by aiViewModel.reportState.collectAsStateWithLifecycle()
    val activeAiRole by aiViewModel.activeRole.collectAsStateWithLifecycle()
    val aiResponseMode by aiViewModel.responseMode.collectAsStateWithLifecycle()
    val aiMessagesByRole by aiViewModel.messagesByRole.collectAsStateWithLifecycle()
    val streamingRole by aiViewModel.streamingRole.collectAsStateWithLifecycle()
    val streamingReply by aiViewModel.streamingReply.collectAsStateWithLifecycle()
    val chatError by aiViewModel.chatError.collectAsStateWithLifecycle()

    val healthSnapshot = remember(
        data.selectedDateKey,
        data.totalStepsToday,
        data.totalWaterTodayMl,
        data.sleepMinutesToday,
        data.sleepLogsToday,
        data.caloriesInToday,
        data.mealLogsToday,
        data.medicationDaySummary,
        data.latestBodyMetric,
        data.latestMoodToday,
        data.allLabResults,
        data.allWellnessLogs,
        data.extendedMetrics,
        data.wellnessScore
    ) {
        healthViewModel.buildAiHealthSnapshot()
    }

    AiCoachScreen(
        reportState = reportState,
        activeRole = activeAiRole,
        responseMode = aiResponseMode,
        messagesByRole = aiMessagesByRole,
        streamingRole = streamingRole,
        streamingReply = streamingReply,
        chatError = chatError,
        healthSnapshot = healthSnapshot,
        onSelectRole = aiViewModel::selectRole,
        onSelectResponseMode = aiViewModel::selectResponseMode,
        onGenerateReport = aiViewModel::generateReport,
        onSendQuestion = aiViewModel::sendQuestion,
        onClearChat = aiViewModel::clearActiveChat,
        chatListState = scrollStates.aiChat,
        reportListState = scrollStates.aiReport,
        rolesRowState = scrollStates.aiRolesRow
    )
}

@Composable
private fun WorkoutPlayerOverlay(
    trainerViewModel: TrainerViewModel,
    healthViewModel: HealthViewModel,
    currentDashboardData: com.example.ui.viewmodel.HealthDashboardData?,
    onInspectExercise: (WorkoutExercise, WorkoutCategory) -> Unit,
    onOpenSwapSheet: (WorkoutExercise, WorkoutCategory) -> Unit
) {
    val workoutPlayerState by trainerViewModel.playerState.collectAsStateWithLifecycle()
    val postWorkoutReviewState by trainerViewModel.postWorkoutReviewState.collectAsStateWithLifecycle()

    val playerState = workoutPlayerState ?: return
    ActiveWorkoutPlayerScreen(
        state = playerState,
        exerciseProgress = currentDashboardData?.trainerState?.exerciseProgress.orEmpty(),
        postWorkoutReviewState = postWorkoutReviewState,
        onTogglePause = trainerViewModel::togglePause,
        onToggleSound = trainerViewModel::toggleSound,
        onToggleVoice = trainerViewModel::toggleVoice,
        onToggleVideoExpanded = trainerViewModel::toggleVideoExpanded,
        onAddSeconds = trainerViewModel::addSeconds,
        onSkipPhase = trainerViewModel::skipPhase,
        onCompleteSet = trainerViewModel::completeCurrentSet,
        onPreviousExercise = trainerViewModel::previousExercise,
        onNextExercise = trainerViewModel::nextExercise,
        onUpdateWeight = trainerViewModel::updateWeight,
        onFinishNow = trainerViewModel::finishWorkoutNow,
        onInspectExercise = onInspectExercise,
        onOpenSwapSheet = onOpenSwapSheet,
        onConsumeCue = trainerViewModel::consumeAudioCue,
        onRequestPostWorkoutReview = { mins, kcal, feeling, note ->
            val provisionalOutcome = currentDashboardData?.let { data ->
                TrainerAnalyticsEngine.computeSessionOutcome(
                    plan = playerState.plan,
                    durationMinutes = mins,
                    caloriesBurned = kcal,
                    completedSets = playerState.completedSetsCount,
                    feelingRating = feeling,
                    recordedWeights = playerState.recordedWeights,
                    note = note,
                    dateKey = data.selectedDateKey,
                    trainerState = data.trainerState,
                    allSessionsBefore = data.workoutSessions
                ).session
            } ?: WorkoutSession(
                planId = playerState.plan.id,
                planTitle = playerState.plan.title,
                category = playerState.plan.category,
                dateKey = DateUtils.todayKey(),
                durationMinutes = mins,
                caloriesBurned = kcal,
                completedSets = playerState.completedSetsCount.toLong(),
                feelingRating = feeling.toLong(),
                note = note
            )
            trainerViewModel.requestPostWorkoutReview(
                session = provisionalOutcome,
                healthSnapshot = healthViewModel.buildAiHealthSnapshot()
            )
        },
        onScheduleTomorrow = { pid, title, cat ->
            healthViewModel.scheduleTomorrowPlan(pid, title, cat)
        },
        onSaveToDiary = { mins, kcal, feeling, note ->
            healthViewModel.completeWorkoutSession(
                plan = playerState.plan,
                durationMinutes = mins,
                caloriesBurned = kcal,
                completedSets = playerState.completedSetsCount,
                feelingRating = feeling,
                note = note,
                recordedWeights = playerState.recordedWeights,
                aiReview = (postWorkoutReviewState as? UiState.Success)?.data
            )
            trainerViewModel.dismissPlayer()
        },
        onDismiss = trainerViewModel::dismissPlayer
    )
}

@Composable
private fun PlanGeneratorOverlay(
    trainerViewModel: TrainerViewModel,
    healthViewModel: HealthViewModel,
    onDismiss: () -> Unit,
    onCloseAfterStart: () -> Unit
) {
    val planGenerationState by trainerViewModel.planGenerationState.collectAsStateWithLifecycle()
    AiPlanGeneratorSheet(
        generationState = planGenerationState,
        onGenerate = { category, difficulty, durationMinutes, equipment, wishes, exerciseCountRange ->
            trainerViewModel.generateWorkoutPlan(
                category = category,
                difficulty = difficulty,
                durationMinutes = durationMinutes,
                equipment = equipment,
                wishes = wishes,
                healthSnapshot = healthViewModel.buildAiHealthSnapshot(),
                exerciseCountRange = exerciseCountRange,
                onSaved = { generatedPlan ->
                    healthViewModel.saveWorkoutPlan(generatedPlan) { savedId ->
                        onCloseAfterStart()
                        trainerViewModel.clearPlanGenerationState()
                        trainerViewModel.startWorkout(generatedPlan.copy(id = savedId))
                    }
                }
            )
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun ExerciseDetailOverlay(
    exercise: WorkoutExercise,
    category: WorkoutCategory,
    trainerViewModel: TrainerViewModel,
    healthViewModel: HealthViewModel,
    onDismiss: () -> Unit
) {
    val breakdownStates by trainerViewModel.breakdownState.collectAsStateWithLifecycle()
    val key = exercise.id.ifBlank { exercise.name }
    ExerciseDetailSheet(
        exercise = exercise,
        categoryLabel = category.labelRu,
        breakdownState = breakdownStates[key],
        onRequestAiBreakdown = { forceRefresh ->
            trainerViewModel.loadExerciseBreakdown(
                exercise = exercise,
                categoryLabel = category.labelRu,
                healthSnapshot = healthViewModel.buildAiHealthSnapshot(),
                forceRefresh = forceRefresh
            )
        },
        onDismiss = onDismiss
    )
}
