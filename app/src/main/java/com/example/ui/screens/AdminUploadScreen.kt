package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTaskState
import com.example.ai.AiUiState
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
    aiState: AiUiState,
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
        // Scrollable sub-tabs row (7 tabs)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.bgElev)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabs = listOf(
                "upload" to "Upload",
                "manage" to "Manage",
                "decks" to "Decks",
                "drugs" to "Drugs",
                "cases" to "Cases",
                "plans" to "Plans",
                "community" to "Review"
            )
            items(tabs, key = { it.first }) { (id, lbl) ->
                val active = activeTab == id
                val pendingBadge = when (id) {
                    "community" -> cloudState.adminCommunityQueue.count { it.status == "pending" }
                    "plans" -> cloudState.adminAccessRequests.count { it.status == "pending" }
                    else -> 0
                }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { vm.setAdminTab(id) }
                        .testTag("admin_tab_$id"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) p.accentSoft else p.card,
                    border = BorderStroke(1.dp, if (active) p.accent else p.border)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = if (pendingBadge > 0) "$lbl ($pendingBadge)" else lbl,
                            color = if (active) p.accent else p.textMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
            "drugs" -> AdminDrugsTab(cloudState, aiState, vm)
            "cases" -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                item { AdminCasesTab(cloudState, aiState, vm) }
            }
            "plans" -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                item { AdminPlansTab(cloudState, vm) }
            }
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
    var accessTier by remember { mutableStateOf("free") }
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
                Spacer(Modifier.height(10.dp))
                AccessTierToggleRow(accessTier = accessTier, onSelect = { accessTier = it })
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
                            tagsRaw = tags,
                            accessTier = accessTier
                        ) {
                            pickedUris = emptyList()
                            title = ""
                            topic = ""
                            description = ""
                            tags = ""
                            accessTier = "free"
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
        var eTier by remember(et) { mutableStateOf(et.accessTier.ifBlank { "free" }) }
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
                    AccessTierToggleRow(accessTier = eTier, onSelect = { eTier = it })
                }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("Cancel", color = p.textMuted) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.cloud.adminUpdateOfficialMetadata(et.id, eTitle, eDesc, et.academicLevel, et.semester, et.courseId, eTopic, et.fileType, eTags, eTier) {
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
    var accessTier by remember { mutableStateOf("free") }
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
                AccessTierToggleRow(accessTier = accessTier, onSelect = { accessTier = it })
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
                        vm.cloud.adminPublishOfficialDeck(title, description, level, semester, courseId, topic, tags, rawCards, accessTier) {
                            title = ""; description = ""; topic = ""; tags = ""; rawCards = ""; accessTier = "free"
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

@Composable
private fun AdminDrugsTab(
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    var drugMode by remember { mutableStateOf("ai") } // "ai" | "manual"
    var requestPrompt by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("ALL") }
    var count by remember { mutableStateOf(2) }
    var aiBatchTier by remember { mutableStateOf("free") }
    var deleteTarget by remember { mutableStateOf<DrugProfile?>(null) }

    val draftState = aiState.drugDraftState
    var selectedIds by remember(draftState) {
        mutableStateOf(
            if (draftState is AiTaskState.Success) draftState.data.map { it.id }.toSet() else emptySet()
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
    ) {
        // AI Draft vs Manual Guided switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ai" to "Mumba AI Draft", "manual" to "Manual Guided").forEach { (m, lbl) ->
                    val active = drugMode == m
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { drugMode = m }
                            .testTag("admin_drug_mode_$m"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) p.accentStrong else p.card,
                        border = BorderStroke(1.dp, if (active) p.accent else p.border)
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(lbl, color = if (active) Color.White else p.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        if (drugMode == "manual") {
            item {
                AdminManualDrugForm(
                    busy = cloudState.busy,
                    onPublish = { profile, onDone ->
                        vm.cloud.adminPublishOfficialDrugs(listOf(profile), onDone)
                    }
                )
            }
        } else {
        item {
            HubPanel(borderColor = p.accent.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
                    Text("Cloud Drug Library · Mumba AI", color = p.text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Type drug name(s), a drug class, disease, or body system. Mumba AI drafts full profiles in MEDHUB's exact format so you can review and publish live to all students without rebuilding the APK.",
                    color = p.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = requestPrompt,
                    onValueChange = { requestPrompt = it },
                    label = { Text("Drug(s), class, disease, or system") },
                    placeholder = { Text("e.g., Heart failure drugs · Meropenem, Cefepime · Aminoglycosides") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("admin_drug_prompt_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "System / Category",
                        selectedText = if (categoryId == "ALL") "Auto-detect"
                        else DrugLibraryData.categories.find { it.id == categoryId }?.name ?: "Auto-detect",
                        options = listOf("ALL" to "Auto-detect / General") + DrugLibraryData.categories.map { it.id to it.name },
                        onSelect = { categoryId = it },
                        modifier = Modifier.weight(1.3f)
                    )
                    HubDropdownField(
                        label = "Count",
                        selectedText = "$count drug(s)",
                        options = listOf("1" to "1 drug", "2" to "2 drugs", "3" to "3 drugs", "5" to "5 drugs"),
                        onSelect = { count = it.toIntOrNull() ?: 2 },
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                AccessTierToggleRow(accessTier = aiBatchTier, onSelect = { aiBatchTier = it }, label = "Publish Tier for Drafted Drugs")
                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = draftState !is AiTaskState.Loading && !cloudState.busy,
                    onClick = { vm.ai.generateDrugDrafts(requestPrompt, categoryId, count) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_drug_draft_btn")
                ) {
                    if (draftState is AiTaskState.Loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Drafting with Mumba AI...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Draft with Mumba AI", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (draftState) {
            is AiTaskState.Error -> {
                item {
                    HubPanel(borderColor = p.rose.copy(alpha = 0.55f)) {
                        Text(draftState.message, color = p.rose, fontSize = 12.5.sp)
                    }
                }
            }
            is AiTaskState.Success -> {
                val drafts = draftState.data
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = p.amber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, p.amber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = p.amber, modifier = Modifier.size(18.dp))
                            Text(
                                "Review carefully — AI draft, not clinically verified. Verify every MOA, adverse effect, contraindication, and interaction against official pharmacology references before publishing.",
                                color = p.text,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    SectionHead(title = "Drafted Profiles (${selectedIds.size}/${drafts.size} selected)") {
                        TextButton(onClick = { vm.ai.clearDrugDraftState() }) {
                            Text("Discard", color = p.rose, fontSize = 12.sp)
                        }
                    }
                }
                items(drafts, key = { it.id }) { drug ->
                    val checked = drug.id in selectedIds
                    HubPanel(
                        borderColor = if (checked) p.accent.copy(alpha = 0.55f) else p.border,
                        modifier = Modifier.clickable {
                            selectedIds = if (checked) selectedIds - drug.id else selectedIds + drug.id
                        }
                    ) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    selectedIds = if (on) selectedIds + drug.id else selectedIds - drug.id
                                }
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(drug.genericName, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                    HubPill("${drug.mechanismSteps.size} steps", PillTone.TEAL)
                                }
                                Text(
                                    "${drug.pharmacologicalClass}${if (drug.subclass.isNotBlank()) " · ${drug.subclass}" else ""}",
                                    color = p.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("MOA: ${drug.mechanismOfAction}", color = p.text, fontSize = 12.sp, lineHeight = 16.sp)
                                if (drug.pharmacodynamics.isNotBlank()) {
                                    Text("PD: ${drug.pharmacodynamics}", color = p.textMuted, fontSize = 11.5.sp)
                                }
                                if (drug.pharmacokinetics.isNotBlank()) {
                                    Text("PK: ${drug.pharmacokinetics}", color = p.textMuted, fontSize = 11.5.sp)
                                }
                                if (drug.educationalIndications.isNotBlank()) {
                                    Text("Indications: ${drug.educationalIndications}", color = p.emerald, fontSize = 11.5.sp)
                                }
                                if (drug.adverseEffectConcepts.isNotBlank()) {
                                    Text("ADRs: ${drug.adverseEffectConcepts}", color = p.rose, fontSize = 11.5.sp)
                                }
                                if (drug.contraindicationsPrecautions.isNotBlank()) {
                                    Text("Contraindications: ${drug.contraindicationsPrecautions}", color = p.amber, fontSize = 11.5.sp)
                                }
                                if (drug.drugInteractionConcepts.isNotBlank()) {
                                    Text("Interactions: ${drug.drugInteractionConcepts}", color = p.textMuted, fontSize = 11.5.sp)
                                }
                                if (drug.monitoringPrinciples.isNotBlank()) {
                                    Text("Monitoring: ${drug.monitoringPrinciples}", color = p.textMuted, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Button(
                            enabled = selectedIds.isNotEmpty() && !cloudState.busy,
                            onClick = {
                                val chosen = drafts.filter { it.id in selectedIds }.map { it.copy(accessTier = aiBatchTier) }
                                vm.cloud.adminPublishOfficialDrugs(chosen) {
                                    vm.ai.clearDrugDraftState()
                                    requestPrompt = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.emerald, contentColor = Color(0xFF0B0B0F)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("admin_drug_publish_btn")
                        ) {
                            Text(
                                if (cloudState.busy) "Publishing..." else "Publish ${selectedIds.size} Selected to Cloud Drug Library",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            else -> Unit
        }
        } // end else (AI mode)

        item {
            SectionHead(title = "Published Cloud Drugs (${cloudState.officialDrugs.size})")
        }
        if (cloudState.officialDrugs.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No cloud drugs published yet",
                    message = "Built-in drugs stay available offline. Any drug you draft and publish here syncs live to every student's Drug Library and 3rd-year AI Clinical Case Generator."
                )
            }
        } else {
            items(cloudState.officialDrugs, key = { it.id }) { drug ->
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(drug.genericName, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                HubPill("Cloud", PillTone.TEAL)
                                if (drug.accessTier == "premium") HubPill("PRO", PillTone.AMBER)
                            }
                            Text(drug.pharmacologicalClass, color = p.accent, fontSize = 12.sp)
                            Text(drug.mechanismOfAction, color = p.textMuted, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { deleteTarget = drug }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete cloud drug", tint = p.rose)
                        }
                    }
                }
            }
        }
    }

    val dt = deleteTarget
    if (dt != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = p.bgElev,
            title = { Text("Remove Cloud Drug?", color = p.text, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${dt.genericName}\" from the Cloud Drug Library? It will disappear from students' synced Drug Library list.", color = p.textMuted) },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = p.textMuted) } },
            confirmButton = {
                Button(
                    onClick = { vm.cloud.adminDeleteOfficialDrug(dt); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = p.rose, contentColor = Color.White)
                ) { Text("Remove") }
            }
        )
    }
}

