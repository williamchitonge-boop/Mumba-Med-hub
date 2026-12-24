package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTaskState
import com.example.ai.AiUiState
import com.example.cloud.CloudUiState
import com.example.data.CASE_CATEGORIES
import com.example.data.ClinicalCase
import com.example.data.LEVEL_YEAR_2
import com.example.data.LEVEL_YEAR_3
import com.example.ui.MainViewModel
import com.example.ui.components.HubDropdownField
import com.example.ui.components.HubPanel
import com.example.ui.theme.HubTheme

@Composable
fun AdminCasesTab(
    cloudState: CloudUiState,
    aiState: AiUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    var title by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("Respiratory") }
    var difficulty by remember { mutableStateOf("Intermediate") }
    var academicLevel by remember { mutableStateOf("all") }
    var duration by remember { mutableStateOf("15 min") }
    var accessTier by remember { mutableStateOf("free") }
    var presentation by remember { mutableStateOf("") }
    var history by remember { mutableStateOf("") }
    var exam by remember { mutableStateOf("") }
    var investigations by remember { mutableStateOf("") }
    var reasoning by remember { mutableStateOf("") }
    var differential by remember { mutableStateOf("") }
    var pathophysiology by remember { mutableStateOf("") }
    var explanation by remember { mutableStateOf("") }
    var aiTopic by remember { mutableStateOf("") }

    // Pre-fill form whenever admin AI case draft completes
    LaunchedEffect(aiState.adminCaseDraftState) {
        val st = aiState.adminCaseDraftState
        if (st is AiTaskState.Success) {
            val d = st.data
            title = d.title
            specialty = d.specialty
            difficulty = d.difficulty
            duration = d.duration
            presentation = d.presentation
            history = d.history
            exam = d.exam
            investigations = d.investigations
            reasoning = d.reasoning
            differential = d.differential
            pathophysiology = d.pathophysiology
            explanation = d.explanation
            vm.ai.clearAdminCaseDraft()
        }
    }

    fun clearAll() {
        title = ""; presentation = ""; history = ""; exam = ""
        investigations = ""; reasoning = ""; differential = ""
        pathophysiology = ""; explanation = ""; aiTopic = ""; accessTier = "free"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Optional Mumba AI Draft helper
        HubPanel(borderColor = p.accent.copy(alpha = 0.4f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                Text("Quick Pre-fill with Mumba AI (Optional)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = aiTopic,
                    onValueChange = { aiTopic = it },
                    label = { Text("Case topic (e.g. Pulmonary TB)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        vm.ai.draftClinicalCaseForAdmin(
                            academicLevel = if (academicLevel == "all") LEVEL_YEAR_3 else academicLevel,
                            focusTopic = aiTopic,
                            specialtyHint = specialty,
                            difficulty = difficulty
                        )
                    },
                    enabled = aiState.adminCaseDraftState !is AiTaskState.Loading,
                    modifier = Modifier.height(52.dp)
                ) {
                    if (aiState.adminCaseDraftState is AiTaskState.Loading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("Draft")
                    }
                }
            }
            if (aiState.adminCaseDraftState is AiTaskState.Error) {
                Spacer(Modifier.height(4.dp))
                Text((aiState.adminCaseDraftState as AiTaskState.Error).message, color = p.rose, fontSize = 12.sp)
            }
        }

        // Guided 8-Step Publisher Form
        HubPanel {
            Text("Publish Cloud Clinical Case", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Case Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_case_title_input")
                )

                Text("Target Year", color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(LEVEL_YEAR_2 to "2nd Year", LEVEL_YEAR_3 to "3rd Year", "all" to "Both Years").forEach { (lvl, lbl) ->
                        val active = academicLevel == lvl
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { academicLevel = lvl },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) p.accentSoft else p.bgElev,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(lbl, color = if (active) p.accent else p.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                AccessTierToggleRow(accessTier = accessTier, onSelect = { accessTier = it })

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubDropdownField(
                        label = "Specialty",
                        selectedText = specialty,
                        options = CASE_CATEGORIES.map { it to it },
                        onSelect = { specialty = it },
                        modifier = Modifier.weight(1f)
                    )
                    HubDropdownField(
                        label = "Difficulty",
                        selectedText = difficulty,
                        options = listOf("Beginner" to "Beginner", "Intermediate" to "Intermediate", "Advanced" to "Advanced"),
                        onSelect = { difficulty = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Estimated Duration (e.g. 15 min)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = presentation, onValueChange = { presentation = it }, label = { Text("Step 1 · Presentation *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = history, onValueChange = { history = it }, label = { Text("Step 2 · History") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = exam, onValueChange = { exam = it }, label = { Text("Step 3 · Physical Exam & Vitals") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = investigations, onValueChange = { investigations = it }, label = { Text("Step 4 · Investigations") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reasoning, onValueChange = { reasoning = it }, label = { Text("Step 5 · Clinical Reasoning Q&A") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = differential, onValueChange = { differential = it }, label = { Text("Step 6 · Differential Diagnoses") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pathophysiology, onValueChange = { pathophysiology = it }, label = { Text("Step 7 · Pathophysiology & Pharmacology") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Step 8 · Final Diagnosis & Teaching Points") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        val item = ClinicalCase(
                            id = "",
                            title = title.trim(),
                            specialty = specialty,
                            difficulty = difficulty,
                            duration = duration.ifBlank { "15 min" },
                            presentation = presentation.trim(),
                            history = history.trim(),
                            exam = exam.trim(),
                            investigations = investigations.trim(),
                            reasoning = reasoning.trim(),
                            differential = differential.trim(),
                            pathophysiology = pathophysiology.trim(),
                            explanation = explanation.trim(),
                            accessTier = accessTier,
                            academicLevel = academicLevel,
                            isCloud = true
                        )
                        vm.cloud.adminPublishOfficialCase(item) { clearAll() }
                    },
                    enabled = !cloudState.busy && title.isNotBlank() && presentation.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("publish_cloud_case_btn")
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Publish Case to Clinical Library")
                }
            }
        }

        // Published Cases list
        HubPanel {
            Text("Published Cloud Cases (${cloudState.officialCases.size})", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            Spacer(Modifier.height(8.dp))
            if (cloudState.officialCases.isEmpty()) {
                Text("No cloud cases published yet.", color = p.textMuted, fontSize = 12.sp)
            } else {
                cloudState.officialCases.forEach { c ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = p.bgElev,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "${c.specialty} · ${c.difficulty} · ${when (c.academicLevel) { LEVEL_YEAR_2 -> "2nd Yr"; LEVEL_YEAR_3 -> "3rd Yr"; else -> "Both" }} · ${if (c.accessTier == "premium") "PRO" else "FREE"}",
                                    color = if (c.accessTier == "premium") p.amber else p.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = { vm.cloud.adminDeleteOfficialCase(c) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete case", tint = p.rose)
                            }
                        }
                    }
                }
            }
        }
    }
}
