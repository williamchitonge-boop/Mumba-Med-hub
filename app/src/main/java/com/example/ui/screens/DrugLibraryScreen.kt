package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import com.example.data.*
import com.example.ui.HubUiState
import com.example.ui.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.HubTheme

@Composable
fun DrugLibraryScreen(
    appState: AppState,
    uiState: HubUiState,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current

    // Sub-detail navigation inside Drug Library
    val activeDrug = uiState.activeDrugId?.let { DrugLibraryData.drugById(it) }
    val activeDisease = uiState.activeDiseaseId?.let { DrugLibraryData.diseaseById(it) }
    val activePrinciple = uiState.activePrincipleId?.let { DrugLibraryData.principleById(it) }

    if (activeDrug != null) {
        BackHandler { vm.closeDrugDetail() }
        DrugProfileView(activeDrug, appState.drugState, vm)
        return
    }
    if (activeDisease != null) {
        BackHandler { vm.closeDrugDetail() }
        DiseaseTopicView(activeDisease, appState.drugState, vm)
        return
    }
    if (activePrinciple != null) {
        BackHandler { vm.closeDrugDetail() }
        PrincipleDetailView(activePrinciple, vm)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
    ) {
        // Academic safety notice
        item {
            HubPanel(borderColor = p.amber.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = p.amber, modifier = Modifier.size(18.dp))
                    Text(
                        text = DrugLibraryData.ACADEMIC_DISCLAIMER,
                        color = p.textMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        when (uiState.drugTab) {
            "search" -> {
                item {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                        OutlinedTextField(
                            value = uiState.drugQuery,
                            onValueChange = { vm.setDrugQuery(it) },
                            placeholder = { Text("Search TB, drug, class, mechanism, abbr...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (uiState.drugQuery.isNotBlank()) {
                                    IconButton(onClick = { vm.setDrugQuery("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("drug_search_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HubDropdownField(
                                label = "Disease Category",
                                selectedText = if (uiState.drugCategoryFilter == "ALL") "All"
                                else DrugLibraryData.categories.find { it.id == uiState.drugCategoryFilter }?.name ?: "All",
                                options = listOf("ALL" to "All Categories") + DrugLibraryData.categories.map { it.id to it.name },
                                onSelect = { vm.setDrugFilters(category = it) },
                                modifier = Modifier.weight(1f)
                            )
                            HubDropdownField(
                                label = "Drug Class",
                                selectedText = if (uiState.drugClassFilter == "ALL") "All" else uiState.drugClassFilter,
                                options = listOf("ALL" to "All Classes") + DrugLibraryData.availableDrugClasses().map { it to it },
                                onSelect = { vm.setDrugFilters(drugClass = it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (uiState.drugQuery.isNotBlank()) {
                                Button(
                                    onClick = { vm.commitDrugSearchHistory(uiState.drugQuery) },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) { Text("Save Search", fontSize = 12.sp) }
                            }
                            if (uiState.drugQuery.isNotBlank() || uiState.drugCategoryFilter != "ALL" || uiState.drugClassFilter != "ALL") {
                                OutlinedButton(
                                    onClick = {
                                        vm.setDrugQuery("")
                                        vm.setDrugFilters(category = "ALL", drugClass = "ALL")
                                    },
                                    border = BorderStroke(1.dp, p.border)
                                ) { Text("Reset Filters", color = p.text, fontSize = 12.sp) }
                            }
                        }
                    }
                }

                // Suggestions & Search history when query is empty
                if (uiState.drugQuery.isBlank() && uiState.drugCategoryFilter == "ALL" && uiState.drugClassFilter == "ALL") {
                    item {
                        SectionHead(title = "Quick Suggestions")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(DrugLibraryData.suggestions) { s ->
                                HubPill(s, PillTone.ACCENT) {
                                    vm.setDrugQuery(s)
                                    vm.commitDrugSearchHistory(s)
                                }
                            }
                        }
                    }
                    if (appState.drugState.searchHistory.isNotEmpty()) {
                        item {
                            SectionHead(title = "Recent Searches") {
                                SectionLinkButton("Clear", "drug_clear_history") { vm.clearDrugSearchHistory() }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(appState.drugState.searchHistory) { h ->
                                    HubPill(h) { vm.setDrugQuery(h) }
                                }
                            }
                        }
                    }
                    if (appState.drugState.recentIds.isNotEmpty()) {
                        item { SectionHead(title = "Recently Viewed") }
                        items(appState.drugState.recentIds.take(6)) { key ->
                            DrugKeyRow(key, appState.drugState, vm)
                        }
                    }
                    if (appState.drugState.bookmarkedIds.isNotEmpty()) {
                        item { SectionHead(title = "Bookmarked") }
                        items(appState.drugState.bookmarkedIds) { key ->
                            DrugKeyRow(key, appState.drugState, vm)
                        }
                    }
                } else {
                    val hits = DrugLibraryData.search(
                        uiState.drugQuery,
                        uiState.drugCategoryFilter,
                        uiState.drugClassFilter
                    )
                    if (hits.isEmpty()) {
                        item {
                            EmptyStateBox(
                                title = "No pharmacology matches found",
                                message = "Try broader terms like Tuberculosis, Isoniazid, ACE inhibitor, Asthma, Warfarin, or Pharmacokinetics.",
                                actionLabel = "Clear Search",
                                onAction = {
                                    vm.setDrugQuery("")
                                    vm.setDrugFilters(category = "ALL", drugClass = "ALL")
                                }
                            )
                        }
                    } else {
                        val diseaseHits = hits.filterIsInstance<DrugSearchHit.DiseaseHit>()
                        val drugHits = hits.filterIsInstance<DrugSearchHit.DrugHit>()
                        val principleHits = hits.filterIsInstance<DrugSearchHit.PrincipleHit>()
                        val guidelineHits = hits.filterIsInstance<DrugSearchHit.GuidelineHit>()

                        if (diseaseHits.isNotEmpty()) {
                            item { SectionHead(title = "Disease Topics (${diseaseHits.size})") }
                            items(diseaseHits, key = { "dt_${it.topic.id}" }) { hit ->
                                val dt = hit.topic
                                val bm = "disease:${dt.id}" in appState.drugState.bookmarkedIds
                                HubPanel(modifier = Modifier.clickable { vm.openDiseaseTopic(dt.id) }) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(dt.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                        HubPill(if (bm) "Saved" else "Topic", PillTone.TEAL)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(dt.overview, color = p.textMuted, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(6.dp))
                                    Text("${dt.drugIds.size} drug profile(s) · ${dt.keyDrugClasses.size} classes", color = p.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (drugHits.isNotEmpty()) {
                            item { SectionHead(title = "Drug Profiles (${drugHits.size})") }
                            items(drugHits, key = { "dr_${it.drug.id}" }) { hit ->
                                val dr = hit.drug
                                val drLocked = vm.cloud.isContentLocked(dr.accessTier)
                                HubPanel(modifier = Modifier.clickable {
                                    if (drLocked) vm.navigate(AppRoute.PRO_ACCESS)
                                    else vm.openDrugProfile(dr.id)
                                }) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(dr.genericName, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                if (dr.id.startsWith("cloud_") || dr.reviewStatus.contains("Admin published", ignoreCase = true)) {
                                                    HubPill("Cloud", PillTone.TEAL)
                                                }
                                                if (dr.accessTier == "premium") {
                                                    HubPill("PRO", PillTone.AMBER)
                                                }
                                            }
                                            Text(dr.pharmacologicalClass, color = p.accent, fontSize = 12.sp)
                                        }
                                        Icon(
                                            if (drLocked) Icons.Default.Lock else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = if (drLocked) "Locked Pro Drug" else null,
                                            tint = if (drLocked) p.amber else p.textMuted
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (drLocked) "MEDHUB Pro drug profile — tap to unlock." else dr.mechanismOfAction,
                                        color = p.textMuted,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (principleHits.isNotEmpty()) {
                            item { SectionHead(title = "Pharmacological Principles (${principleHits.size})") }
                            items(principleHits, key = { "pr_${it.principle.id}" }) { hit ->
                                val pr = hit.principle
                                HubPanel(modifier = Modifier.clickable { vm.openPharmPrinciple(pr.id) }) {
                                    Text(pr.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                    Text(pr.summary, color = p.textMuted, fontSize = 12.5.sp)
                                }
                            }
                        }
                        if (guidelineHits.isNotEmpty()) {
                            item { SectionHead(title = "Guideline References (${guidelineHits.size})") }
                            items(guidelineHits, key = { "gl_${it.guideline.id}" }) { hit ->
                                GuidelineCard(hit.guideline) { url ->
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (_: Exception) { }
                                }
                            }
                        }
                    }
                }
            }

            "diseases" -> {
                item { SectionHead(title = "Disease-Based Organisation") }
                items(DrugLibraryData.categories, key = { it.id }) { cat ->
                    val topics = DrugLibraryData.diseaseTopics.filter { it.categoryId == cat.id }
                    HubPanel {
                        Text(cat.name, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        Text(cat.description, color = p.textMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        topics.forEach { dt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.bgElev)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .clickable { vm.openDiseaseTopic(dt.id) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dt.title, color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                    Text("${dt.drugIds.size} drug(s) · ${dt.abbreviations.joinToString(", ")}", color = p.textMuted, fontSize = 11.sp)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = p.accent)
                            }
                        }
                    }
                }
            }

            "principles" -> {
                item { SectionHead(title = "Foundational Pharmacology (${DrugLibraryData.principles.size})") }
                items(DrugLibraryData.principles, key = { it.id }) { pr ->
                    HubPanel(modifier = Modifier.clickable { vm.openPharmPrinciple(pr.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pr.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Text(pr.summary, color = p.textMuted, fontSize = 12.5.sp)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = p.accent)
                        }
                    }
                }
            }

            "guidelines" -> {
                item { SectionHead(title = "Guideline & Reference Documents") }
                items(DrugLibraryData.guidelines, key = { it.id }) { gl ->
                    GuidelineCard(gl) { url ->
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (_: Exception) { }
                    }
                }
            }

            else -> { // saved
                val bm = appState.drugState.bookmarkedIds
                if (bm.isEmpty()) {
                    item {
                        EmptyStateBox(
                            title = "No bookmarked topics yet",
                            message = "Open any drug profile or disease topic and tap the star icon to save it here for quick offline revision."
                        )
                    }
                } else {
                    items(bm) { key -> DrugKeyRow(key, appState.drugState, vm) }
                }
            }
        }
    }
}

@Composable
private fun DrugKeyRow(key: String, drugState: DrugState, vm: MainViewModel) {
    val p = HubTheme.palette
    val isDrug = key.startsWith("drug:")
    val id = key.substringAfter(':')
    val title = if (isDrug) DrugLibraryData.drugById(id)?.genericName else DrugLibraryData.diseaseById(id)?.title
    val sub = if (isDrug) DrugLibraryData.drugById(id)?.pharmacologicalClass else "Disease pharmacology topic"
    if (title == null) return
    val isBm = key in drugState.bookmarkedIds
    HubPanel(modifier = Modifier.clickable {
        if (isDrug) vm.openDrugProfile(id) else vm.openDiseaseTopic(id)
    }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(sub ?: "", color = p.textMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            HubPill(if (isBm) "Saved" else if (isDrug) "Drug" else "Topic", if (isDrug) PillTone.ACCENT else PillTone.TEAL)
        }
    }
}

@Composable
private fun DiseaseTopicView(topic: DiseaseTopic, drugState: DrugState, vm: MainViewModel) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val bmKey = "disease:${topic.id}"
    val isBookmarked = bmKey in drugState.bookmarkedIds

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { vm.closeDrugDetail() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = p.text)
                    Text("Back", color = p.text)
                }
                IconButton(onClick = { vm.toggleDrugBookmark(bmKey) }) {
                    Icon(
                        if (isBookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) p.accent else p.textMuted
                    )
                }
            }
            HubPanel(borderColor = p.teal.copy(alpha = 0.45f)) {
                HubPill("Disease Pharmacology Topic", PillTone.TEAL)
                Spacer(Modifier.height(6.dp))
                Text(topic.title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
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
            HubPanel(borderColor = p.amber.copy(alpha = 0.35f)) {
                Text(DrugLibraryData.ACADEMIC_DISCLAIMER, color = p.amber, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
            HubPanel {
                Text("Pharmacological Rationale", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(6.dp))
                Text(topic.pharmacologyRationale, color = p.text, fontSize = 13.5.sp, lineHeight = 19.sp)
            }
            if (topic.comparisonSummary.isNotBlank()) {
                HubPanel(borderColor = p.teal.copy(alpha = 0.35f)) {
                    Text("Key Class Comparisons", color = p.teal, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(topic.comparisonSummary, color = p.text, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            HubPanel {
                Text("Relevant Drug Classes", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(6.dp))
                topic.keyDrugClasses.forEach { cls ->
                    Text("• $cls", color = p.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            SectionHead(title = "Individual Drug Profiles")
            val attachedDrugs = (
                topic.drugIds.mapNotNull { DrugLibraryData.drugById(it) } +
                    DrugLibraryData.allDrugs.filter { topic.id in it.relatedDiseaseIds }
                ).distinctBy { it.id }
            attachedDrugs.forEach { dr ->
                val drLocked = vm.cloud.isContentLocked(dr.accessTier)
                HubPanel(modifier = Modifier.clickable {
                    if (drLocked) vm.navigate(AppRoute.PRO_ACCESS)
                    else vm.openDrugProfile(dr.id)
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dr.genericName, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                if (dr.id.startsWith("cloud_")) HubPill("Cloud", PillTone.TEAL)
                                if (dr.accessTier == "premium") HubPill("PRO", PillTone.AMBER)
                            }
                            Text(dr.pharmacologicalClass, color = p.accent, fontSize = 12.sp)
                        }
                        Icon(
                            if (drLocked) Icons.Default.Lock else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (drLocked) "Locked Pro Drug" else null,
                            tint = if (drLocked) p.amber else p.accent
                        )
                    }
                }
            }
            HubPanel {
                Text("Important Adverse-Effect Concepts", color = p.rose, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(6.dp))
                topic.adverseEffectConcepts.forEach { Text("• $it", color = p.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                Spacer(Modifier.height(10.dp))
                Text("Precautions & Monitoring Concepts", color = p.amber, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(6.dp))
                topic.precautionConcepts.forEach { Text("• $it", color = p.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
            }
            if (topic.principleIds.isNotEmpty()) {
                HubPanel {
                    Text("Linked Pharmacological Principles", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(topic.principleIds.mapNotNull { DrugLibraryData.principleById(it) }) { pr ->
                            HubPill(pr.title, PillTone.ACCENT) { vm.openPharmPrinciple(pr.id) }
                        }
                    }
                }
            }
            val guides = topic.guidelineIds.mapNotNull { DrugLibraryData.guidelineById(it) }
            if (guides.isNotEmpty()) {
                SectionHead(title = "Authoritative Guideline References")
                guides.forEach { gl ->
                    GuidelineCard(gl) { url ->
                        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { }
                    }
                }
            }
            if (topic.references.isNotEmpty()) {
                HubPanel {
                    Text("Educational References", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    topic.references.forEach { ref ->
                        Text("• $ref", color = p.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DrugProfileView(drug: DrugProfile, drugState: DrugState, vm: MainViewModel) {
    val p = HubTheme.palette
    val bmKey = "drug:${drug.id}"
    val isBookmarked = bmKey in drugState.bookmarkedIds

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { vm.closeDrugDetail() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = p.text)
                    Text("Back", color = p.text)
                }
                IconButton(onClick = { vm.toggleDrugBookmark(bmKey) }) {
                    Icon(
                        if (isBookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) p.accent else p.textMuted
                    )
                }
            }
            HubPanel(borderColor = p.accent.copy(alpha = 0.45f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HubPill("Drug Profile · Academic Only", PillTone.ACCENT)
                    if (drug.id.startsWith("cloud_") || drug.reviewStatus.contains("Admin published", ignoreCase = true)) {
                        HubPill("Cloud", PillTone.TEAL)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(drug.genericName, color = p.text, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                Text(drug.pharmacologicalClass, color = p.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                if (drug.subclass.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text("Subclass: ${drug.subclass}", color = p.teal, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(4.dp))
                Text(drug.classification, color = p.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text("${drug.reviewStatus} · Review date: ${drug.lastReviewDate}", color = p.amber, fontSize = 11.sp)
                Text(drug.jurisdictionNote, color = p.textMuted, fontSize = 11.sp)
            }

            if (drug.mechanismSteps.isNotEmpty()) {
                HubPanel {
                    Text("Mechanism Pathway Diagram", color = p.teal, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Spacer(Modifier.height(10.dp))
                    drug.mechanismSteps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.accent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = p.bgElev,
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(step.title, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(step.detail, color = p.textMuted, fontSize = 12.sp)
                                }
                            }
                        }
                        if (idx < drug.mechanismSteps.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 5.dp)
                                    .width(2.dp)
                                    .height(12.dp)
                                    .background(p.accent.copy(alpha = 0.6f))
                            )
                        }
                    }
                }
            }

            ProfileSection("Mechanism of Action", drug.mechanismOfAction, p.accent)
            if (drug.molecularTargets.isNotBlank()) {
                ProfileSection("Molecular Targets", drug.molecularTargets, p.teal)
            }
            if (drug.pharmacologicalComparisons.isNotBlank()) {
                ProfileSection("Pharmacological Comparisons", drug.pharmacologicalComparisons, p.accent)
            }
            ProfileSection("Pharmacodynamics", drug.pharmacodynamics, p.teal)
            ProfileSection("Pharmacokinetics (ADME)", drug.pharmacokinetics, p.teal)
            ProfileSection("Educational Indications", drug.educationalIndications, p.emerald)
            ProfileSection("Important Adverse-Effect Concepts", drug.adverseEffectConcepts, p.rose)
            ProfileSection("Contraindications & Precautions", drug.contraindicationsPrecautions, p.amber)
            ProfileSection("Drug Interaction Concepts", drug.drugInteractionConcepts, p.amber)
            ProfileSection("Monitoring Principles", drug.monitoringPrinciples, p.accent)

            HubPanel {
                Text("Key Terminology", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(drug.terminology) { t -> HubPill(t, PillTone.ACCENT) }
                }
                Spacer(Modifier.height(10.dp))
                Text("Related Drug Classes", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(drug.relatedClasses) { c -> HubPill(c) }
                }
                if (drug.relatedDiseaseIds.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Related Diseases / Topics", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(drug.relatedDiseaseIds.mapNotNull { DrugLibraryData.diseaseById(it) }) { dt ->
                            HubPill(dt.title, PillTone.TEAL) { vm.openDiseaseTopic(dt.id) }
                        }
                    }
                }
                if (drug.relatedPrincipleIds.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Linked Principles", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(drug.relatedPrincipleIds.mapNotNull { DrugLibraryData.principleById(it) }) { pr ->
                            HubPill(pr.title, PillTone.ACCENT) { vm.openPharmPrinciple(pr.id) }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("References", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                drug.references.forEach { ref ->
                    Text("• $ref", color = p.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            HubPanel(borderColor = p.amber.copy(alpha = 0.35f)) {
                Text(DrugLibraryData.ACADEMIC_DISCLAIMER, color = p.amber, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun ProfileSection(title: String, body: String, accentColor: Color) {
    val p = HubTheme.palette
    HubPanel {
        Text(title, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(5.dp))
        Text(body, color = p.text, fontSize = 13.5.sp, lineHeight = 19.5.sp)
    }
}

@Composable
private fun PrincipleDetailView(principle: PharmPrinciple, vm: MainViewModel) {
    val p = HubTheme.palette
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            TextButton(
                onClick = { vm.closeDrugDetail() },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = p.text)
                Text("Back", color = p.text)
            }
            HubPanel(borderColor = p.accent.copy(alpha = 0.45f)) {
                HubPill("Pharmacological Principle", PillTone.ACCENT)
                Spacer(Modifier.height(6.dp))
                Text(principle.title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text(principle.summary, color = p.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(principle.explanation, color = p.text, fontSize = 13.5.sp, lineHeight = 20.sp)
            }
            HubPanel {
                Text("Key Takeaways", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(6.dp))
                principle.keyTakeaways.forEach { k ->
                    Text("• $k", color = p.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            if (principle.relatedDrugIds.isNotEmpty()) {
                HubPanel {
                    Text("Linked Drug Examples", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(principle.relatedDrugIds.mapNotNull { DrugLibraryData.drugById(it) }) { dr ->
                            HubPill(dr.genericName, PillTone.ACCENT) { vm.openDrugProfile(dr.id) }
                        }
                    }
                }
            }
            if (principle.relatedDiseaseIds.isNotEmpty()) {
                HubPanel {
                    Text("Linked Disease Topics", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(principle.relatedDiseaseIds.mapNotNull { DrugLibraryData.diseaseById(it) }) { dt ->
                            HubPill(dt.title, PillTone.TEAL) { vm.openDiseaseTopic(dt.id) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidelineCard(gl: GuidelineRef, onOpenUrl: (String) -> Unit) {
    val p = HubTheme.palette
    HubPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(gl.title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Spacer(Modifier.height(2.dp))
                Text("${gl.organisation} · ${gl.jurisdiction}", color = p.accent, fontSize = 12.sp)
            }
            HubPill(gl.reviewStatus, PillTone.AMBER)
        }
        Spacer(Modifier.height(6.dp))
        Text("Edition: ${gl.publicationDate} · Review: ${gl.lastReviewDate}", color = p.textMuted, fontSize = 11.5.sp)
        Spacer(Modifier.height(4.dp))
        Text(gl.note, color = p.textMuted, fontSize = 12.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onOpenUrl(gl.sourceUrl) },
            border = BorderStroke(1.dp, p.accent.copy(alpha = 0.5f))
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = p.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open Official Source", color = p.accent, fontSize = 12.sp)
        }
    }
}
