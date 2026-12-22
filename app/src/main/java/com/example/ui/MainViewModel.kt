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
    val libTab: String = "categories",
    val courseId: String = "anatomy",
    val courseTab: String = "overview",
    val cardsTab: String = "review",
    val calTab: String = "events",
    val settingsTab: String = "appearance",
    val dictLetter: String = "ALL",
    val dictSubject: String = "ALL",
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
    val importDraft: ImportDraft? = null,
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
    val pendingCardImgRowIdx: Int? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = StudyRepository(application)

    private val _appState = MutableStateFlow(AppState())
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    private val _uiState = MutableStateFlow(HubUiState())
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    init {
        viewModelScope.launch {
            val loaded = repo.loadState()
            _appState.value = loaded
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
                val hist = (listOf(HistoryItem(historyLog, nowReadable())) + next.history).take(30)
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

    fun courseById(id: String): Course =
        _appState.value.courses.find { it.id == id } ?: _appState.value.courses.first()

    fun dueCards(courseId: String? = null): List<Flashcard> {
        val t = todayIso()
        return _appState.value.cards.filter {
            (courseId == null || it.courseId == courseId) && (it.nextDue.isBlank() || it.nextDue <= t)
        }
    }

    fun dueTopics(): List<StudyTopic> {
        val t = todayIso()
        return _appState.value.topics.filter {
            it.status != "Revised" || (it.nextDue.isNotBlank() && it.nextDue <= t)
        }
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
                activeCaseId = if (clearActiveCase) null else it.activeCaseId,
                fcFilterCourseId = if (route == AppRoute.CARDS && cardsTab == "review") null else it.fcFilterCourseId,
                fcFlipped = false
            )
        }
    }

    fun setLibTab(tab: String) = _uiState.update { it.copy(libTab = tab) }
    fun setCourseTab(tab: String) = _uiState.update { it.copy(courseTab = tab) }
    fun setCardsTab(tab: String) = _uiState.update { it.copy(cardsTab = tab, fcFlipped = false) }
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

    // ===== VAULT FILES =====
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
                val cName = courseById(courseId).name
                mutateState("Uploaded ${file.name} to $cName") { st ->
                    st.copy(files = listOf(file) + st.files)
                }
                _uiState.update { it.copy(pendingUploadTopicId = "") }
                toast("Added \"${file.name}\"")
            } else {
                toast("Could not read selected file")
            }
        }
    }

    fun openFile(file: VaultFile) {
        if (!repo.openVaultFile(file)) {
            toast("No app found to open this file type")
        }
    }

    fun deleteFile(file: VaultFile) {
        repo.deleteLocalFile(file.localPath)
        mutateState("Removed ${file.name}") { st ->
            st.copy(files = st.files.filterNot { it.id == file.id })
        }
        _uiState.update { it.copy(fileActionTarget = null) }
        toast("Deleted \"${file.name}\"")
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

    // ===== FLASHCARDS =====
    fun flipCard() = _uiState.update { it.copy(fcFlipped = !it.fcFlipped) }

    fun rateCard(cardId: String, days: Int) {
        mutateState("Reviewed flashcard (${days}d)") { st ->
            st.copy(
                cards = st.cards.map { cd ->
                    if (cd.id == cardId) {
                        cd.copy(nextDue = addDaysIso(days), interval = days, reviews = cd.reviews + 1)
                    } else cd
                }
            )
        }
        _uiState.update { it.copy(fcFlipped = false, fcIndex = 0) }
    }

    fun openDeck(courseId: String) {
        _uiState.update { it.copy(route = AppRoute.CARDS, cardsTab = "review", fcFilterCourseId = courseId, fcIndex = 0, fcFlipped = false) }
    }

    fun createFlashcard(courseId: String, front: String, back: String, extra: String) {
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

    fun updateOcclusionCourse(courseId: String) =
        _uiState.update { it.copy(occDraft = it.occDraft?.copy(courseId = courseId)) }

    fun updateOcclusionTitle(title: String) =
        _uiState.update { it.copy(occDraft = it.occDraft?.copy(title = title)) }

    fun addOcclusionBox(box: OcclusionBox) =
        _uiState.update { it.copy(occDraft = it.occDraft?.copy(boxes = it.occDraft.boxes + box)) }

    fun undoOcclusionBox() =
        _uiState.update {
            val d = it.occDraft ?: return@update it
            it.copy(occDraft = d.copy(boxes = if (d.boxes.isNotEmpty()) d.boxes.dropLast(1) else d.boxes))
        }

    fun clearOcclusionDraft() {
        _uiState.value.occDraft?.let { repo.deleteLocalFile(it.imagePath) }
        _uiState.update { it.copy(occDraft = null) }
    }

    fun saveOcclusionCard() {
        val d = _uiState.value.occDraft ?: return
        if (d.boxes.isEmpty()) {
            toast("Draw at least one occlusion box first")
            return
        }
        val title = d.title.trim().ifEmpty { "Image Occlusion (${d.boxes.size} labels)" }
        val card = Flashcard(
            id = "occ_${System.currentTimeMillis()}",
            courseId = d.courseId,
            front = title,
            back = "Revealed ${d.boxes.size} occluded label(s)",
            extra = "Image occlusion diagram",
            imgPath = d.imagePath,
            occBoxes = d.boxes,
            nextDue = todayIso()
        )
        mutateState("Created image occlusion card") { st -> st.copy(cards = st.cards + card) }
        _uiState.update { it.copy(occDraft = null, cardsTab = "review") }
        toast("Occlusion card saved!")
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
                )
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
            it.copy(
                importDraft = d.copy(
                    frontCol = front ?: d.frontCol,
                    backCol = back ?: d.backCol,
                    extraCol = extra ?: d.extraCol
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

    fun cancelImport() = _uiState.update { it.copy(importDraft = null) }

    fun confirmImport() {
        val d = _uiState.value.importDraft ?: return
        val newCards = mutableListOf<Flashcard>()
        val isCustom = d.targetDeck == "__new__"
        val deckName = if (isCustom) d.newDeckName.trim().ifEmpty { d.fileName.substringBeforeLast('.') } else ""
        val courseId = if (isCustom) _uiState.value.courseId else d.targetDeck
        val today = todayIso()

        d.rows.forEachIndexed { idx, r ->
            if (!r.keep) return@forEachIndexed
            val front = r.cols.getOrNull(d.frontCol)?.trim().orEmpty()
            val back = if (d.backCol >= 0) r.cols.getOrNull(d.backCol)?.trim().orEmpty() else ""
            if (front.isEmpty() || back.isEmpty()) return@forEachIndexed
            if (d.skipDuplicates && r.duplicate) return@forEachIndexed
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
        if (newCards.isEmpty()) {
            toast("No valid cards ready to import")
            return
        }
        mutateState("Imported ${newCards.size} flashcards") { st ->
            val decks = if (isCustom && st.customDecks.none { it.name.equals(deckName, ignoreCase = true) }) {
                st.customDecks + CustomDeck("dk_${System.currentTimeMillis()}", deckName)
            } else st.customDecks
            st.copy(cards = st.cards + newCards, customDecks = decks)
        }
        _uiState.update { it.copy(importDraft = null, cardsTab = "review") }
        toast("Imported ${newCards.size} card(s)!")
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
        mutateState { it.copy(studentName = name.trim().ifEmpty { it.studentName }, stage = stage.trim().ifEmpty { it.stage }, personalCaTarget = caTarget.coerceIn(0, 40)) }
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
