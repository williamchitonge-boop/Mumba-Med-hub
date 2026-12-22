package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppState
import com.example.data.DrugLibraryData
import com.example.data.HealthEducationData
import com.example.data.HealthEducationTopic
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun HealthEducationScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val activeTopic = uiState.activeHealthTopicId?.let { HealthEducationData.byId(it) }

    if (activeTopic != null) {
        BackHandler { vm.closeHealthTopic() }
        HealthTopicDetailView(activeTopic, activeTopic.id in appState.bookmarkedHealthIds, vm)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
    ) {
        item {
            HubPanel(borderColor = p.teal.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = p.teal, modifier = Modifier.size(18.dp))
                    Text(
                        text = HealthEducationData.DISCLAIMER,
                        color = p.textMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        if (uiState.healthTab == "saved") {
            val savedTopics = appState.bookmarkedHealthIds.mapNotNull { HealthEducationData.byId(it) }
            if (savedTopics.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "No saved public health topics yet",
                        message = "Open any topic (e.g., Antimicrobial Resistance, Pneumonia & Respiratory Health, or Sanitation & Hygiene) and tap the star icon to save it here."
                    )
                }
            } else {
                item { SectionHead(title = "Saved Topics (${savedTopics.size})") }
                items(savedTopics, key = { "saved_${it.id}" }) { topic ->
                    HealthTopicCard(topic, isSaved = true, onClick = { vm.openHealthTopic(topic.id) })
                }
            }
        } else {
            item {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    OutlinedTextField(
                        value = uiState.healthQuery,
                        onValueChange = { vm.setHealthQuery(it) },
                        placeholder = { Text("Search AMR, pneumonia, cold myth, mosquitoes, WASH...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.healthQuery.isNotBlank()) {
                                IconButton(onClick = { vm.setHealthQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("health_search_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(HealthEducationData.categories) { cat ->
                            val selected = uiState.healthCategoryFilter == cat
                            HubPill(
                                text = if (cat == "ALL") "All Topics" else cat,
                                tone = if (selected) PillTone.TEAL else PillTone.NEUTRAL
                            ) {
                                vm.setHealthCategoryFilter(cat)
                            }
                        }
                    }
                }
            }

            val results = HealthEducationData.search(uiState.healthQuery, uiState.healthCategoryFilter)
            if (results.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "No health education matches found",
                        message = "Try broader terms like AMR, Pneumonia, Mosquitoes, Malaria, Cholera, Vaccines, or Sanitation.",
                        actionLabel = "Reset Filters",
                        onAction = {
                            vm.setHealthQuery("")
                            vm.setHealthCategoryFilter("ALL")
                        }
                    )
                }
            } else {
                item { SectionHead(title = "Health Education & Prevention (${results.size})") }
                items(results, key = { it.id }) { topic ->
                    HealthTopicCard(
                        topic = topic,
                        isSaved = topic.id in appState.bookmarkedHealthIds,
                        onClick = { vm.openHealthTopic(topic.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthTopicCard(
    topic: HealthEducationTopic,
    isSaved: Boolean,
    onClick: () -> Unit
) {
    val p = HubTheme.palette
    HubPanel(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("health_topic_${topic.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HubPill(topic.category, PillTone.TEAL)
            if (isSaved) HubPill("Saved", PillTone.ACCENT)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(topic.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                Text(topic.subtitle, color = p.accent, fontSize = 12.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open topic", tint = p.textMuted)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            topic.overview,
            color = p.textMuted,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (topic.misconceptions.isNotEmpty() || topic.diagramKey.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (topic.diagramKey.isNotBlank()) {
                    Text("Includes diagram", color = p.teal, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                if (topic.misconceptions.isNotEmpty()) {
                    Text("• ${topic.misconceptions.size} myth-busting check(s)", color = p.amber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun HealthTopicDetailView(
    topic: HealthEducationTopic,
    isSaved: Boolean,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { vm.closeHealthTopic() },
                    modifier = Modifier.testTag("health_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = p.text)
                    Text("Back", color = p.text)
                }
                IconButton(
                    onClick = { vm.toggleHealthBookmark(topic.id) },
                    modifier = Modifier.testTag("health_bookmark_button")
                ) {
                    Icon(
                        if (isSaved) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = if (isSaved) "Remove bookmark" else "Save topic",
                        tint = if (isSaved) p.accent else p.textMuted
                    )
                }
            }

            HubPanel(borderColor = p.teal.copy(alpha = 0.5f)) {
                HubPill(topic.category, PillTone.TEAL)
                Spacer(Modifier.height(6.dp))
                Text(topic.title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(topic.subtitle, color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                if (topic.abbreviations.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(topic.abbreviations) { ab -> HubPill(ab, PillTone.ACCENT) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(topic.overview, color = p.text, fontSize = 13.5.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(8.dp))
                HubPill(topic.reviewStatus, PillTone.AMBER)
            }

            if (topic.diagramKey.isNotBlank()) {
                EducationalDiagram(topic.diagramKey)
            }

            if (topic.misconceptions.isNotEmpty()) {
                HubPanel(borderColor = p.amber.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.FactCheck, contentDescription = null, tint = p.amber, modifier = Modifier.size(18.dp))
                        Text("Common Misconceptions & Evidence Check", color = p.amber, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    topic.misconceptions.forEach { (myth, fact) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = p.bgElev,
                            border = BorderStroke(1.dp, p.amber.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Myth: $myth", color = p.rose, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(fact, color = p.text, fontSize = 12.5.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }

            BulletPanel("Causes & Transmission", topic.causesOrTransmission, p.rose)
            BulletPanel("Risk Factors", topic.riskFactors, p.amber)
            BulletPanel("Prevention Strategies", topic.preventionStrategies, p.emerald)

            HubPanel {
                Text("Public Health Importance", color = p.teal, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(6.dp))
                Text(topic.publicHealthImportance, color = p.text, fontSize = 13.5.sp, lineHeight = 19.5.sp)
            }

            BulletPanel("Key Learning Points", topic.keyLearningPoints, p.accent)

            if (topic.relatedDiseaseIds.isNotEmpty() || topic.relatedDrugIds.isNotEmpty()) {
                HubPanel {
                    Text("Cross-Links to Drug Library", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(topic.relatedDiseaseIds.mapNotNull { DrugLibraryData.diseaseById(it) }) { dt ->
                            HubPill(dt.title, PillTone.TEAL) { vm.openDiseaseTopic(dt.id) }
                        }
                        items(topic.relatedDrugIds.mapNotNull { DrugLibraryData.drugById(it) }) { dr ->
                            HubPill(dr.genericName, PillTone.ACCENT) { vm.openDrugProfile(dr.id) }
                        }
                    }
                }
            }

            HubPanel {
                Text("Source Metadata & Review", color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                Spacer(Modifier.height(4.dp))
                Text(topic.sourceMetadata, color = p.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(HealthEducationData.DISCLAIMER, color = p.amber, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
private fun BulletPanel(title: String, items: List<String>, color: androidx.compose.ui.graphics.Color) {
    val p = HubTheme.palette
    HubPanel {
        Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        Spacer(Modifier.height(6.dp))
        items.forEach { line ->
            Text("• $line", color = p.text, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}
