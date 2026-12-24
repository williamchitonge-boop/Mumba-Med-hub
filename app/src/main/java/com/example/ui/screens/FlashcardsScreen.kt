package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun FlashcardsScreen(
    appState: AppState,
    uiState: HubUiState,
    cloudState: com.example.cloud.CloudUiState,
    aiState: com.example.ai.AiUiState,
    vm: MainViewModel,
    onPickOcclusionImage: () -> Unit,
    onPickDeckFile: () -> Unit,
    onPickRowImage: (Int) -> Unit,
    onExportFlashcardsJson: () -> Unit,
    onImportFlashcardsJson: () -> Unit
) {
    val p = HubTheme.palette

    // Final Import Summary dialog (shown regardless of current tab after confirmImport)
    val summary = uiState.importSummary
    if (summary != null) {
        AlertDialog(
            onDismissRequest = { vm.dismissImportSummary() },
            containerColor = p.bgElev,
            title = { Text("Import Summary", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryMetricRow("Cards imported", "${summary.imported}", p.emerald)
                    SummaryMetricRow("Rows skipped (excluded)", "${summary.skipped}", p.textMuted)
                    SummaryMetricRow("Duplicates skipped", "${summary.duplicates}", p.amber)
                    SummaryMetricRow("Malformed / missing fields", "${summary.invalid}", p.rose)
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.dismissImportSummary() },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.testTag("imp_summary_done_btn")
                ) { Text("Done") }
            }
        )
    }

    when (uiState.cardsTab) {
        "review" -> {
            val allCount = vm.filteredReviewCards(uiState.fcFilterCourseId, "all").size
            val newCount = vm.filteredReviewCards(uiState.fcFilterCourseId, "new").size
            val learnCount = vm.filteredReviewCards(uiState.fcFilterCourseId, "learning").size
            val revCount = vm.filteredReviewCards(uiState.fcFilterCourseId, "review").size
            val mistakeCount = vm.filteredReviewCards(uiState.fcFilterCourseId, "mistakes").size

            val queue = vm.filteredReviewCards(uiState.fcFilterCourseId, uiState.fcQueueFilter)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pills = listOf(
                            Triple("all", "Due ($allCount)", PillTone.ACCENT),
                            Triple("new", "New ($newCount)", PillTone.TEAL),
                            Triple("learning", "Learning ($learnCount)", PillTone.AMBER),
                            Triple("review", "Review ($revCount)", PillTone.EMERALD),
                            Triple("mistakes", "Mistakes ($mistakeCount)", PillTone.ROSE)
                        )
                        items(pills, key = { it.first }) { (key, label, _) ->
                            val active = uiState.fcQueueFilter == key
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { vm.setFcQueueFilter(key) }
                                    .testTag("fc_queue_$key"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) p.accentStrong else p.card,
                                border = BorderStroke(1.dp, if (active) p.accent else p.border)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                                    Text(label, color = if (active) Color.White else p.text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    if (uiState.fcFilterCourseId != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HubPill("Course: ${vm.courseById(uiState.fcFilterCourseId).code}", PillTone.TEAL)
                            TextButton(onClick = { vm.navigate(AppRoute.CARDS, cardsTab = "review") }) {
                                Text("Show All Courses", color = p.accent, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
                if (queue.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = when (uiState.fcQueueFilter) {
                                "mistakes" -> "Mistake Notebook is clear!"
                                "new" -> "No new cards"
                                "learning" -> "No learning cards"
                                "review" -> "No mature reviews due"
                                else -> "All caught up!"
                            },
                            message = "Switch queues above, create new cards, or import an Anki-style TXT/CSV/TSV deck.",
                            actionLabel = "+ Create",
                            onAction = { vm.setCardsTab("create") },
                            secondaryLabel = "Bulk Import",
                            onSecondary = { vm.setCardsTab("import") }
                        )
                    }
                } else {
                    val idx = uiState.fcIndex.coerceIn(0, queue.lastIndex)
                    val card = queue[idx]
                    val course = vm.courseById(card.courseId)
                    val hasOcclusion = card.imgPath.isNotBlank() && card.occBoxes.isNotEmpty()
                    val normalizedBoxes = card.occBoxes.mapIndexed { bIdx, b ->
                        if (b.id.isBlank()) b.copy(id = "${card.id}_box_$bIdx") else b
                    }
                    val allRevealed = hasOcclusion && normalizedBoxes.all { it.id in uiState.fcRevealedBoxIds }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                HubPill(card.deckName.ifBlank { course.code }, PillTone.ACCENT)
                                if (card.lastRatedHard || card.lapses > 0) {
                                    HubPill("Mistake ×${card.lapses.coerceAtLeast(1)}", PillTone.ROSE)
                                }
                            }
                            Text(
                                text = "Card ${idx + 1} of ${queue.size}",
                                color = p.textMuted,
                                fontSize = 12.5.sp
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .heightIn(min = 240.dp)
                                .testTag("fc_stage")
                                .clickable { vm.flipCard() },
                            shape = RoundedCornerShape(14.dp),
                            color = p.card,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (uiState.fcFlipped) "ANSWER" else "QUESTION",
                                    color = p.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (uiState.fcFlipped) card.back else card.front,
                                    color = p.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                if (card.imgPath.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    // Independent interactive occlusion box overlays
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(230.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0F0F14))
                                    ) {
                                        val containerW = constraints.maxWidth.toFloat()
                                        val containerH = constraints.maxHeight.toFloat()
                                        Image(
                                            painter = rememberAsyncImagePainter(File(card.imgPath)),
                                            contentDescription = card.front,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (hasOcclusion) {
                                            normalizedBoxes.forEachIndexed { bIdx, b ->
                                                val revealed = b.id in uiState.fcRevealedBoxIds
                                                val bx = (b.x * containerW).roundToInt()
                                                val by = (b.y * containerH).roundToInt()
                                                val bw = ((b.w * containerW).coerceAtLeast(36f)).toDpFromPx()
                                                val bh = ((b.h * containerH).coerceAtLeast(28f)).toDpFromPx()
                                                Box(
                                                    modifier = Modifier
                                                        .offset { IntOffset(bx, by) }
                                                        .size(bw, bh)
                                                        .background(
                                                            if (revealed) Color(0x2810B981) else Color(0xEE8B5CF6),
                                                            RoundedCornerShape(4.dp)
                                                        )
                                                        .border(
                                                            width = if (revealed) 1.5.dp else 2.dp,
                                                            color = if (revealed) Color(0xFF10B981) else Color.White,
                                                            shape = RoundedCornerShape(4.dp)
                                                        )
                                                        .clickable { vm.toggleRevealBox(b.id) }
                                                        .testTag("occ_box_$bIdx"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (!revealed) {
                                                        Text(
                                                            text = b.label.ifBlank { "${bIdx + 1}" },
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (hasOcclusion) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Tap individual boxes to reveal or hide independently (${uiState.fcRevealedBoxIds.intersect(normalizedBoxes.map { it.id }.toSet()).size}/${normalizedBoxes.size} revealed)",
                                            color = p.accent,
                                            fontSize = 11.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (allRevealed) vm.hideAllBoxes()
                                                    else vm.revealAllBoxes(normalizedBoxes.map { it.id })
                                                },
                                                border = BorderStroke(1.dp, p.border),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    if (allRevealed) "Hide All Boxes" else "Reveal All Boxes",
                                                    color = p.text,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { vm.openEditOcclusionCard(card.id) },
                                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("Edit Boxes", color = p.accent, fontSize = 11.5.sp)
                                            }
                                        }
                                    }
                                }
                                if (uiState.fcFlipped && card.extra.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = card.extra,
                                        color = p.textMuted,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (uiState.fcFlipped) "Rate recall below" else "Tap card surface to flip text",
                                    color = p.textMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (uiState.fcFlipped) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { vm.rateCard(card.id, 1) },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.rose, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).testTag("fc_rate_hard")
                                ) { Text("Hard (1d)", fontSize = 12.sp, maxLines = 1) }
                                OutlinedButton(
                                    onClick = { vm.rateCard(card.id, 3) },
                                    border = BorderStroke(1.dp, p.accent),
                                    modifier = Modifier.weight(1f).testTag("fc_rate_good")
                                ) { Text("Good (3d)", color = p.accent, fontSize = 12.sp, maxLines = 1) }
                                Button(
                                    onClick = { vm.rateCard(card.id, 7) },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).testTag("fc_rate_easy")
                                ) { Text("Easy (7d+)", fontSize = 12.sp, maxLines = 1) }
                            }
                        } else {
                            Button(
                                onClick = { vm.flipCard() },
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("fc_flip_btn")
                            ) { Text("Show Answer", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
        "ai" -> {
            AiFlashcardGeneratorTab(
                appState = appState,
                cloudState = cloudState,
                aiState = aiState,
                initialCourseId = uiState.courseId,
                vm = vm
            )
        }
        "create" -> {
            var courseId by remember { mutableStateOf(uiState.courseId) }
            var topicTag by remember { mutableStateOf("") }
            var front by remember { mutableStateOf("") }
            var back by remember { mutableStateOf("") }
            var extra by remember { mutableStateOf("") }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
            ) {
                item {
                    HubPanel {
                        Text("Create Single Flashcard", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        Spacer(Modifier.height(10.dp))
                        val levelCourses = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 })
                        HubDropdownField(
                            label = "Course / Deck",
                            selectedText = vm.courseById(courseId).name,
                            options = levelCourses.map { it.id to "${it.code} · ${it.name}" },
                            onSelect = { courseId = it }
                        )
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Topic Tag (Optional)")
                        OutlinedTextField(
                            value = topicTag,
                            onValueChange = { topicTag = it },
                            placeholder = { Text("e.g., Tuberculosis, Renal Clearance") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Front (Question)")
                        OutlinedTextField(
                            value = front,
                            onValueChange = { front = it },
                            placeholder = { Text("Enter question...") },
                            modifier = Modifier.fillMaxWidth().testTag("fc_front_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Back (Answer)")
                        OutlinedTextField(
                            value = back,
                            onValueChange = { back = it },
                            placeholder = { Text("Enter answer...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("fc_back_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        HubFieldLabel("Extra Info (Optional)")
                        OutlinedTextField(
                            value = extra,
                            onValueChange = { extra = it },
                            placeholder = { Text("Mnemonic, page reference, clinical pearl...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (front.isNotBlank() && back.isNotBlank()) {
                                    vm.createFlashcard(courseId, front, back, extra, topicTag)
                                    front = ""
                                    back = ""
                                    extra = ""
                                    topicTag = ""
                                } else {
                                    vm.createFlashcard(courseId, front, back, extra, topicTag)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fc_save_one_btn")
                        ) { Text("+ Save Flashcard", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        "occlusion" -> {
            OcclusionBuilderTab(appState, uiState, vm, onPickOcclusionImage)
        }
        "import" -> {
            AnkiImportTab(appState, uiState, vm, onPickDeckFile, onPickRowImage)
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
            ) {
                item {
                    HubPanel {
                        Text("Flashcard Backup (JSON)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("Export or import all flashcards independently of full app backups.", color = p.textMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onExportFlashcardsJson,
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("fc_export_json_btn")
                            ) { Text("Export JSON", fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = onImportFlashcardsJson,
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f).testTag("fc_import_json_btn")
                            ) { Text("Import JSON", color = p.accent, fontSize = 12.sp) }
                        }
                    }
                }
                val levelCourses = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 })
                items(levelCourses, key = { it.id }) { c ->
                    val total = appState.cards.count { it.courseId == c.id }
                    val due = vm.dueCards(c.id).size
                    VisualRowCard(
                        imageRes = imgResFor(c.imgKey),
                        icon = Icons.Default.Style,
                        title = c.name,
                        subtitle = "${c.code} · $total card(s) · $due due",
                        badge = c.code.substringBefore(' ')
                    ) { vm.openDeck(c.id) }
                }
                items(appState.customDecks, key = { it.id }) { dk ->
                    VisualRowCard(
                        imageRes = R.drawable.img_doc_tablet,
                        icon = Icons.Default.Style,
                        title = dk.name,
                        subtitle = "${appState.cards.count { it.deckName == dk.name }} custom imported card(s)",
                        badge = "DECK"
                    ) { vm.setCardsTab("review") }
                }
            }
        }
    }
}

@Composable
private fun Float.toDpFromPx(): androidx.compose.ui.unit.Dp {
    val density = androidx.compose.ui.platform.LocalDensity.current
    return with(density) { this@toDpFromPx.toDp() }
}

@Composable
private fun SummaryMetricRow(label: String, value: String, color: Color) {
    val p = HubTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = p.text, fontSize = 13.sp)
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OcclusionBuilderTab(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onPickImage: () -> Unit
) {
    val p = HubTheme.palette
    val draft = uiState.occDraft
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        item {
            if (draft == null) {
                HubPanel {
                    Text("Image Occlusion (Independent Boxes)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("occ_pick_btn")
                            .clickable(onClick = onPickImage),
                        shape = RoundedCornerShape(12.dp),
                        color = p.bgElev,
                        border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = p.accent, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Upload a Diagram, Slide, or Anatomy Image",
                                color = p.text,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Drag on the image to draw hide boxes. During review, each box reveals and hides independently.",
                                color = p.textMuted,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onPickImage,
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                            ) { Text("Choose Image") }
                        }
                    }
                }
            } else {
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (draft.editingCardId != null) "Edit Occlusion Boxes" else "Draw Occlusion Boxes",
                            color = p.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        TextButton(onClick = { vm.clearOcclusionDraft() }) {
                            Text(if (draft.editingCardId != null) "Cancel" else "Change Image", color = p.accent, fontSize = 12.sp)
                        }
                    }
                    val occLevelCourses = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 })
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(draft.courseId).name,
                        options = occLevelCourses.map { it.id to "${it.code} · ${it.name}" },
                        onSelect = { vm.updateOcclusionCourse(it) }
                    )
                    Spacer(Modifier.height(8.dp))
                    HubFieldLabel("Prompt Title")
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { vm.updateOcclusionTitle(it) },
                        placeholder = { Text("e.g., Label the Brachial Plexus") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Drag across the image below to add a hide box (${draft.boxes.size} box${if (draft.boxes.size == 1) "" else "es"}).",
                        color = p.textMuted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0F0F14))
                            .border(1.dp, p.border, RoundedCornerShape(10.dp))
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(File(draft.imagePath)),
                            contentDescription = "Occlusion target",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(draft.imagePath) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            dragStart = start
                                            dragEnd = start
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            dragEnd = change.position
                                        },
                                        onDragEnd = {
                                            val s = dragStart
                                            val e = dragEnd
                                            if (s != null && e != null && size.width > 0 && size.height > 0) {
                                                val x = (min(s.x, e.x) / size.width).coerceIn(0f, 1f)
                                                val y = (min(s.y, e.y) / size.height).coerceIn(0f, 1f)
                                                val w = (abs(e.x - s.x) / size.width).coerceIn(0f, 1f - x)
                                                val h = (abs(e.y - s.y) / size.height).coerceIn(0f, 1f - y)
                                                if (w > 0.03f && h > 0.03f) {
                                                    vm.addOcclusionBox(OcclusionBox(x, y, w, h))
                                                }
                                            }
                                            dragStart = null
                                            dragEnd = null
                                        },
                                        onDragCancel = {
                                            dragStart = null
                                            dragEnd = null
                                        }
                                    )
                                }
                        ) {
                            draft.boxes.forEach { b ->
                                drawRect(
                                    color = Color(0xCC8B5CF6),
                                    topLeft = Offset(b.x * size.width, b.y * size.height),
                                    size = Size(b.w * size.width, b.h * size.height)
                                )
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(b.x * size.width, b.y * size.height),
                                    size = Size(b.w * size.width, b.h * size.height),
                                    style = Stroke(width = 3f)
                                )
                            }
                            val s = dragStart
                            val e = dragEnd
                            if (s != null && e != null) {
                                drawRect(
                                    color = Color(0x88A78BFA),
                                    topLeft = Offset(min(s.x, e.x), min(s.y, e.y)),
                                    size = Size(abs(e.x - s.x), abs(e.y - s.y))
                                )
                            }
                        }
                    }
                    if (draft.boxes.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Occlusion Boxes (rename or delete individually):", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        Spacer(Modifier.height(6.dp))
                        draft.boxes.forEachIndexed { i, b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = b.label,
                                    onValueChange = { vm.updateOcclusionBoxLabel(b.id, it) },
                                    label = { Text("Box ${i + 1}") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { vm.deleteOcclusionBox(b.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete box", tint = p.rose)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.undoOcclusionBox() }, border = BorderStroke(1.dp, p.border)) {
                            Text("Undo Last", color = p.text)
                        }
                        Button(
                            onClick = { vm.saveOcclusionCard() },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("occ_save_btn")
                        ) {
                            Text(if (draft.editingCardId != null) "Save Changes (${draft.boxes.size})" else "Save Card (${draft.boxes.size})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnkiImportTab(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onPickDeckFile: () -> Unit,
    onPickRowImage: (Int) -> Unit
) {
    val p = HubTheme.palette
    val draft = uiState.importDraft

    // Separate Row Edit Dialog (never inline editing inside table/list)
    val editIdx = uiState.editingImportRowIdx
    if (draft != null && editIdx != null && editIdx in draft.rows.indices) {
        val row = draft.rows[editIdx]
        var editFront by remember(editIdx, row.id) { mutableStateOf(row.cols.getOrNull(draft.frontCol).orEmpty()) }
        var editBack by remember(editIdx, row.id) { mutableStateOf(if (draft.backCol >= 0) row.cols.getOrNull(draft.backCol).orEmpty() else "") }
        var editExtra by remember(editIdx, row.id) { mutableStateOf(if (draft.extraCol >= 0) row.cols.getOrNull(draft.extraCol).orEmpty() else "") }
        AlertDialog(
            onDismissRequest = { vm.setEditingImportRow(null) },
            containerColor = p.bgElev,
            title = { Text("Edit Import Row #${editIdx + 1}", color = p.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editFront,
                        onValueChange = { editFront = it },
                        label = { Text("Front (Question)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("imp_edit_front")
                    )
                    OutlinedTextField(
                        value = editBack,
                        onValueChange = { editBack = it },
                        label = { Text("Back (Answer)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("imp_edit_back")
                    )
                    OutlinedTextField(
                        value = editExtra,
                        onValueChange = { editExtra = it },
                        label = { Text("Extra Info (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.setEditingImportRow(null) }) { Text("Cancel", color = p.textMuted) }
            },
            confirmButton = {
                Button(
                    onClick = { vm.updateImportRowCols(editIdx, editFront, editBack, editExtra) },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                    modifier = Modifier.testTag("imp_edit_save_btn")
                ) { Text("Save Row") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        if (draft == null) {
            item {
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Anki-Style Bulk Import", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        TextButton(onClick = {
                            vm.buildImportDraft(
                                "sample_template.tsv",
                                "What is GFR?\tPlasma filtered from glomerular capillaries per minute\tRenal Physiology\nWhat is apoptosis?\tProgrammed energy-dependent cell death\tPathology",
                                '\t'
                            )
                        }) {
                            Text("Sample Template", color = p.accent, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anki_browse_btn")
                            .clickable(onClick = onPickDeckFile),
                        shape = RoundedCornerShape(12.dp),
                        color = p.bgElev,
                        border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = p.accent, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Select .TXT, .CSV, or .TSV Deck File",
                                color = p.text,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Supports Tab, Comma, or Semicolon separators · Row Edit Dialog · Duplicate detection · Import summary",
                                color = p.textMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onPickDeckFile,
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White)
                            ) { Text("Browse Files") }
                        }
                    }
                }
            }
        } else {
            val validCount = draft.rows.count { r ->
                val f = r.cols.getOrNull(draft.frontCol)?.trim().orEmpty()
                val b = if (draft.backCol >= 0) r.cols.getOrNull(draft.backCol)?.trim().orEmpty() else ""
                r.keep && f.isNotEmpty() && b.isNotEmpty() && !(draft.skipDuplicates && r.duplicate)
            }
            val invalidCount = draft.rows.count { r ->
                val f = r.cols.getOrNull(draft.frontCol)?.trim().orEmpty()
                val b = if (draft.backCol >= 0) r.cols.getOrNull(draft.backCol)?.trim().orEmpty() else ""
                r.keep && (f.isEmpty() || b.isEmpty())
            }
            val dupCount = draft.rows.count { it.duplicate }
            val colOptions = listOf("-1" to "(None)") + (0 until draft.maxCols).map { "$it" to "Column ${it + 1}" }

            item {
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Preview: ${draft.fileName}", color = p.text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.cancelImport() }) { Text("Cancel", color = p.rose) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("$validCount", "Ready", p.emerald, Modifier.weight(1f))
                        KpiCard("$invalidCount", "Invalid", p.rose, Modifier.weight(1f))
                        KpiCard("$dupCount", "Duplicates", p.amber, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubDropdownField(
                            label = "Separator",
                            selectedText = when (draft.sep) { '\t' -> "Tab"; ';' -> "Semicolon"; else -> "Comma" },
                            options = listOf("\t" to "Tab (TSV / TXT)", "," to "Comma (CSV)", ";" to "Semicolon (;)"),
                            onSelect = { vm.updateImportSeparator(it.first()) },
                            modifier = Modifier.weight(1f)
                        )
                        val importLevelCourses = coursesForLevel(appState.courses, appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 })
                        val deckOptions = importLevelCourses.map { it.id to "${it.code} · ${it.name}" } + listOf("__new__" to "+ Create New Deck")
                        HubDropdownField(
                            label = "Destination Deck",
                            selectedText = deckOptions.find { it.first == draft.targetDeck }?.second ?: "Course",
                            options = deckOptions,
                            onSelect = { vm.updateImportTargetDeck(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (draft.targetDeck == "__new__") {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draft.newDeckName,
                            onValueChange = { vm.updateImportNewDeckName(it) },
                            placeholder = { Text("New deck name...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HubDropdownField(
                            label = "Front Col",
                            selectedText = if (draft.frontCol >= 0) "Col ${draft.frontCol + 1}" else "(None)",
                            options = colOptions,
                            onSelect = { vm.updateImportMapping(front = it.toInt()) },
                            modifier = Modifier.weight(1f)
                        )
                        HubDropdownField(
                            label = "Back Col",
                            selectedText = if (draft.backCol >= 0) "Col ${draft.backCol + 1}" else "(None)",
                            options = colOptions,
                            onSelect = { vm.updateImportMapping(back = it.toInt()) },
                            modifier = Modifier.weight(1f)
                        )
                        HubDropdownField(
                            label = "Extra Col",
                            selectedText = if (draft.extraCol >= 0) "Col ${draft.extraCol + 1}" else "(None)",
                            options = colOptions,
                            onSelect = { vm.updateImportMapping(extra = it.toInt()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = draft.skipDuplicates,
                                onCheckedChange = { vm.toggleImportSkipDuplicates(it) }
                            )
                            Text("Skip duplicates", color = p.text, fontSize = 12.5.sp)
                        }
                        Row {
                            TextButton(onClick = { vm.selectAllImportRows(true) }) {
                                Text("Select All", color = p.accent, fontSize = 11.5.sp)
                            }
                            TextButton(onClick = { vm.selectAllImportRows(false) }) {
                                Text("Deselect All", color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }
                    if (uiState.isImportingCards) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), color = p.accent)
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { vm.confirmImport() },
                        enabled = !uiState.isImportingCards,
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("imp_confirm_btn")
                    ) {
                        Text(if (uiState.isImportingCards) "Importing..." else "Import Ready Cards ($validCount)", fontWeight = FontWeight.Bold)
                    }
                }
            }
            itemsIndexed(draft.rows, key = { _, r -> r.id }) { idx, r ->
                val f = r.cols.getOrNull(draft.frontCol)?.trim().orEmpty()
                val b = if (draft.backCol >= 0) r.cols.getOrNull(draft.backCol)?.trim().orEmpty() else ""
                val ok = f.isNotEmpty() && b.isNotEmpty()
                HubPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = r.keep,
                                onCheckedChange = { vm.toggleImportRowKeep(idx) }
                            )
                            HubPill(
                                text = when {
                                    !ok -> "Missing Field"
                                    r.duplicate -> "Duplicate"
                                    !r.keep -> "Skipped"
                                    else -> "Ready"
                                },
                                tone = when {
                                    !ok -> PillTone.ROSE
                                    r.duplicate -> PillTone.AMBER
                                    !r.keep -> PillTone.NEUTRAL
                                    else -> PillTone.EMERALD
                                }
                            )
                            if (r.imgPath.isNotBlank()) HubPill("Img", PillTone.TEAL)
                        }
                        Row {
                            TextButton(onClick = { vm.setEditingImportRow(idx) }) {
                                Text("Edit", color = p.accent, fontSize = 11.5.sp)
                            }
                            TextButton(onClick = { onPickRowImage(idx) }) {
                                Text("Img", color = p.text, fontSize = 11.5.sp)
                            }
                        }
                    }
                    Text(f.ifBlank { "(Empty front — tap Edit)" }, color = if (r.keep) p.text else p.textMuted, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text(b.ifBlank { "(Empty back — tap Edit)" }, color = p.textMuted, fontSize = 12.5.sp)
                }
            }
        }
    }
}
