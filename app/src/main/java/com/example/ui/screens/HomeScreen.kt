package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private data class HeroSlide(val imgRes: Int, val kicker: String, val title: String)
private data class ToolboxItem(val title: String, val meta: String, val imgRes: Int, val badge: String)

@Composable
fun HomeScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val todayLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
    val nextEv = appState.calendar
        .sortedBy { it.date }
        .firstOrNull { daysUntil(it.date) >= 0 }
    val quote = getDailyQuote()
    val dueCards = vm.dueCards().size
    val streak = calcStreak(appState.studyDates)

    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val levelCourses = coursesForLevel(appState.courses, activeLevel)
    val levelIds = levelCourses.map { it.id }.toSet()
    val levelFiles = appState.files.filter { it.courseId in levelIds }
    val levelNotes = appState.notes.filter { it.courseId in levelIds }
    val levelQBank = appState.qbank.filter { it.courseId in levelIds }
    val levelAttempts = appState.attempts.filter { it.courseId in levelIds }

    val slides = if (activeLevel == LEVEL_YEAR_2) {
        listOf(
            HeroSlide(R.drawable.img_hero_heart, "Semester 1 · MBS 211", "Human Anatomy I"),
            HeroSlide(R.drawable.img_dna_lab, "Semester 1 · MBS 221", "Human Physiology I"),
            HeroSlide(R.drawable.img_doc_tablet, "Daily Anki · 08:00–10:00", "Active Recall & Bulk Import"),
            HeroSlide(R.drawable.img_books_lamp, "Semester 2 · MBS 212–MPS 242", "Anatomy II, Biochem & Public Health")
        )
    } else {
        listOf(
            HeroSlide(R.drawable.img_hero_heart, "Semester 1 · MBS 300", "Human Anatomy 2 & Clinicals"),
            HeroSlide(R.drawable.img_dna_lab, "Semester 1 · MBS 310", "Human Physiology 2"),
            HeroSlide(R.drawable.img_doc_tablet, "Daily Anki · 08:00–10:00", "Active Recall & Bulk Import"),
            HeroSlide(R.drawable.img_books_lamp, "Semester 2 · MBS 320–340", "Pathology, Biochem & Labs")
        )
    }

    val toolbox = listOf(
        ToolboxItem("Drug Library", "${DrugLibraryData.drugs.size} drugs · ${DrugLibraryData.diseaseTopics.size} topics", R.drawable.img_dna_lab, "PHARM"),
        ToolboxItem("Health Education", "${HealthEducationData.topics.size} topics", R.drawable.img_books_lamp, "PUBH"),
        ToolboxItem("Question Bank", "${levelQBank.size} MCQs", R.drawable.img_doc_tablet, "QBANK"),
        ToolboxItem("Notebook", "${levelNotes.size} notes", R.drawable.img_books_lamp, "NOTES"),
        ToolboxItem("Lecture Notes", "${levelFiles.count { it.category == "notes" }} files", R.drawable.img_books_lamp, "PDF"),
        ToolboxItem("Recordings", "${levelFiles.count { it.category == "audio" }} audio", R.drawable.img_dna_lab, "0.5x"),
        ToolboxItem("Import Deck", "TXT/CSV/TSV", R.drawable.img_doc_tablet, "ANKI"),
        ToolboxItem("Performance", "${levelAttempts.size} quizzes", R.drawable.img_hero_heart, "STATS")
    )

    LaunchedEffect(uiState.heroIdx) {
        delay(6000L)
        vm.setHeroIdx(uiState.heroIdx + 1)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Date Focus Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_date_banner")
                    .clickable { vm.navigate(AppRoute.CALENDAR, calTab = "events") },
                color = p.bgElev,
                border = BorderStroke(0.5.dp, p.border)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = todayLabel,
                            color = p.accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = p.accent
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (nextEv != null) {
                            "Next milestone: ${nextEv.title} in ${daysUntil(nextEv.date)}d"
                        } else {
                            "Plan your 2027 academic calendar"
                        },
                        color = p.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.accentSoft)
                            .border(1.dp, p.accent.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "“${quote.q}” — ${quote.a}",
                            color = p.textMuted,
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HubPill("$dueCards cards due", PillTone.ACCENT)
                        HubPill("${streak}d streak", PillTone.TEAL)
                        HubPill("${appState.unlockedBadges.size} badges", PillTone.AMBER)
                    }
                    Spacer(Modifier.height(8.dp))
                    HubPill(shortLabelForLevel(activeLevel), PillTone.EMERALD) {
                        vm.navigate(AppRoute.SETTINGS, settingsTab = "appearance")
                    }
                }
            }
        }

        // Hero Slider
        item {
            val activeSlide = slides[uiState.heroIdx.coerceIn(0, slides.lastIndex)]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, p.border, RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(activeSlide.imgRes),
                    contentDescription = activeSlide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x140B0B0F),
                                0.5f to Color(0x5A0B0B0F),
                                1.0f to Color(0xEB0B0B0F)
                            )
                        )
                )
                // Dots top right
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    slides.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (idx == uiState.heroIdx) 20.dp else 7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (idx == uiState.heroIdx) p.accent else Color(0x66FFFFFF))
                                .clickable { vm.setHeroIdx(idx) }
                        )
                    }
                }
                // Prev / Next arrows
                IconButton(
                    onClick = { vm.setHeroIdx(uiState.heroIdx - 1) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("hero_prev_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x73000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_slide),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { vm.setHeroIdx(uiState.heroIdx + 1) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("hero_next_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x73000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_slide),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                // Bottom text + Open CTA
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeSlide.kicker.uppercase(),
                            color = p.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = activeSlide.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val sem1 = levelCourses.filter { it.semester == "Semester 1" }
                            val sem2 = levelCourses.filter { it.semester == "Semester 2" }
                            when (uiState.heroIdx) {
                                0 -> vm.navigate(AppRoute.COURSE, courseId = sem1.firstOrNull()?.id ?: uiState.courseId, courseTab = "overview")
                                1 -> vm.navigate(AppRoute.COURSE, courseId = sem1.getOrNull(1)?.id ?: uiState.courseId, courseTab = "overview")
                                2 -> vm.navigate(AppRoute.CARDS, cardsTab = "review")
                                else -> vm.navigate(AppRoute.COURSE, courseId = sem2.firstOrNull()?.id ?: uiState.courseId, courseTab = "overview")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accentStrong,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hero_open_button")
                    ) {
                        Text("Open", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Clinical Case Library shelf
        item {
            SectionHead(title = "Clinical Case Library") {
                SectionLinkButton("+ Add Case", "home_add_case_btn") {
                    vm.setShowNewCaseModal(true)
                }
                SectionLinkButton("See All", "home_all_cases_btn") {
                    vm.navigate(AppRoute.CASES, clearActiveCase = true)
                }
            }
            if (appState.cases.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_cases_home),
                            color = p.textMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { vm.setShowNewCaseModal(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accentStrong,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("home_empty_add_case_btn")
                        ) {
                            Text("+ Add First Clinical Case")
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(appState.cases.take(6), key = { it.id }) { cs ->
                        Surface(
                            modifier = Modifier
                                .width(260.dp)
                                .clickable { vm.openCase(cs.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = p.card,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HubPill(cs.specialty, PillTone.ACCENT)
                                    HubPill(
                                        cs.difficulty,
                                        when (cs.difficulty) {
                                            "Advanced" -> PillTone.ROSE
                                            "Intermediate" -> PillTone.AMBER
                                            else -> PillTone.EMERALD
                                        }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = cs.title,
                                    color = p.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cs.presentation.ifBlank { "Tap to start 8-step interactive case." },
                                    color = p.textMuted,
                                    fontSize = 12.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cs.duration, color = p.textMuted, fontSize = 11.5.sp)
                                    Text(
                                        text = cs.status,
                                        color = if (cs.status == "Completed") p.emerald else p.accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Study Toolbox 2-col grid
        item {
            SectionHead(title = "Study Toolbox") {
                SectionLinkButton("+ Upload", "home_upload_btn") {
                    vm.setShowUploadModal(true)
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                toolbox.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEachIndexed { colIdx, item ->
                            val idx = rowIdx * 2 + colIdx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toolbox_card_$idx")
                                    .clickable {
                                        when (idx) {
                                            0 -> vm.navigate(AppRoute.DRUGS, drugTab = "search")
                                            1 -> {
                                                vm.setHealthTab("explore")
                                                vm.navigate(AppRoute.HEALTH_ED)
                                            }
                                            2 -> vm.navigate(AppRoute.QBANK)
                                            3 -> vm.navigate(AppRoute.NOTES)
                                            4 -> vm.navigate(AppRoute.LIBRARY, libTab = "notes")
                                            5 -> vm.navigate(AppRoute.LIBRARY, libTab = "audio")
                                            6 -> vm.navigate(AppRoute.CARDS, cardsTab = "import")
                                            7 -> vm.navigate(AppRoute.PERFORMANCE)
                                        }
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = p.card,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(item.imgRes),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(8.dp)
                                                .align(Alignment.TopStart)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xBF0B0B0F))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = item.badge,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = item.title,
                                            color = p.text,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.meta,
                                            color = p.textMuted,
                                            fontSize = 11.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Added Vault Files (scoped to selected academic level)
        item {
            SectionHead(title = "Recently Added (${shortLabelForLevel(activeLevel).substringBefore(" ·")})") {
                SectionLinkButton("Library", "home_go_library_btn") {
                    vm.navigate(AppRoute.LIBRARY, libTab = "categories")
                }
            }
        }
        if (levelFiles.isEmpty()) {
            item {
                EmptyStateBox(
                    title = "No files for your year yet",
                    message = stringResource(R.string.empty_files_msg),
                    actionLabel = "+ Upload",
                    onAction = { vm.setShowUploadModal(true) }
                )
            }
        } else {
            items(levelFiles.take(5), key = { it.id }) { file ->
                FileRowCard(
                    file = file,
                    courseName = vm.courseById(file.courseId).name,
                    onOpen = { vm.openFile(file) },
                    onMore = { vm.setFileActionTarget(file) },
                    isOffline = vm.isFileOffline(file),
                    onToggleBookmark = { vm.toggleFileBookmark(file.id) }
                )
            }
        }
    }
}
