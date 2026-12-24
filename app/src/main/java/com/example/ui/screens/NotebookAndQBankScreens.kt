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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun NotebookScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val levelCourses = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 })
    val levelIds = levelCourses.map { it.id }.toSet()
    val query = uiState.noteSearchQuery.trim().lowercase()
    val filtered = appState.notes.filter { n ->
        n.courseId in levelIds &&
            (uiState.noteFilterCourse == "ALL" || n.courseId == uiState.noteFilterCourse) &&
            (query.isEmpty() ||
                n.title.lowercase().contains(query) ||
                n.content.lowercase().contains(query) ||
                n.topic.lowercase().contains(query))
    }.sortedByDescending { it.bookmarked }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        item {
            SectionHead(title = "Personal Notebook") {
                Button(
                    onClick = { vm.setShowAddNoteDialog(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("note_add_btn")
                ) { Text("+ New Note", fontSize = 12.5.sp) }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.noteSearchQuery,
                    onValueChange = { vm.setNoteSearchQuery(it) },
                    placeholder = { Text("Search notes...") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f).testTag("note_search_input")
                )
                HubDropdownField(
                    label = "",
                    selectedText = if (uiState.noteFilterCourse == "ALL") "All Courses" else vm.courseById(uiState.noteFilterCourse).code,
                    options = listOf("ALL" to "All Courses") + levelCourses.map { it.id to "${it.code} · ${it.name}" },
                    onSelect = { vm.setNoteFilterCourse(it) },
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No notes yet",
                    message = "Capture lecture summaries, high-yield mnemonics, and exam pearls linked to your courses.",
                    actionLabel = "+ Create First Note",
                    onAction = { vm.setShowAddNoteDialog(true) }
                )
            }
        } else {
            items(filtered, key = { it.id }) { note ->
                val course = vm.courseById(note.courseId)
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, color = p.text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HubPill(course.code, PillTone.ACCENT)
                                if (note.topic.isNotBlank()) HubPill(note.topic, PillTone.TEAL)
                            }
                        }
                        IconButton(onClick = { vm.toggleNoteBookmark(note.id) }) {
                            Icon(
                                imageVector = if (note.bookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = "Bookmark note",
                                tint = if (note.bookmarked) p.accent else p.textMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(note.content, color = p.text, fontSize = 13.5.sp, lineHeight = 20.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(note.updatedAt, color = p.textMuted, fontSize = 11.sp)
                        Row {
                            TextButton(onClick = {
                                vm.setEditingNoteId(note.id)
                                vm.setShowAddNoteDialog(true)
                            }) { Text("Edit", color = p.accent, fontSize = 12.sp) }
                            TextButton(onClick = { vm.deleteNote(note.id) }) {
                                Text("Delete", color = p.rose, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showAddNoteDialog) {
        val editing = uiState.editingNoteId?.let { id -> appState.notes.find { it.id == id } }
        var courseId by remember(editing?.id) { mutableStateOf(editing?.courseId ?: uiState.courseId) }
        var topic by remember(editing?.id) { mutableStateOf(editing?.topic ?: "") }
        var title by remember(editing?.id) { mutableStateOf(editing?.title ?: "") }
        var content by remember(editing?.id) { mutableStateOf(editing?.content ?: "") }

        AlertDialog(
            onDismissRequest = { vm.setShowAddNoteDialog(false) },
            containerColor = p.bgElev,
            title = { Text(if (editing != null) "Edit Note" else "New Study Note", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(courseId).name,
                        options = levelCourses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { courseId = it }
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Topic (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Note Content") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("note_content_input")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.setShowAddNoteDialog(false) }) { Text("Cancel", color = p.textMuted) }
            },
            confirmButton = {
                Button(
                    onClick = { vm.saveNote(editing?.id, courseId, topic, title, content) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.testTag("note_save_btn")
                ) { Text("Save Note") }
            }
        )
    }
}

@Composable
fun QBankScreen(
    appState: AppState,
    uiState: HubUiState,
    cloudState: com.example.cloud.CloudUiState,
    aiState: com.example.ai.AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val levelCourses = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 })
    val levelIds = levelCourses.map { it.id }.toSet()
    val levelBank = appState.qbank.filter { it.courseId in levelIds }
    val filtered = levelBank.filter { q ->
        (uiState.qbankFilterCourse == "ALL" || q.courseId == uiState.qbankFilterCourse) &&
            (uiState.qbankFilterMode == "all" || q.lastCorrect == false)
    }
    val answeredMap = remember { mutableStateMapOf<String, Int>() }
    val mastered = levelBank.count { it.lastCorrect == true }
    val incorrectCount = levelBank.count { it.lastCorrect == false }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
    ) {
        item {
            SectionHead(title = "Question Bank") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { vm.setShowAiMcqModal(true) },
                        border = BorderStroke(1.dp, p.accent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("qbank_ai_btn")
                    ) { Text("+ AI MCQs", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { vm.setShowAddQBankDialog(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("qbank_add_btn")
                    ) { Text("+ Add MCQ", fontSize = 12.sp) }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard("${levelBank.size}", "Total Qs", modifier = Modifier.weight(1f))
                KpiCard("$mastered", "Mastered", p.emerald, Modifier.weight(1f))
                KpiCard("$incorrectCount", "Review", p.rose, Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HubDropdownField(
                    label = "",
                    selectedText = if (uiState.qbankFilterCourse == "ALL") "All Courses" else vm.courseById(uiState.qbankFilterCourse).code,
                    options = listOf("ALL" to "All Courses") + levelCourses.map { it.id to "${it.code} · ${it.name}" },
                    onSelect = { vm.setQBankFilters(courseId = it) },
                    modifier = Modifier.weight(1f)
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterPill("All (${levelBank.size})", uiState.qbankFilterMode == "all") {
                        vm.setQBankFilters(mode = "all")
                    }
                }
                item {
                    FilterPill("Incorrect Review ($incorrectCount)", uiState.qbankFilterMode == "incorrect") {
                        vm.setQBankFilters(mode = "incorrect")
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateBox(
                    title = if (uiState.qbankFilterMode == "incorrect") "No incorrect questions!" else "No questions yet",
                    message = if (uiState.qbankFilterMode == "incorrect") {
                        "Every attempted question is currently correct. Great job!"
                    } else {
                        "Build your own exam-ready MCQs with explanations. Answers automatically feed into Performance tracking."
                    },
                    actionLabel = "+ AI MCQs from Notes",
                    onAction = { vm.setShowAiMcqModal(true) },
                    secondaryLabel = "+ Add Manual",
                    onSecondary = { vm.setShowAddQBankDialog(true) }
                )
            }
        } else {
            items(filtered, key = { it.id }) { q ->
                val chosen = answeredMap[q.id]
                val course = vm.courseById(q.courseId)
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HubPill(course.code, PillTone.ACCENT)
                            HubPill(q.topic, PillTone.TEAL)
                            when (q.lastCorrect) {
                                true -> HubPill("Mastered", PillTone.EMERALD)
                                false -> HubPill("Needs Review", PillTone.ROSE)
                                null -> HubPill("New")
                            }
                        }
                        TextButton(onClick = { vm.deleteQBankQuestion(q.id) }) {
                            Text("Delete", color = p.rose, fontSize = 11.5.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(q.stem, color = p.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
                    Spacer(Modifier.height(10.dp))
                    q.options.forEachIndexed { idx, opt ->
                        val isSelected = chosen == idx
                        val isAnswer = idx == q.correctIndex
                        val bgColor = when {
                            chosen == null -> p.bgElev
                            isAnswer -> p.emerald.copy(alpha = 0.16f)
                            isSelected -> p.rose.copy(alpha = 0.18f)
                            else -> p.bgElev
                        }
                        val borderColor = when {
                            chosen == null -> p.border
                            isAnswer -> p.emerald
                            isSelected -> p.rose
                            else -> p.border
                        }
                        val letter = ('A' + idx).toString()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .heightIn(min = 48.dp)
                                .clickable(enabled = chosen == null) {
                                    answeredMap[q.id] = idx
                                    vm.answerQBankQuestion(q.id, idx)
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$letter.", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(opt, color = p.text, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                if (chosen != null && isAnswer) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = p.emerald, modifier = Modifier.size(18.dp))
                                } else if (chosen != null && isSelected && !isAnswer) {
                                    Icon(Icons.Default.Cancel, contentDescription = "Incorrect", tint = p.rose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (chosen != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = p.accentSoft,
                            border = BorderStroke(1.dp, p.accent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (chosen == q.correctIndex) "Correct!" else "Incorrect — Answer: ${('A' + q.correctIndex)}",
                                    color = if (chosen == q.correctIndex) p.emerald else p.rose,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                if (q.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(q.explanation, color = p.text, fontSize = 12.5.sp, lineHeight = 18.sp)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { answeredMap.remove(q.id) }) {
                                Text("Try Again", color = p.accent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showAddQBankDialog) {
        var courseId by remember { mutableStateOf(uiState.courseId) }
        var topic by remember { mutableStateOf("") }
        var stem by remember { mutableStateOf("") }
        var optA by remember { mutableStateOf("") }
        var optB by remember { mutableStateOf("") }
        var optC by remember { mutableStateOf("") }
        var optD by remember { mutableStateOf("") }
        var correctIdx by remember { mutableIntStateOf(0) }
        var explanation by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { vm.setShowAddQBankDialog(false) },
            containerColor = p.bgElev,
            title = { Text("Add Question Bank MCQ", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(courseId).name,
                        options = levelCourses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { courseId = it }
                    )
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = stem, onValueChange = { stem = it }, label = { Text("Question Stem") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C (opt)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D (opt)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    HubDropdownField(
                        label = "Correct Answer",
                        selectedText = "Option ${'A' + correctIdx}",
                        options = listOf("0" to "Option A", "1" to "Option B", "2" to "Option C", "3" to "Option D"),
                        onSelect = { correctIdx = it.toInt() }
                    )
                    OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.setShowAddQBankDialog(false) }) { Text("Cancel", color = p.textMuted) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.addQBankQuestion(
                            courseId = courseId,
                            topic = topic,
                            stem = stem,
                            options = listOf(optA, optB, optC, optD),
                            correctIdx = correctIdx,
                            explanation = explanation
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                ) { Text("Save MCQ") }
            }
        )
    }

    if (uiState.showAiMcqModal) {
        AiMcqGeneratorDialog(
            appState = appState,
            cloudState = cloudState,
            aiState = aiState,
            vm = vm,
            onDismiss = { vm.setShowAiMcqModal(false) }
        )
    }
}

@Composable
private fun FilterPill(label: String, active: Boolean, onClick: () -> Unit) {
    val p = HubTheme.palette
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (active) p.accentStrong else p.card,
        border = BorderStroke(1.dp, if (active) p.accent else p.border)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, color = if (active) Color.White else p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
