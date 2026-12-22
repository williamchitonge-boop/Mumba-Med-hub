package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.*
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun AdminUploadScreen(
    appState: AppState,
    uiState: HubUiState,
    cloudState: CloudUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val user = cloudState.user

    if (user == null) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
            item {
                CloudAuthPromptCard(
                    title = "Admin Sign-In Required",
                    message = "Sign in with an authorized administrator Google account to upload official resources, manage versions, publish flashcard decks, or moderate community submissions.",
                    loading = cloudState.authLoading,
                    error = cloudState.authError,
                    onSignIn = { vm.cloud.signInWithGoogle(context) }
                )
            }
        }
        return
    }

    if (!user.adminAccess) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateBox(
                title = "Administrator Access Restricted",
                message = "Signed in as ${user.email}. Only verified administrator accounts listed in Firestore /admins or the authorized project admin can publish or moderate official resources.",
                actionLabel = "Back to Library",
                onAction = { vm.navigate(AppRoute.LIBRARY, libTab = "official") }
            )
        }
        return
    }

    val activeTab = uiState.adminTab
    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tabs row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.bgElev)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("upload" to "Upload", "manage" to "Manage", "decks" to "Decks", "community" to "Review").forEach { (id, lbl) ->
                val active = activeTab == id
                val pendingBadge = if (id == "community") cloudState.adminCommunityQueue.count { it.status == "pending" } else 0
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { vm.setAdminTab(id) }
                        .testTag("admin_tab_$id"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) p.accentSoft else p.card,
                    border = BorderStroke(1.dp, if (active) p.accent else p.border)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = if (pendingBadge > 0) "$lbl ($pendingBadge)" else lbl,
                            color = if (active) p.accent else p.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = p.border)

        when (activeTab) {
            "upload" -> AdminUploadTab(appState, cloudState, vm)
            "manage" -> AdminManageTab(appState, cloudState, vm)
            "decks" -> AdminPublishDeckTab(appState, cloudState, vm)
            else -> AdminCommunityQueueTab(cloudState, vm)
        }
    }
}

@Composable
private fun AdminUploadTab(appState: AppState, cloudState: CloudUiState, vm: MainViewModel) {
    val p = HubTheme.palette
    var level by remember { mutableStateOf(appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }) }
    val yearCourses = coursesForLevel(appState.courses, if (level == "all") LEVEL_YEAR_3 else level)
    var courseId by remember(level) { mutableStateOf(yearCourses.firstOrNull()?.id ?: "anatomy") }
    var semester by remember { mutableStateOf("Semester 1") }
    var fileType by remember { mutableStateOf("notes") }
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) pickedUris = uris
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
        item { StorageSetupBanner(cloudState.storageSetupNotice) { vm.cloud.clearNotices() } }
        item {
            HubPanel {
                Text("Publish Official Resource", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Free in-app cloud storage (no card required · max 15 MB per file). Files are locked inside MEDHUB with no public URL and screenshot blocking enabled. Export slides/docs to PDF for full protected in-app viewing.", color = p.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Academic Year",
                        selectedText = when (level) {
                            LEVEL_YEAR_2 -> "2nd Year Med"
                            LEVEL_YEAR_3 -> "3rd Year Med"
                            else -> "Both Years"
                        },
                        options = listOf(LEVEL_YEAR_2 to "2nd Year Med", LEVEL_YEAR_3 to "3rd Year Med", "all" to "Both Years"),
                        onSelect = { level = it },
                        modifier = Modifier.weight(1f)
                    )
                    HubDropdownField(
                        label = "Semester",
                        selectedText = semester,
                        options = listOf("Semester 1" to "Semester 1", "Semester 2" to "Semester 2", "All" to "All"),
                        onSelect = { semester = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(courseId).let { "${it.code} · ${it.name}" },
                        options = appState.courses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { courseId = it },
                        modifier = Modifier.weight(1.3f)
                    )
                    HubDropdownField(
                        label = "Type",
                        selectedText = fileType.uppercase(),
                        options = listOf("notes" to "PDF Notes", "ppt" to "PowerPoint", "doc" to "Word Doc", "audio" to "Audio", "video" to "Video", "exams" to "Exam Paper", "image" to "Image", "other" to "Other"),
                        onSelect = { fileType = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (used for all if batch upload)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic / Week (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { multiPicker.launch(arrayOf("*/*")) },
                    border = BorderStroke(1.dp, p.accent),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedUris.isEmpty()) "Select One or Multiple Files" else "${pickedUris.size} file(s) selected — Tap to change",
                        color = p.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (pickedUris.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(color = p.bgElev, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, p.border)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Metadata Preview", color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Title: ${title.ifBlank { "(auto)" }} · ${pickedUris.size} file(s)", color = p.text, fontSize = 12.sp)
                            Text("Course: ${vm.courseById(courseId).code} · $semester · ${fileType.uppercase()}", color = p.textMuted, fontSize = 11.5.sp)
                        }
                    }
                }

                cloudState.uploadProgress?.let { prog ->
                    Spacer(Modifier.height(10.dp))
                    HubProgressBar(prog, p.accent)
                    Text("Uploading ${(prog * 100).toInt()}%...", color = p.accent, fontSize = 11.5.sp)
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = pickedUris.isNotEmpty() && !cloudState.busy,
                    onClick = {
                        vm.cloud.adminUploadOfficialResources(
                            uris = pickedUris,
                            titlePrefix = title,
                            description = description,
                            academicLevel = level,
                            semester = semester,
                            courseId = courseId,
                            topic = topic,
                            fileType = fileType,
                            tagsRaw = tags
                        ) {
                            pickedUris = emptyList()
                            title = ""
                            topic = ""
                            description = ""
                            tags = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("admin_publish_btn")
                ) {
                    Text(if (cloudState.busy) "Publishing..." else "Publish to Official Library", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminManageTab(appState: AppState, cloudState: CloudUiState, vm: MainViewModel) {
    val p = HubTheme.palette
    var editTarget by remember { mutableStateOf<OfficialResource?>(null) }
    var deleteTarget by remember { mutableStateOf<OfficialResource?>(null) }
    var replaceTarget by remember { mutableStateOf<OfficialResource?>(null) }

    val replacePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val tgt = replaceTarget
        if (uri != null && tgt != null) {
            vm.cloud.adminReplaceOfficialFile(tgt, uri, "Updated by administrator")
        }
        replaceTarget = null
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
        item { StorageSetupBanner(cloudState.storageSetupNotice) { vm.cloud.clearNotices() } }
        item { SectionHead(title = "Manage Official Library (${cloudState.officialResources.size})") }
        if (cloudState.officialResources.isEmpty()) {
            item { EmptyStateBox("No official resources published", "Switch to Upload tab to publish your first resource.") }
        } else {
            items(cloudState.officialResources, key = { it.id }) { res ->
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${vm.courseById(res.courseId).code} · ${res.semester} · v${res.version} · ${res.downloadCount} dl", color = p.textMuted, fontSize = 11.5.sp)
                        }
                        HubPill(res.fileType.uppercase(), PillTone.ACCENT)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { editTarget = res }, border = BorderStroke(1.dp, p.border), modifier = Modifier.weight(1f)) {
                            Text("Edit", color = p.text, fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                replaceTarget = res
                                replacePicker.launch(arrayOf("*/*"))
                            },
                            border = BorderStroke(1.dp, p.accent),
                            modifier = Modifier.weight(1f)
                        ) { Text("Replace", color = p.accent, fontSize = 11.5.sp) }
                        OutlinedButton(onClick = { vm.cloud.adminLoadVersionHistory(res) }, border = BorderStroke(1.dp, p.border)) {
                            Text("History", color = p.textMuted, fontSize = 11.5.sp)
                        }
                        IconButton(onClick = { deleteTarget = res }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete official resource", tint = p.rose)
                        }
                    }
                }
            }
        }
    }

    val et = editTarget
    if (et != null) {
        var eTitle by remember(et) { mutableStateOf(et.title) }
        var eTopic by remember(et) { mutableStateOf(et.topic) }
        var eDesc by remember(et) { mutableStateOf(et.description) }
        var eTags by remember(et) { mutableStateOf(et.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            containerColor = p.bgElev,
            title = { Text("Edit Resource Metadata", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = eTitle, onValueChange = { eTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eTopic, onValueChange = { eTopic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eDesc, onValueChange = { eDesc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eTags, onValueChange = { eTags = it }, label = { Text("Tags (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("Cancel", color = p.textMuted) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.cloud.adminUpdateOfficialMetadata(et.id, eTitle, eDesc, et.academicLevel, et.semester, et.courseId, eTopic, et.fileType, eTags) {
                            editTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                ) { Text("Save") }
            }
        )
    }

    val dt = deleteTarget
    if (dt != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = p.bgElev,
            title = { Text("Delete Official Resource?", color = p.text, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${dt.title}\" from the official cloud library? Students' already-downloaded offline copies remain on their devices.", color = p.textMuted) },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = p.textMuted) } },
            confirmButton = {
                Button(
                    onClick = { vm.cloud.adminDeleteOfficialResource(dt); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = p.rose, contentColor = Color.White)
                ) { Text("Delete") }
            }
        )
    }

    val vhTarget = cloudState.versionHistoryTarget
    if (vhTarget != null) {
        AlertDialog(
            onDismissRequest = { vm.cloud.dismissVersionHistory() },
            containerColor = p.bgElev,
            title = { Text("Version History — ${vhTarget.title}", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubPill("Current: v${vhTarget.version} (${vhTarget.fileName})", PillTone.EMERALD)
                    if (cloudState.versionHistoryLoading) {
                        CircularProgressIndicator(color = p.accent)
                    } else if (cloudState.versionHistory.isEmpty()) {
                        Text("No prior archived versions.", color = p.textMuted, fontSize = 12.5.sp)
                    } else {
                        cloudState.versionHistory.forEach { v ->
                            Surface(color = p.card, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, p.border)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("v${v.version} · ${v.fileName}", color = p.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text("${fmtSize(v.fileSize)} · ${v.note}", color = p.textMuted, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { vm.cloud.dismissVersionHistory() }) { Text("Close", color = p.accent) } }
        )
    }
}

@Composable
private fun AdminPublishDeckTab(appState: AppState, cloudState: CloudUiState, vm: MainViewModel) {
    val p = HubTheme.palette
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(LEVEL_YEAR_3) }
    var semester by remember { mutableStateOf("Semester 1") }
    var courseId by remember { mutableStateOf(appState.courses.firstOrNull()?.id ?: "anatomy") }
    var topic by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var rawCards by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
        item {
            HubPanel {
                Text("Publish Official Flashcard Deck", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Students can preview and safely import these cards without overwriting their SM-2 review history.", color = p.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Deck Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Year",
                        selectedText = when (level) { LEVEL_YEAR_2 -> "2nd Year"; LEVEL_YEAR_3 -> "3rd Year"; else -> "Both" },
                        options = listOf(LEVEL_YEAR_2 to "2nd Year Med", LEVEL_YEAR_3 to "3rd Year Med", "all" to "Both"),
                        onSelect = { level = it }, modifier = Modifier.weight(1f)
                    )
                    HubDropdownField(
                        label = "Semester",
                        selectedText = semester,
                        options = listOf("Semester 1" to "Semester 1", "Semester 2" to "Semester 2", "All" to "All"),
                        onSelect = { semester = it }, modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                HubDropdownField(
                    label = "Course",
                    selectedText = vm.courseById(courseId).let { "${it.code} · ${it.name}" },
                    options = appState.courses.map { it.id to "${it.code} · ${it.name}" },
                    onSelect = { courseId = it }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = rawCards,
                    onValueChange = { rawCards = it },
                    label = { Text("Cards (one per line: Front | Back | Optional Extra)") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = !cloudState.busy,
                    onClick = {
                        vm.cloud.adminPublishOfficialDeck(title, description, level, semester, courseId, topic, tags, rawCards) {
                            title = ""; description = ""; topic = ""; tags = ""; rawCards = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(if (cloudState.busy) "Publishing..." else "Publish Official Deck", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun AdminCommunityQueueTab(cloudState: CloudUiState, vm: MainViewModel) {
    val p = HubTheme.palette
    var noteDrafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
        item { SectionHead(title = "Community Moderation (${cloudState.adminCommunityQueue.size})") }
        if (cloudState.adminCommunityQueue.isEmpty()) {
            item { EmptyStateBox("Moderation queue is clear", "Student submissions will appear here for review before publication.") }
        } else {
            items(cloudState.adminCommunityQueue, key = { it.id }) { sub ->
                val tone = when (sub.status) {
                    "approved" -> PillTone.EMERALD
                    "rejected" -> PillTone.ROSE
                    else -> PillTone.AMBER
                }
                val note = noteDrafts[sub.id] ?: sub.reviewNote
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("By ${sub.submittedByName.ifBlank { "Student" }} · ${vm.courseById(sub.courseId).code}", color = p.textMuted, fontSize = 11.5.sp)
                        }
                        HubPill(sub.status.uppercase(), tone)
                    }
                    if (sub.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(sub.description, color = p.textMuted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { noteDrafts = noteDrafts + (sub.id to it) },
                        label = { Text("Reviewer note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.cloud.adminModerateCommunity(sub, "approved", note) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.emerald, contentColor = Color(0xFF0B0B0F)),
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { vm.cloud.adminModerateCommunity(sub, "rejected", note) },
                            border = BorderStroke(1.dp, p.rose),
                            modifier = Modifier.weight(1f)
                        ) { Text("Reject", color = p.rose) }
                        IconButton(onClick = { vm.cloud.adminDeleteCommunity(sub) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete submission", tint = p.rose)
                        }
                    }
                }
            }
        }
    }
}
