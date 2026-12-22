package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun LibraryScreen(
    appState: AppState,
    uiState: HubUiState,
    cloudState: com.example.cloud.CloudUiState,
    vm: MainViewModel,
    onPickVaultFile: (courseId: String, category: String, topicId: String) -> Unit
) {
    val p = HubTheme.palette
    val q = uiState.libSearchQuery.trim().lowercase()
    val storageText = remember(appState.files.size) { vm.vaultStorageFormatted() }
    val recentFiles = remember(appState.files) {
        appState.files.filter { it.lastOpenedAt.isNotBlank() }.take(3)
    }

    when (uiState.libTab) {
        "official" -> {
            OfficialResourcesTabContent(appState, uiState, cloudState, vm)
            return
        }
        "decks" -> {
            OfficialDecksTabContent(appState, cloudState, vm)
            return
        }
        "community" -> {
            CommunityResourcesTabContent(appState, cloudState, vm)
            return
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.libSearchQuery,
                    onValueChange = { vm.setLibSearchQuery(it) },
                    placeholder = { Text("Search vault files...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("lib_search_input")
                )
                HubPill(storageText, PillTone.TEAL)
            }
            if (q.isNotBlank()) {
                val matches = appState.files.filter {
                    it.name.lowercase().contains(q) || vm.courseById(it.courseId).name.lowercase().contains(q)
                }
                Spacer(Modifier.height(4.dp))
                SectionHead(title = "Search Results (${matches.size})")
                if (matches.isEmpty()) {
                    EmptyStateBox("No matching files", "Try a different keyword or course name.")
                }
            }
        }
        if (q.isNotBlank()) {
            val matches = appState.files.filter {
                it.name.lowercase().contains(q) || vm.courseById(it.courseId).name.lowercase().contains(q)
            }
            items(matches, key = { it.id }) { f ->
                FileRowCard(
                    file = f,
                    courseName = vm.courseById(f.courseId).name,
                    onOpen = { vm.openFile(f) },
                    onMore = { vm.setFileActionTarget(f) },
                    isOffline = vm.isFileOffline(f),
                    onToggleBookmark = { vm.toggleFileBookmark(f.id) }
                )
            }
            return@LazyColumn
        }

        when (uiState.libTab) {
            "categories" -> {
                if (recentFiles.isNotEmpty()) {
                    item { SectionHead(title = "Recently Opened") }
                    items(recentFiles, key = { "rec_${it.id}" }) { f ->
                        FileRowCard(
                            file = f,
                            courseName = vm.courseById(f.courseId).name,
                            onOpen = { vm.openFile(f) },
                            onMore = { vm.setFileActionTarget(f) },
                            isOffline = vm.isFileOffline(f),
                            onToggleBookmark = { vm.toggleFileBookmark(f.id) }
                        )
                    }
                }
                item {
                    SectionHead(title = "Categories")
                    VisualRowCard(
                        imageRes = R.drawable.img_books_lamp,
                        icon = Icons.Default.Description,
                        title = "Lecture Notes",
                        subtitle = "PDF, HTML, Text, Images & PPT",
                        badge = appState.files.count { it.category == "notes" }.toString(),
                        testTag = "lib_cat_notes"
                    ) { vm.setLibTab("notes") }
                    VisualRowCard(
                        imageRes = R.drawable.img_dna_lab,
                        icon = Icons.Default.Mic,
                        title = "Lecture Recordings",
                        subtitle = "In-app audio player (${appState.weights.audio}x exposure)",
                        badge = appState.files.count { it.category == "audio" }.toString(),
                        testTag = "lib_cat_audio"
                    ) { vm.setLibTab("audio") }
                    VisualRowCard(
                        imageRes = R.drawable.img_hero_heart,
                        icon = Icons.Default.PlayCircle,
                        title = "Explanatory Media",
                        subtitle = "In-app video player & animations",
                        badge = appState.files.count { it.category == "video" }.toString(),
                        testTag = "lib_cat_video"
                    ) { vm.setLibTab("video") }
                    VisualRowCard(
                        imageRes = R.drawable.img_doc_tablet,
                        icon = Icons.Default.Quiz,
                        title = "Tests & Exam Papers",
                        subtitle = "Past papers & quizzes (${appState.weights.recall}x)",
                        badge = appState.files.count { it.category == "exams" }.toString(),
                        testTag = "lib_cat_exams"
                    ) { vm.setLibTab("exams") }
                    VisualRowCard(
                        imageRes = R.drawable.img_books_lamp,
                        icon = Icons.Default.MenuBook,
                        title = "Books & References",
                        subtitle = "Recommended textbooks by course",
                        badge = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }).size.toString(),
                        testTag = "lib_cat_books"
                    ) { vm.navigate(AppRoute.COURSE, courseId = uiState.courseId, courseTab = "books") }
                }
            }
            "video" -> {
                val vids = appState.files.filter { it.category == "video" }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { onPickVaultFile(uiState.courseId, "video", "") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accentStrong,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("lib_add_video_btn")
                        ) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Explanatory Video")
                        }
                    }
                }
                items(coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }), key = { it.id }) { c ->
                    VisualRowCard(
                        imageRes = imgResFor(c.imgKey),
                        icon = Icons.Default.PlayCircle,
                        title = c.name,
                        subtitle = "${vids.count { it.courseId == c.id }} video(s) · Tap to open"
                    ) { vm.navigate(AppRoute.COURSE, courseId = c.id, courseTab = "video") }
                }
                if (vids.isNotEmpty()) {
                    item { SectionHead(title = "Uploaded Videos") }
                    items(vids, key = { it.id }) { f ->
                        FileRowCard(
                            f, vm.courseById(f.courseId).name,
                            { vm.openFile(f) }, { vm.setFileActionTarget(f) },
                            isOffline = vm.isFileOffline(f),
                            onToggleBookmark = { vm.toggleFileBookmark(f.id) }
                        )
                    }
                }
            }
            "audio" -> {
                val auds = appState.files.filter { it.category == "audio" }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { onPickVaultFile(uiState.courseId, "audio", "") },
                            border = BorderStroke(1.dp, p.accent.copy(alpha = 0.4f))
                        ) {
                            Text("+ Add Lecture Audio", color = p.accent)
                        }
                    }
                }
                items(coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }), key = { it.id }) { c ->
                    VisualRowCard(
                        imageRes = imgResFor(c.imgKey),
                        icon = Icons.Default.Mic,
                        title = "${c.name} Recordings",
                        subtitle = "${c.code} · Passive exposure (${appState.weights.audio}x)",
                        badge = auds.count { it.courseId == c.id }.toString()
                    ) { vm.navigate(AppRoute.COURSE, courseId = c.id, courseTab = "audio") }
                }
            }
            "uploads" -> {
                val personalFiles = appState.files.filter { it.storageSource == "local" || it.storageSource == "cloud_personal" }
                item {
                    SectionHead(title = "My Uploads (${personalFiles.size})") {
                        Button(
                            onClick = { onPickVaultFile(uiState.courseId, "notes", "") },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("lib_my_upload_btn")
                        ) { Text("+ Upload", fontSize = 12.5.sp) }
                    }
                    HubPanel(borderColor = p.accent.copy(alpha = 0.25f)) {
                        Text(
                            "Your personal uploads are never overwritten by official resources. Tap ⋮ on any file to rename, back up privately to the cloud, or voluntarily submit to Community review.",
                            color = p.textMuted, fontSize = 12.sp
                        )
                    }
                }
                if (personalFiles.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "No personal uploads yet",
                            message = "Upload your own PDF notes, slides, audio, video, or past papers to keep them organized here.",
                            actionLabel = "+ Upload File",
                            onAction = { onPickVaultFile(uiState.courseId, "notes", "") }
                        )
                    }
                } else {
                    items(personalFiles, key = { it.id }) { f ->
                        Column {
                            FileRowCard(
                                f, vm.courseById(f.courseId).name,
                                { vm.openFile(f) }, { vm.setFileActionTarget(f) },
                                isOffline = vm.isFileOffline(f),
                                onToggleBookmark = { vm.toggleFileBookmark(f.id) }
                            )
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HubPill(
                                    if (f.storageSource == "cloud_personal") "Cloud Backed" else "Local Only",
                                    if (f.storageSource == "cloud_personal") PillTone.EMERALD else PillTone.AMBER
                                )
                                HubPill(vm.courseById(f.courseId).code, PillTone.NEUTRAL)
                            }
                        }
                    }
                }
            }
            else -> {
                val baseList = if (uiState.libTab == "downloaded") {
                    appState.files
                } else {
                    appState.files.filter { it.category == uiState.libTab }
                }
                val filtered = if (uiState.libBookmarksOnly) baseList.filter { it.bookmarked } else baseList
                val uploadCat = if (uiState.libTab == "downloaded") "notes" else uiState.libTab
                item {
                    SectionHead(title = if (uiState.libTab == "downloaded") "OFFLINE VAULT" else uiState.libTab.uppercase()) {
                        TextButton(onClick = { vm.toggleLibBookmarksOnly() }) {
                            Text(
                                if (uiState.libBookmarksOnly) "★ Saved" else "☆ Saved",
                                color = if (uiState.libBookmarksOnly) p.accent else p.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = { onPickVaultFile(uiState.courseId, uploadCat, "") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accentStrong,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("lib_upload_btn")
                        ) {
                            Text("+ Upload", fontSize = 12.5.sp)
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = if (uiState.libBookmarksOnly) "No bookmarked files" else "No files here yet",
                            message = stringResource(R.string.empty_files_msg)
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { f ->
                        FileRowCard(
                            f, vm.courseById(f.courseId).name,
                            { vm.openFile(f) }, { vm.setFileActionTarget(f) },
                            isOffline = vm.isFileOffline(f),
                            onToggleBookmark = { vm.toggleFileBookmark(f.id) }
                        )
                    }
                }
            }
        }
    }
}

private fun compartmentIcon(id: String): ImageVector = when (id) {
    "notes" -> Icons.Default.Description
    "audio" -> Icons.Default.Mic
    "video" -> Icons.Default.PlayCircle
    "exams" -> Icons.Default.Quiz
    "topics" -> Icons.Default.FormatListBulleted
    "cards" -> Icons.Default.Style
    "books" -> Icons.Default.MenuBook
    "calc" -> Icons.Default.Calculate
    else -> Icons.Default.AutoAwesome
}

@Composable
fun CourseScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onPickVaultFile: (courseId: String, category: String, topicId: String) -> Unit
) {
    val p = HubTheme.palette
    val course = appState.courses.find { it.id == uiState.courseId } ?: appState.courses.first()
    val tab = uiState.courseTab

    if (tab == "calc") {
        CaCalcScreen(appState = appState, uiState = uiState, vm = vm, showPicker = false)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        when (tab) {
            "overview" -> {
                val cFiles = appState.files.count { it.courseId == course.id }
                val cTopics = appState.topics.count { it.courseId == course.id }
                val cCards = appState.cards.count { it.courseId == course.id }
                val combo = course.comboId?.let { id -> COMBINED_COURSES.find { it.id == id } }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .height(172.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, p.border, RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(imgResFor(course.imgKey)),
                            contentDescription = course.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color(0x220B0B0F),
                                        1f to Color(0xE80B0B0F)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "${course.semester} · ${course.code}".uppercase(),
                                color = p.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = course.name,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                if (combo != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(p.accent.copy(alpha = 0.18f), p.teal.copy(alpha = 0.12f))
                                    )
                                )
                                .border(1.dp, p.accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "Combined Official Course: ${combo.code}\n${combo.name} — Studied separately, CA & Exam combined (${
                                    combo.parts.joinToString(" / ") { "${it.label} ${(it.weight * 100).toInt()}%" }
                                }).",
                                color = p.text,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiCard("$cFiles", "Files", modifier = Modifier.weight(1f))
                        KpiCard("$cTopics", "Topics", modifier = Modifier.weight(1f))
                        KpiCard("$cCards", "Cards", modifier = Modifier.weight(1f))
                    }
                    SectionHead(title = "9 Compartments")
                }
                items(COMPARTMENTS, key = { it.id }) { comp ->
                    VisualRowCard(
                        imageRes = imgResFor(comp.imgKey),
                        icon = compartmentIcon(comp.id),
                        title = comp.label,
                        subtitle = comp.sub,
                        testTag = "comp_${comp.id}"
                    ) { vm.setCourseTab(comp.id) }
                }
            }
            "notes", "audio", "video", "exams" -> {
                val files = appState.files.filter { it.courseId == course.id && it.category == tab }
                item {
                    SectionHead(title = "${tab.uppercase()} — ${course.name}") {
                        Button(
                            onClick = { onPickVaultFile(course.id, tab, "") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accentStrong,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("+ Upload", fontSize = 12.5.sp)
                        }
                    }
                }
                if (files.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "No files yet",
                            message = "Upload files specifically into this compartment."
                        )
                    }
                } else {
                    items(files, key = { it.id }) { f ->
                        FileRowCard(f, course.name, { vm.openFile(f) }, { vm.setFileActionTarget(f) })
                    }
                }
            }
            "topics" -> {
                val list = appState.topics.filter { it.courseId == course.id }
                item {
                    var topicInput by remember(course.id) { mutableStateOf("") }
                    HubPanel {
                        Text("Add Topic — ${course.name}", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            placeholder = { Text("e.g., Renal Clearance / Brachial Plexus") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("new_topic_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (topicInput.isNotBlank()) {
                                    vm.addTopic(course.id, topicInput)
                                    topicInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accentStrong,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("add_topic_btn")
                        ) {
                            Text("+ Add Topic")
                        }
                    }
                }
                if (list.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "No topics yet",
                            message = "Add topics here and attach lecture notes, audio, video, or past papers directly inside each topic."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { tp ->
                        val tFiles = appState.files.filter { it.topicId == tp.id }
                        HubPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tp.title,
                                    color = p.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { vm.deleteTopic(tp.id) }) {
                                    Text("Remove", color = p.rose, fontSize = 12.sp)
                                }
                            }
                            Text(
                                text = "Last reviewed: ${tp.lastReviewed.ifBlank { "Never" }} · Next due: ${tp.nextDue.ifBlank { "Today" }}",
                                color = p.textMuted,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Pending", "Notes Reviewed", "Cards Made", "Revised").forEach { st ->
                                    val active = tp.status == st
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { vm.updateTopicStatus(tp.id, st) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) p.accentSoft else p.bgElev,
                                        border = BorderStroke(1.dp, if (active) p.accent else p.border)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                            Text(
                                                text = if (st == "Notes Reviewed") "Reviewed" else st,
                                                color = if (active) p.accent else p.textMuted,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = p.border)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Attach:", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                listOf("notes" to "Notes", "audio" to "Audio", "video" to "Video", "exams" to "Paper").forEach { (cat, lbl) ->
                                    TextButton(
                                        onClick = { onPickVaultFile(course.id, cat, tp.id) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("+$lbl", color = p.accent, fontSize = 11.sp)
                                    }
                                }
                            }
                            tFiles.forEach { tf ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(p.bgElev)
                                        .clickable { vm.openFile(tf) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tf.name, color = p.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(8.dp))
                                    HubPill(tf.category, PillTone.ACCENT)
                                }
                            }
                        }
                    }
                }
            }
            "cards" -> {
                val cCards = appState.cards.filter { it.courseId == course.id }
                item {
                    SectionHead(title = "${course.name} Cards") {
                        SectionLinkButton("Import", "course_import_cards_btn") {
                            vm.navigate(AppRoute.CARDS, courseId = course.id, cardsTab = "import")
                        }
                        SectionLinkButton("+ New", "course_new_card_btn") {
                            vm.navigate(AppRoute.CARDS, courseId = course.id, cardsTab = "create")
                        }
                    }
                }
                if (cCards.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "No cards in ${course.name}",
                            message = "Create cards manually or bulk import TXT/CSV/TSV files."
                        )
                    }
                } else {
                    items(cCards, key = { it.id }) { cd ->
                        HubPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cd.front, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                                TextButton(onClick = { vm.deleteFlashcard(cd.id) }) {
                                    Text("Delete", color = p.rose, fontSize = 12.sp)
                                }
                            }
                            Text(cd.back, color = p.textMuted, fontSize = 13.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Next due: ${cd.nextDue.ifBlank { "Today" }} · Reviews: ${cd.reviews}",
                                color = p.accent,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
            "books" -> {
                item {
                    var bookIn by remember(course.id) { mutableStateOf("") }
                    var channelIn by remember(course.id) { mutableStateOf("") }
                    HubPanel {
                        Text("Recommended Textbooks", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        course.books.forEachIndexed { i, b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(b, color = p.text, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                IconButton(onClick = { vm.removeBook(course.id, i) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove", tint = p.rose, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(color = p.border)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = bookIn,
                                onValueChange = { bookIn = it },
                                placeholder = { Text("Add textbook...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (bookIn.isNotBlank()) {
                                        vm.addBook(course.id, bookIn)
                                        bookIn = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                            ) { Text("Add") }
                        }
                    }
                    HubPanel {
                        Text("Channels", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        if (course.channels.isEmpty()) {
                            Text("None added yet.", color = p.textMuted, fontSize = 13.sp)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                course.channels.forEachIndexed { i, ch ->
                                    HubPill("$ch ×", PillTone.ACCENT) { vm.removeChannel(course.id, i) }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = channelIn,
                                onValueChange = { channelIn = it },
                                placeholder = { Text("Add YouTube / study channel...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (channelIn.isNotBlank()) {
                                        vm.addChannel(course.id, channelIn)
                                        channelIn = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                            ) { Text("Add") }
                        }
                    }
                }
            }
            "tips" -> {
                item {
                    var tipsIn by remember(course.id, course.tips) { mutableStateOf(course.tips) }
                    HubPanel {
                        Text("Study Tips & Strategy", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = tipsIn,
                            onValueChange = { tipsIn = it },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { vm.saveCourseTips(course.id, tipsIn) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                        ) { Text("Save Tips") }
                    }
                }
            }
        }
    }
}
