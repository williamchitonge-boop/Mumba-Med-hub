package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun CalendarScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        when (uiState.calTab) {
            "events" -> {
                item {
                    var title by remember { mutableStateOf("") }
                    var date by remember { mutableStateOf("2027-02-22") }
                    var type by remember { mutableStateOf("CA Test") }
                    HubPanel {
                        Text("Add 2027 Milestone", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = title, onValueChange = { title = it },
                            placeholder = { Text("e.g., MBS 300 CA Test 1") },
                            singleLine = true, modifier = Modifier.fillMaxWidth().testTag("cal_title_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = date, onValueChange = { date = it },
                                placeholder = { Text("YYYY-MM-DD") }, singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            HubDropdownField(
                                label = "",
                                selectedText = type,
                                options = listOf("CA Test", "Exam", "Assignment", "Practical", "Semester").map { it to it },
                                onSelect = { type = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    vm.addCalendarEvent(title, date, type)
                                    title = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.testTag("cal_add_btn")
                        ) { Text("+ Add Event") }
                    }
                }
                val sorted = appState.calendar.sortedBy { it.date }
                items(sorted, key = { it.id }) { ev ->
                    val days = daysUntil(ev.date)
                    HubPanel {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                HubPill(if (days < 0) "Past" else "${days}d", PillTone.ACCENT)
                                Column {
                                    Text(ev.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${ev.date} · ${ev.type}", color = p.textMuted, fontSize = 12.sp)
                                }
                            }
                            TextButton(onClick = { vm.deleteCalendarEvent(ev.id) }) {
                                Text("×", color = p.rose, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            "classes" -> {
                item {
                    var day by remember { mutableStateOf("Monday") }
                    var courseId by remember { mutableStateOf(appState.courses.first().id) }
                    var start by remember { mutableStateOf("08:00") }
                    var end by remember { mutableStateOf("10:00") }
                    var room by remember { mutableStateOf("") }
                    HubPanel {
                        Text("Add Weekly Class Hour", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HubDropdownField(
                                label = "Day", selectedText = day,
                                options = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday").map { it to it },
                                onSelect = { day = it }, modifier = Modifier.weight(1f)
                            )
                            HubDropdownField(
                                label = "Course", selectedText = vm.courseById(courseId).name,
                                options = appState.courses.map { it.id to it.name },
                                onSelect = { courseId = it }, modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = start, onValueChange = { start = it }, placeholder = { Text("08:00") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = end, onValueChange = { end = it }, placeholder = { Text("10:00") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = room, onValueChange = { room = it }, placeholder = { Text("Room") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { vm.addClassSlot(day, courseId, start, end, room); room = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                        ) { Text("+ Add Class") }
                    }
                }
                if (appState.classTimetable.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "No class hours added yet",
                            message = "Add your weekly lectures once your school releases the timetable—you can edit or remove them anytime."
                        )
                    }
                } else {
                    items(appState.classTimetable, key = { it.id }) { cl ->
                        HubPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    HubPill(cl.day, PillTone.ACCENT)
                                    Column {
                                        Text(vm.courseById(cl.courseId).name, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("${cl.start} – ${cl.end}${if (cl.room.isNotBlank()) " · ${cl.room}" else ""}", color = p.textMuted, fontSize = 12.sp)
                                    }
                                }
                                TextButton(onClick = { vm.deleteClassSlot(cl.id) }) {
                                    Text("×", color = p.rose, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
            "timetable" -> {
                item {
                    var day by remember { mutableStateOf("Daily") }
                    var label by remember { mutableStateOf("") }
                    var start by remember { mutableStateOf("19:00") }
                    var end by remember { mutableStateOf("21:00") }
                    HubPanel {
                        Text("Add Study Block", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HubDropdownField(
                                label = "", selectedText = day,
                                options = listOf("Daily", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").map { it to it },
                                onSelect = { day = it }, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = label, onValueChange = { label = it },
                                placeholder = { Text("Study block name") }, singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = start, onValueChange = { start = it }, placeholder = { Text("19:00") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = end, onValueChange = { end = it }, placeholder = { Text("21:00") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { if (label.isNotBlank()) { vm.addStudyBlock(day, label, start, end); label = "" } },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                        ) { Text("+ Save Block") }
                    }
                }
                items(appState.timetable, key = { it.id }) { b ->
                    HubPanel {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                HubPill(b.day, PillTone.TEAL)
                                Column {
                                    Text(b.label, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${b.start} – ${b.end}", color = p.textMuted, fontSize = 12.sp)
                                }
                            }
                            TextButton(onClick = { vm.deleteStudyBlock(b.id) }) {
                                Text("×", color = p.rose, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    HubPanel {
                        Text("Today's Study Queue", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HubPill("${vm.dueCards().size} cards due", PillTone.ACCENT) {
                                vm.navigate(AppRoute.CARDS, cardsTab = "review")
                            }
                            HubPill("${vm.dueTopics().size} topics due", PillTone.TEAL)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaCalcScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    showPicker: Boolean = true
) {
    val p = HubTheme.palette
    val selCourse = appState.courses.find { it.id == uiState.courseId } ?: appState.courses.first()
    val combo = selCourse.comboId?.let { id -> COMBINED_COURSES.find { it.id == id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        if (showPicker) {
            item {
                val options = appState.courses.filter { it.comboId == null }.map { it.id to "${it.name} (${it.code})" } +
                    COMBINED_COURSES.map { cb ->
                        cb.parts.first().id to "${cb.code} — ${cb.parts.joinToString(" / ") { "${it.label} ${(it.weight * 100).toInt()}%" }}"
                    }
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    HubDropdownField(
                        label = "Select Course",
                        selectedText = if (combo != null) "${combo.code} (Combined)" else "${selCourse.name} (${selCourse.code})",
                        options = options,
                        onSelect = { vm.setCalcCourse(it) }
                    )
                }
            }
        }
        if (combo != null) {
            item {
                var combCa = 0.0
                var combExam = 0.0
                var anyExam = false
                combo.parts.forEach { part ->
                    val m = getCaMetrics(appState.caData, part.id)
                    combCa += m.caScore * part.weight
                    if (m.entry.examScore.isNotBlank()) anyExam = true
                    combExam += m.examContrib * part.weight
                }
                val total = combCa + combExam
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(p.accent.copy(alpha = 0.18f), p.teal.copy(alpha = 0.12f))))
                        .border(1.dp, p.accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${combo.code} · ${combo.semester}", color = p.text, fontWeight = FontWeight.Bold)
                                Text(combo.name, color = p.textMuted, fontSize = 12.sp)
                            }
                            HubPill(if (anyExam) gradeFor(total) else "CA", PillTone.ACCENT)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiCard("${String.format("%.1f", combCa)}/40", "Combined CA", modifier = Modifier.weight(1f))
                            KpiCard("${String.format("%.1f", combExam)}/60", "Exam", modifier = Modifier.weight(1f))
                            KpiCard("${String.format("%.1f", total)}%", "Final Total", modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("COMBINED EXAM SCORE NEEDED", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        NeedGrid(combCa)
                    }
                }
            }
            items(combo.parts, key = { it.id }) { part ->
                CourseCalcPanel(
                    cid = part.id,
                    title = "${part.label} (${(part.weight * 100).toInt()}%)",
                    appState = appState,
                    vm = vm
                )
            }
        } else {
            item {
                CourseCalcPanel(
                    cid = selCourse.id,
                    title = selCourse.name,
                    appState = appState,
                    vm = vm
                )
            }
        }
        item {
            HubPanel {
                Text("Grading Scale (C–A+)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                GRADE_SCALE.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { g ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = p.bgElev,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    HubPill(g.grade, PillTone.ACCENT)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${g.min}–${g.max}%", color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseCalcPanel(
    cid: String,
    title: String,
    appState: AppState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val m = getCaMetrics(appState.caData, cid)
    val d = m.entry
    val total = m.caScore + m.examContrib

    HubPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            HubPill("Wt: ${m.totalWeight.toInt()}/40%", if (m.totalWeight.toInt() == 40) PillTone.TEAL else PillTone.ROSE)
        }
        Spacer(Modifier.height(10.dp))
        CalcInputRow("Test 1 (%)", d.test1, { vm.updateCaField(cid) { e -> e.copy(test1 = it) } }, "Wt (%)", d.wTest1, { vm.updateCaField(cid) { e -> e.copy(wTest1 = it) } })
        CalcInputRow("Test 2 (%)", d.test2, { vm.updateCaField(cid) { e -> e.copy(test2 = it) } }, "Wt (%)", d.wTest2, { vm.updateCaField(cid) { e -> e.copy(wTest2 = it) } })
        CalcInputRow("Assignment (%)", d.assignment, { vm.updateCaField(cid) { e -> e.copy(assignment = it) } }, "Wt (%)", d.wAssign, { vm.updateCaField(cid) { e -> e.copy(wAssign = it) } })
        CalcInputRow("Lab (%)", d.lab, { vm.updateCaField(cid) { e -> e.copy(lab = it) } }, "Wt (%)", d.wLab, { vm.updateCaField(cid) { e -> e.copy(wLab = it) } })
        Spacer(Modifier.height(4.dp))
        HubFieldLabel("Final Exam Score (% of 60%)")
        OutlinedTextField(
            value = d.examScore,
            onValueChange = { vm.updateCaField(cid) { e -> e.copy(examScore = it) } },
            placeholder = { Text("Optional final exam %") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = p.border)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CA Score: ${String.format("%.1f", m.caScore)} / 40",
                color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp
            )
            HubPill(
                if (d.examScore.isNotBlank()) "${String.format("%.1f", total)}% · ${gradeFor(total)}" else "Target ${appState.personalCaTarget}/40",
                if (m.caScore >= appState.personalCaTarget) PillTone.EMERALD else PillTone.AMBER
            )
        }
        Spacer(Modifier.height(6.dp))
        HubProgressBar((m.caScore / 40.0).toFloat(), if (m.caScore >= appState.personalCaTarget) p.emerald else p.accent)
        Spacer(Modifier.height(10.dp))
        Text("EXAM SCORE NEEDED FOR GRADE", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        NeedGrid(m.caScore)
    }
}

@Composable
private fun CalcInputRow(
    l1: String, v1: String, onV1: (String) -> Unit,
    l2: String, v2: String, onV2: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1.3f)) {
            HubFieldLabel(l1)
            OutlinedTextField(value = v1, onValueChange = onV1, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Column(modifier = Modifier.weight(0.9f)) {
            HubFieldLabel(l2)
            OutlinedTextField(value = v2, onValueChange = onV2, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun NeedGrid(caScore: Double) {
    val p = HubTheme.palette
    val targets = listOf("C" to 50, "C+" to 56, "B" to 62, "B+" to 68, "A" to 76, "A+" to 86)
    targets.chunked(3).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            row.forEach { (grade, minScore) ->
                val need = ((minScore - caScore) / 60.0) * 100.0
                val (valText, valColor) = when {
                    need > 100.0 -> "Impossible" to p.rose
                    need <= 0.0 -> "Secured" to p.emerald
                    else -> "${String.format("%.1f", need)}%" to p.accent
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = p.bgElev,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(valText, color = valColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text("$grade ($minScore%)", color = p.textMuted, fontSize = 10.5.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val p = HubTheme.palette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        when (uiState.settingsTab) {
            "appearance" -> {
                item {
                    var name by remember(appState.studentName) { mutableStateOf(appState.studentName) }
                    var stage by remember(appState.stage) { mutableStateOf(appState.stage) }
                    var target by remember(appState.personalCaTarget) { mutableStateOf(appState.personalCaTarget.toString()) }
                    HubPanel {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dark Mode", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Switch(
                                checked = appState.theme == "dark",
                                onCheckedChange = { vm.toggleTheme() },
                                modifier = Modifier.testTag("settings_theme_switch")
                            )
                        }
                    }
                    val cloudState by vm.cloudState.collectAsState()
                    CloudAccountStrip(cloudState = cloudState, vm = vm)
                    HubPanel(borderColor = p.accent.copy(alpha = 0.4f)) {
                        Text("Academic Level", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Switching levels personalises your dashboard, courses, and progress stats without deleting any saved data.",
                            color = p.textMuted,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val isY2 = appState.selectedAcademicLevel == LEVEL_YEAR_2
                            val isY3 = !isY2
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { vm.selectAcademicLevel(LEVEL_YEAR_2) }
                                    .testTag("settings_level_y2"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isY2) p.accentSoft else p.bgElev,
                                border = BorderStroke(if (isY2) 2.dp else 1.dp, if (isY2) p.accent else p.border)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("2nd Year Med", color = if (isY2) p.accent else p.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text("CBU New Curriculum", color = p.textMuted, fontSize = 11.sp)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { vm.selectAcademicLevel(LEVEL_YEAR_3) }
                                    .testTag("settings_level_y3"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isY3) p.accentSoft else p.bgElev,
                                border = BorderStroke(if (isY3) 2.dp else 1.dp, if (isY3) p.accent else p.border)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("3rd Year Med", color = if (isY3) p.accent else p.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text("CBU Old Curriculum", color = p.textMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    HubPanel {
                        Text("Student Profile", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        HubFieldLabel("Name")
                        OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Stage / Label")
                        OutlinedTextField(value = stage, onValueChange = { stage = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Personal CA Target (/40)")
                        OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { vm.saveProfile(name, stage, target.toIntOrNull() ?: 25) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                        ) { Text("Save Profile") }
                    }
                }
            }
            "courses" -> {
                item {
                    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
                    val yearCourses = coursesForLevel(appState.courses, activeLevel)
                    HubPanel {
                        Text(groupForLevel(activeLevel), color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        yearCourses.forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(c.name, color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                    Text(c.code, color = p.textMuted, fontSize = 11.sp)
                                }
                                HubDropdownField(
                                    label = "", selectedText = c.semester,
                                    options = listOf("Semester 1" to "Semester 1", "Semester 2" to "Semester 2"),
                                    onSelect = { vm.updateCourseMeta(c.id, semester = it) },
                                    modifier = Modifier.weight(1f)
                                )
                                HubDropdownField(
                                    label = "", selectedText = c.priority,
                                    options = listOf("High", "Medium", "Low").map { it to it },
                                    onSelect = { vm.updateCourseMeta(c.id, priority = it) },
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                            HorizontalDivider(color = p.border)
                        }
                    }
                }
            }
            "weights" -> {
                item {
                    var wAudio by remember(appState.weights.audio) { mutableStateOf(appState.weights.audio.toString()) }
                    var wNotes by remember(appState.weights.notes) { mutableStateOf(appState.weights.notes.toString()) }
                    var wRecall by remember(appState.weights.recall) { mutableStateOf(appState.weights.recall.toString()) }
                    HubPanel {
                        Text("Activity Multipliers", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        HubFieldLabel("Audio / Video")
                        OutlinedTextField(value = wAudio, onValueChange = { wAudio = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Lecture Notes")
                        OutlinedTextField(value = wNotes, onValueChange = { wNotes = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Flashcards / Past Papers")
                        OutlinedTextField(value = wRecall, onValueChange = { wRecall = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                vm.saveWeights(
                                    wAudio.toDoubleOrNull() ?: 0.5,
                                    wNotes.toDoubleOrNull() ?: 1.0,
                                    wRecall.toDoubleOrNull() ?: 1.5
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                        ) { Text("Save Weights") }
                    }
                }
            }
            else -> {
                item {
                    HubPanel {
                        Text("Backup & Export", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onExportBackup,
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                            ) { Text("Export JSON") }
                            OutlinedButton(
                                onClick = onImportBackup,
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.5f))
                            ) { Text("Import Backup", color = p.accent) }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { vm.setShowResetConfirm(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.rose, contentColor = Color.White)
                        ) { Text("Reset App") }
                    }
                }
            }
        }
    }
}
