package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.AccessConfig
import com.example.cloud.AccessManager
import com.example.cloud.CloudUiState
import com.example.ui.MainViewModel
import com.example.ui.components.HubPanel
import com.example.ui.theme.HubTheme

@Composable
fun AdminPlansTab(
    cloudState: CloudUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val cfg = cloudState.accessConfig
    var promoLabel by remember(cfg.promoLabel) { mutableStateOf(cfg.promoLabel) }
    var dailyCredits by remember(cfg.dailyFreeAiCredits) { mutableIntStateOf(cfg.dailyFreeAiCredits) }

    val pendingRequests = cloudState.adminAccessRequests.filter { it.status == "pending" }
    val pastRequests = cloudState.adminAccessRequests.filter { it.status != "pending" }.take(15)
    val promoActive = AccessManager.isPromoCurrentlyActive(cfg)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Creative Control Switchboard
        HubPanel(borderColor = p.accent.copy(alpha = 0.45f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                Text("Global Access Control", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Switch between All Free and Monetized anytime — or launch a timed free promotion.",
                color = p.textMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("free" to "All Free", "monetized" to "Monetized").forEach { (mode, label) ->
                    val selected = cfg.accessMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable {
                                vm.cloud.adminSaveAccessConfig(
                                    cfg.copy(accessMode = mode),
                                    if (mode == "free") "App switched to All Free mode!" else "App switched to Monetized mode"
                                )
                            }
                            .testTag("admin_mode_$mode"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) p.accentStrong else p.bgElev,
                        border = BorderStroke(1.dp, if (selected) p.accent else p.border)
                    ) {
                        Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = if (selected) Color.White else p.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = p.border)
            Spacer(Modifier.height(10.dp))

            // Daily Free AI Credits stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Free AI Credits", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Applies in Monetized mode (non-Pro)", color = p.textMuted, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { if (dailyCredits > 1) dailyCredits-- },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease credits", tint = p.text)
                    }
                    Text("$dailyCredits", color = p.accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    IconButton(
                        onClick = { if (dailyCredits < 100) dailyCredits++ },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase credits", tint = p.text)
                    }
                }
            }
            if (dailyCredits != cfg.dailyFreeAiCredits) {
                Button(
                    onClick = {
                        vm.cloud.adminSaveAccessConfig(cfg.copy(dailyFreeAiCredits = dailyCredits), "Daily free AI credits set to $dailyCredits")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Daily Credit Limit ($dailyCredits/day)")
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = p.border)
            Spacer(Modifier.height(10.dp))

            // Promo Window Override
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Free Promo Window", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                if (promoActive) {
                    Surface(shape = RoundedCornerShape(6.dp), color = p.amber.copy(alpha = 0.2f)) {
                        Text(
                            "LIVE · ${AccessManager.formatDateMillis(cfg.promoEndsAtMillis)}",
                            color = p.amber,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = promoLabel,
                onValueChange = { promoLabel = it },
                label = { Text("Promo Banner Label (e.g. Exam Month Free)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(7 to "+7d", 14 to "+14d", 30 to "+30d").forEach { (days, label) ->
                    FilledTonalButton(
                        onClick = {
                            val endsAt = System.currentTimeMillis() + days * 86_400_000L
                            vm.cloud.adminSaveAccessConfig(
                                cfg.copy(
                                    promoActive = true,
                                    promoEndsAtMillis = endsAt,
                                    promoLabel = promoLabel.ifBlank { "$days-Day Free Promo" }
                                ),
                                "Free promo launched for $days days!"
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = {
                        vm.cloud.adminSaveAccessConfig(
                            cfg.copy(promoActive = false, promoEndsAtMillis = 0L),
                            "Promo window ended"
                        )
                    },
                    enabled = cfg.promoActive
                ) {
                    Text("End", fontSize = 12.sp)
                }
            }
        }

        // Pending manual approval queue
        HubPanel(borderColor = if (pendingRequests.isNotEmpty()) p.amber.copy(alpha = 0.5f) else p.border) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pending Pro Requests", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Surface(shape = RoundedCornerShape(8.dp), color = p.amber.copy(alpha = 0.16f)) {
                    Text("${pendingRequests.size}", color = p.amber, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            if (pendingRequests.isEmpty()) {
                Text("No pending approval requests right now.", color = p.textMuted, fontSize = 12.sp)
            } else {
                pendingRequests.forEach { req ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = p.bgElev,
                        border = BorderStroke(1.dp, p.amber.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(req.studentCode, color = p.accent, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                Text("${req.requestedDays}d request", color = p.amber, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                            Text("${req.displayName} · ${req.email}", color = p.text, fontSize = 12.sp)
                            if (req.deviceName.isNotBlank()) Text("Device: ${req.deviceName}", color = p.textMuted, fontSize = 11.sp)
                            if (req.paymentReference.isNotBlank()) Text("Ref: ${req.paymentReference}", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                            if (req.note.isNotBlank()) Text("Note: ${req.note}", color = p.textMuted, fontSize = 11.5.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { vm.cloud.adminApproveAccessRequest(req, 30) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve 30d", fontSize = 11.5.sp)
                                }
                                FilledTonalButton(
                                    onClick = { vm.cloud.adminApproveAccessRequest(req, 90) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("90d", fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { vm.cloud.adminRejectAccessRequest(req) }
                                ) {
                                    Text("Reject", color = p.rose, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Registered Users & Pro Management
        HubPanel {
            Text("Students & Pro Accounts (${cloudState.adminEntitlements.size})", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            Spacer(Modifier.height(8.dp))
            if (cloudState.adminEntitlements.isEmpty()) {
                Text("No registered student accounts yet.", color = p.textMuted, fontSize = 12.sp)
            } else {
                cloudState.adminEntitlements.forEach { ent ->
                    val active = AccessManager.hasActivePersonalPro(ent)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = p.bgElev,
                        border = BorderStroke(1.dp, if (active) p.accent.copy(alpha = 0.45f) else p.border)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ent.studentCode.ifBlank { "MH-USER" }, color = p.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = (if (active) p.accent else p.textMuted).copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        if (active) "Pro · ${AccessManager.formatDateMillis(ent.expiresAtMillis)}" else "Free",
                                        color = if (active) p.accent else p.textMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("${ent.displayName.ifBlank { "Student" }} · ${ent.email}", color = p.text, fontSize = 12.sp)
                            Text("Devices: ${ent.approvedDeviceIds.size}/${cfg.maxDevices}", color = p.textMuted, fontSize = 11.sp)
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = { vm.cloud.adminExtendPro(ent, 30) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+30d Pro", fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { vm.cloud.adminResetUserDevices(ent) }
                                ) {
                                    Text("Reset Dev", fontSize = 11.sp)
                                }
                                if (active) {
                                    OutlinedButton(onClick = { vm.cloud.adminRevokePro(ent) }) {
                                        Text("Revoke", color = p.rose, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pastRequests.isNotEmpty()) {
            HubPanel {
                Text("Recent Reviewed Requests", color = p.textMuted, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Spacer(Modifier.height(6.dp))
                pastRequests.forEach { req ->
                    Text(
                        "${req.studentCode} · ${req.status.uppercase()} (${req.requestedDays}d) ${if (req.paymentReference.isNotBlank()) "· ${req.paymentReference}" else ""}",
                        color = p.textMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}
