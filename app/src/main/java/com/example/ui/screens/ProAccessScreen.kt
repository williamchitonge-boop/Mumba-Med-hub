package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.AccessManager
import com.example.cloud.AccessRequest
import com.example.cloud.CloudAuthPromptCard
import com.example.cloud.CloudUiState
import com.example.data.AppState
import com.example.ui.MainViewModel
import com.example.ui.components.HubPanel
import com.example.ui.theme.HubTheme

@Composable
fun ProAccessScreen(
    appState: AppState,
    cloudState: CloudUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val user = cloudState.user
    val cfg = cloudState.accessConfig
    val ent = cloudState.myEntitlement
    val isAdmin = user?.adminAccess == true
    val promoActive = AccessManager.isPromoCurrentlyActive(cfg)
    val isGlobalFree = AccessManager.isGlobalFreeMode(cfg)
    val personalPro = AccessManager.hasActivePersonalPro(ent)
    val deviceBlocked = AccessManager.isDeviceCapBlocked(ent, cfg, cloudState.deviceId, isAdmin)
    val remCredits = AccessManager.remainingAiCredits(cfg, ent, cloudState.aiCreditsUsedToday, isAdmin, cloudState.deviceId)
    val studentCode = remember(user?.uid) { user?.uid?.let { AccessManager.studentCodeFor(it) } ?: "MH-0000" }

    var selectedDays by remember { mutableIntStateOf(30) }
    var paymentRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (user == null) {
            item {
                CloudAuthPromptCard(
                    title = "Sign in for MEDHUB Pro & Device Sync",
                    message = "Sign in with Google to get your personal approval code (MH-XXXX), track daily Mumba AI credits, and manage your approved devices.",
                    loading = cloudState.authLoading,
                    error = cloudState.authError,
                    onSignIn = { vm.cloud.signInWithGoogle(context) }
                )
            }
            return@LazyColumn
        }

        // Status hero card
        item {
            val heroBrush = when {
                isAdmin || personalPro && !deviceBlocked -> Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF1D4ED8)))
                promoActive -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFD97706)))
                isGlobalFree -> Brush.linearGradient(listOf(Color(0xFF0D9488), Color(0xFF0284C7)))
                else -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF334155)))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (isAdmin || personalPro || isGlobalFree) Icons.Default.WorkspacePremium else Icons.Default.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                when {
                                    isAdmin -> "Admin Access"
                                    promoActive -> cfg.promoLabel.ifBlank { "Free Promo Active" }
                                    isGlobalFree -> "All Features Free"
                                    personalPro && !deviceBlocked -> "MEDHUB Pro Active"
                                    deviceBlocked -> "2-Device Limit Reached"
                                    else -> "Free Plan"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                if (remCredits == null) "Unlimited AI" else "$remCredits/${cfg.dailyFreeAiCredits} AI left",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        when {
                            isAdmin -> "Full access to all premium resources, Exam Prep Mode, Mumba AI, and Admin Centre."
                            promoActive -> "Everything is unlocked free during this promo${if (cfg.promoEndsAtMillis > 0L) " until ${AccessManager.formatDateMillis(cfg.promoEndsAtMillis)}" else ""}."
                            isGlobalFree -> "All courses, Exam Prep Mode, Pro library items, and Mumba AI are currently open free for all students."
                            personalPro && !deviceBlocked -> "Unlocked until ${AccessManager.formatDateMillis(ent?.expiresAtMillis ?: 0L)}."
                            deviceBlocked -> "Your account is active on ${ent?.approvedDeviceIds?.size ?: 2} devices. Remove an old device below to unlock this phone."
                            else -> "Includes ${cfg.dailyFreeAiCredits} free Mumba AI credits daily. Timed Mock Exams & Weak-Spot Plans stay FREE forever."
                        },
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Student Approval ID card
        item {
            HubPanel(borderColor = p.accent.copy(alpha = 0.35f)) {
                Text("Your Approval Code", color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(studentCode, color = p.accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                        Text(user.email.ifBlank { user.displayName }, color = p.textMuted, fontSize = 12.sp)
                        Text("This device: ${cloudState.deviceName}", color = p.textMuted, fontSize = 11.sp)
                    }
                    FilledTonalButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("MEDHUB Code", studentCode))
                            android.widget.Toast.makeText(context, "Copied $studentCode", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_student_code_btn")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Share this code when confirming manual payment so the admin can approve your account right inside the Admin Centre.",
                    color = p.textMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // Approved Devices (max 2)
        item {
            val devices = ent?.approvedDeviceIds.orEmpty()
            val names = ent?.deviceNames.orEmpty()
            HubPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Devices, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                        Text("Registered Devices", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text("${devices.size}/${cfg.maxDevices}", color = if (devices.size >= cfg.maxDevices) p.amber else p.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                if (devices.isEmpty()) {
                    Text("No devices registered yet.", color = p.textMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { vm.cloud.registerCurrentDeviceNow() }) {
                        Text("Register This Device")
                    }
                } else {
                    devices.forEach { dId ->
                        val isCurrent = dId == cloudState.deviceId
                        val dName = names[dId] ?: if (isCurrent) cloudState.deviceName else "Registered Device"
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = p.bgElev,
                            border = BorderStroke(1.dp, if (isCurrent) p.accent.copy(alpha = 0.45f) else p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "$dName${if (isCurrent) " (This phone)" else ""}",
                                        color = p.text,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(dId.take(14), color = p.textMuted, fontSize = 10.5.sp)
                                }
                                TextButton(
                                    onClick = { vm.cloud.removeMyDeviceSlot(dId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Remove", color = p.rose, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (cloudState.deviceId !in devices && devices.size < cfg.maxDevices) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { vm.cloud.registerCurrentDeviceNow() }) {
                            Text("Add This Device")
                        }
                    }
                }
            }
        }

        // Request Pro Access form
        item {
            HubPanel {
                Text("Request MEDHUB Pro Access", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Unlocks unlimited Mumba AI, Exam Prep Mode (OSCE/Viva & Written SAQ), Pro files, decks, drugs, and clinical cases on up to ${cfg.maxDevices} devices.",
                    color = p.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                Text("Duration", color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "1 Month", 90 to "3 Months", 180 to "6 Months").forEach { (days, label) ->
                        val active = selectedDays == days
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { selectedDays = days },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) p.accentSoft else p.bgElev,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(label, color = if (active) p.accent else p.text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = paymentRef,
                    onValueChange = { paymentRef = it },
                    label = { Text("Payment Reference / Sender Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note for Admin (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        vm.cloud.submitProAccessRequest(selectedDays, paymentRef, note) {
                            paymentRef = ""
                            note = ""
                        }
                    },
                    enabled = !cloudState.busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("request_pro_access_btn")
                ) {
                    if (cloudState.busy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Send Pro Access Request")
                }
            }
        }

        // User's request history
        if (cloudState.myAccessRequests.isNotEmpty()) {
            item {
                Text("Your Requests", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            items(cloudState.myAccessRequests, key = { it.id }) { req ->
                StudentRequestCard(req)
            }
        }
    }
}

@Composable
private fun StudentRequestCard(req: AccessRequest) {
    val p = HubTheme.palette
    val statusColor = when (req.status) {
        "approved" -> p.accent
        "rejected" -> p.rose
        else -> p.amber
    }
    HubPanel(borderColor = statusColor.copy(alpha = 0.4f)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${req.requestedDays} Days · ${req.studentCode}", color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.16f)) {
                Text(
                    req.status.replaceFirstChar { it.uppercase() },
                    color = statusColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        if (req.paymentReference.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("Ref: ${req.paymentReference}", color = p.textMuted, fontSize = 12.sp)
        }
        if (req.adminNote.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("Admin: ${req.adminNote}", color = statusColor, fontSize = 12.sp)
        }
    }
}
