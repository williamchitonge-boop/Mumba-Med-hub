package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTaskState
import com.example.ai.AiUiState
import com.example.cloud.AccessManager
import com.example.cloud.CloudAuthPromptCard
import com.example.cloud.CloudUiState
import com.example.data.*
import com.example.ui.MainViewModel
import com.example.ui.components.AiFormattedMessage
import com.example.ui.components.HubDropdownField
import com.example.ui.components.HubPanel
import com.example.ui.theme.HubTheme

@Composable
fun ExamPrepScreen(
    appState: AppState,
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val allCourses = remember(appState.courses, activeLevel) { coursesForLevel(appState.courses, activeLevel) }

    var selectedCourseId by remember { mutableStateOf("ALL") }
    var selectedMode by remember { mutableStateOf("OSCE / Viva") }
    var topicInput by remember { mutableStateOf("") }
    var studentAnswer by remember { mutableStateOf("") }
    var showHints by remember { mutableStateOf(false) }

    val selectedCourseLabel = remember(selectedCourseId, allCourses) {
        if (selectedCourseId == "ALL") "All ${if (activeLevel == LEVEL_YEAR_2) "2nd Year" else "3rd Year"} Courses"
        else allCourses.find { it.id == selectedCourseId }?.let { "${it.code} · ${it.name}" } ?: "All Courses"
    }

    val statusLabel = remember(cloudState.accessConfig, cloudState.myEntitlement, cloudState.aiCreditsUsedToday, cloudState.user, cloudState.deviceId) {
        AccessManager.statusBadgeLabel(
            cloudState.accessConfig, cloudState.myEntitlement, cloudState.aiCreditsUsedToday,
            cloudState.user?.adminAccess == true, cloudState.deviceId
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HubPanel(borderColor = p.accent.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.School, contentDescription = null, tint = p.accent, modifier = Modifier.size(22.dp))
                        Column {
                            Text("Exam Preparation Mode", color = p.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("All courses · OSCE/Viva & Written SAQ Examiner", color = p.textMuted, fontSize = 11.5.sp)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = p.accentSoft,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { vm.navigate(AppRoute.PRO_ACCESS) }
                    ) {
                        Text(
                            statusLabel,
                            color = p.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (cloudState.user == null) {
            item {
                CloudAuthPromptCard(
                    title = "Sign in to Start Exam Preparation Mode",
                    message = "Practice spoken OSCE/Viva stations and written short-answer exams graded by Mumba AI across all your courses.",
                    loading = cloudState.authLoading,
                    error = cloudState.authError,
                    onSignIn = { vm.cloud.signInWithGoogle(context) }
                )
            }
            return@LazyColumn
        }

        // Configuration card
        item {
            HubPanel {
                Text("Mode", color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("OSCE / Viva", "Written SAQ").forEach { mode ->
                        val active = selectedMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    selectedMode = mode
                                    vm.ai.clearExamPrep()
                                    studentAnswer = ""
                                    showHints = false
                                }
                                .testTag("exam_prep_mode_${mode.lowercase().replace(" ", "_")}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) p.accentStrong else p.bgElev,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                Text(mode, color = if (active) Color.White else p.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HubDropdownField(
                    label = "Course",
                    selectedText = selectedCourseLabel,
                    options = listOf("ALL" to "All Courses (${shortLabelForLevel(activeLevel)})") + allCourses.map { it.id to "${it.code} · ${it.name}" },
                    onSelect = { selectedCourseId = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text("Specific Topic (optional, e.g. TB, Heart Failure, Cranial Nerves)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        studentAnswer = ""
                        showHints = false
                        vm.ai.generateExamPrepQuestion(activeLevel, selectedCourseLabel, selectedMode, topicInput)
                    },
                    enabled = aiState.examPrepQuestionState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("exam_prep_generate_btn")
                ) {
                    if (aiState.examPrepQuestionState is AiTaskState.Loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Preparing Question...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate $selectedMode Question")
                    }
                }
            }
        }

        // Question card & answer box
        when (val qs = aiState.examPrepQuestionState) {
            is AiTaskState.Error -> {
                item {
                    HubPanel(borderColor = p.rose.copy(alpha = 0.5f)) {
                        Text(qs.message, color = p.rose, fontSize = 12.5.sp)
                        if (qs.message.contains("credits", ignoreCase = true) || qs.message.contains("devices", ignoreCase = true)) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = { vm.navigate(AppRoute.PRO_ACCESS) }) {
                                Text("Open MEDHUB Pro →", color = p.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            is AiTaskState.Success -> {
                val q = qs.data
                item {
                    HubPanel(borderColor = p.accent.copy(alpha = 0.5f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(q.title, color = p.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(6.dp), color = p.accentSoft) {
                                Text("${q.marks} Marks", color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        if (q.scenario.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = p.bgElev,
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("FICTIONAL SCENARIO", color = p.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    AiFormattedMessage(text = q.scenario, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        AiFormattedMessage(text = q.prompt, fontSize = 13.5.sp, lineHeight = 20.sp)

                        if (q.keyHints.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { showHints = !showHints }) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp), tint = p.amber)
                                Spacer(Modifier.width(6.dp))
                                Text(if (showHints) "Hide Hints" else "Show Examiner Hints", color = p.amber, fontSize = 12.sp)
                            }
                            if (showHints) {
                                q.keyHints.forEach { h ->
                                    Text("• $h", color = p.textMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = studentAnswer,
                            onValueChange = { studentAnswer = it },
                            label = { Text("Write your answer here (bullet points welcome)") },
                            minLines = 4,
                            maxLines = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exam_prep_answer_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                vm.ai.gradeExamPrepAnswer(activeLevel, selectedCourseLabel, selectedMode, q, studentAnswer)
                            },
                            enabled = studentAnswer.isNotBlank() && aiState.examPrepFeedbackState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exam_prep_submit_btn")
                        ) {
                            if (aiState.examPrepFeedbackState is AiTaskState.Loading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Grading with Mumba AI...")
                            } else {
                                Icon(Icons.Default.Grading, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Grade My Answer")
                            }
                        }
                    }
                }
            }
            else -> {}
        }

        // Grading feedback card
        when (val fs = aiState.examPrepFeedbackState) {
            is AiTaskState.Error -> {
                item {
                    HubPanel(borderColor = p.rose.copy(alpha = 0.5f)) {
                        Text(fs.message, color = p.rose, fontSize = 12.5.sp)
                    }
                }
            }
            is AiTaskState.Success -> {
                val fb = fs.data
                val pct = if (fb.maxScore > 0) fb.score.toFloat() / fb.maxScore else 0f
                val tone = when {
                    pct >= 0.75f -> p.accent
                    pct >= 0.5f -> p.amber
                    else -> p.rose
                }
                item {
                    HubPanel(borderColor = tone.copy(alpha = 0.55f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Examiner Feedback", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Surface(shape = RoundedCornerShape(10.dp), color = tone.copy(alpha = 0.16f)) {
                                Text(
                                    "${fb.score}/${fb.maxScore} · ${fb.verdict}",
                                    color = tone,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (fb.strengths.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Strengths", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            fb.strengths.forEach { s ->
                                Text("✓ $s", color = p.text, fontSize = 12.5.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                        if (fb.missedPoints.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Missed / To Improve", color = p.rose, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            fb.missedPoints.forEach { m ->
                                Text("• $m", color = p.text, fontSize = 12.5.sp, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                        if (fb.modelAnswer.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = p.bgElev,
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("MODEL ANSWER", color = p.accent, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Spacer(Modifier.height(4.dp))
                                    AiFormattedMessage(text = fb.modelAnswer, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                        if (fb.studyTip.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = p.amber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, p.amber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Study Tip: ${fb.studyTip}", color = p.text, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}
