package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTaskState
import com.example.ai.AiUiState
import com.example.ai.GeneratedDictEntry
import com.example.ai.GeneratedFlashcard
import com.example.ai.GeneratedMcq
import com.example.cloud.CloudAuthPromptCard
import com.example.cloud.CloudUiState
import com.example.data.*
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun AiFlashcardGeneratorTab(
    appState: AppState,
    cloudState: CloudUiState,
    aiState: AiUiState,
    initialCourseId: String,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val yearCourses = coursesForLevel(appState.courses, activeLevel)
    var courseId by remember(activeLevel) {
        mutableStateOf(yearCourses.find { it.id == initialCourseId }?.id ?: yearCourses.firstOrNull()?.id ?: appState.courses.first().id)
    }
    var topic by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var deckName by remember { mutableStateOf("") }
    var cardCount by remember { mutableStateOf(8) }
    var difficulty by remember { mutableStateOf("High-Yield Exam") }

    val state = aiState.flashcardState
    var selectedIndices by remember(state) {
        mutableStateOf(
            if (state is AiTaskState.Success) state.data.indices.toSet() else emptySet()
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        if (cloudState.user == null) {
            item {
                CloudAuthPromptCard(
                    title = "Sign in to Use Mumba AI",
                    message = "Uses Firebase AI Logic with App Check protection. Verify generated cards against your course notes before memorizing.",
                    loading = cloudState.authLoading,
                    error = cloudState.authError,
                    onSignIn = { vm.cloud.signInWithGoogle(context) }
                )
            }
            return@LazyColumn
        }

        item {
            HubPanel(borderColor = p.accent.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
                    Text("Mumba AI Flashcard Generator", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Type a topic or paste your own lecture notes (do not paste real patient records). Review cards before saving to SM-2.",
                    color = p.textMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                HubDropdownField(
                    label = "Target Course",
                    selectedText = vm.courseById(courseId).let { "${it.code} · ${it.name}" },
                    options = yearCourses.map { it.id to "${it.code} · ${it.name}" },
                    onSelect = { courseId = it }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Card Count",
                        selectedText = "$cardCount cards",
                        options = listOf("5" to "5 cards", "8" to "8 cards", "12" to "12 cards"),
                        onSelect = { cardCount = it.toIntOrNull() ?: 8 },
                        modifier = Modifier.weight(0.9f)
                    )
                    HubDropdownField(
                        label = "Focus",
                        selectedText = difficulty,
                        options = listOf("Core Concepts" to "Core Concepts", "High-Yield Exam" to "High-Yield Exam", "Clinical Correlations" to "Clinical Correlations"),
                        onSelect = { difficulty = it },
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic (e.g., Brachial Plexus, TB Drugs)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_fc_topic_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Optional: Paste your study notes") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("ai_fc_notes_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = deckName,
                    onValueChange = { deckName = it },
                    label = { Text("Optional Deck Label") },
                    placeholder = { Text("e.g., ${vm.courseById(courseId).code} AI Recall") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = state !is AiTaskState.Loading,
                    onClick = {
                        vm.ai.generateFlashcards(
                            academicLevel = activeLevel,
                            course = vm.courseById(courseId),
                            topic = topic,
                            notesText = notesText,
                            count = cardCount,
                            difficulty = difficulty
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_fc_generate_btn")
                ) {
                    if (state is AiTaskState.Loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generating cards...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Flashcards", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (state) {
            is AiTaskState.Error -> {
                item {
                    HubPanel(borderColor = p.rose.copy(alpha = 0.55f)) {
                        Text(state.message, color = p.rose, fontSize = 12.5.sp)
                    }
                }
            }
            is AiTaskState.Success -> {
                val cards: List<GeneratedFlashcard> = state.data
                item {
                    SectionHead(title = "Preview (${selectedIndices.size}/${cards.size} selected)") {
                        TextButton(onClick = { vm.ai.clearFlashcardState() }) {
                            Text("Discard", color = p.rose, fontSize = 12.sp)
                        }
                    }
                }
                items(cards.size, key = { "gen_$it" }) { idx ->
                    val c = cards[idx]
                    val checked = idx in selectedIndices
                    HubPanel(
                        borderColor = if (checked) p.accent.copy(alpha = 0.5f) else p.border,
                        modifier = Modifier.clickable {
                            selectedIndices = if (checked) selectedIndices - idx else selectedIndices + idx
                        }
                    ) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    selectedIndices = if (on) selectedIndices + idx else selectedIndices - idx
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (c.topicTag.isNotBlank()) {
                                    HubPill(c.topicTag, PillTone.TEAL)
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text("Q: ${c.front}", color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("A: ${c.back}", color = p.text, fontSize = 13.sp, lineHeight = 18.sp)
                                if (c.extra.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Pearl: ${c.extra}", color = p.textMuted, fontSize = 11.5.sp, fontStyle = FontStyle.Italic)
                                }
                            }
                        }
                    }
                }
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Button(
                            enabled = selectedIndices.isNotEmpty(),
                            onClick = {
                                val chosen = cards.filterIndexed { i, _ -> i in selectedIndices }
                                vm.ai.saveGeneratedFlashcards(courseId, chosen, deckName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.emerald, contentColor = Color(0xFF0B0B0F)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("ai_fc_save_selected_btn")
                        ) {
                            Text("Save ${selectedIndices.size} Card(s) to SM-2 Deck", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun AiDictionaryLookupCard(
    query: String,
    activeLevel: String,
    yearCourses: List<Course>,
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val cleanQuery = query.trim()
    val state = aiState.dictState

    if (cleanQuery.length < 2 && state is AiTaskState.Idle) return

    HubPanel(borderColor = p.accent.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                Text("Mumba AI Dictionary", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            if (state !is AiTaskState.Idle) {
                TextButton(onClick = { vm.ai.clearDictState() }) {
                    Text("Clear", color = p.textMuted, fontSize = 11.5.sp)
                }
            }
        }

        if (cleanQuery.length >= 2) {
            Spacer(Modifier.height(6.dp))
            if (cloudState.user == null) {
                OutlinedButton(
                    onClick = { vm.cloud.signInWithGoogle(context) },
                    border = BorderStroke(1.dp, p.accent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Sign in with Google to define \"$cleanQuery\"", color = p.accent, fontSize = 12.5.sp)
                }
            } else {
                Button(
                    enabled = state !is AiTaskState.Loading,
                    onClick = { vm.ai.lookupDictionaryTerm(cleanQuery, activeLevel, yearCourses) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_dict_lookup_btn")
                ) {
                    if (state is AiTaskState.Loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Defining \"$cleanQuery\"...")
                    } else {
                        Text("Ask Mumba AI to Define \"$cleanQuery\"", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                    }
                }
            }
        }

        when (state) {
            is AiTaskState.Error -> {
                Spacer(Modifier.height(8.dp))
                Text(state.message, color = p.rose, fontSize = 12.sp)
            }
            is AiTaskState.Success -> {
                val entry: GeneratedDictEntry = state.data
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = p.border)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.term, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (entry.abbr.isNotBlank()) HubPill(entry.abbr, PillTone.ACCENT)
                }
                if (entry.pron.isNotBlank()) {
                    Text("/${entry.pron}/", color = p.textMuted, fontSize = 11.5.sp, fontStyle = FontStyle.Italic)
                }
                Spacer(Modifier.height(4.dp))
                Text(entry.def, color = p.text, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { HubPill(entry.category, PillTone.ACCENT) }
                    item { HubPill(entry.subject, PillTone.TEAL) }
                    items(entry.related) { r ->
                        HubPill("→ $r") {
                            vm.setDictLetter("ALL")
                            vm.setDictQuery(r)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("AI study aid — verify with official textbooks before exams.", color = p.amber, fontSize = 10.5.sp)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.ai.saveGeneratedDictEntry(entry) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.emerald, contentColor = Color(0xFF0B0B0F)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_dict_save_btn")
                ) { Text("Save to Offline Dictionary", fontWeight = FontWeight.Bold, fontSize = 12.5.sp) }
            }
            else -> Unit
        }
    }
}

@Composable
fun AiCaseGeneratorDialog(
    appState: AppState,
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val isYear3 = activeLevel != LEVEL_YEAR_2
    val yearCourses = coursesForLevel(appState.courses, activeLevel)
    val levelIds = yearCourses.map { it.id }.toSet()
    val coveredTopics = remember(appState.topics, levelIds) {
        appState.topics.filter { it.courseId in levelIds && it.status != "Pending" }.map { it.title }.distinct()
    }

    var focusTopic by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("Any") }
    var difficulty by remember { mutableStateOf("Intermediate") }
    var includeDrugs by remember(isYear3) { mutableStateOf(isYear3) }
    var drugSearch by remember { mutableStateOf("") }
    var selectedDrugIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val matchingDrugs = remember(drugSearch, cloudState.officialDrugs.size) {
        val q = drugSearch.trim().lowercase()
        val all = DrugLibraryData.allDrugs
        val source = if (q.isEmpty()) all.take(12)
        else all.filter {
            it.genericName.lowercase().contains(q) || it.pharmacologicalClass.lowercase().contains(q)
        }.take(12)
        source
    }
    val state = aiState.caseState

    AlertDialog(
        onDismissRequest = {
            if (state !is AiTaskState.Loading) {
                vm.ai.clearCaseState()
                onDismiss()
            }
        },
        containerColor = p.bgElev,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = p.accent)
                Text("Mumba AI 8-Step Case Generator", color = p.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Generates a fictional 8-step scenario with clinical reasoning Q&A tailored to ${shortLabelForLevel(activeLevel)}.",
                    color = p.textMuted,
                    fontSize = 12.sp
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = p.accentSoft,
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        if (coveredTopics.isNotEmpty()) {
                            "Anchored on ${coveredTopics.size} covered topic(s): ${coveredTopics.take(5).joinToString(", ")}${if (coveredTopics.size > 5) "..." else ""}"
                        } else {
                            "Tip: Mark topics as Reviewed/Revised in your courses so AI cases target exactly what you've covered. You can also type a topic below."
                        },
                        color = p.text,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (cloudState.user == null) {
                    OutlinedButton(
                        onClick = { vm.cloud.signInWithGoogle(context) },
                        border = BorderStroke(1.dp, p.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Sign in with Google first", color = p.accent) }
                }

                OutlinedTextField(
                    value = focusTopic,
                    onValueChange = { focusTopic = it },
                    label = { Text("Focus topic (optional)") },
                    placeholder = { Text("e.g., Pulmonary TB, Acute Kidney Injury") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_case_topic_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Specialty",
                        selectedText = specialty,
                        options = (listOf("Any") + CASE_CATEGORIES).map { it to it },
                        onSelect = { specialty = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    HubDropdownField(
                        label = "Difficulty",
                        selectedText = difficulty,
                        options = listOf("Beginner", "Intermediate", "Advanced").map { it to it },
                        onSelect = { difficulty = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (isYear3) {
                    HorizontalDivider(color = p.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeDrugs = !includeDrugs },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = includeDrugs, onCheckedChange = { includeDrugs = it })
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include Drug Library drugs (3rd Year)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text("Tests MOA, adverse effects, interactions & monitoring across the ${DrugLibraryData.allDrugs.size} drugs.", color = p.textMuted, fontSize = 11.sp)
                        }
                    }
                    if (includeDrugs) {
                        OutlinedTextField(
                            value = drugSearch,
                            onValueChange = { drugSearch = it },
                            placeholder = { Text("Optional: filter specific drug(s) or leave blank for random") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (selectedDrugIds.isNotEmpty()) {
                            Text("${selectedDrugIds.size} selected (tap to remove)", color = p.accent, fontSize = 11.sp)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(matchingDrugs, key = { it.id }) { drug ->
                                val picked = drug.id in selectedDrugIds
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            selectedDrugIds = if (picked) selectedDrugIds - drug.id
                                            else (selectedDrugIds + drug.id).take(5)
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (picked) p.accentStrong else p.card,
                                    border = BorderStroke(1.dp, if (picked) p.accent else p.border)
                                ) {
                                    Text(
                                        drug.genericName,
                                        color = if (picked) Color.White else p.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state is AiTaskState.Error) {
                    Text(state.message, color = p.rose, fontSize = 12.sp)
                }
                Text(
                    "Fictional educational scenario only — not medical advice or dosing guidance.",
                    color = p.amber,
                    fontSize = 10.5.sp
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = state !is AiTaskState.Loading,
                onClick = { vm.ai.clearCaseState(); onDismiss() }
            ) { Text("Cancel", color = p.textMuted) }
        },
        confirmButton = {
            Button(
                enabled = cloudState.user != null && state !is AiTaskState.Loading,
                onClick = {
                    vm.ai.generateClinicalCase(
                        academicLevel = activeLevel,
                        allTopics = appState.topics,
                        levelCourseIds = levelIds,
                        focusTopic = focusTopic,
                        specialtyHint = specialty,
                        difficulty = difficulty,
                        includeDrugs = includeDrugs,
                        selectedDrugIds = selectedDrugIds,
                        openAfterSave = true
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                modifier = Modifier.testTag("ai_case_generate_btn")
            ) {
                if (state is AiTaskState.Loading) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generating...")
                } else {
                    Text("Generate Case", fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

@Composable
fun AiMcqGeneratorDialog(
    appState: AppState,
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val yearCourses = coursesForLevel(appState.courses, activeLevel)
    var courseId by remember(activeLevel) {
        mutableStateOf(yearCourses.firstOrNull()?.id ?: appState.courses.first().id)
    }
    var topic by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var selectedNoteId by remember { mutableStateOf("") }
    var count by remember { mutableStateOf(5) }

    val state = aiState.mcqState
    var selectedIndices by remember(state) {
        mutableStateOf(
            if (state is AiTaskState.Success) state.data.indices.toSet() else emptySet()
        )
    }

    AlertDialog(
        onDismissRequest = {
            if (state !is AiTaskState.Loading) {
                vm.ai.clearMcqState()
                onDismiss()
            }
        },
        containerColor = p.bgElev,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = p.accent)
                Text("Mumba AI MCQ Generator", color = p.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Generate exam-style 4-option MCQs with explanations from your own Notebook note or pasted text (do not paste real patient records).",
                    color = p.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                if (cloudState.user == null) {
                    OutlinedButton(
                        onClick = { vm.cloud.signInWithGoogle(context) },
                        border = BorderStroke(1.dp, p.accent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Sign in with Google first", color = p.accent) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(courseId).code,
                        options = yearCourses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { courseId = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    HubDropdownField(
                        label = "Count",
                        selectedText = "$count MCQs",
                        options = listOf("5" to "5 MCQs", "8" to "8 MCQs", "10" to "10 MCQs"),
                        onSelect = { count = it.toIntOrNull() ?: 5 },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (appState.notes.isNotEmpty()) {
                    val pickedNote = appState.notes.find { it.id == selectedNoteId }
                    HubDropdownField(
                        label = "Load from My Notebook (optional)",
                        selectedText = pickedNote?.title ?: "None — paste or type below",
                        options = listOf("" to "None — paste or type below") +
                            appState.notes.map { it.id to "${it.title} (${vm.courseById(it.courseId).code})" },
                        onSelect = { id ->
                            selectedNoteId = id
                            val n = appState.notes.find { it.id == id }
                            if (n != null) {
                                courseId = if (yearCourses.any { it.id == n.courseId }) n.courseId else courseId
                                topic = n.topic.ifBlank { n.title }
                                notesText = n.content
                            }
                        }
                    )
                }

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic (e.g., Heart Failure, Antibiotics)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_mcq_topic_input")
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Study notes / lecture text") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("ai_mcq_notes_input")
                )

                Button(
                    enabled = cloudState.user != null && state !is AiTaskState.Loading,
                    onClick = {
                        vm.ai.generateMcqs(
                            academicLevel = activeLevel,
                            course = vm.courseById(courseId),
                            topic = topic,
                            notesText = notesText,
                            count = count
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_mcq_generate_btn")
                ) {
                    if (state is AiTaskState.Loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Drafting MCQs...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Draft MCQs with Mumba AI", fontWeight = FontWeight.Bold)
                    }
                }

                when (state) {
                    is AiTaskState.Error -> {
                        Text(state.message, color = p.rose, fontSize = 12.sp)
                    }
                    is AiTaskState.Success -> {
                        val mcqs: List<GeneratedMcq> = state.data
                        HorizontalDivider(color = p.border)
                        Text(
                            "Preview (${selectedIndices.size}/${mcqs.size} selected) — verify answers against course notes:",
                            color = p.amber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        mcqs.forEachIndexed { idx, m ->
                            val checked = idx in selectedIndices
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIndices = if (checked) selectedIndices - idx else selectedIndices + idx
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = p.card,
                                border = BorderStroke(1.dp, if (checked) p.accent else p.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { on ->
                                            selectedIndices = if (on) selectedIndices + idx else selectedIndices - idx
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        if (m.topic.isNotBlank()) HubPill(m.topic, PillTone.TEAL)
                                        Text("${idx + 1}. ${m.stem}", color = p.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 17.sp)
                                        m.options.forEachIndexed { optIdx, opt ->
                                            val isAns = optIdx == m.correctIndex
                                            Text(
                                                "${'A' + optIdx}. $opt${if (isAns) " ✓" else ""}",
                                                color = if (isAns) p.emerald else p.textMuted,
                                                fontWeight = if (isAns) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        if (m.explanation.isNotBlank()) {
                                            Text(
                                                "Why: ${m.explanation}",
                                                color = p.textMuted,
                                                fontSize = 11.sp,
                                                fontStyle = FontStyle.Italic
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = state !is AiTaskState.Loading,
                onClick = { vm.ai.clearMcqState(); onDismiss() }
            ) { Text("Close", color = p.textMuted) }
        },
        confirmButton = {
            if (state is AiTaskState.Success) {
                Button(
                    enabled = selectedIndices.isNotEmpty(),
                    onClick = {
                        val chosen = state.data.filterIndexed { i, _ -> i in selectedIndices }
                        vm.ai.saveGeneratedMcqs(courseId, chosen)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.emerald, contentColor = Color(0xFF0B0B0F)),
                    modifier = Modifier.testTag("ai_mcq_save_selected_btn")
                ) { Text("Save Selected (${selectedIndices.size})", fontWeight = FontWeight.Bold) }
            }
        }
    )
}

