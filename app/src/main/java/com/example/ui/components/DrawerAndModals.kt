package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.theme.HubTheme

@Composable
fun HubDrawerContent(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onCloseDrawer: () -> Unit
) {
    val p = HubTheme.palette
    val top = uiState.drawerStack.lastOrNull() ?: DrawerPage.ROOT

    ModalDrawerSheet(
        modifier = Modifier.widthIn(max = 326.dp),
        drawerContainerColor = p.bgElev,
        drawerContentColor = p.text
    ) {
        if (top == DrawerPage.ROOT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(p.accent.copy(alpha = 0.22f), p.teal.copy(alpha = 0.10f))))
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.img_doc_tablet),
                    contentDescription = stringResource(R.string.cd_profile_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, p.accent, RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(appState.studentName, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    Text(appState.stage, color = p.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = p.border)
            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    DrawerSectionLabel("Core")
                    DrawerRow(Icons.Default.Home, "Home", null, active = uiState.route == AppRoute.HOME) {
                        vm.navigate(AppRoute.HOME); onCloseDrawer()
                    }
                    DrawerRow(Icons.Default.School, "2027 Courses (Sem 1 & 2)", "7 official · 10 study tracks", hasArrow = true) {
                        vm.pushDrawer(DrawerPage.COURSES)
                    }
                    DrawerRow(Icons.Default.Folder, "Library & Vault", "Notes, audio, video & exams", badge = "${appState.files.size}", hasArrow = true) {
                        vm.pushDrawer(DrawerPage.LIBRARY)
                    }
                    DrawerRow(Icons.Default.Style, "Flashcards & Anki Import", "Review, create & bulk import", badge = "${vm.dueCards().size}", hasArrow = true) {
                        vm.pushDrawer(DrawerPage.CARDS)
                    }
                    DrawerSectionLabel("Clinical & Mastery")
                    DrawerRow(Icons.Default.MedicalServices, "Clinical Case Library", "Interactive 8-step cases", badge = "${appState.cases.size}", active = uiState.route == AppRoute.CASES) {
                        vm.navigate(AppRoute.CASES, clearActiveCase = true); onCloseDrawer()
                    }
                    DrawerRow(Icons.Default.MenuBook, "Medical Dictionary", "A–Z terms & abbreviations", badge = "${appState.dictionary.size}", active = uiState.route == AppRoute.DICTIONARY) {
                        vm.navigate(AppRoute.DICTIONARY); onCloseDrawer()
                    }
                    DrawerRow(Icons.Default.BarChart, "Performance Breakdown", "Subject & topic analytics", active = uiState.route == AppRoute.PERFORMANCE) {
                        vm.navigate(AppRoute.PERFORMANCE); onCloseDrawer()
                    }
                    DrawerRow(Icons.Default.EmojiEvents, "Achievement Centre", "Real study badges", badge = "${appState.unlockedBadges.size}", active = uiState.route == AppRoute.ACHIEVEMENTS) {
                        vm.navigate(AppRoute.ACHIEVEMENTS); onCloseDrawer()
                    }
                    DrawerSectionLabel("Planning & Tools")
                    DrawerRow(Icons.Default.CalendarMonth, "2027 Schedule", "Calendar, class & study blocks", active = uiState.route == AppRoute.CALENDAR) {
                        vm.navigate(AppRoute.CALENDAR, calTab = "events"); onCloseDrawer()
                    }
                    DrawerRow(Icons.Default.Calculate, "CA & Exam Calculator", "40% CA · 60% Final", active = uiState.route == AppRoute.CALC) {
                        vm.navigate(AppRoute.CALC); onCloseDrawer()
                    }
                    DrawerRow(Icons.Default.Settings, "Settings", "Theme, weights & backup", active = uiState.route == AppRoute.SETTINGS) {
                        vm.navigate(AppRoute.SETTINGS, settingsTab = "appearance"); onCloseDrawer()
                    }
                }
            }
            HorizontalDivider(color = p.border)
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onCloseDrawer(); vm.setShowUploadModal(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) { Text("+ Upload", fontSize = 12.5.sp) }
                OutlinedButton(
                    onClick = { vm.toggleTheme() },
                    border = BorderStroke(1.dp, p.border)
                ) { Text(if (p.isDark) "Light" else "Dark", color = p.text, fontSize = 12.5.sp) }
            }
        } else {
            val title = when (top) {
                DrawerPage.COURSES -> "2027 Courses"
                DrawerPage.LIBRARY -> "Library & Vault"
                else -> "Flashcards"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.card)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.popDrawer() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_back), tint = p.accent)
                }
                Text(title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            }
            HorizontalDivider(color = p.border)
            LazyColumn(modifier = Modifier.weight(1f)) {
                when (top) {
                    DrawerPage.COURSES -> {
                        item { DrawerSectionLabel("Semester 1") }
                        items(appState.courses.filter { it.semester == "Semester 1" }, key = { it.id }) { c ->
                            DrawerRow(Icons.Default.School, c.name, c.code) {
                                vm.navigate(AppRoute.COURSE, courseId = c.id, courseTab = "overview")
                                onCloseDrawer()
                            }
                        }
                        item { DrawerSectionLabel("Semester 2") }
                        items(appState.courses.filter { it.semester == "Semester 2" }, key = { it.id }) { c ->
                            DrawerRow(Icons.Default.School, c.name, c.code) {
                                vm.navigate(AppRoute.COURSE, courseId = c.id, courseTab = "overview")
                                onCloseDrawer()
                            }
                        }
                    }
                    DrawerPage.LIBRARY -> {
                        item {
                            DrawerRow(Icons.Default.Folder, "Categories", null) { vm.navigate(AppRoute.LIBRARY, libTab = "categories"); onCloseDrawer() }
                            DrawerRow(Icons.Default.Description, "Lecture Notes", null, badge = "${appState.files.count { it.category == "notes" }}") { vm.navigate(AppRoute.LIBRARY, libTab = "notes"); onCloseDrawer() }
                            DrawerRow(Icons.Default.Mic, "Lecture Recordings", null, badge = "${appState.files.count { it.category == "audio" }}") { vm.navigate(AppRoute.LIBRARY, libTab = "audio"); onCloseDrawer() }
                            DrawerRow(Icons.Default.PlayCircle, "Explanatory Media", null, badge = "${appState.files.count { it.category == "video" }}") { vm.navigate(AppRoute.LIBRARY, libTab = "video"); onCloseDrawer() }
                            DrawerRow(Icons.Default.Quiz, "Tests & Exam Papers", null, badge = "${appState.files.count { it.category == "exams" }}") { vm.navigate(AppRoute.LIBRARY, libTab = "exams"); onCloseDrawer() }
                        }
                    }
                    else -> {
                        item {
                            DrawerRow(Icons.Default.Style, "Review Due", null, badge = "${vm.dueCards().size}") { vm.navigate(AppRoute.CARDS, cardsTab = "review"); onCloseDrawer() }
                            DrawerRow(Icons.Default.AddCircle, "Create Basic Card", null) { vm.navigate(AppRoute.CARDS, cardsTab = "create"); onCloseDrawer() }
                            DrawerRow(Icons.Default.Image, "Image Occlusion", null) { vm.navigate(AppRoute.CARDS, cardsTab = "occlusion"); onCloseDrawer() }
                            DrawerRow(Icons.Default.UploadFile, "Anki Bulk Import", null) { vm.navigate(AppRoute.CARDS, cardsTab = "import"); onCloseDrawer() }
                            DrawerRow(Icons.Default.CollectionsBookmark, "All Decks", null) { vm.navigate(AppRoute.CARDS, cardsTab = "decks"); onCloseDrawer() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = HubTheme.palette.textMuted,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp,
        modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    badge: String? = null,
    active: Boolean = false,
    hasArrow: Boolean = false,
    onClick: () -> Unit
) {
    val p = HubTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) p.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (active) p.accent else p.textMuted, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (active) p.accent else p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, color = p.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (badge != null) {
            HubPill(badge, if (active) PillTone.ACCENT else PillTone.NEUTRAL)
        }
        if (hasArrow) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = p.textMuted)
        }
    }
}

@Composable
fun HubModals(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onPickVaultFile: (courseId: String, category: String, topicId: String) -> Unit
) {
    val p = HubTheme.palette

    if (uiState.showUploadModal) {
        var selCourse by remember { mutableStateOf(uiState.courseId) }
        AlertDialog(
            onDismissRequest = { vm.setShowUploadModal(false) },
            containerColor = p.bgElev,
            title = { Text("Upload to Course Vault", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(selCourse).name,
                        options = appState.courses.map { it.id to "${it.name} (${it.code})" },
                        onSelect = { selCourse = it }
                    )
                    listOf(
                        "notes" to "PDF / PPT Notes",
                        "audio" to "Lecture Audio",
                        "video" to "Video Lesson",
                        "exams" to "Test / Exam Paper"
                    ).forEach { (cat, lbl) ->
                        OutlinedButton(
                            onClick = { onPickVaultFile(selCourse, cat, "") },
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(lbl, color = p.text, fontWeight = FontWeight.SemiBold) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setShowUploadModal(false) }) { Text("Close", color = p.textMuted) }
            }
        )
    }

    if (uiState.showSearchModal) {
        var q by remember { mutableStateOf("") }
        val ql = q.trim().lowercase()
        AlertDialog(
            onDismissRequest = { vm.setShowSearchModal(false) },
            containerColor = p.bgElev,
            title = { Text("Search Hub", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp)) {
                    OutlinedTextField(
                        value = q, onValueChange = { q = it },
                        placeholder = { Text("Search courses, cases, dictionary, files...") },
                        singleLine = true, modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (ql.isEmpty()) {
                            Text("Type a keyword to jump anywhere.", color = p.textMuted, fontSize = 13.sp)
                        } else {
                            appState.courses.filter { it.name.lowercase().contains(ql) || it.code.lowercase().contains(ql) }.forEach { c ->
                                SearchResultRow(c.name, c.code) {
                                    vm.setShowSearchModal(false)
                                    vm.navigate(AppRoute.COURSE, courseId = c.id, courseTab = "overview")
                                }
                            }
                            appState.dictionary.filter { it.term.lowercase().contains(ql) || it.abbr.lowercase().contains(ql) }.forEach { d ->
                                SearchResultRow(d.term, "Dictionary") {
                                    vm.setShowSearchModal(false)
                                    vm.setDictQuery(d.term)
                                    vm.navigate(AppRoute.DICTIONARY)
                                }
                            }
                            appState.cases.filter { it.title.lowercase().contains(ql) }.forEach { cs ->
                                SearchResultRow(cs.title, "Clinical Case") {
                                    vm.setShowSearchModal(false)
                                    vm.openCase(cs.id)
                                }
                            }
                            appState.files.filter { it.name.lowercase().contains(ql) }.forEach { f ->
                                SearchResultRow(f.name, "Vault · ${f.category}") {
                                    vm.setShowSearchModal(false)
                                    vm.openFile(f)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setShowSearchModal(false) }) { Text("Close", color = p.accent) }
            }
        )
    }

    if (uiState.showHistoryModal) {
        AlertDialog(
            onDismissRequest = { vm.setShowHistoryModal(false) },
            containerColor = p.bgElev,
            title = { Text("Recent Activity", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (appState.history.isEmpty()) {
                        Text("No study activity logged yet.", color = p.textMuted, fontSize = 13.sp)
                    } else {
                        appState.history.forEach { h ->
                            Column {
                                Text(h.text, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(h.at, color = p.textMuted, fontSize = 11.sp)
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(color = p.border)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setShowHistoryModal(false) }) { Text("Close", color = p.accent) }
            }
        )
    }

    if (uiState.showNewCaseModal) {
        var title by remember { mutableStateOf("") }
        var spec by remember { mutableStateOf(CASE_CATEGORIES.first()) }
        var diff by remember { mutableStateOf("Beginner") }
        var dur by remember { mutableStateOf("15 min") }
        var pres by remember { mutableStateOf("") }
        var hist by remember { mutableStateOf("") }
        var exam by remember { mutableStateOf("") }
        var inv by remember { mutableStateOf("") }
        var reas by remember { mutableStateOf("") }
        var diffDx by remember { mutableStateOf("") }
        var patho by remember { mutableStateOf("") }
        var exp by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { vm.setShowNewCaseModal(false) },
            containerColor = p.bgElev,
            title = { Text("Add Clinical Case (Manual)", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Case Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HubDropdownField("Specialty", spec, CASE_CATEGORIES.map { it to it }, { spec = it }, Modifier.weight(1f))
                        HubDropdownField("Level", diff, listOf("Beginner", "Intermediate", "Advanced").map { it to it }, { diff = it }, Modifier.weight(1f))
                    }
                    OutlinedTextField(value = dur, onValueChange = { dur = it }, label = { Text("Est. Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pres, onValueChange = { pres = it }, label = { Text("1. Patient Presentation") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hist, onValueChange = { hist = it }, label = { Text("2. History") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = exam, onValueChange = { exam = it }, label = { Text("3. Clinical Examination") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = inv, onValueChange = { inv = it }, label = { Text("4. Investigations") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reas, onValueChange = { reas = it }, label = { Text("5. Clinical Reasoning Questions") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = diffDx, onValueChange = { diffDx = it }, label = { Text("6. Differential Diagnosis") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = patho, onValueChange = { patho = it }, label = { Text("7. Pathophysiology") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("8. Final Explanation & Teaching Points") }, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.setShowNewCaseModal(false) }) { Text("Cancel", color = p.textMuted) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            vm.addCase(
                                ClinicalCase(
                                    id = "cs_${System.currentTimeMillis()}",
                                    title = title.trim(), specialty = spec, difficulty = diff,
                                    duration = dur.trim().ifEmpty { "15 min" },
                                    presentation = pres, history = hist, exam = exam,
                                    investigations = inv, reasoning = reas,
                                    differential = diffDx, pathophysiology = patho, explanation = exp
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                ) { Text("Save Case") }
            }
        )
    }

    if (uiState.showAddDictModal) {
        var term by remember { mutableStateOf("") }
        var abbr by remember { mutableStateOf("") }
        var pron by remember { mutableStateOf("") }
        var sub by remember { mutableStateOf(appState.courses.first().name) }
        var def by remember { mutableStateOf("") }
        var rel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.setShowAddDictModal(false) },
            containerColor = p.bgElev,
            title = { Text("Add Verified Dictionary Term", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text("Term") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = abbr, onValueChange = { abbr = it }, label = { Text("Abbr (opt)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = pron, onValueChange = { pron = it }, label = { Text("Pronunciation") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    HubDropdownField("Subject", sub, appState.courses.map { it.name to it.name }, { sub = it })
                    OutlinedTextField(value = def, onValueChange = { def = it }, label = { Text("Definition") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rel, onValueChange = { rel = it }, label = { Text("Related (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.setShowAddDictModal(false) }) { Text("Cancel", color = p.textMuted) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (term.isNotBlank() && def.isNotBlank()) {
                            vm.addDictTerm(
                                DictTerm(
                                    id = "d_${System.currentTimeMillis()}",
                                    term = term.trim(), abbr = abbr.trim(), pron = pron.trim(),
                                    subject = sub, def = def.trim(),
                                    related = rel.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                ) { Text("Save Term") }
            }
        )
    }

    val fileTarget = uiState.fileActionTarget
    if (fileTarget != null) {
        AlertDialog(
            onDismissRequest = { vm.setFileActionTarget(null) },
            containerColor = p.bgElev,
            title = { Text(fileTarget.name, color = p.text, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = { Text("${vm.courseById(fileTarget.courseId).name} · ${fmtSize(fileTarget.size)}", color = p.textMuted) },
            dismissButton = {
                TextButton(onClick = { vm.deleteFile(fileTarget) }) { Text("Delete", color = p.rose) }
            },
            confirmButton = {
                Button(
                    onClick = { vm.setFileActionTarget(null); vm.openFile(fileTarget) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                ) { Text("Open") }
            }
        )
    }

    if (uiState.showResetConfirm) {
        AlertDialog(
            onDismissRequest = { vm.setShowResetConfirm(false) },
            containerColor = p.bgElev,
            title = { Text("Reset App Data?", color = p.text, fontWeight = FontWeight.Bold) },
            text = { Text("This will restore default courses, calendar, dictionary, and clear all custom cards, cases, and logs.", color = p.textMuted) },
            dismissButton = {
                TextButton(onClick = { vm.setShowResetConfirm(false) }) { Text("Cancel", color = p.text) }
            },
            confirmButton = {
                Button(
                    onClick = { vm.resetApp() },
                    colors = ButtonDefaults.buttonColors(containerColor = p.rose, contentColor = Color.White)
                ) { Text("Reset") }
            }
        )
    }
}

@Composable
private fun SearchResultRow(title: String, tag: String, onClick: () -> Unit) {
    val p = HubTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = p.card,
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = p.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            HubPill(tag, PillTone.ACCENT)
        }
    }
}
