package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun ClinicalCasesScreen(
    appState: AppState,
    uiState: HubUiState,
    cloudState: com.example.cloud.CloudUiState,
    aiState: com.example.ai.AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val yearCloudCases = remember(cloudState.officialCases, activeLevel) {
        cloudState.officialCases.filter { it.academicLevel == "all" || it.academicLevel == activeLevel }
    }
    val allVisibleCases = remember(appState.cases, yearCloudCases) {
        appState.cases + yearCloudCases
    }
    val activeCase = uiState.activeCaseId?.let { id -> allVisibleCases.find { it.id == id } }

    if (activeCase != null) {
        BackHandler { vm.closeActiveCase() }
        val steps = listOf(
            "1. Patient Presentation" to activeCase.presentation,
            "2. History" to activeCase.history,
            "3. Clinical Examination" to activeCase.exam,
            "4. Investigations" to activeCase.investigations,
            "5. Clinical Reasoning Questions" to activeCase.reasoning,
            "6. Differential Diagnosis" to activeCase.differential,
            "7. Pathophysiology" to activeCase.pathophysiology,
            "8. Final Explanation & Teaching Points" to activeCase.explanation
        )
        val stepPair = steps[uiState.activeCaseStep.coerceIn(0, 7)]
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { vm.closeActiveCase() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = p.text)
                        Text("All Cases", color = p.text)
                    }
                    HubPill("Step ${uiState.activeCaseStep + 1} / 8", PillTone.ACCENT)
                }
                HubPanel(borderColor = p.amber.copy(alpha = 0.45f)) {
                    Text(
                        text = stringResource(R.string.case_disclaimer).uppercase(),
                        color = p.amber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(activeCase.title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HubPill(activeCase.specialty, PillTone.ACCENT)
                        HubPill(activeCase.difficulty)
                        HubPill(activeCase.duration, PillTone.TEAL)
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items((0..7).toList()) { i ->
                        val active = i == uiState.activeCaseStep
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) p.accentStrong else p.card)
                                .border(1.dp, if (active) p.accent else p.border, RoundedCornerShape(8.dp))
                                .clickable { vm.setCaseStep(i) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${i + 1}",
                                color = if (active) Color.White else p.text,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                HubPanel {
                    Text(activeCase.status.uppercase(), color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(stepPair.first, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stepPair.second.ifBlank { "No details entered for this step yet." },
                        color = p.text,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = { vm.setCaseStep(uiState.activeCaseStep - 1) },
                        enabled = uiState.activeCaseStep > 0,
                        border = BorderStroke(1.dp, p.border)
                    ) { Text("Previous", color = p.text) }
                    if (uiState.activeCaseStep < 7) {
                        Button(
                            onClick = { vm.setCaseStep(uiState.activeCaseStep + 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.testTag("case_next_step_btn")
                        ) { Text("Next Step →") }
                    } else {
                        Button(
                            onClick = { vm.markCaseCompleted(activeCase.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.emerald, contentColor = Color(0xFF0B0B0F)),
                            modifier = Modifier.testTag("case_complete_btn")
                        ) { Text("Mark Case Completed", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        return
    }

    val filtered = allVisibleCases.filter { c ->
        (uiState.caseFilterSpec == "ALL" || c.specialty == uiState.caseFilterSpec) &&
            (uiState.caseFilterDiff == "ALL" || c.difficulty == uiState.caseFilterDiff) &&
            (uiState.caseFilterStat == "ALL" || c.status == uiState.caseFilterStat)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SectionHead(title = "Clinical Cases") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { vm.setShowAiCaseModal(true) },
                        border = BorderStroke(1.dp, p.accent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_ai_case_btn")
                    ) { Text("+ AI Case", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { vm.setShowNewCaseModal(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_new_case_btn")
                    ) { Text("+ Add", fontSize = 12.sp) }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HubDropdownField(
                    label = "",
                    selectedText = if (uiState.caseFilterSpec == "ALL") "Specialty" else uiState.caseFilterSpec,
                    options = listOf("ALL" to "All Specialties") + CASE_CATEGORIES.map { it to it },
                    onSelect = { vm.setCaseFilters(spec = it) },
                    modifier = Modifier.weight(1f)
                )
                HubDropdownField(
                    label = "",
                    selectedText = if (uiState.caseFilterDiff == "ALL") "Level" else uiState.caseFilterDiff,
                    options = listOf("ALL" to "All Levels", "Beginner" to "Beginner", "Intermediate" to "Intermediate", "Advanced" to "Advanced"),
                    onSelect = { vm.setCaseFilters(diff = it) },
                    modifier = Modifier.weight(1f)
                )
                HubDropdownField(
                    label = "",
                    selectedText = if (uiState.caseFilterStat == "ALL") "Status" else uiState.caseFilterStat,
                    options = listOf("ALL" to "All Status", "Not Started" to "Not Started", "In Progress" to "In Progress", "Completed" to "Completed"),
                    onSelect = { vm.setCaseFilters(stat = it) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No clinical cases yet",
                    message = "Generate a fictional 8-step case tailored to your covered topics (and 3rd-year Drug Library drugs), or add one manually.",
                    actionLabel = "+ Mumba AI Case",
                    onAction = { vm.setShowAiCaseModal(true) },
                    secondaryLabel = "+ Add Manual",
                    onSecondary = { vm.setShowNewCaseModal(true) }
                )
            }
        } else {
            items(filtered, key = { it.id }) { cs ->
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cs.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        HubPill(cs.status, if (cs.status == "Completed") PillTone.EMERALD else PillTone.ACCENT)
                    }
                    if (cs.presentation.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(cs.presentation, color = p.textMuted, fontSize = 12.5.sp, maxLines = 2)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        HubPill(cs.specialty)
                        HubPill(cs.difficulty, PillTone.AMBER)
                        HubPill(cs.duration, PillTone.TEAL)
                        if (cs.isCloud) HubPill("Cloud", PillTone.TEAL)
                        if (cs.accessTier == "premium") HubPill("PRO", PillTone.AMBER)
                    }
                    Spacer(Modifier.height(10.dp))
                    val caseLocked = cs.isCloud && vm.cloud.isContentLocked(cs.accessTier)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!cs.isCloud) {
                            TextButton(onClick = { vm.deleteCase(cs.id) }) {
                                Text("Delete", color = p.rose)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        Button(
                            onClick = {
                                if (caseLocked) vm.navigate(AppRoute.PRO_ACCESS)
                                else vm.openCase(cs.id)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (caseLocked) p.amber else p.accentStrong,
                                contentColor = if (caseLocked) Color(0xFF0B0B0F) else Color.White
                            )
                        ) { Text(if (caseLocked) "Unlock Pro" else "Open Case") }
                    }
                }
            }
        }
    }

    if (uiState.showAiCaseModal) {
        AiCaseGeneratorDialog(
            appState = appState,
            cloudState = cloudState,
            aiState = aiState,
            vm = vm,
            onDismiss = { vm.setShowAiCaseModal(false) }
        )
    }
}

@Composable
fun DictionaryScreen(
    appState: AppState,
    uiState: HubUiState,
    cloudState: com.example.cloud.CloudUiState,
    aiState: com.example.ai.AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val letters = listOf("ALL") + ('A'..'Z').map { it.toString() }
    val categories = listOf("ALL", "Pharmacology", "Pathology", "Physiology", "Anatomy", "Root/Prefix/Suffix", "General")
    val subjects = listOf("ALL") + appState.courses.map { it.name }.distinct()
    val query = uiState.dictQuery.trim().lowercase()

    val list = appState.dictionary.sortedBy { it.term.lowercase() }.filter { d ->
        (!uiState.dictBookmarksOnly || d.bookmarked) &&
            (uiState.dictLetter == "ALL" || d.term.uppercase().startsWith(uiState.dictLetter)) &&
            (uiState.dictSubject == "ALL" || d.subject == uiState.dictSubject) &&
            (uiState.dictCategory == "ALL" || d.category == uiState.dictCategory) &&
            (query.isEmpty() ||
                d.term.lowercase().contains(query) ||
                d.abbr.lowercase().contains(query) ||
                d.def.lowercase().contains(query) ||
                d.related.any { it.lowercase().contains(query) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.dictQuery,
                    onValueChange = { vm.setDictQuery(it) },
                    placeholder = { Text("Search term...") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f).testTag("dict_search_input")
                )
                HubDropdownField(
                    label = "",
                    selectedText = if (uiState.dictSubject == "ALL") "All Subjects" else uiState.dictSubject,
                    options = subjects.map { it to if (it == "ALL") "All Subjects" else it },
                    onSelect = { vm.setDictSubject(it) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bmCount = appState.dictionary.count { it.bookmarked }
                if (uiState.dictBookmarksOnly) {
                    Button(
                        onClick = { vm.toggleDictBookmarksOnly() },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                    ) { Text("Bookmarked ($bmCount)", fontSize = 12.sp) }
                } else {
                    OutlinedButton(
                        onClick = { vm.toggleDictBookmarksOnly() },
                        border = BorderStroke(1.dp, p.border)
                    ) { Text("Bookmarked ($bmCount)", color = p.text, fontSize = 12.sp) }
                }
                OutlinedButton(
                    onClick = { vm.setShowAddDictModal(true) },
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("dict_add_btn")
                ) { Text("+ Add Term", color = p.accent, fontSize = 12.sp) }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(categories) { cat ->
                    val active = uiState.dictCategory == cat
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { vm.setDictCategory(cat) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) p.teal.copy(alpha = 0.25f) else p.card,
                        border = BorderStroke(1.dp, if (active) p.teal else p.border)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(if (cat == "ALL") "All Categories" else cat, color = if (active) p.teal else p.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(letters) { l ->
                    val active = uiState.dictLetter == l
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 36.dp)
                            .clickable { vm.setDictLetter(l) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) p.accentStrong else p.card,
                        border = BorderStroke(1.dp, if (active) p.accent else p.border)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(l, color = if (active) Color.White else p.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
            AiDictionaryLookupCard(
                query = uiState.dictQuery,
                activeLevel = activeLevel,
                yearCourses = coursesForLevel(appState.courses, activeLevel),
                cloudState = cloudState,
                aiState = aiState,
                vm = vm
            )
        }
        if (list.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No matching offline terms",
                    message = if (uiState.dictQuery.trim().length >= 2) {
                        "Tap \"Ask Mumba AI to Define\" above to explain this term for your year and save it offline."
                    } else {
                        "Try a different letter, subject, or add a verified entry manually."
                    }
                )
            }
        } else {
            items(list, key = { it.id }) { d ->
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(d.term, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                                if (d.abbr.isNotBlank()) HubPill(d.abbr, PillTone.ACCENT)
                            }
                            if (d.pron.isNotBlank()) {
                                Text("/${d.pron}/", color = p.textMuted, fontSize = 11.5.sp, fontStyle = FontStyle.Italic)
                            }
                        }
                        IconButton(onClick = { vm.toggleDictBookmark(d.id) }) {
                            Icon(
                                imageVector = if (d.bookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = stringResource(R.string.cd_bookmark),
                                tint = if (d.bookmarked) p.accent else p.textMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(d.def, color = p.text, fontSize = 13.5.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { HubPill(d.category, PillTone.ACCENT) }
                        item { HubPill(d.subject, PillTone.TEAL) }
                        if (d.linkedDrugId.isNotBlank()) {
                            item {
                                HubPill("Drug Profile →", PillTone.AMBER) {
                                    vm.openDrugProfile(d.linkedDrugId)
                                }
                            }
                        }
                        if (d.linkedDiseaseId.isNotBlank()) {
                            item {
                                HubPill("Disease Topic →", PillTone.EMERALD) {
                                    vm.openDiseaseTopic(d.linkedDiseaseId)
                                }
                            }
                        }
                        items(d.related) { rel ->
                            HubPill("→ $rel") {
                                vm.setDictLetter("ALL")
                                vm.setDictQuery(rel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PerformanceScreen(
    appState: AppState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val levelCourses = coursesForLevel(appState.courses, activeLevel)
    val levelIds = levelCourses.map { it.id }.toSet()
    val levelAttempts = appState.attempts.filter { it.courseId in levelIds }
    val levelCards = appState.cards.filter { it.courseId in levelIds }
    val levelTopics = appState.topics.filter { it.courseId in levelIds }
    val levelQBank = appState.qbank.filter { it.courseId in levelIds }
    val levelNotes = appState.notes.filter { it.courseId in levelIds }

    val totalQ = levelAttempts.sumOf { it.total }
    val totalC = levelAttempts.sumOf { it.correct }
    val overall = if (totalQ > 0) ((totalC.toDouble() / totalQ) * 100).toInt() else 0

    data class SubRow(val name: String, val pct: Int, val c: Int, val t: Int, val trend: Int)
    val subRows = levelAttempts.groupBy { it.courseId }.map { (cid, list) ->
        val t = list.sumOf { it.total }
        val c = list.sumOf { it.correct }
        val firstPct = if (list.first().total > 0) (list.first().correct.toDouble() / list.first().total) * 100 else 0.0
        val lastPct = if (list.last().total > 0) (list.last().correct.toDouble() / list.last().total) * 100 else 0.0
        SubRow(
            name = vm.courseById(cid).name,
            pct = if (t > 0) ((c.toDouble() / t) * 100).toInt() else 0,
            c = c, t = t,
            trend = if (list.size >= 2) (lastPct - firstPct).toInt() else 0
        )
    }.sortedByDescending { it.pct }

    data class TopicRow(val label: String, val pct: Int)
    val topicRows = levelAttempts.groupBy { a ->
        val code = vm.courseById(a.courseId).code
        "$code · ${a.topic.ifBlank { "General" }}${if (a.subtopic.isNotBlank()) " / ${a.subtopic}" else ""}"
    }.map { (k, list) ->
        val t = list.sumOf { it.total }
        val c = list.sumOf { it.correct }
        TopicRow(k, if (t > 0) ((c.toDouble() / t) * 100).toInt() else 0)
    }.sortedBy { it.pct }

    var pfCourse by remember(activeLevel) { mutableStateOf(levelCourses.firstOrNull()?.id ?: appState.courses.first().id) }
    var pfType by remember { mutableStateOf("Quiz") }
    var pfTopic by remember { mutableStateOf("") }
    var pfSubtopic by remember { mutableStateOf("") }
    var pfTotal by remember { mutableStateOf("") }
    var pfCorrect by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        item {
            HubPanel(borderColor = p.accent.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(shortLabelForLevel(activeLevel), color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    HubPill("Isolated Stats", PillTone.EMERALD)
                }
            }
            val totalReviews = levelCards.sumOf { it.reviews }
            val revisedTopics = levelTopics.count { it.status == "Revised" }
            val mistakeCards = levelCards.count { it.lastRatedHard || it.lapses > 0 }
            val qbankMastered = levelQBank.count { it.lastCorrect == true }

            SectionHead(title = "Learning Progress (Mastery)")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KpiCard("$overall%", "Quiz Accuracy", modifier = Modifier.weight(1f))
                KpiCard("$qbankMastered/${levelQBank.size}", "Q-Bank Mastered", p.emerald, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KpiCard("$revisedTopics", "Topics Revised", p.teal, Modifier.weight(1f))
                KpiCard("$mistakeCards", "Mistake Cards", p.rose, Modifier.weight(1f))
            }
            SectionHead(title = "Study Activity (Effort)")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KpiCard("$totalReviews", "Card Reviews", modifier = Modifier.weight(1f))
                KpiCard("${levelNotes.size}", "Notes Created", modifier = Modifier.weight(1f))
                KpiCard("${appState.drugState.recentIds.size}", "Drug Topics", p.amber, Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KpiCard(subRows.firstOrNull()?.name?.substringBefore(' ') ?: "—", "Strongest", p.emerald, Modifier.weight(1f))
                KpiCard(if (subRows.size > 1) subRows.last().name.substringBefore(' ') else "—", "Weakest", p.rose, Modifier.weight(1f))
            }
            HubPanel {
                Text("Log Quiz / Exam Attempt", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(pfCourse).name,
                        options = levelCourses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { pfCourse = it },
                        modifier = Modifier.weight(1f)
                    )
                    HubDropdownField(
                        label = "Type",
                        selectedText = pfType,
                        options = listOf("Quiz", "CA Test", "Past Paper", "Exam Simulation").map { it to it },
                        onSelect = { pfType = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pfTopic, onValueChange = { pfTopic = it },
                        placeholder = { Text("Topic") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pfSubtopic, onValueChange = { pfSubtopic = it },
                        placeholder = { Text("Subtopic (opt)") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pfTotal, onValueChange = { pfTotal = it.filter(Char::isDigit) },
                        placeholder = { Text("Total Qs") }, singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pf_total_input")
                    )
                    OutlinedTextField(
                        value = pfCorrect, onValueChange = { pfCorrect = it.filter(Char::isDigit) },
                        placeholder = { Text("Correct") }, singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pf_correct_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val t = pfTotal.toIntOrNull() ?: 0
                        val c = pfCorrect.toIntOrNull() ?: 0
                        vm.recordAttempt(pfCourse, pfType, pfTopic, pfSubtopic, t, c)
                        if (t > 0) { pfTopic = ""; pfSubtopic = ""; pfTotal = ""; pfCorrect = "" }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.testTag("pf_add_btn")
                ) { Text("+ Record Assessment") }
            }
        }
        if (subRows.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No assessment history yet",
                    message = "Log quiz, CA test, or exam simulation scores above to see real accuracy bars and trends."
                )
            }
        } else {
            item {
                HubPanel {
                    Text("Subject Performance & Trends", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    subRows.forEach { s ->
                        val barColor = when {
                            s.pct < 60 -> p.rose
                            s.pct >= 75 -> p.emerald
                            else -> p.accent
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.name, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${s.pct}% (${s.c}/${s.t})", color = p.text, fontSize = 12.5.sp)
                                if (s.trend != 0) {
                                    HubPill(
                                        "${if (s.trend > 0) "+" else ""}${s.trend}%",
                                        if (s.trend > 0) PillTone.EMERALD else PillTone.ROSE
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        HubProgressBar(s.pct / 100f, barColor)
                        Spacer(Modifier.height(10.dp))
                    }
                }
                HubPanel {
                    Text("Topic Mastery (Weakest First)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    topicRows.forEach { tp ->
                        val tone = when { tp.pct < 60 -> PillTone.ROSE; tp.pct >= 75 -> PillTone.EMERALD; else -> PillTone.AMBER }
                        val barColor = when { tp.pct < 60 -> p.rose; tp.pct >= 75 -> p.emerald; else -> p.accent }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tp.label, color = p.text, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                            HubPill("${tp.pct}%", tone)
                        }
                        Spacer(Modifier.height(4.dp))
                        HubProgressBar(tp.pct / 100f, barColor)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val all = computeAchievements(appState)
    val cats = listOf("ALL", "Topics", "Consistency", "Flashcards", "Quizzes", "Pharmacology", "Improvement", "Milestones")
    val filtered = if (uiState.achCat == "ALL") all else all.filter { it.cat == uiState.achCat }
    val unlockedCount = all.count { it.cur >= it.goal }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard("$unlockedCount", "Unlocked", p.emerald, Modifier.weight(1f))
                KpiCard("${all.size - unlockedCount}", "Locked", p.textMuted, Modifier.weight(1f))
                KpiCard("${calcStreak(appState.studyDates)}d", "Study Streak", p.amber, Modifier.weight(1f))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(cats) { c ->
                    val active = uiState.achCat == c
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { vm.setAchCategory(c) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) p.accentStrong else p.card,
                        border = BorderStroke(1.dp, if (active) p.accent else p.border)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(c, color = if (active) Color.White else p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { a ->
            val done = a.cur >= a.goal
            val pct = (a.cur.toFloat() / a.goal.coerceAtLeast(1)).coerceIn(0f, 1f)
            HubPanel(
                modifier = Modifier.alpha(if (done) 1f else 0.78f),
                borderColor = if (done) p.emerald.copy(alpha = 0.5f) else p.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (done) p.emerald.copy(alpha = 0.16f) else p.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (done) p.emerald else p.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.name, color = p.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text(a.desc, color = p.textMuted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    HubPill(if (done) "Unlocked" else a.cat, if (done) PillTone.EMERALD else PillTone.NEUTRAL)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Progress", color = p.textMuted, fontSize = 11.sp)
                    Text("${a.cur.coerceAtMost(a.goal)} / ${a.goal}", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                HubProgressBar(pct, if (done) p.emerald else p.accent)
            }
        }
    }
}
