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

@Composable
fun FlashcardsScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel,
    onPickOcclusionImage: () -> Unit,
    onPickDeckFile: () -> Unit,
    onPickRowImage: (Int) -> Unit
) {
    val p = HubTheme.palette
    when (uiState.cardsTab) {
        "review" -> {
            val due = vm.dueCards(uiState.fcFilterCourseId)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                if (due.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "All caught up!",
                            message = "No flashcards due right now. Create new cards or import an Anki-style TXT/CSV/TSV deck.",
                            actionLabel = "+ Create",
                            onAction = { vm.setCardsTab("create") },
                            secondaryLabel = "Bulk Import",
                            onSecondary = { vm.setCardsTab("import") }
                        )
                    }
                } else {
                    val idx = uiState.fcIndex.coerceIn(0, due.lastIndex)
                    val card = due[idx]
                    val course = vm.courseById(card.courseId)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HubPill(card.deckName.ifBlank { course.name }, PillTone.ACCENT)
                            Text(
                                text = "Card ${idx + 1} of ${due.size}",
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
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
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
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (uiState.fcFlipped) card.back else card.front,
                                    color = p.text,
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                if (card.imgPath.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0F0F14))
                                    ) {
                                        Image(
                                            painter = rememberAsyncImagePainter(File(card.imgPath)),
                                            contentDescription = card.front,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (!uiState.fcFlipped && card.occBoxes.isNotEmpty()) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                card.occBoxes.forEach { b ->
                                                    drawRect(
                                                        color = Color(0xFF8B5CF6),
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
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = if (uiState.fcFlipped) "Rate recall below" else "Tap card to reveal answer",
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
        "create" -> {
            var courseId by remember { mutableStateOf(uiState.courseId) }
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
                        HubDropdownField(
                            label = "Course / Deck",
                            selectedText = vm.courseById(courseId).name,
                            options = appState.courses.map { it.id to it.name },
                            onSelect = { courseId = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        HubFieldLabel("Front (Question)")
                        OutlinedTextField(
                            value = front,
                            onValueChange = { front = it },
                            placeholder = { Text("Enter question...") },
                            modifier = Modifier.fillMaxWidth().testTag("fc_front_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        HubFieldLabel("Back (Answer)")
                        OutlinedTextField(
                            value = back,
                            onValueChange = { back = it },
                            placeholder = { Text("Enter answer...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("fc_back_input")
                        )
                        Spacer(Modifier.height(10.dp))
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
                                    vm.createFlashcard(courseId, front, back, extra)
                                    front = ""
                                    back = ""
                                    extra = ""
                                } else {
                                    vm.createFlashcard(courseId, front, back, extra)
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
                items(appState.courses, key = { it.id }) { c ->
                    val total = appState.cards.count { it.courseId == c.id }
                    val due = vm.dueCards(c.id).size
                    VisualRowCard(
                        imageRes = imgResFor(c.imgKey),
                        icon = Icons.Default.Style,
                        title = c.name,
                        subtitle = "$total card(s) · $due due",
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
                    Text("Image Occlusion (Manual)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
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
                                "Drag on the image to draw hide boxes over labels you want to test yourself on.",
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
                        Text("Draw Occlusion Boxes", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        TextButton(onClick = { vm.clearOcclusionDraft() }) {
                            Text("Change Image", color = p.accent, fontSize = 12.sp)
                        }
                    }
                    HubDropdownField(
                        label = "Course",
                        selectedText = vm.courseById(draft.courseId).name,
                        options = appState.courses.map { it.id to it.name },
                        onSelect = { vm.updateOcclusionCourse(it) }
                    )
                    Spacer(Modifier.height(8.dp))
                    HubFieldLabel("Prompt Title (Optional)")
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
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.undoOcclusionBox() }, border = BorderStroke(1.dp, p.border)) {
                            Text("Undo Last Box", color = p.text)
                        }
                        Button(
                            onClick = { vm.saveOcclusionCard() },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("occ_save_btn")
                        ) {
                            Text("Save Card (${draft.boxes.size})")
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
                                "Supports Tab, Comma, or Semicolon separators · UTF-8 · Quoted CSV · Optional extra info column",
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
                        KpiCard("$invalidCount", "Malformed", p.rose, Modifier.weight(1f))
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
                        val deckOptions = appState.courses.map { it.id to it.name } + listOf("__new__" to "+ Create New Deck")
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
                            Text("Skip duplicate fronts", color = p.text, fontSize = 13.sp)
                        }
                        Button(
                            onClick = { vm.confirmImport() },
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                            modifier = Modifier.testTag("imp_confirm_btn")
                        ) { Text("Import ($validCount)") }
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HubPill(
                                text = when { !ok -> "Invalid"; r.duplicate -> "Duplicate"; else -> "Valid" },
                                tone = when { !ok -> PillTone.ROSE; r.duplicate -> PillTone.AMBER; else -> PillTone.EMERALD }
                            )
                            if (r.imgPath.isNotBlank()) HubPill("Img attached", PillTone.TEAL)
                        }
                        Row {
                            TextButton(onClick = { onPickRowImage(idx) }) {
                                Text("Attach Img", color = p.accent, fontSize = 11.5.sp)
                            }
                            TextButton(onClick = { vm.toggleImportRowKeep(idx) }) {
                                Text(if (r.keep) "Skip" else "Keep", color = p.textMuted, fontSize = 11.5.sp)
                            }
                        }
                    }
                    Text(f.ifBlank { "(Empty front)" }, color = if (r.keep) p.text else p.textMuted, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text(b.ifBlank { "(Empty back)" }, color = p.textMuted, fontSize = 12.5.sp)
                }
            }
        }
    }
}
