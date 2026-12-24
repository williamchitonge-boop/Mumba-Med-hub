package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppRoute
import com.example.data.DrawerPage
import com.example.ui.MainViewModel
import com.example.ui.components.HubDrawerContent
import com.example.ui.components.HubModals
import com.example.ui.screens.*
import com.example.ui.theme.HubTheme
import com.example.ui.theme.MumbaMedHubTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.cloud.configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val appState by viewModel.appState.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val cloudState by viewModel.cloudState.collectAsStateWithLifecycle()
            val aiState by viewModel.aiState.collectAsStateWithLifecycle()
            val isDark = appState.theme == "dark"
            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                viewModel.cloud.attemptAutoSignIn(this@MainActivity)
                delay(1500)
                showSplash = false
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                )
            }

            MumbaMedHubTheme(darkTheme = isDark) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        !uiState.isStateLoaded -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(HubTheme.palette.bg),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = HubTheme.palette.accent)
                            }
                        }
                        !appState.onboardingCompleted -> {
                            OnboardingScreen(
                                initialLevel = appState.selectedAcademicLevel,
                                onContinue = { level ->
                                    viewModel.selectAcademicLevel(level, completeOnboarding = true)
                                }
                            )
                        }
                        else -> {
                            MumbaMedHubApp(
                                appState = appState,
                                uiState = uiState,
                                cloudState = cloudState,
                                aiState = aiState,
                                vm = viewModel
                            )
                        }
                    }

                    AnimatedVisibility(visible = showSplash, exit = fadeOut()) {
                        MedHubSplashScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun MedHubSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1628)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.medhub_logo),
                contentDescription = "MEDHUB logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(132.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "MEDHUB",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Created by MUMBA CHITONGE",
                color = Color(0xFFB5C7DD),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun MumbaMedHubApp(
    appState: com.example.data.AppState,
    uiState: com.example.ui.HubUiState,
    cloudState: com.example.cloud.CloudUiState,
    aiState: com.example.ai.AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.toasts.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Zero-permission SAF / Photo Picker launchers
    val vaultFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.handlePickedVaultFile(uri)
    }
    val occlusionImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.startOcclusionFromImage(uri)
    }
    val rowImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.attachImageToImportRow(uri)
    }
    val deckFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.loadImportFile(uri)
    }
    val backupExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val backupImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri)
    }
    val cardsExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportFlashcards(uri)
    }
    val cardsImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFlashcardsJson(uri)
    }

    val launchVaultPicker: (String, String, String) -> Unit = { courseId, category, topicId ->
        vm.prepareUpload(courseId, category, topicId)
        val mimeTypes = when (category) {
            "audio" -> arrayOf("audio/*")
            "video" -> arrayOf("video/*")
            "exams" -> arrayOf("application/pdf", "image/*", "*/*")
            else -> arrayOf("*/*")
        }
        vaultFilePicker.launch(mimeTypes)
    }

    // Back button behavior for drawer levels & secondary routes
    BackHandler(enabled = drawerState.isOpen) {
        if (uiState.drawerStack.size > 1) vm.popDrawer()
        else scope.launch { drawerState.close() }
    }
    val drugDetailOpen = uiState.activeDrugId != null || uiState.activeDiseaseId != null || uiState.activePrincipleId != null
    val healthDetailOpen = uiState.activeHealthTopicId != null
    BackHandler(
        enabled = !drawerState.isOpen &&
            uiState.route != AppRoute.HOME &&
            uiState.route != AppRoute.VIEWER &&
            uiState.activeCaseId == null &&
            !(uiState.route == AppRoute.DRUGS && drugDetailOpen) &&
            !(uiState.route == AppRoute.HEALTH_ED && healthDetailOpen)
    ) {
        vm.navigate(AppRoute.HOME)
    }

    val course = appState.courses.find { it.id == uiState.courseId } ?: appState.courses.first()
    val (barTitle, barSub, subTabs, activeSubTab) = when (uiState.route) {
        AppRoute.HOME -> Quad(
            "MEDHUB",
            com.example.data.shortLabelForLevel(appState.selectedAcademicLevel),
            emptyList(), ""
        )
        AppRoute.LIBRARY -> Quad(
            "Library & Vault",
            "${cloudState.officialResources.size} official · ${appState.files.size} on device",
            listOf(
                "official" to "Official",
                "decks" to "Decks",
                "uploads" to "My Uploads",
                "community" to "Community",
                "downloaded" to "Offline",
                "categories" to "Categories",
                "notes" to "Notes",
                "audio" to "Audio",
                "video" to "Video",
                "exams" to "Exams"
            ),
            uiState.libTab
        )
        AppRoute.COURSE -> Quad(
            course.name, "${course.code} · ${course.semester}",
            listOf("overview" to "Overview", "notes" to "Notes", "audio" to "Audio", "video" to "Video", "exams" to "Exams", "topics" to "Topics", "cards" to "Cards", "books" to "Books", "calc" to "CA Calc", "tips" to "Tips"),
            uiState.courseTab
        )
        AppRoute.CARDS -> Quad(
            "Flashcards", "${vm.dueCards().size} due · ${appState.cards.size} total",
            listOf("review" to "Review", "ai" to "AI Gen", "create" to "Basic", "occlusion" to "Occlusion", "import" to "Import", "decks" to "Decks"),
            uiState.cardsTab
        )
        AppRoute.DRUGS -> Quad(
            "Drug Library", "${com.example.data.DrugLibraryData.allDrugs.size} drugs · ${com.example.data.DrugLibraryData.diseaseTopics.size} disease topics",
            if (drugDetailOpen) emptyList() else listOf("search" to "Search", "diseases" to "Diseases", "principles" to "Principles", "guidelines" to "Guidelines", "saved" to "Saved"),
            uiState.drugTab
        )
        AppRoute.HEALTH_ED -> Quad(
            "Health Education", "${com.example.data.HealthEducationData.topics.size} prevention & public health topics",
            if (healthDetailOpen) emptyList() else listOf("explore" to "Explore", "saved" to "Saved"),
            uiState.healthTab
        )
        AppRoute.NOTES -> Quad("Notebook", "${appState.notes.size} personal study notes", emptyList(), "")
        AppRoute.QBANK -> Quad("Question Bank", "${appState.qbank.size} MCQs · ${appState.qbank.count { it.lastCorrect == true }} mastered", emptyList(), "")
        AppRoute.VIEWER -> Quad("Document Viewer", "", emptyList(), "")
        AppRoute.CALENDAR -> Quad(
            "Schedule", "2027 Calendar & Timetable",
            listOf("events" to "Calendar", "classes" to "Class", "timetable" to "Study", "today" to "Today"),
            uiState.calTab
        )
        AppRoute.CALC -> Quad("CA & Exam Calc", "40% CA · 60% Final · Combined Grades", emptyList(), "")
        AppRoute.ACHIEVEMENTS -> Quad("Achievements", "${appState.unlockedBadges.size} unlocked · Real study progress", emptyList(), "")
        AppRoute.DICTIONARY -> Quad("Medical Dictionary", "${appState.dictionary.size} verified terms", emptyList(), "")
        AppRoute.PERFORMANCE -> Quad("Performance", "${appState.attempts.size} logged assessments", emptyList(), "")
        AppRoute.CASES -> Quad("Clinical Cases", "${appState.cases.size} interactive cases", emptyList(), "")
        AppRoute.SETTINGS -> Quad(
            "Settings", "Theme, Weights & Backup",
            listOf("appearance" to "Appearance", "courses" to "Courses", "weights" to "Weights", "backup" to "Backup"),
            uiState.settingsTab
        )
        AppRoute.ADMIN_UPLOAD -> Quad(
            "Admin Upload Centre", "Official resources, decks & moderation",
            emptyList(), ""
        )
        AppRoute.AI_TUTOR -> Quad(
            "Mumba AI", "Medical study coach · Study aid only",
            emptyList(), ""
        )
        AppRoute.PRO_ACCESS -> Quad(
            "MEDHUB Pro", "Plans, daily AI credits & devices",
            emptyList(), ""
        )
        AppRoute.EXAM_PREP -> Quad(
            "Exam Prep Mode", "All courses · OSCE/Viva & Written SAQ",
            emptyList(), ""
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HubDrawerContent(
                appState = appState,
                uiState = uiState,
                cloudState = cloudState,
                vm = vm,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = p.bg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (uiState.route != AppRoute.VIEWER) {
                Column(modifier = Modifier.background(p.bgElev).statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                vm.resetDrawer()
                                scope.launch { drawerState.open() }
                            },
                            modifier = Modifier.testTag("open_drawer_btn")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.cd_open_menu), tint = p.text)
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                            Text(barTitle, color = p.text, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(barSub, color = p.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { vm.setShowSearchModal(true) }, modifier = Modifier.testTag("quick_search_btn")) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search), tint = p.text, modifier = Modifier.size(21.dp))
                        }
                        IconButton(onClick = { vm.setShowHistoryModal(true) }, modifier = Modifier.testTag("quick_history_btn")) {
                            Icon(Icons.Default.History, contentDescription = stringResource(R.string.cd_history), tint = p.text, modifier = Modifier.size(21.dp))
                        }
                        IconButton(onClick = { vm.setShowUploadModal(true) }, modifier = Modifier.testTag("quick_add_btn")) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_upload), tint = p.text, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { vm.toggleTheme() }, modifier = Modifier.testTag("quick_theme_btn")) {
                            Icon(
                                imageVector = if (p.isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = stringResource(R.string.cd_toggle_theme),
                                tint = p.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = p.border)
                    if (subTabs.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(p.bgElev),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(subTabs, key = { it.first }) { (tabId, tabLabel) ->
                                val active = tabId == activeSubTab
                                Column(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            when (uiState.route) {
                                                AppRoute.LIBRARY -> vm.setLibTab(tabId)
                                                AppRoute.COURSE -> vm.setCourseTab(tabId)
                                                AppRoute.CARDS -> vm.setCardsTab(tabId)
                                                AppRoute.DRUGS -> vm.setDrugTab(tabId)
                                                AppRoute.HEALTH_ED -> vm.setHealthTab(tabId)
                                                AppRoute.CALENDAR -> vm.setCalTab(tabId)
                                                AppRoute.SETTINGS -> vm.setSettingsTab(tabId)
                                                else -> Unit
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = tabLabel,
                                        color = if (active) p.accent else p.textMuted,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .height(2.dp)
                                            .width(if (active) 28.dp else 0.dp)
                                            .background(if (active) p.accent else Color.Transparent)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = p.border)
                    }
                }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
                    when (uiState.route) {
                        AppRoute.HOME -> HomeScreen(appState, uiState, vm)
                        AppRoute.LIBRARY -> LibraryScreen(appState, uiState, cloudState, vm, launchVaultPicker)
                        AppRoute.COURSE -> CourseScreen(appState, uiState, vm, launchVaultPicker)
                        AppRoute.CARDS -> FlashcardsScreen(
                            appState = appState,
                            uiState = uiState,
                            cloudState = cloudState,
                            aiState = aiState,
                            vm = vm,
                            onPickOcclusionImage = {
                                occlusionImgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickDeckFile = {
                                deckFilePicker.launch(arrayOf("text/*", "application/csv", "*/*"))
                            },
                            onPickRowImage = { rowIdx ->
                                vm.setPendingCardImgRow(rowIdx)
                                rowImgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onExportFlashcardsJson = { cardsExportPicker.launch("medhub_flashcards.json") },
                            onImportFlashcardsJson = { cardsImportPicker.launch(arrayOf("application/json", "*/*")) }
                        )
                        AppRoute.DRUGS -> DrugLibraryScreen(appState, uiState, vm)
                        AppRoute.HEALTH_ED -> HealthEducationScreen(appState, uiState, vm)
                        AppRoute.NOTES -> NotebookScreen(appState, uiState, vm)
                        AppRoute.QBANK -> QBankScreen(appState, uiState, cloudState, aiState, vm)
                        AppRoute.VIEWER -> {
                            val viewerFile = appState.files.find { it.id == uiState.viewerFileId }
                            if (viewerFile != null) {
                                EmbeddedViewerScreen(viewerFile, vm)
                            } else {
                                LaunchedEffect(Unit) { vm.closeEmbeddedViewer() }
                            }
                        }
                        AppRoute.CALENDAR -> CalendarScreen(appState, uiState, vm)
                        AppRoute.CALC -> CaCalcScreen(appState, uiState, vm, showPicker = true)
                        AppRoute.ACHIEVEMENTS -> AchievementsScreen(appState, uiState, vm)
                        AppRoute.DICTIONARY -> DictionaryScreen(appState, uiState, cloudState, aiState, vm)
                        AppRoute.PERFORMANCE -> PerformanceScreen(appState, vm)
                        AppRoute.CASES -> ClinicalCasesScreen(appState, uiState, cloudState, aiState, vm)
                        AppRoute.SETTINGS -> SettingsScreen(
                            appState = appState,
                            uiState = uiState,
                            vm = vm,
                            onExportBackup = { backupExportPicker.launch("medhub_backup.json") },
                            onImportBackup = { backupImportPicker.launch(arrayOf("application/json", "*/*")) }
                        )
                        AppRoute.ADMIN_UPLOAD -> AdminUploadScreen(appState, uiState, cloudState, aiState, vm)
                        AppRoute.AI_TUTOR -> AiTutorScreen(appState, cloudState, aiState, vm)
                        AppRoute.PRO_ACCESS -> ProAccessScreen(appState, cloudState, vm)
                        AppRoute.EXAM_PREP -> ExamPrepScreen(appState, cloudState, aiState, vm)
                    }
                }
            }
        }
    }

    HubModals(appState, uiState, cloudState, vm, launchVaultPicker)
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
