package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiChatMessage
import com.example.ai.AiUiState
import com.example.cloud.AccessManager
import com.example.cloud.CloudAuthPromptCard
import com.example.cloud.CloudUiState
import com.example.data.*
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun AiTutorScreen(
    appState: AppState,
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val isDark = p.isDark
    val context = LocalContext.current
    val activeLevel = appState.selectedAcademicLevel.ifBlank { LEVEL_YEAR_3 }
    val yearCourses = coursesForLevel(appState.courses, activeLevel)
    val levelIds = yearCourses.map { it.id }.toSet()
    val coveredTopics = remember(appState.topics, levelIds) {
        appState.topics.filter { it.courseId in levelIds && it.status != "Pending" }.map { it.title }
    }
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val selectedCourse = remember(aiState.tutorCourseId, yearCourses) {
        yearCourses.find { it.id == aiState.tutorCourseId }
    }

    val statusLabel = remember(cloudState.accessConfig, cloudState.myEntitlement, cloudState.aiCreditsUsedToday, cloudState.user, cloudState.deviceId) {
        AccessManager.statusBadgeLabel(
            config = cloudState.accessConfig,
            entitlement = cloudState.myEntitlement,
            usedToday = cloudState.aiCreditsUsedToday,
            isAdmin = cloudState.user?.adminAccess == true,
            currentDeviceId = cloudState.deviceId
        )
    }

    val remainingCredits = remember(cloudState.accessConfig, cloudState.myEntitlement, cloudState.aiCreditsUsedToday, cloudState.user, cloudState.deviceId) {
        AccessManager.remainingAiCredits(
            config = cloudState.accessConfig,
            entitlement = cloudState.myEntitlement,
            usedToday = cloudState.aiCreditsUsedToday,
            isAdmin = cloudState.user?.adminAccess == true,
            currentDeviceId = cloudState.deviceId
        )
    }

    LaunchedEffect(aiState.tutorMessages.size, aiState.tutorStreamingText.length) {
        val total = aiState.tutorMessages.size + (if (aiState.tutorStreamingText.isNotEmpty()) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val starterPrompts = remember(activeLevel) {
        if (activeLevel == LEVEL_YEAR_2) {
            listOf(
                "Quiz me with 3 short recall questions",
                "Explain a tough physiology loop simply",
                "Give me a memory mnemonic",
                "Connect this anatomy topic to a clinical sign"
            )
        } else {
            listOf(
                "Quiz me on my covered topics",
                "Explain 1st-line TB treatment regimen",
                "Compare ACE inhibitors vs ARBs",
                "Give me a high-yield exam mnemonic"
            )
        }
    }

    // Embedded ambient color gradient background — ONLY on Mumba AI chat screen
    val chatBaseGradient = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A1422),
                    Color(0xFF0B1C26),
                    Color(0xFF101324),
                    Color(0xFF0B111C)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFEAF7F6),
                    Color(0xFFEEF3FD),
                    Color(0xFFF6F0FA),
                    Color(0xFFF4F8FB)
                )
            )
        }
    }
    val glowTeal = if (isDark) Color(0xFF14B8A6).copy(alpha = 0.14f) else Color(0xFF0D9488).copy(alpha = 0.10f)
    val glowIndigo = if (isDark) Color(0xFF6366F1).copy(alpha = 0.15f) else Color(0xFF4F46E5).copy(alpha = 0.08f)
    val glowRose = if (isDark) Color(0xFFF43F5E).copy(alpha = 0.08f) else Color(0xFFE11D48).copy(alpha = 0.06f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(chatBaseGradient)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowTeal, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.22f),
                        radius = size.maxDimension * 0.52f
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.22f),
                    radius = size.maxDimension * 0.52f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowIndigo, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.58f),
                        radius = size.maxDimension * 0.56f
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.58f),
                    radius = size.maxDimension * 0.56f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowRose, Color.Transparent),
                        center = Offset(size.width * 0.28f, size.height * 0.88f),
                        radius = size.maxDimension * 0.40f
                    ),
                    center = Offset(size.width * 0.28f, size.height * 0.88f),
                    radius = size.maxDimension * 0.40f
                )
            }
    ) {
        // Compact safety + live credits strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = p.amber.copy(alpha = if (isDark) 0.14f else 0.11f),
                border = BorderStroke(1.dp, p.amber.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = p.amber, modifier = Modifier.size(14.dp))
                    Text(
                        "Study aid only — verify with faculty notes.",
                        color = p.text,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            val badgeColor = when {
                remainingCredits == null -> if (isDark) Color(0xFF4FD1C5) else Color(0xFF0D9488)
                remainingCredits > 1 -> p.accent
                else -> p.rose
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { vm.navigate(AppRoute.PRO_ACCESS) }
                    .testTag("ai_credits_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = "AI plan status", tint = badgeColor, modifier = Modifier.size(14.dp))
                    Text(statusLabel, color = badgeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (cloudState.user == null) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                CloudAuthPromptCard(
                    title = "Sign in to Use Mumba AI",
                    message = "AI features are protected by App Check and Google Sign-In so your free quota stays reserved for real MEDHUB students.",
                    loading = cloudState.authLoading,
                    error = cloudState.authError,
                    onSignIn = { vm.cloud.signInWithGoogle(context) }
                )
            }
            return
        }

        // Course context selector + Clear button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HubDropdownField(
                label = "Course Context",
                selectedText = selectedCourse?.let { "${it.code} · ${it.name}" } ?: "All ${if (activeLevel == LEVEL_YEAR_2) "2nd Year" else "3rd Year"} Courses",
                options = listOf("ALL" to "All Courses (${shortLabelForLevel(activeLevel)})") + yearCourses.map { it.id to "${it.code} · ${it.name}" },
                onSelect = { vm.ai.setTutorCourse(it) },
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { vm.ai.clearTutorChat() },
                enabled = aiState.tutorMessages.isNotEmpty() || aiState.tutorError != null,
                modifier = Modifier.testTag("ai_tutor_clear_btn")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear tutor chat", tint = if (aiState.tutorMessages.isNotEmpty()) p.rose else p.textMuted)
            }
        }

        // Chat feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (aiState.tutorMessages.isEmpty() && aiState.tutorStreamingText.isEmpty() && !aiState.tutorLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color(0xFF0E1B29).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, (if (isDark) Color(0xFF4FD1C5) else Color(0xFF0D9488)).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF0D9488), Color(0xFF4F46E5))
                                            ),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text("Mumba AI", color = p.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "${shortLabelForLevel(activeLevel)}${if (coveredTopics.isNotEmpty()) " · ${coveredTopics.size} covered topics synced" else ""}",
                                        color = p.textMuted,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Responses render with structured clinical headings, color-coded Side Effects, Mechanisms, and CBU Study Tips — zero raw symbols.",
                                color = p.textMuted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(starterPrompts) { prompt ->
                                    val accentChip = if (isDark) Color(0xFF4FD1C5) else Color(0xFF0D9488)
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                vm.ai.sendTutorMessage(prompt, activeLevel, selectedCourse, coveredTopics)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = accentChip.copy(alpha = if (isDark) 0.14f else 0.09f),
                                        border = BorderStroke(1.dp, accentChip.copy(alpha = 0.42f))
                                    ) {
                                        Text(
                                            prompt,
                                            color = accentChip,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(aiState.tutorMessages, key = { it.id }) { msg ->
                TutorBubble(msg)
            }

            if (aiState.tutorLoading) {
                item(key = "streaming") {
                    if (aiState.tutorStreamingText.isNotBlank()) {
                        TutorBubble(AiChatMessage("streaming", "model", aiState.tutorStreamingText))
                    } else {
                        val accentPulse = if (isDark) Color(0xFF4FD1C5) else Color(0xFF0D9488)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0xFF0F1E2E).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, accentPulse.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = accentPulse, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Text("Mumba AI is formatting your answer...", color = p.textMuted, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            aiState.tutorError?.let { err ->
                item(key = "error") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.rose.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, p.rose.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(err, color = p.rose, fontSize = 12.5.sp, lineHeight = 18.sp)
                            if (err.contains("credits", ignoreCase = true) || err.contains("devices", ignoreCase = true)) {
                                TextButton(
                                    onClick = { vm.navigate(AppRoute.PRO_ACCESS) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Open MEDHUB Pro →", color = p.accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer
        HorizontalDivider(color = if (isDark) Color(0xFF1E3245) else Color(0xFFD5E3EE))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) Color(0xFF0A1420).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.92f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Ask a question or paste a topic...") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_tutor_input")
            )
            val sendReady = draft.isNotBlank() && !aiState.tutorLoading
            IconButton(
                enabled = sendReady,
                onClick = {
                    val toSend = draft
                    draft = ""
                    vm.ai.sendTutorMessage(toSend, activeLevel, selectedCourse, coveredTopics)
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        brush = if (sendReady) {
                            Brush.linearGradient(listOf(Color(0xFF0D9488), Color(0xFF4F46E5)))
                        } else {
                            Brush.linearGradient(listOf(p.card, p.card))
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("ai_tutor_send_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (sendReady) Color.White else p.textMuted
                )
            }
        }
    }
}

@Composable
private fun TutorBubble(msg: AiChatMessage) {
    val p = HubTheme.palette
    val isDark = p.isDark
    val isUser = msg.role == "user"
    val tealAccent = if (isDark) Color(0xFF4FD1C5) else Color(0xFF0D9488)
    val indigoBorder = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.25f) else Color(0xFF0284C7).copy(alpha = 0.18f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(
                        brush = Brush.linearGradient(
                            if (isDark) listOf(Color(0xFF0F766E), Color(0xFF4338CA))
                            else listOf(Color(0xFF0D9488), Color(0xFF4F46E5))
                        ),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
                    )
                    .padding(horizontal = 13.dp, vertical = 10.dp)
            ) {
                Column {
                    Text("You", color = Color.White.copy(alpha = 0.8f), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(msg.text, color = Color.White, fontSize = 13.5.sp, lineHeight = 19.sp)
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
                color = if (isDark) Color(0xFF0E1B2B).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, indigoBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF0D9488), Color(0xFF4F46E5))),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                        Text(
                            "Mumba AI",
                            color = tealAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    AiFormattedMessage(text = msg.text)
                }
            }
        }
    }
}
