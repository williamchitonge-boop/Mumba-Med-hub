package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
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
import com.example.data.DrugLibraryData
import com.example.data.DrugProfile
import com.example.data.PathwayStep
import com.example.ui.components.HubDropdownField
import com.example.ui.components.HubPanel
import com.example.ui.theme.HubTheme

@Composable
fun AccessTierToggleRow(
    accessTier: String,
    onSelect: (String) -> Unit,
    label: String = "Access Tier"
) {
    val p = HubTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = p.textMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("free" to "Free (All Students)", "premium" to "Premium (Pro)").forEach { (tier, title) ->
                val active = accessTier == tier
                val tone = if (tier == "premium") p.amber else p.accent
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onSelect(tier) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) tone.copy(alpha = 0.18f) else p.bgElev,
                    border = BorderStroke(1.dp, if (active) tone else p.border)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(title, color = if (active) tone else p.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminManualDrugForm(
    busy: Boolean,
    onPublish: (DrugProfile, () -> Unit) -> Unit
) {
    val p = HubTheme.palette
    var genericName by remember { mutableStateOf("") }
    var pharmClass by remember { mutableStateOf("") }
    var subclass by remember { mutableStateOf("") }
    var classification by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("ALL") }
    var attachedDiseaseId by remember { mutableStateOf("NONE") }
    var moa by remember { mutableStateOf("") }
    var molecularTargets by remember { mutableStateOf("") }
    var pd by remember { mutableStateOf("") }
    var pk by remember { mutableStateOf("") }
    var indications by remember { mutableStateOf("") }
    var adrs by remember { mutableStateOf("") }
    var contraindications by remember { mutableStateOf("") }
    var interactions by remember { mutableStateOf("") }
    var monitoring by remember { mutableStateOf("") }
    var comparisons by remember { mutableStateOf("") }
    var searchKeywords by remember { mutableStateOf("") }
    var accessTier by remember { mutableStateOf("free") }
    val steps = remember { mutableStateListOf<Pair<String, String>>() }

    val availableDiseases = remember(categoryId) {
        if (categoryId == "ALL") DrugLibraryData.diseaseTopics
        else DrugLibraryData.diseaseTopics.filter { it.categoryId == categoryId }
    }

    val selectedCatLabel = DrugLibraryData.categories.find { it.id == categoryId }?.name ?: "Any Body System"
    val selectedDiseaseLabel = availableDiseases.find { it.id == attachedDiseaseId }?.title ?: "None (Class search only)"

    fun clearForm() {
        genericName = ""; pharmClass = ""; subclass = ""; classification = ""
        moa = ""; molecularTargets = ""; pd = ""; pk = ""; indications = ""
        adrs = ""; contraindications = ""; interactions = ""; monitoring = ""
        comparisons = ""; searchKeywords = ""; steps.clear(); accessTier = "free"
    }

    HubPanel(borderColor = p.accent.copy(alpha = 0.4f)) {
        Text("Guided Manual Drug Entry", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Paste or type textbook facts below. Attach directly to a disease topic (e.g. Cough, TB, Heart Failure) so students see it inside that exact section.",
            color = p.textMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = genericName,
                onValueChange = { genericName = it },
                label = { Text("Generic Drug Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("manual_drug_name_input")
            )
            OutlinedTextField(
                value = pharmClass,
                onValueChange = { pharmClass = it },
                label = { Text("Pharmacological Class * (e.g. Antitussive)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subclass,
                    onValueChange = { subclass = it },
                    label = { Text("Subclass") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = classification,
                    onValueChange = { classification = it },
                    label = { Text("Classification") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            HubDropdownField(
                label = "Body System / Category",
                selectedText = selectedCatLabel,
                options = listOf("ALL" to "Any Body System") + DrugLibraryData.categories.map { it.id to it.name },
                onSelect = {
                    categoryId = it
                    attachedDiseaseId = "NONE"
                },
                modifier = Modifier.fillMaxWidth()
            )

            HubDropdownField(
                label = "Attach to Disease Topic",
                selectedText = selectedDiseaseLabel,
                options = listOf("NONE" to "None (Class search only)") + availableDiseases.map { it.id to it.title },
                onSelect = { attachedDiseaseId = it },
                modifier = Modifier.fillMaxWidth()
            )

            AccessTierToggleRow(accessTier = accessTier, onSelect = { accessTier = it })

            OutlinedTextField(
                value = moa,
                onValueChange = { moa = it },
                label = { Text("Mechanism of Action (MOA) *") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = molecularTargets,
                onValueChange = { molecularTargets = it },
                label = { Text("Molecular Targets / Receptors") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pd,
                onValueChange = { pd = it },
                label = { Text("Pharmacodynamics (Effects)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pk,
                onValueChange = { pk = it },
                label = { Text("Pharmacokinetics (ADME)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = indications,
                onValueChange = { indications = it },
                label = { Text("Educational Indications") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = adrs,
                onValueChange = { adrs = it },
                label = { Text("Adverse Effects (ADRs)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = contraindications,
                onValueChange = { contraindications = it },
                label = { Text("Contraindications & Precautions") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = interactions,
                onValueChange = { interactions = it },
                label = { Text("Key Drug Interactions") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = monitoring,
                onValueChange = { monitoring = it },
                label = { Text("Monitoring Principles") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = comparisons,
                onValueChange = { comparisons = it },
                label = { Text("Class Comparisons (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = searchKeywords,
                onValueChange = { searchKeywords = it },
                label = { Text("Search Keywords (comma-separated, e.g. cough, dry cough)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Dynamic Mechanism Pathway Steps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mechanism Pathway Steps (${steps.size})", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                TextButton(onClick = { steps.add("" to "") }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Step")
                }
            }
            steps.forEachIndexed { idx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = pair.first,
                            onValueChange = { steps[idx] = it to pair.second },
                            label = { Text("Step ${idx + 1} Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = pair.second,
                            onValueChange = { steps[idx] = pair.first to it },
                            label = { Text("Step ${idx + 1} Detail") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(onClick = { steps.removeAt(idx) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove step", tint = p.rose)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val safeId = "cloud_" + genericName.trim().lowercase()
                        .replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
                        .ifBlank { "drug_${System.currentTimeMillis()}" }
                    val diseaseIds = if (attachedDiseaseId != "NONE") listOf(attachedDiseaseId) else emptyList()
                    val profile = DrugProfile(
                        id = safeId,
                        genericName = genericName.trim(),
                        pharmacologicalClass = pharmClass.trim(),
                        classification = classification.trim().ifBlank { pharmClass.trim() },
                        mechanismOfAction = moa.trim(),
                        pharmacodynamics = pd.trim(),
                        pharmacokinetics = pk.trim(),
                        educationalIndications = indications.trim(),
                        adverseEffectConcepts = adrs.trim(),
                        contraindicationsPrecautions = contraindications.trim(),
                        drugInteractionConcepts = interactions.trim(),
                        monitoringPrinciples = monitoring.trim(),
                        terminology = emptyList(),
                        relatedClasses = listOf(pharmClass.trim()).filter { it.isNotEmpty() },
                        relatedDiseaseIds = diseaseIds,
                        relatedPrincipleIds = emptyList(),
                        references = listOf("Admin-curated MEDHUB Drug Library entry"),
                        mechanismSteps = steps.mapNotNull { (t, d) ->
                            if (t.isNotBlank() || d.isNotBlank()) PathwayStep(t.trim(), d.trim()) else null
                        },
                        searchTerms = searchKeywords.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        subject = "Therapeutics",
                        subclass = subclass.trim(),
                        molecularTargets = molecularTargets.trim(),
                        pharmacologicalComparisons = comparisons.trim(),
                        reviewStatus = "Manually curated · Admin published",
                        lastReviewDate = "Cloud Library",
                        accessTier = accessTier
                    )
                    onPublish(profile) { clearForm() }
                },
                enabled = !busy && genericName.isNotBlank() && pharmClass.isNotBlank() && moa.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("publish_manual_drug_btn")
            ) {
                Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Publish Drug to Cloud Library")
            }
        }
    }
}
