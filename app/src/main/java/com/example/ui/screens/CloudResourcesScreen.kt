package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun StorageSetupBanner(notice: String?, onDismiss: () -> Unit) {
    if (notice.isNullOrBlank()) return
    val p = HubTheme.palette
    HubPanel(borderColor = p.amber.copy(alpha = 0.65f)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = p.amber, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Cloud Storage Notice", color = p.amber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(3.dp))
                Text(notice, color = p.text, fontSize = 12.sp, lineHeight = 17.sp)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss notice", tint = p.textMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun CloudAccountStrip(cloudState: CloudUiState, vm: MainViewModel) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val user = cloudState.user
    if (user != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.card,
            border = BorderStroke(1.dp, p.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = p.emerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.displayName, color = p.text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (user.adminAccess) "Google verified · Admin access" else "Google verified · Student",
                        color = if (user.adminAccess) p.accent else p.textMuted,
                        fontSize = 11.sp
                    )
                }
                if (user.adminAccess) {
                    TextButton(
                        onClick = { vm.navigate(AppRoute.ADMIN_UPLOAD) },
                        modifier = Modifier.testTag("open_admin_strip_btn")
                    ) {
                        Text("Admin", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = { vm.cloud.signOut() }) {
                    Text("Sign Out", color = p.textMuted, fontSize = 11.5.sp)
                }
            }
        }
    } else {
        CloudAuthPromptCard(
            title = "Sign in for MEDHUB Cloud",
            message = "Connect your Google account to browse Official Academic Resources, download pre-made Flashcard Decks, back up personal notes, or submit Community study materials. All local offline features stay available without signing in.",
            loading = cloudState.authLoading,
            error = cloudState.authError,
            onSignIn = { vm.cloud.signInWithGoogle(context) }
        )
    }
}

@Composable
fun OfficialResourcesTabContent(
    appState: AppState,
    uiState: HubUiState,
    cloudState: CloudUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val yearCourses = coursesForLevel(appState.courses, activeLevel)
    val q = uiState.cloudSearchQuery.trim().lowercase()

    val filtered = remember(cloudState.officialResources, activeLevel, uiState.cloudCourseFilter, uiState.cloudSemFilter, q) {
        cloudState.officialResources.filter { res ->
            val levelOk = res.academicLevel == activeLevel || res.academicLevel == "all"
            val semOk = uiState.cloudSemFilter == "ALL" || res.semester == uiState.cloudSemFilter || res.semester == "All"
            val courseOk = uiState.cloudCourseFilter == "ALL" || res.courseId == uiState.cloudCourseFilter
            val qOk = q.isEmpty() ||
                res.title.lowercase().contains(q) ||
                res.topic.lowercase().contains(q) ||
                res.fileName.lowercase().contains(q) ||
                res.description.lowercase().contains(q) ||
                res.tags.any { it.lowercase().contains(q) }
            levelOk && semOk && courseOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
    ) {
        item {
            StorageSetupBanner(cloudState.storageSetupNotice) { vm.cloud.clearNotices() }
            CloudAccountStrip(cloudState, vm)
        }

        if (cloudState.user == null) return@LazyColumn

        item {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.cloudSearchQuery,
                    onValueChange = { vm.setCloudFilters(query = it) },
                    placeholder = { Text("Search official notes, topic, title, tags...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("official_search_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Semester",
                        selectedText = if (uiState.cloudSemFilter == "ALL") "All Semesters" else uiState.cloudSemFilter,
                        options = listOf("ALL" to "All Semesters", "Semester 1" to "Semester 1", "Semester 2" to "Semester 2"),
                        onSelect = { vm.setCloudFilters(semester = it) },
                        modifier = Modifier.weight(1f)
                    )
                    HubDropdownField(
                        label = "Course",
                        selectedText = if (uiState.cloudCourseFilter == "ALL") "All Courses" else vm.courseById(uiState.cloudCourseFilter).code,
                        options = listOf("ALL" to "All Courses") + yearCourses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { vm.setCloudFilters(courseId = it) },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
            SectionHead(title = "Official Resources (${filtered.size})") {
                if (cloudState.user.adminAccess) {
                    SectionLinkButton("+ Upload", "official_admin_upload_btn") {
                        vm.setAdminTab("upload")
                        vm.navigate(AppRoute.ADMIN_UPLOAD)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No official resources yet",
                    message = if (cloudState.user.adminAccess) {
                        "Use the Admin Upload Centre to publish official lecture notes, slides, recordings, or past papers for ${shortLabelForLevel(activeLevel)}."
                    } else {
                        "Official materials published by administrators for ${shortLabelForLevel(activeLevel)} will appear here automatically."
                    },
                    actionLabel = if (cloudState.user.adminAccess) "Open Admin Centre" else null,
                    onAction = if (cloudState.user.adminAccess) ({ vm.navigate(AppRoute.ADMIN_UPLOAD) }) else null
                )
            }
        } else {
            items(filtered, key = { it.id }) { res ->
                val localCopy = vm.findDownloadedOfficial(res.id)
                val dlProg = cloudState.downloadProgress[res.id]
                val isLocked = vm.cloud.isContentLocked(res.accessTier) && localCopy == null
                OfficialResourceCard(
                    resource = res,
                    courseLabel = vm.courseById(res.courseId).code,
                    localCopy = localCopy,
                    downloadProgress = dlProg,
                    isLocked = isLocked,
                    onDownload = {
                        if (isLocked) vm.navigate(AppRoute.PRO_ACCESS)
                        else vm.cloud.downloadOfficialResource(res)
                    },
                    onOpenOffline = { if (localCopy != null) vm.openFile(localCopy) },
                    onRemoveLocal = { if (localCopy != null) vm.deleteFile(localCopy) }
                )
            }
        }
    }
}

@Composable
private fun OfficialResourceCard(
    resource: OfficialResource,
    courseLabel: String,
    localCopy: VaultFile?,
    downloadProgress: Float?,
    isLocked: Boolean = false,
    onDownload: () -> Unit,
    onOpenOffline: () -> Unit,
    onRemoveLocal: () -> Unit
) {
    val p = HubTheme.palette
    val outdated = localCopy != null && localCopy.version < resource.version
    HubPanel(borderColor = if (localCopy != null) p.emerald.copy(alpha = 0.4f) else p.border) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.accentSoft)
                    .border(1.dp, p.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(resource.fileType.uppercase().take(4), color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(resource.title, color = p.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "$courseLabel · ${resource.semester}${if (resource.topic.isNotBlank()) " · ${resource.topic}" else ""}",
                    color = p.accent, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (resource.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(resource.description, color = p.textMuted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HubPill("v${resource.version}", PillTone.ACCENT)
                    if (resource.accessTier == "premium") {
                        HubPill("PRO", PillTone.AMBER)
                    }
                    HubPill(fmtSize(resource.fileSize), PillTone.NEUTRAL)
                    HubPill("${resource.downloadCount} dl", PillTone.TEAL)
                    if (localCopy != null) {
                        HubPill(if (outdated) "Update Avail" else "Offline", if (outdated) PillTone.AMBER else PillTone.EMERALD)
                    }
                }
            }
        }
        if (downloadProgress != null) {
            Spacer(Modifier.height(10.dp))
            HubProgressBar(downloadProgress, p.accent)
            Spacer(Modifier.height(4.dp))
            Text("Downloading ${(downloadProgress * 100).toInt()}%...", color = p.accent, fontSize = 11.sp)
        } else {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (localCopy != null) {
                    Button(
                        onClick = onOpenOffline,
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open In-App", fontSize = 12.5.sp)
                    }
                    if (outdated) {
                        OutlinedButton(
                            onClick = onDownload,
                            border = BorderStroke(1.dp, p.amber),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Update", color = p.amber, fontSize = 12.5.sp) }
                    }
                    OutlinedButton(
                        onClick = onRemoveLocal,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Free Space", color = p.textMuted, fontSize = 12.sp) }
                } else {
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLocked) p.amber else p.accentStrong,
                            contentColor = if (isLocked) Color(0xFF0B0B0F) else Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(if (isLocked) Icons.Default.Lock else Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isLocked) "Unlock with MEDHUB Pro" else "Save In-App (Offline)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialDecksTabContent(
    appState: AppState,
    cloudState: CloudUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val filtered = remember(cloudState.officialDecks, activeLevel) {
        cloudState.officialDecks.filter { it.academicLevel == activeLevel || it.academicLevel == "all" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
    ) {
        item { CloudAccountStrip(cloudState, vm) }
        if (cloudState.user == null) return@LazyColumn

        item {
            SectionHead(title = "Official Flashcard Decks (${filtered.size})") {
                if (cloudState.user.adminAccess) {
                    SectionLinkButton("+ Publish", "decks_admin_publish_btn") {
                        vm.setAdminTab("decks")
                        vm.navigate(AppRoute.ADMIN_UPLOAD)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No official flashcard decks yet",
                    message = "Official spaced-repetition decks published for your academic year can be previewed and safely imported here without losing your existing review history."
                )
            }
        } else {
            items(filtered, key = { it.id }) { deck ->
                val localMatches = appState.cards.filter { it.sourceDeckId == deck.id }
                val localVer = localMatches.maxOfOrNull { it.sourceDeckVersion } ?: 0
                HubPanel(borderColor = if (localMatches.isNotEmpty()) p.teal.copy(alpha = 0.45f) else p.border) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CollectionsBookmark, contentDescription = null, tint = p.accent, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(deck.title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${vm.courseById(deck.courseId).code} · ${deck.semester}${if (deck.topic.isNotBlank()) " · ${deck.topic}" else ""}",
                                color = p.accent, fontSize = 11.5.sp
                            )
                        }
                        HubPill("v${deck.version}", PillTone.ACCENT)
                    }
                    if (deck.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(deck.description, color = p.textMuted, fontSize = 12.5.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HubPill("${deck.cardCount} cards", PillTone.TEAL)
                        if (deck.accessTier == "premium") HubPill("PRO", PillTone.AMBER)
                        HubPill("${deck.downloadCount} imports", PillTone.NEUTRAL)
                        if (localMatches.isNotEmpty()) {
                            HubPill(
                                if (localVer >= deck.version) "Synced" else "Update v$localVer → v${deck.version}",
                                if (localVer >= deck.version) PillTone.EMERALD else PillTone.AMBER
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val deckLocked = vm.cloud.isContentLocked(deck.accessTier) && localMatches.isEmpty()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.cloud.openDeckPreview(deck) },
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Preview Cards", color = p.text, fontSize = 12.5.sp) }
                        Button(
                            onClick = {
                                if (deckLocked) vm.navigate(AppRoute.PRO_ACCESS)
                                else vm.cloud.prepareDeckImportDiff(deck)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (deckLocked) p.amber else p.accentStrong,
                                contentColor = if (deckLocked) Color(0xFF0B0B0F) else Color.White
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                when {
                                    deckLocked -> "Unlock Pro"
                                    localMatches.isEmpty() -> "Import Deck"
                                    else -> "Check Updates"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Preview Deck Dialog
    val previewDeck = cloudState.previewDeck
    if (previewDeck != null) {
        AlertDialog(
            onDismissRequest = { vm.cloud.dismissDeckPreview() },
            containerColor = p.bgElev,
            title = { Text("${previewDeck.title} (v${previewDeck.version})", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cloudState.previewLoading) {
                        CircularProgressIndicator(color = p.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else if (cloudState.previewDeckCards.isEmpty()) {
                        Text("No active cards in this deck.", color = p.textMuted)
                    } else {
                        Text("Showing up to 15 sample cards (${cloudState.previewDeckCards.size} total):", color = p.textMuted, fontSize = 12.sp)
                        cloudState.previewDeckCards.take(15).forEach { c ->
                            Surface(color = p.card, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, p.border)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("Q: ${c.front}", color = p.text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(3.dp))
                                    Text("A: ${c.back}", color = p.textMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cloud.dismissDeckPreview() }) { Text("Close", color = p.textMuted) }
            },
            confirmButton = {
                Button(
                    onClick = { vm.cloud.prepareDeckImportDiff(previewDeck) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                ) { Text("Import / Sync") }
            }
        )
    }

    // Non-destructive Deck Diff Confirmation Dialog
    val diff = cloudState.deckDiff
    if (diff != null) {
        var overwriteModified by remember(diff) { mutableStateOf(false) }
        var removeDeleted by remember(diff) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { vm.cloud.dismissDeckDiff() },
            containerColor = p.bgElev,
            title = { Text("Safe Import — ${diff.deck.title}", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (diff.alreadySameVersion) {
                        Text(
                            "You already have v${diff.deck.version} of this deck imported. No duplicate cards will be created, and your SM-2 review history stays intact.",
                            color = p.emerald, fontSize = 13.sp
                        )
                    } else {
                        Text("Your SM-2 spaced-repetition intervals, ease factors, and review history are ALWAYS preserved on matching cards.", color = p.textMuted, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HubPill("+${diff.newCards.size} new", PillTone.EMERALD)
                            HubPill("${diff.unchangedCount} kept", PillTone.TEAL)
                            if (diff.modifiedCards.isNotEmpty()) HubPill("${diff.modifiedCards.size} modified", PillTone.AMBER)
                            if (diff.removedLocalCards.isNotEmpty()) HubPill("${diff.removedLocalCards.size} removed", PillTone.ROSE)
                        }
                        if (diff.modifiedCards.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { overwriteModified = !overwriteModified }
                            ) {
                                Checkbox(checked = overwriteModified, onCheckedChange = { overwriteModified = it })
                                Text("Update ${diff.modifiedCards.size} modified card text (keeps review history)", color = p.text, fontSize = 12.sp)
                            }
                        }
                        if (diff.removedLocalCards.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { removeDeleted = !removeDeleted }
                            ) {
                                Checkbox(checked = removeDeleted, onCheckedChange = { removeDeleted = it })
                                Text("Delete ${diff.removedLocalCards.size} cards removed in new version", color = p.text, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cloud.dismissDeckDiff() }) { Text("Cancel", color = p.textMuted) }
            },
            confirmButton = {
                if (!diff.alreadySameVersion) {
                    Button(
                        onClick = { vm.cloud.applyDeckDiff(diff, overwriteModified, removeDeleted) },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                    ) { Text("Apply Safe Sync") }
                }
            }
        )
    }
}

@Composable
fun CommunityResourcesTabContent(
    appState: AppState,
    cloudState: CloudUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val approved = remember(cloudState.approvedCommunity, activeLevel) {
        cloudState.approvedCommunity.filter { it.academicLevel == activeLevel }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
    ) {
        item {
            StorageSetupBanner(cloudState.storageSetupNotice) { vm.cloud.clearNotices() }
            CloudAccountStrip(cloudState, vm)
        }
        if (cloudState.user == null) return@LazyColumn

        item {
            HubPanel(borderColor = p.teal.copy(alpha = 0.35f)) {
                Text("Community Submissions", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Students can voluntarily share personal notes from the My Uploads tab. Every submission stays pending until an administrator reviews and approves it.",
                    color = p.textMuted, fontSize = 12.sp
                )
            }
        }

        if (cloudState.mySubmissions.isNotEmpty()) {
            item { SectionHead(title = "My Submissions (${cloudState.mySubmissions.size})") }
            items(cloudState.mySubmissions, key = { "my_${it.id}" }) { sub ->
                val tone = when (sub.status) {
                    "approved" -> PillTone.EMERALD
                    "rejected" -> PillTone.ROSE
                    else -> PillTone.AMBER
                }
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("${vm.courseById(sub.courseId).code} · ${sub.semester}", color = p.textMuted, fontSize = 11.5.sp)
                        }
                        HubPill(sub.status.uppercase(), tone)
                    }
                    if (sub.reviewNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Reviewer note: ${sub.reviewNote}", color = p.textMuted, fontSize = 11.5.sp)
                    }
                }
            }
        }

        item { SectionHead(title = "Approved Peer Resources (${approved.size})") }
        if (approved.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No approved community files yet",
                    message = "Be the first to share helpful study notes from your My Uploads tab."
                )
            }
        } else {
            items(approved, key = { it.id }) { sub ->
                val localCopy = vm.findDownloadedOfficial(sub.id)
                val dlProg = cloudState.downloadProgress["comm_${sub.id}"]
                HubPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Shared by ${sub.submittedByName.ifBlank { "Student" }} · ${vm.courseById(sub.courseId).code}", color = p.accent, fontSize = 11.5.sp)
                            if (sub.description.isNotBlank()) {
                                Text(sub.description, color = p.textMuted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HubPill(fmtSize(sub.fileSize), PillTone.NEUTRAL)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (dlProg != null) {
                        HubProgressBar(dlProg, p.teal)
                    } else if (localCopy != null) {
                        Button(
                            onClick = { vm.openFile(localCopy) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Open In-App") }
                    } else {
                        OutlinedButton(
                            onClick = { vm.cloud.downloadCommunityResource(sub) },
                            border = BorderStroke(1.dp, p.accent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Save In-App (Offline)", color = p.accent) }
                    }
                }
            }
        }
    }
}
