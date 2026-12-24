package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HubUiState(
    val route: AppRoute = AppRoute.HOME,
    val libTab: String = "official",
    val courseId: String = "anatomy",
    val courseTab: String = "overview",
    val cardsTab: String = "review",
    val calTab: String = "events",
    val settingsTab: String = "appearance",
    val dictLetter: String = "ALL",
    val dictSubject: String = "ALL",
    val dictCategory: String = "ALL",
    val dictQuery: String = "",
    val dictBookmarksOnly: Boolean = false,
    val achCat: String = "ALL",
    val caseFilterSpec: String = "ALL",
    val caseFilterDiff: String = "ALL",
    val caseFilterStat: String = "ALL",
    val activeCaseId: String? = null,
    val activeCaseStep: Int = 0,
    val drawerStack: List<DrawerPage> = listOf(DrawerPage.ROOT),
    val heroIdx: Int = 0,
    val fcIndex: Int = 0,
    val fcFlipped: Boolean = false,
    val fcFilterCourseId: String? = null,
    val fcQueueFilter: String = "all", // all | new | learning | review | mistakes
    val fcRevealedBoxIds: Set<String> = emptySet(),
    val importDraft: ImportDraft? = null,
    val editingImportRowIdx: Int? = null,
    val isImportingCards: Boolean = false,
    val importSummary: ImportSummary? = null,
    val occDraft: OcclusionDraft? = null,
    val pendingUploadCourseId: String = "anatomy",
    val pendingUploadCategory: String = "notes",
    val pendingUploadTopicId: String = "",
    val showSearchModal: Boolean = false,
    val showHistoryModal: Boolean = false,
    val showUploadModal: Boolean = false,
    val showNewCaseModal: Boolean = false,
    val showAddDictModal: Boolean = false,
    val showResetConfirm: Boolean = false,
    val fileActionTarget: VaultFile? = null,
    val pendingCardImgRowIdx: Int? = null,
    // Drug Library
    val drugTab: String = "search", // search | diseases | principles | guidelines | saved
    val drugQuery: String = "",
    val drugCategoryFilter: String = "ALL",
    val drugClassFilter: String = "ALL",
    val activeDrugId: String? = null,
    val activeDiseaseId: String? = null,
    val activePrincipleId: String? = null,
    // Embedded Viewer & Vault Library enhancements
    val viewerFileId: String? = null,
    val viewerReturnRoute: AppRoute = AppRoute.LIBRARY,
    val libSearchQuery: String = "",
    val libBookmarksOnly: Boolean = false,
    // Personal Notebook
    val noteSearchQuery: String = "",
    val noteFilterCourse: String = "ALL",
    val editingNoteId: String? = null,
    val showAddNoteDialog: Boolean = false,
    // Question Bank
    val qbankFilterCourse: String = "ALL",
    val qbankFilterMode: String = "all", // all | incorrect
    val showAddQBankDialog: Boolean = false,
    // Health Education & Prevention
    val healthTab: String = "explore", // explore | saved
    val healthQuery: String = "",
    val healthCategoryFilter: String = "ALL",
    val activeHealthTopicId: String? = null,
    // Cloud filters & Community submission dialog
    val cloudCourseFilter: String = "ALL",
    val cloudSemFilter: String = "ALL",
    val cloudSearchQuery: String = "",
    val communitySubmitTarget: VaultFile? = null,
    val adminTab: String = "upload", // upload | manage | decks | community
    // AI generator dialog toggles
    val showAiCaseModal: Boolean = false,
    val showAiMcqModal: Boolean = false,
    // Cold-start load guard so onboarding never flashes on returning users
    val isStateLoaded: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = StudyRepository(application)

    private val _appState = MutableStateFlow(AppState())
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    private val _uiState = MutableStateFlow(HubUiState())
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    val cloud: com.example.cloud.CloudStateController by lazy {
        com.example.cloud.CloudStateController(
            appContext = getApplication(),
            scope = viewModelScope,
            toast = { toast(it) },
            getCurrentCards = { _appState.value.cards },
            onAddDownloadedVaultFile = { vf ->
                mutateState("Downloaded ${vf.name}") { st ->
                    val filtered = st.files.filterNot { it.id == vf.id }
                    st.copy(files = listOf(vf) + filtered)
                }
            },
            onMarkPersonalFileCloudBacked = { fileId, storagePath ->
                mutateState("Backed up personal file to cloud") { st ->
                    st.copy(
                        files = st.files.map {
                            if (it.id == fileId) it.copy(storageSource = "cloud_personal", cloudStoragePath = storagePath) else it
                        }
                    )
                }
            },
            onApplyDeckCardsUpdate = { toAdd, toReplace, toRemoveIds, deckTitle, newCount, updatedCount, unchangedCount ->
                mutateState("Synced official deck \"$deckTitle\" (+$newCount new, $updatedCount updated)") { st ->
                    val kept = st.cards
                        .filterNot { it.id in toRemoveIds }
                        .map { toReplace[it.id] ?: it }
                    val deckExists = st.customDecks.any { it.name.equals(deckTitle, ignoreCase = true) }
                    val nextDecks = if (deckExists) st.customDecks else st.customDecks + CustomDeck("odk_${System.currentTimeMillis()}", deckTitle)
                    st.copy(cards = kept + toAdd, customDecks = nextDecks)
                }
                toast("Deck synced: +$newCount new, $updatedCount updated, $unchangedCount unchanged (SM-2 kept)")
            }
        )
    }

    val cloudState: StateFlow<com.example.cloud.CloudUiState>
        get() = cloud.state

    val ai: com.example.ai.MedHubAiController by lazy {
        com.example.ai.MedHubAiController(
            scope = viewModelScope,
            isSignedIn = { cloudState.value.user != null },
            canUseAiNow = { cloud.canUseAiNow() },
            onConsumeAiCredit = { cloud.recordAiCreditUsage() },
            toast = { toast(it) },
            onSaveFlashcards = { courseId, cards, deckLabel ->
                mutateState("AI generated ${cards.size} flashcards") { st ->
                    val nextDecks = if (deckLabel.isNotBlank() && st.customDecks.none { it.name.equals(deckLabel, ignoreCase = true) }) {
                        st.customDecks + CustomDeck("aidk_${System.currentTimeMillis()}", deckLabel)
                    } else st.customDecks
                    st.copy(cards = st.cards + cards, customDecks = nextDecks)
                }
                toast("Saved ${cards.size} AI flashcards to ${courseById(courseId).code}!")
            },
            onSaveDictTerm = { term ->
                mutateState("Saved AI dictionary term: ${term.term}") { st ->
                    if (st.dictionary.any { it.term.equals(term.term, ignoreCase = true) }) st
                    else st.copy(dictionary = st.dictionary + term)
                }
                toast("Saved \"${term.term}\" to offline dictionary")
            },
            onSaveClinicalCase = { newCase, openNow ->
                mutateState("AI generated clinical case: ${newCase.title}") { st ->
                    st.copy(cases = listOf(newCase) + st.cases)
                }
                _uiState.update {
                    it.copy(
                        showAiCaseModal = false,
                        activeCaseId = if (openNow) newCase.id else it.activeCaseId,
                        activeCaseStep = if (openNow) 0 else it.activeCaseStep
                    )
                }
                toast("Clinical case ready!")
            },
            onSaveMcqs = { courseId, questions ->
                mutateState("Mumba AI generated ${questions.size} MCQs") { st ->
                    st.copy(qbank = questions + st.qbank)
                }
                _uiState.update { it.copy(showAiMcqModal = false) }
                toast("Saved ${questions.size} MCQ(s) to ${courseById(courseId).code} Question Bank!")
            }
        )
    }

    val aiState: StateFlow<com.example.ai.AiUiState>
        get() = ai.state

    init {
        viewModelScope.launch {
            val loaded = repo.loadState()
            _appState.value = loaded
            val levelCourses = coursesForLevel(loaded.courses, loaded.selectedAcademicLevel)
            val initialCourse = levelCourses.firstOrNull()?.id ?: loaded.courses.firstOrNull()?.id ?: "anatomy"
            _uiState.update {
                it.copy(
                    isStateLoaded = true,
                    courseId = initialCourse,
                    pendingUploadCourseId = initialCourse
                )
            }
        }
    }

    private fun toast(msg: String) {
        _toasts.tryEmit(msg)
    }

    private fun mutateState(historyLog: String? = null, transform: (AppState) -> AppState) {
        var unlockedName: String? = null
        _appState.update { current ->
            var next = transform(current)
            if (historyLog != null) {
                val today = todayIso()
                val dates = if (next.studyDates.contains(today)) next.studyDates else (next.studyDates + today).sorted()
                val hist = (listOf(HistoryItem(historyLog, nowReadable())) + next.history).take(40)
                next = next.copy(studyDates = dates, history = hist)
            }
            val achievements = computeAchievements(next)
            val newlyUnlocked = achievements.filter { it.cur >= it.goal && it.id !in next.unlockedBadges }
            if (newlyUnlocked.isNotEmpty()) {
                unlockedName = newlyUnlocked.first().name
                next = next.copy(unlockedBadges = next.unlockedBadges + newlyUnlocked.map { it.id })
            }
            next
        }
        val snapshot = _appState.value
        viewModelScope.launch { repo.saveState(snapshot) }
        if (unlockedName != null && historyLog != null) {
            toast("Badge Unlocked: $unlockedName!")
        }
    }

    // ===== ACADEMIC LEVEL PERSONALISATION =====
    fun levelCourses(state: AppState = _appState.value): List<Course> =
        coursesForLevel(state.courses, state.selectedAcademicLevel)

    fun levelCourseIds(state: AppState = _appState.value): Set<String> =
        levelCourses(state).map { it.id }.toSet()

    fun selectAcademicLevel(level: String, completeOnboarding: Boolean = true) {
        val validLevel = if (level == LEVEL_YEAR_2) LEVEL_YEAR_2 else LEVEL_YEAR_3
        val label = shortLabelForLevel(validLevel)
        mutateState("Set academic level: $label") { st ->
            st.copy(
                selectedAcademicLevel = validLevel,
                onboardingCompleted = if (completeOnboarding) true else st.onboardingCompleted,
                stage = label
            )
        }
        val targetCourses = coursesForLevel(_appState.value.courses, validLevel)
        val firstId = targetCourses.firstOrNull()?.id ?: _uiState.value.courseId
        _uiState.update {
            it.copy(
                courseId = firstId,
                pendingUploadCourseId = firstId,
                fcFilterCourseId = null,
                fcIndex = 0,
                fcFlipped = false,
                noteFilterCourse = "ALL",
                qbankFilterCourse = "ALL",
                route = if (completeOnboarding && !it.isStateLoaded) AppRoute.HOME else it.route
            )
        }
        toast("Switched to $label")
    }

    fun courseById(id: String): Course =
        _appState.value.courses.find { it.id == id } ?: _appState.value.courses.first()

    fun dueCards(courseId: String? = null): List<Flashcard> {
        val t = todayIso()
        val ids = levelCourseIds()
        return _appState.value.cards.filter {
            (if (courseId != null) it.courseId == courseId else it.courseId in ids) &&
                (it.nextDue.isBlank() || it.nextDue <= t)
        }
    }

    fun filteredReviewCards(courseId: String? = null, queueFilter: String = "all"): List<Flashcard> {
        val t = todayIso()
        val ids = levelCourseIds()
        val base = _appState.value.cards.filter { if (courseId != null) it.courseId == courseId else it.courseId in ids }
        return when (queueFilter) {
            "new" -> base.filter { it.reviews == 0 }
            "learning" -> base.filter { it.reviews > 0 && it.interval <= 2 }
            "review" -> base.filter { it.reviews > 0 && it.interval > 2 && (it.nextDue.isBlank() || it.nextDue <= t) }
            "mistakes" -> base.filter { it.lastRatedHard || it.lapses > 0 }
            else -> base.filter { it.nextDue.isBlank() || it.nextDue <= t }
        }
    }

    fun dueTopics(): List<StudyTopic> {
        val t = todayIso()
        val ids = levelCourseIds()
        return _appState.value.topics.filter {
            it.courseId in ids && (it.status != "Revised" || (it.nextDue.isNotBlank() && it.nextDue <= t))
        }
    }

    // ===== HEALTH EDUCATION & PREVENTION =====
    fun setHealthTab(tab: String) = _uiState.update { it.copy(healthTab = tab, activeHealthTopicId = null) }
    fun setHealthQuery(q: String) = _uiState.update { it.copy(healthQuery = q) }
    fun setHealthCategoryFilter(cat: String) = _uiState.update { it.copy(healthCategoryFilter = cat) }
    fun openHealthTopic(id: String) = _uiState.update { it.copy(route = AppRoute.HEALTH_ED, activeHealthTopicId = id) }
    fun closeHealthTopic() = _uiState.update { it.copy(activeHealthTopicId = null) }

    fun toggleHealthBookmark(id: String) {
        var added = false
        mutateState { st ->
            val current = st.bookmarkedHealthIds
            val next = if (id in current) current - id else { added = true; listOf(id) + current }
            st.copy(bookmarkedHealthIds = next)
        }
        toast(if (added) "Saved to Health Education bookmarks" else "Removed from bookmarks")
    }

    // ===== NAVIGATION & UI =====
    fun navigate(
        route: AppRoute,
        libTab: String? = null,
        courseId: String? = null,
        courseTab: String? = null,
        cardsTab: String? = null,
        calTab: String? = null,
        settingsTab: String? = null,
        drugTab: String? = null,
        clearActiveCase: Boolean = false
    ) {
        _uiState.update {
            it.copy(
                route = route,
                libTab = libTab ?: it.libTab,
                courseId = courseId ?: it.courseId,
                courseTab = courseTab ?: it.courseTab,
                cardsTab = cardsTab ?: it.cardsTab,
                calTab = calTab ?: it.calTab,
                settingsTab = settingsTab ?: it.settingsTab,
                drugTab = drugTab ?: it.drugTab,
                activeCaseId = if (clearActiveCase) null else it.activeCaseId,
                activeDrugId = if (route == AppRoute.DRUGS && drugTab != null) null else it.activeDrugId,
                activeDiseaseId = if (route == AppRoute.DRUGS && drugTab != null) null else it.activeDiseaseId,
                activePrincipleId = if (route == AppRoute.DRUGS && drugTab != null) null else it.activePrincipleId,
                fcFilterCourseId = if (route == AppRoute.CARDS && cardsTab == "review") null else it.fcFilterCourseId,
                fcFlipped = false,
                fcRevealedBoxIds = emptySet()
            )
        }
    }

    fun setLibTab(tab: String) = _uiState.update { it.copy(libTab = tab) }
    fun setLibSearchQuery(q: String) = _uiState.update { it.copy(libSearchQuery = q) }
    fun toggleLibBookmarksOnly() = _uiState.update { it.copy(libBookmarksOnly = !it.libBookmarksOnly) }
    fun setCloudFilters(courseId: String? = null, semester: String? = null, query: String? = null) = _uiState.update {
        it.copy(
            cloudCourseFilter = courseId ?: it.cloudCourseFilter,
            cloudSemFilter = semester ?: it.cloudSemFilter,
            cloudSearchQuery = query ?: it.cloudSearchQuery
        )
    }
    fun setCommunitySubmitTarget(file: VaultFile?) = _uiState.update { it.copy(communitySubmitTarget = file) }
    fun setAdminTab(tab: String) = _uiState.update { it.copy(adminTab = tab) }
    fun setCourseTab(tab: String) = _uiState.update { it.copy(courseTab = tab) }
    fun setCardsTab(tab: String) = _uiState.update { it.copy(cardsTab = tab, fcFlipped = false, fcRevealedBoxIds = emptySet()) }
    fun setCalTab(tab: String) = _uiState.update { it.copy(calTab = tab) }
    fun setSettingsTab(tab: String) = _uiState.update { it.copy(settingsTab = tab) }
    fun setCalcCourse(courseId: String) = _uiState.update { it.copy(courseId = courseId) }

    fun pushDrawer(page: DrawerPage) = _uiState.update { it.copy(drawerStack = it.drawerStack + page) }
    fun popDrawer() = _uiState.update {
        it.copy(drawerStack = if (it.drawerStack.size > 1) it.drawerStack.dropLast(1) else it.drawerStack)
    }
    fun resetDrawer() = _uiState.update { it.copy(drawerStack = listOf(DrawerPage.ROOT)) }

    fun setHeroIdx(idx: Int) = _uiState.update { it.copy(heroIdx = ((idx % 4) + 4) % 4) }

    fun setShowSearchModal(show: Boolean) = _uiState.update { it.copy(showSearchModal = show) }
    fun setShowHistoryModal(show: Boolean) = _uiState.update { it.copy(showHistoryModal = show) }
    fun setShowUploadModal(show: Boolean) = _uiState.update { it.copy(showUploadModal = show) }
    fun setShowNewCaseModal(show: Boolean) = _uiState.update { it.copy(showNewCaseModal = show) }
    fun setShowAddDictModal(show: Boolean) = _uiState.update { it.copy(showAddDictModal = show) }
    fun setShowResetConfirm(show: Boolean) = _uiState.update { it.copy(showResetConfirm = show) }
    fun setFileActionTarget(file: VaultFile?) = _uiState.update { it.copy(fileActionTarget = file) }

    fun toggleTheme() {
        val nextTheme = if (_appState.value.theme == "dark") "light" else "dark"
        mutateState { it.copy(theme = nextTheme) }
        toast("Switched to $nextTheme mode")
    }

    // ===== VAULT FILES & EMBEDDED VIEWER =====
    fun isFileOffline(file: VaultFile): Boolean = repo.isLocalFileAvailable(file.localPath)
    fun vaultStorageFormatted(): String = fmtSize(repo.vaultTotalBytes())

    fun prepareUpload(courseId: String, category: String, topicId: String = "") {
        _uiState.update {
            it.copy(
                pendingUploadCourseId = courseId,
                pendingUploadCategory = category,
                pendingUploadTopicId = topicId,
                showUploadModal = false
            )
        }
    }

    fun handlePickedVaultFile(uri: Uri) {
        val ui = _uiState.value
        val courseId = ui.pendingUploadCourseId
        val category = ui.pendingUploadCategory
        val topicId = ui.pendingUploadTopicId
        viewModelScope.launch {
            val file = repo.copyUriToVault(uri, courseId, topicId, category)
            if (file != null) {
                val duplicateExists = _appState.value.files.any {
                    it.name.equals(file.name, ignoreCase = true) && it.size == file.size
                }
                val cName = courseById(courseId).name
                mutateState("Uploaded ${file.name} to $cName") { st ->
                    st.copy(files = listOf(file) + st.files)
                }
                _uiState.update { it.copy(pendingUploadTopicId = "") }
                if (duplicateExists) {
                    toast("Added \"${file.name}\" (duplicate filename/size detected)")
                } else {
                    toast("Added \"${file.name}\"")
                }
            } else {
                toast("Could not read selected file")
            }
        }
    }

    fun openFile(file: VaultFile) {
        val prevRoute = if (_uiState.value.route == AppRoute.VIEWER) _uiState.value.viewerReturnRoute else _uiState.value.route
        val now = nowReadable()
        mutateState("Opened ${file.name}") { st ->
            st.copy(
                files = st.files.map { if (it.id == file.id) it.copy(lastOpenedAt = now) else it }
            )
        }
        _uiState.update {
            it.copy(
                viewerFileId = file.id,
                viewerReturnRoute = prevRoute,
                route = AppRoute.VIEWER
            )
        }
    }

    fun openFileExternal(file: VaultFile) {
        if (!repo.openVaultFileExternal(file)) {
            toast("No external app found to open this file type")
        }
    }

    fun closeEmbeddedViewer() {
        _uiState.update {
            it.copy(
                route = it.viewerReturnRoute,
                viewerFileId = null
            )
        }
    }

    fun toggleFileBookmark(fileId: String) {
        mutateState { st ->
            st.copy(
                files = st.files.map { if (it.id == fileId) it.copy(bookmarked = !it.bookmarked) else it }
            )
        }
    }

    fun updateFileProgress(fileId: String, pageIdx: Int, totalPages: Int) {
        if (totalPages <= 0) return
        val pct = (((pageIdx + 1).toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(0, 100)
        mutateState { st ->
            st.copy(
                files = st.files.map {
                    if (it.id == fileId) it.copy(lastPage = pageIdx, totalPages = totalPages, progressPercent = pct) else it
                }
            )
        }
    }

    fun deleteFile(file: VaultFile) {
        repo.deleteLocalFile(file.localPath)
        mutateState("Removed local copy: ${file.name}") { st ->
            st.copy(files = st.files.filterNot { it.id == file.id })
        }
        _uiState.update { it.copy(fileActionTarget = null) }
        val note = if (file.storageSource == "official_download") " (cloud copy remains intact)" else ""
        toast("Removed \"${file.name}\"$note")
    }

    fun renameVaultFile(fileId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        mutateState("Renamed file to $clean") { st ->
            st.copy(files = st.files.map { if (it.id == fileId) it.copy(name = clean) else it })
        }
        _uiState.update { it.copy(fileActionTarget = null) }
        toast("Renamed to \"$clean\"")
    }

    fun findDownloadedOfficial(officialResourceId: String): VaultFile? =
        _appState.value.files.find { it.officialResourceId == officialResourceId && repo.isLocalFileAvailable(it.localPath) }

    // ===== DRUG LIBRARY =====
    fun setDrugTab(tab: String) = _uiState.update {
        it.copy(drugTab = tab, activeDrugId = null, activeDiseaseId = null, activePrincipleId = null)
    }

    fun setDrugQuery(q: String) = _uiState.update { it.copy(drugQuery = q) }

    fun setDrugFilters(category: String? = null, drugClass: String? = null) = _uiState.update {
        it.copy(
            drugCategoryFilter = category ?: it.drugCategoryFilter,
            drugClassFilter = drugClass ?: it.drugClassFilter
        )
    }

    fun commitDrugSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        mutateState { st ->
            val updated = (listOf(clean) + st.drugState.searchHistory.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
            st.copy(drugState = st.drugState.copy(searchHistory = updated))
        }
    }

    fun clearDrugSearchHistory() {
        mutateState { st -> st.copy(drugState = st.drugState.copy(searchHistory = emptyList())) }
    }

    private fun pushDrugRecent(key: String) {
        mutateState { st ->
            val recents = (listOf(key) + st.drugState.recentIds.filterNot { it == key }).take(20)
            st.copy(drugState = st.drugState.copy(recentIds = recents))
        }
    }

    fun openDrugProfile(drugId: String) {
        pushDrugRecent("drug:$drugId")
        _uiState.update {
            it.copy(
                route = AppRoute.DRUGS,
                activeDrugId = drugId,
                activeDiseaseId = null,
                activePrincipleId = null
            )
        }
    }

    fun openDiseaseTopic(diseaseId: String) {
        pushDrugRecent("disease:$diseaseId")
        _uiState.update {
            it.copy(
                route = AppRoute.DRUGS,
                activeDiseaseId = diseaseId,
                activeDrugId = null,
                activePrincipleId = null
            )
        }
    }

    fun openPharmPrinciple(principleId: String) {
        _uiState.update {
            it.copy(
                route = AppRoute.DRUGS,
                activePrincipleId = principleId,
                activeDrugId = null,
                activeDiseaseId = null
            )
        }
    }

    fun closeDrugDetail() = _uiState.update {
        it.copy(activeDrugId = null, activeDiseaseId = null, activePrincipleId = null)
    }

    fun toggleDrugBookmark(key: String) {
        var added = false
        mutateState { st ->
            val current = st.drugState.bookmarkedIds
            val next = if (key in current) current - key else { added = true; listOf(key) + current }
            st.copy(drugState = st.drugState.copy(bookmarkedIds = next))
        }
        toast(if (added) "Saved to Drug Library bookmarks" else "Removed from bookmarks")
    }

    // ===== COURSE TOPICS / BOOKS / CHANNELS / TIPS =====
    fun addTopic(courseId: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val tp = StudyTopic(
            id = "tp_${System.currentTimeMillis()}",
            courseId = courseId,
            title = clean,
            status = "Pending",
            nextDue = todayIso()
        )
        mutateState("Added topic \"$clean\"") { it.copy(topics = listOf(tp) + it.topics) }
    }

    fun updateTopicStatus(topicId: String, status: String) {
        val days = when (status) {
            "Pending" -> 0
            "Notes Reviewed" -> 2
            "Cards Made" -> 4
            else -> 7
        }
        var topicTitle = ""
        mutateState("Marked topic as $status") { st ->
            st.copy(
                topics = st.topics.map { tp ->
                    if (tp.id == topicId) {
                        topicTitle = tp.title
                        tp.copy(status = status, lastReviewed = todayIso(), nextDue = addDaysIso(days), interval = days)
                    } else tp
                }
            )
        }
        if (topicTitle.isNotEmpty()) toast("$topicTitle -> $status")
    }

    fun deleteTopic(topicId: String) {
        mutateState { st -> st.copy(topics = st.topics.filterNot { it.id == topicId }) }
    }

    fun addBook(courseId: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        mutateState { st ->
            st.copy(courses = st.courses.map { if (it.id == courseId) it.copy(books = it.books + clean) else it })
        }
    }

    fun removeBook(courseId: String, index: Int) {
        mutateState { st ->
            st.copy(
                courses = st.courses.map { c ->
                    if (c.id == courseId && index in c.books.indices) {
                        c.copy(books = c.books.toMutableList().also { it.removeAt(index) })
                    } else c
                }
            )
        }
    }

    fun addChannel(courseId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutateState { st ->
            st.copy(courses = st.courses.map { if (it.id == courseId) it.copy(channels = it.channels + clean) else it })
        }
    }

    fun removeChannel(courseId: String, index: Int) {
        mutateState { st ->
            st.copy(
                courses = st.courses.map { c ->
                    if (c.id == courseId && index in c.channels.indices) {
                        c.copy(channels = c.channels.toMutableList().also { it.removeAt(index) })
                    } else c
                }
            )
        }
    }

    fun saveCourseTips(courseId: String, tips: String) {
        mutateState { st ->
            st.copy(courses = st.courses.map { if (it.id == courseId) it.copy(tips = tips) else it })
        }
        toast("Study tips saved")
    }

    // ===== FLASHCARDS & REVISION QUEUES =====
    fun setFcQueueFilter(filter: String) = _uiState.update {
        it.copy(fcQueueFilter = filter, fcIndex = 0, fcFlipped = false, fcRevealedBoxIds = emptySet())
    }

    fun flipCard() = _uiState.update {
        // Note: Do NOT auto-reveal occlusion boxes when flipping — each box maintains its own state.
        it.copy(fcFlipped = !it.fcFlipped)
    }

    fun toggleRevealBox(boxId: String) = _uiState.update {
        val next = if (boxId in it.fcRevealedBoxIds) it.fcRevealedBoxIds - boxId else it.fcRevealedBoxIds + boxId
        it.copy(fcRevealedBoxIds = next)
    }

    fun revealAllBoxes(boxIds: List<String>) = _uiState.update {
        it.copy(fcRevealedBoxIds = boxIds.toSet())
    }

    fun hideAllBoxes() = _uiState.update {
        it.copy(fcRevealedBoxIds = emptySet())
    }

    fun rateCard(cardId: String, days: Int) {
        mutateState("Reviewed flashcard (${days}d)") { st ->
            st.copy(
                cards = st.cards.map { cd ->
                    if (cd.id == cardId) {
                        val isHard = days == 1
                        cd.copy(
                            nextDue = addDaysIso(days),
                            interval = days,
                            reviews = cd.reviews + 1,
                            lapses = if (isHard) cd.lapses + 1 else cd.lapses,
                            lastRatedHard = isHard
                        )
                    } else cd
                }
            )
        }
        _uiState.update { it.copy(fcFlipped = false, fcIndex = 0, fcRevealedBoxIds = emptySet()) }
    }

    fun openDeck(courseId: String) {
        _uiState.update {
            it.copy(
                route = AppRoute.CARDS,
                cardsTab = "review",
                fcFilterCourseId = courseId,
                fcQueueFilter = "all",
                fcIndex = 0,
                fcFlipped = false,
                fcRevealedBoxIds = emptySet()
            )
        }
    }

    fun createFlashcard(courseId: String, front: String, back: String, extra: String, topicTag: String = "") {
        val f = front.trim()
        val b = back.trim()
        if (f.isEmpty() || b.isEmpty()) {
            toast("Enter question and answer")
            return
        }
        val card = Flashcard(
            id = "c_${System.currentTimeMillis()}_${(10..99).random()}",
            courseId = courseId,
            front = f,
            back = b,
            extra = extra.trim(),
            topicTag = topicTag.trim(),
            nextDue = todayIso()
        )
        mutateState("Created flashcard") { st -> st.copy(cards = st.cards + card) }
        toast("Flashcard saved!")
    }

    fun deleteFlashcard(cardId: String) {
        val card = _appState.value.cards.find { it.id == cardId }
        if (card != null && card.imgPath.isNotBlank()) repo.deleteLocalFile(card.imgPath)
        mutateState { st -> st.copy(cards = st.cards.filterNot { it.id == cardId }) }
    }

    fun exportFlashcards(uri: Uri) {
        val jsonText = repo.exportFlashcardsJson(_appState.value.cards)
        viewModelScope.launch {
            if (repo.writeTextToUri(uri, jsonText)) {
                toast("Exported ${_appState.value.cards.size} flashcards!")
            } else {
                toast("Failed to export flashcards")
            }
        }
    }

    fun importFlashcardsJson(uri: Uri) {
        viewModelScope.launch {
            val result = repo.readTextFromUri(uri)
            val imported = result?.second?.let { repo.parseFlashcardsJson(it) }
            if (imported.isNullOrEmpty()) {
                toast("No valid flashcards found in JSON file")
                return@launch
            }
            val existingIds = _appState.value.cards.map { it.id }.toSet()
            val toAdd = imported.mapIndexed { idx, cd ->
                if (cd.id in existingIds || cd.id.isBlank()) {
                    cd.copy(id = "fci_${System.currentTimeMillis()}_$idx")
                } else cd
            }
            mutateState("Imported ${toAdd.size} flashcards (JSON)") { st ->
                st.copy(cards = st.cards + toAdd)
            }
            toast("Imported ${toAdd.size} card(s) from JSON!")
        }
    }

    // ===== IMAGE OCCLUSION =====
    fun startOcclusionFromImage(uri: Uri) {
        val courseId = _uiState.value.courseId
        viewModelScope.launch {
            val path = repo.copyImageToVault(uri)
            if (path != null) {
                _uiState.update {
                    it.copy(occDraft = OcclusionDraft(imagePath = path, courseId = courseId))
                }
            } else {
                toast("Could not load selected image")
            }
        }
    }

    fun openEditOcclusionCard(cardId: String) {
        val card = _appState.value.cards.find { it.id == cardId } ?: return
        if (card.imgPath.isBlank()) return
        val boxesWithIds = card.occBoxes.mapIndexed { i, b ->
            if (b.id.isBlank()) b.copy(id = "box_${System.currentTimeMillis()}_$i") else b
        }
        _uiState.update {
            it.copy(
                cardsTab = "occlusion",
                occDraft = OcclusionDraft(
                    imagePath = card.imgPath,
                    courseId = card.courseId,
                    title = card.front,
                    boxes = boxesWithIds,
                    editingCardId = card.id
                )
            )
        }
    }

    fun updateOcclusionCourse(courseId: String) =
        _uiState.update { it.copy(occDraft = it.occDraft?.copy(courseId = courseId)) }

    fun updateOcclusionTitle(title: String) =
        _uiState.update { it.copy(occDraft = it.occDraft?.copy(title = title)) }

    fun addOcclusionBox(box: OcclusionBox) {
        _uiState.update {
            val d = it.occDraft ?: return@update it
            val boxId = box.id.ifBlank { "box_${System.currentTimeMillis()}_${d.boxes.size}" }
            val nextLabel = box.label.ifBlank { "Label ${d.boxes.size + 1}" }
            it.copy(occDraft = d.copy(boxes = d.boxes + box.copy(id = boxId, label = nextLabel)))
        }
    }

    fun updateOcclusionBoxLabel(boxId: String, label: String) {
        _uiState.update {
            val d = it.occDraft ?: return@update it
            val updated = d.boxes.map { b -> if (b.id == boxId) b.copy(label = label) else b }
            it.copy(occDraft = d.copy(boxes = updated))
        }
    }

    fun deleteOcclusionBox(boxId: String) {
        _uiState.update {
            val d = it.occDraft ?: return@update it
            it.copy(occDraft = d.copy(boxes = d.boxes.filterNot { b -> b.id == boxId }))
        }
    }

    fun undoOcclusionBox() =
        _uiState.update {
            val d = it.occDraft ?: return@update it
            it.copy(occDraft = d.copy(boxes = if (d.boxes.isNotEmpty()) d.boxes.dropLast(1) else d.boxes))
        }

    fun clearOcclusionDraft() {
        val d = _uiState.value.occDraft
        if (d != null && d.editingCardId == null) {
            repo.deleteLocalFile(d.imagePath)
        }
        _uiState.update { it.copy(occDraft = null) }
    }

    fun saveOcclusionCard() {
        val d = _uiState.value.occDraft ?: return
        if (d.boxes.isEmpty()) {
            toast("Draw at least one occlusion box first")
            return
        }
        val title = d.title.trim().ifEmpty { "Image Occlusion (${d.boxes.size} labels)" }
        val editId = d.editingCardId
        if (editId != null) {
            mutateState("Updated image occlusion card") { st ->
                st.copy(
                    cards = st.cards.map { cd ->
                        if (cd.id == editId) {
                            cd.copy(
                                courseId = d.courseId,
                                front = title,
                                back = "Tap each occlusion box individually (${d.boxes.size} labels)",
                                occBoxes = d.boxes
                            )
                        } else cd
                    }
                )
            }
            _uiState.update { it.copy(occDraft = null, cardsTab = "review", fcRevealedBoxIds = emptySet()) }
            toast("Occlusion card updated!")
        } else {
            val card = Flashcard(
                id = "occ_${System.currentTimeMillis()}",
                courseId = d.courseId,
                front = title,
                back = "Tap each occlusion box individually (${d.boxes.size} labels)",
                extra = "Image occlusion diagram — each label toggles independently",
                imgPath = d.imagePath,
                occBoxes = d.boxes,
                nextDue = todayIso()
            )
            mutateState("Created image occlusion card") { st -> st.copy(cards = st.cards + card) }
            _uiState.update { it.copy(occDraft = null, cardsTab = "review", fcRevealedBoxIds = emptySet()) }
            toast("Occlusion card saved!")
        }
    }

    // ===== ANKI BULK IMPORT =====
    fun loadImportFile(uri: Uri) {
        viewModelScope.launch {
            val result = repo.readTextFromUri(uri)
            if (result == null) {
                toast("Could not read deck file")
                return@launch
            }
            val (fileName, rawText) = result
            buildImportDraft(fileName, rawText, null)
        }
    }

    fun buildImportDraft(fileName: String, rawText: String, sepOverride: Char?) {
        val sep = sepOverride ?: detectSeparator(rawText)
        val parsed = parseDelimitedText(rawText, sep)
        val maxCols = parsed.maxOfOrNull { it.size } ?: 0
        val existingFronts = _appState.value.cards.map { it.front.trim().lowercase() }.toSet()
        val rows = parsed.mapIndexed { idx, cols ->
            ImportRow(
                id = "imp_$idx",
                cols = cols.toMutableList(),
                duplicate = cols.firstOrNull()?.trim()?.lowercase()?.let { it in existingFronts } ?: false
            )
        }
        _uiState.update {
            it.copy(
                importDraft = ImportDraft(
                    fileName = fileName,
                    rawText = rawText,
                    sep = sep,
                    maxCols = maxCols,
                    frontCol = 0,
                    backCol = if (maxCols > 1) 1 else -1,
                    extraCol = if (maxCols > 2) 2 else -1,
                    rows = rows,
                    targetDeck = it.courseId
                ),
                editingImportRowIdx = null
            )
        }
    }

    fun updateImportSeparator(sep: Char) {
        val d = _uiState.value.importDraft ?: return
        buildImportDraft(d.fileName, d.rawText, sep)
    }

    fun updateImportMapping(front: Int? = null, back: Int? = null, extra: Int? = null) {
        _uiState.update {
            val d = it.importDraft ?: return@update it
            val fCol = front ?: d.frontCol
            val existingFronts = _appState.value.cards.map { c -> c.front.trim().lowercase() }.toSet()
            val refreshed = d.rows.map { r ->
                val fVal = r.cols.getOrNull(fCol)?.trim()?.lowercase().orEmpty()
                r.copy(duplicate = fVal.isNotEmpty() && fVal in existingFronts)
            }
            it.copy(
                importDraft = d.copy(
                    frontCol = fCol,
                    backCol = back ?: d.backCol,
                    extraCol = extra ?: d.extraCol,
                    rows = refreshed
                )
            )
        }
    }

    fun updateImportTargetDeck(targetDeck: String) =
        _uiState.update { it.copy(importDraft = it.importDraft?.copy(targetDeck = targetDeck)) }

    fun updateImportNewDeckName(name: String) =
        _uiState.update { it.copy(importDraft = it.importDraft?.copy(newDeckName = name)) }

    fun toggleImportSkipDuplicates(skip: Boolean) =
        _uiState.update { it.copy(importDraft = it.importDraft?.copy(skipDuplicates = skip)) }

    fun toggleImportRowKeep(idx: Int) {
        _uiState.update {
            val d = it.importDraft ?: return@update it
            val rows = d.rows.mapIndexed { i, r -> if (i == idx) r.copy(keep = !r.keep) else r }
            it.copy(importDraft = d.copy(rows = rows))
        }
    }

    fun toggleImportRowSelect(idx: Int) {
        _uiState.update {
            val d = it.importDraft ?: return@update it
            val rows = d.rows.mapIndexed { i, r -> if (i == idx) r.copy(selected = !r.selected) else r }
            it.copy(importDraft = d.copy(rows = rows))
        }
    }

    fun selectAllImportRows(selected: Boolean) {
        _uiState.update {
            val d = it.importDraft ?: return@update it
            val rows = d.rows.map { r -> r.copy(selected = selected, keep = selected) }
            it.copy(importDraft = d.copy(rows = rows))
        }
    }

    fun setEditingImportRow(idx: Int?) = _uiState.update { it.copy(editingImportRowIdx = idx) }

    fun updateImportRowCols(idx: Int, frontVal: String, backVal: String, extraVal: String) {
        _uiState.update {
            val d = it.importDraft ?: return@update it
            val existingFronts = _appState.value.cards.map { c -> c.front.trim().lowercase() }.toSet()
            val rows = d.rows.mapIndexed { i, r ->
                if (i != idx) r
                else {
                    val cols = r.cols.toMutableList()
                    val maxNeeded = maxOf(d.frontCol, d.backCol, d.extraCol) + 1
                    while (cols.size < maxNeeded) cols.add("")
                    if (d.frontCol >= 0) cols[d.frontCol] = frontVal
                    if (d.backCol >= 0) cols[d.backCol] = backVal
                    if (d.extraCol >= 0) cols[d.extraCol] = extraVal
                    r.copy(
                        cols = cols,
                        duplicate = frontVal.trim().lowercase() in existingFronts
                    )
                }
            }
            it.copy(importDraft = d.copy(rows = rows), editingImportRowIdx = null)
        }
        toast("Row updated")
    }

    fun dismissImportSummary() = _uiState.update { it.copy(importSummary = null) }

    fun setPendingCardImgRow(idx: Int) {
        _uiState.update { it.copy(pendingCardImgRowIdx = idx) }
    }

    fun attachImageToImportRow(uri: Uri) {
        val idx = _uiState.value.pendingCardImgRowIdx ?: return
        viewModelScope.launch {
            val path = repo.copyImageToVault(uri)
            if (path != null) {
                _uiState.update {
                    val d = it.importDraft ?: return@update it
                    val rows = d.rows.mapIndexed { i, r -> if (i == idx) r.copy(imgPath = path) else r }
                    it.copy(importDraft = d.copy(rows = rows), pendingCardImgRowIdx = null)
                }
                toast("Image attached to row")
            }
        }
    }

    fun cancelImport() = _uiState.update { it.copy(importDraft = null, editingImportRowIdx = null) }

    fun confirmImport() {
        val d = _uiState.value.importDraft ?: return
        _uiState.update { it.copy(isImportingCards = true) }
        viewModelScope.launch {
            val newCards = mutableListOf<Flashcard>()
            var skipped = 0
            var duplicates = 0
            var invalid = 0
            val isCustom = d.targetDeck == "__new__"
            val deckName = if (isCustom) d.newDeckName.trim().ifEmpty { d.fileName.substringBeforeLast('.') } else ""
            val courseId = if (isCustom) _uiState.value.courseId else d.targetDeck
            val today = todayIso()

            d.rows.forEachIndexed { idx, r ->
                if (!r.keep) {
                    skipped++
                    return@forEachIndexed
                }
                val front = r.cols.getOrNull(d.frontCol)?.trim().orEmpty()
                val back = if (d.backCol >= 0) r.cols.getOrNull(d.backCol)?.trim().orEmpty() else ""
                if (front.isEmpty() || back.isEmpty()) {
                    invalid++
                    return@forEachIndexed
                }
                if (d.skipDuplicates && r.duplicate) {
                    duplicates++
                    return@forEachIndexed
                }
                val extra = if (d.extraCol >= 0) r.cols.getOrNull(d.extraCol)?.trim().orEmpty() else ""
                newCards.add(
                    Flashcard(
                        id = "imp_${System.currentTimeMillis()}_$idx",
                        courseId = courseId,
                        deckName = deckName,
                        front = front,
                        back = back,
                        extra = extra,
                        imgPath = r.imgPath,
                        nextDue = today
                    )
                )
            }
            if (newCards.isNotEmpty()) {
                mutateState("Imported ${newCards.size} flashcards") { st ->
                    val decks = if (isCustom && st.customDecks.none { it.name.equals(deckName, ignoreCase = true) }) {
                        st.customDecks + CustomDeck("dk_${System.currentTimeMillis()}", deckName)
                    } else st.customDecks
                    st.copy(cards = st.cards + newCards, customDecks = decks)
                }
            }
            _uiState.update {
                it.copy(
                    isImportingCards = false,
                    importDraft = if (newCards.isNotEmpty()) null else it.importDraft,
                    editingImportRowIdx = null,
                    cardsTab = if (newCards.isNotEmpty()) "review" else it.cardsTab,
                    importSummary = ImportSummary(
                        imported = newCards.size,
                        skipped = skipped,
                        duplicates = duplicates,
                        invalid = invalid
                    )
                )
            }
        }
    }

    // ===== CLINICAL CASES =====
    fun setCaseFilters(spec: String? = null, diff: String? = null, stat: String? = null) {
        _uiState.update {
            it.copy(
                caseFilterSpec = spec ?: it.caseFilterSpec,
                caseFilterDiff = diff ?: it.caseFilterDiff,
                caseFilterStat = stat ?: it.caseFilterStat
            )
        }
    }

    fun openCase(caseId: String) {
        mutateState { st ->
            st.copy(
                cases = st.cases.map {
                    if (it.id == caseId && it.status == "Not Started") it.copy(status = "In Progress") else it
                }
            )
        }
        _uiState.update { it.copy(route = AppRoute.CASES, activeCaseId = caseId, activeCaseStep = 0) }
    }

    fun closeActiveCase() = _uiState.update { it.copy(activeCaseId = null, activeCaseStep = 0) }
    fun setCaseStep(step: Int) = _uiState.update { it.copy(activeCaseStep = step.coerceIn(0, 7)) }

    fun markCaseCompleted(caseId: String) {
        mutateState("Completed clinical case") { st ->
            st.copy(cases = st.cases.map { if (it.id == caseId) it.copy(status = "Completed") else it })
        }
        toast("Clinical case completed!")
    }

    fun setShowAiCaseModal(show: Boolean) = _uiState.update { it.copy(showAiCaseModal = show) }

    fun addCase(newCase: ClinicalCase) {
        mutateState("Added clinical case: ${newCase.title}") { st ->
            st.copy(cases = listOf(newCase) + st.cases)
        }
        _uiState.update { it.copy(showNewCaseModal = false) }
        toast("Case added!")
    }

    fun deleteCase(caseId: String) {
        mutateState { st -> st.copy(cases = st.cases.filterNot { it.id == caseId }) }
        toast("Case deleted")
    }

    // ===== DICTIONARY =====
    fun setDictQuery(q: String) = _uiState.update { it.copy(dictQuery = q) }
    fun setDictLetter(l: String) = _uiState.update { it.copy(dictLetter = l) }
    fun setDictSubject(s: String) = _uiState.update { it.copy(dictSubject = s) }
    fun setDictCategory(c: String) = _uiState.update { it.copy(dictCategory = c) }
    fun toggleDictBookmarksOnly() = _uiState.update { it.copy(dictBookmarksOnly = !it.dictBookmarksOnly) }

    fun toggleDictBookmark(termId: String) {
        mutateState { st ->
            st.copy(dictionary = st.dictionary.map { if (it.id == termId) it.copy(bookmarked = !it.bookmarked) else it })
        }
    }

    fun addDictTerm(term: DictTerm) {
        mutateState("Added dictionary term: ${term.term}") { st ->
            st.copy(dictionary = st.dictionary + term)
        }
        _uiState.update { it.copy(showAddDictModal = false) }
        toast("Added \"${term.term}\"")
    }

    // ===== PERSONAL NOTEBOOK =====
    fun setNoteSearchQuery(q: String) = _uiState.update { it.copy(noteSearchQuery = q) }
    fun setNoteFilterCourse(courseId: String) = _uiState.update { it.copy(noteFilterCourse = courseId) }
    fun setEditingNoteId(id: String?) = _uiState.update { it.copy(editingNoteId = id) }
    fun setShowAddNoteDialog(show: Boolean) = _uiState.update { it.copy(showAddNoteDialog = show, editingNoteId = if (!show) null else it.editingNoteId) }

    fun saveNote(id: String?, courseId: String, topic: String, title: String, content: String) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() || cleanContent.isEmpty()) {
            toast("Enter both note title and content")
            return
        }
        val stamp = nowReadable()
        if (id != null) {
            mutateState("Updated note: $cleanTitle") { st ->
                st.copy(
                    notes = st.notes.map {
                        if (it.id == id) it.copy(courseId = courseId, topic = topic.trim(), title = cleanTitle, content = cleanContent, updatedAt = stamp) else it
                    }
                )
            }
            toast("Note updated")
        } else {
            val note = StudyNote(
                id = "note_${System.currentTimeMillis()}",
                courseId = courseId,
                topic = topic.trim(),
                title = cleanTitle,
                content = cleanContent,
                updatedAt = stamp
            )
            mutateState("Created note: $cleanTitle") { st -> st.copy(notes = listOf(note) + st.notes) }
            toast("Note saved")
        }
        _uiState.update { it.copy(showAddNoteDialog = false, editingNoteId = null) }
    }

    fun toggleNoteBookmark(id: String) {
        mutateState { st ->
            st.copy(notes = st.notes.map { if (it.id == id) it.copy(bookmarked = !it.bookmarked) else it })
        }
    }

    fun deleteNote(id: String) {
        mutateState("Deleted study note") { st ->
            st.copy(notes = st.notes.filterNot { it.id == id })
        }
        toast("Note deleted")
    }

    // ===== QUESTION BANK =====
    fun setQBankFilters(courseId: String? = null, mode: String? = null) = _uiState.update {
        it.copy(
            qbankFilterCourse = courseId ?: it.qbankFilterCourse,
            qbankFilterMode = mode ?: it.qbankFilterMode
        )
    }

    fun setShowAddQBankDialog(show: Boolean) = _uiState.update { it.copy(showAddQBankDialog = show) }
    fun setShowAiMcqModal(show: Boolean) = _uiState.update { it.copy(showAiMcqModal = show) }

    fun addQBankQuestion(courseId: String, topic: String, stem: String, options: List<String>, correctIdx: Int, explanation: String) {
        val cleanStem = stem.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanStem.isEmpty() || cleanOpts.size < 2) {
            toast("Enter question stem and at least 2 options")
            return
        }
        val clampedIdx = correctIdx.coerceIn(0, cleanOpts.lastIndex)
        val q = QBankQuestion(
            id = "qb_${System.currentTimeMillis()}",
            courseId = courseId,
            topic = topic.trim().ifEmpty { "General" },
            stem = cleanStem,
            options = cleanOpts,
            correctIndex = clampedIdx,
            explanation = explanation.trim()
        )
        mutateState("Added Q-Bank question") { st -> st.copy(qbank = listOf(q) + st.qbank) }
        _uiState.update { it.copy(showAddQBankDialog = false) }
        toast("Question added")
    }

    fun answerQBankQuestion(questionId: String, selectedIdx: Int) {
        val target = _appState.value.qbank.find { it.id == questionId } ?: return
        val isCorrect = selectedIdx == target.correctIndex
        mutateState("Answered Q-Bank (${if (isCorrect) "Correct" else "Incorrect"})") { st ->
            val updatedBank = st.qbank.map { q ->
                if (q.id == questionId) q.copy(attempts = q.attempts + 1, lastCorrect = isCorrect) else q
            }
            val attempt = QuizAttempt(
                id = "qba_${System.currentTimeMillis()}",
                courseId = target.courseId,
                topic = target.topic,
                subtopic = "Question Bank",
                total = 1,
                correct = if (isCorrect) 1 else 0,
                type = "Quiz",
                date = todayIso()
            )
            st.copy(qbank = updatedBank, attempts = st.attempts + attempt)
        }
    }

    fun deleteQBankQuestion(questionId: String) {
        mutateState { st -> st.copy(qbank = st.qbank.filterNot { it.id == questionId }) }
        toast("Question deleted")
    }

    // ===== ACHIEVEMENTS & PERFORMANCE =====
    fun setAchCategory(cat: String) = _uiState.update { it.copy(achCat = cat) }

    fun recordAttempt(courseId: String, type: String, topic: String, subtopic: String, total: Int, correct: Int) {
        if (total <= 0) {
            toast("Total questions must be greater than 0")
            return
        }
        val clamped = correct.coerceIn(0, total)
        val attempt = QuizAttempt(
            id = "att_${System.currentTimeMillis()}",
            courseId = courseId,
            topic = topic.trim().ifEmpty { "General" },
            subtopic = subtopic.trim(),
            total = total,
            correct = clamped,
            type = type,
            date = todayIso()
        )
        mutateState("Logged $type ($clamped/$total)") { st ->
            st.copy(attempts = st.attempts + attempt)
        }
        toast("Assessment recorded!")
    }

    // ===== CALENDAR & TIMETABLE =====
    fun addCalendarEvent(title: String, date: String, type: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val ev = CalendarEvent("ev_${System.currentTimeMillis()}", clean, date, type)
        mutateState("Added calendar event: $clean") { st -> st.copy(calendar = st.calendar + ev) }
        toast("Event added")
    }

    fun deleteCalendarEvent(id: String) =
        mutateState { st -> st.copy(calendar = st.calendar.filterNot { it.id == id }) }

    fun addClassSlot(day: String, courseId: String, start: String, end: String, room: String) {
        val slot = ClassSlot("cl_${System.currentTimeMillis()}", day, start, end, courseId, room.trim())
        mutateState { st -> st.copy(classTimetable = st.classTimetable + slot) }
        toast("Class added")
    }

    fun deleteClassSlot(id: String) =
        mutateState { st -> st.copy(classTimetable = st.classTimetable.filterNot { it.id == id }) }

    fun addStudyBlock(day: String, label: String, start: String, end: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val block = StudyBlock("tt_${System.currentTimeMillis()}", day, start, end, clean)
        mutateState { st -> st.copy(timetable = st.timetable + block) }
        toast("Study block saved")
    }

    fun deleteStudyBlock(id: String) =
        mutateState { st -> st.copy(timetable = st.timetable.filterNot { it.id == id }) }

    // ===== CA CALCULATOR =====
    fun updateCaField(courseId: String, transform: (CaEntry) -> CaEntry) {
        mutateState { st ->
            val current = st.caData[courseId] ?: CaEntry()
            val updated = transform(current)
            st.copy(caData = st.caData + (courseId to updated))
        }
    }

    // ===== SETTINGS & BACKUP =====
    fun saveProfile(name: String, stage: String, caTarget: Int) {
        mutateState {
            it.copy(
                studentName = name.trim().ifEmpty { it.studentName },
                stage = stage.trim().ifEmpty { it.stage },
                personalCaTarget = caTarget.coerceIn(0, 40)
            )
        }
        toast("Profile saved")
    }

    fun updateCourseMeta(courseId: String, semester: String? = null, priority: String? = null) {
        mutateState { st ->
            st.copy(
                courses = st.courses.map {
                    if (it.id == courseId) it.copy(semester = semester ?: it.semester, priority = priority ?: it.priority) else it
                }
            )
        }
    }

    fun saveWeights(audio: Double, notes: Double, recall: Double) {
        mutateState { it.copy(weights = StudyWeights(audio, notes, recall)) }
        toast("Weights saved")
    }

    fun exportBackup(uri: Uri) {
        val jsonText = repo.exportStateJson(_appState.value)
        viewModelScope.launch {
            if (repo.writeTextToUri(uri, jsonText)) {
                toast("Backup exported!")
            } else {
                toast("Failed to export backup")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repo.readTextFromUri(uri)
            val parsed = result?.second?.let { repo.parseStateJson(it) }
            if (parsed != null) {
                _appState.value = parsed
                repo.saveState(parsed)
                toast("Backup restored!")
            } else {
                toast("Invalid JSON backup file")
            }
        }
    }

    fun resetApp() {
        val fresh = AppState()
        _appState.value = fresh
        viewModelScope.launch { repo.saveState(fresh) }
        _uiState.update { HubUiState() }
        toast("App reset to defaults")
    }
}
