package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HubTheme

/**
 * Clean native Compose educational diagrams for pharmacology & public health topics.
 * Supported keys:
 *  - cardac_ap / cardiac_ap (Vaughan Williams ventricular action potential)
 *  - ans_receptors (Sympathetic vs Parasympathetic receptor map)
 *  - respiratory_targets (Bronchodilator & anti-inflammatory airway targets)
 *  - antibiotic_targets (Bacterial cell targets)
 *  - gi_acid (Parietal cell H+/K+-ATPase acid secretion pathways)
 *  - amr_mechanisms (4 major bacterial AMR mechanisms)
 *  - mosquito_lifecycle (Egg -> Larva -> Pupa -> Adult cycle)
 *  - waterborne_barrier (F-diagram faecal-oral barrier concept)
 *  - respiratory_spread (Droplet transmission vs pathogen vs cold myth)
 */
@Composable
fun EducationalDiagram(diagramKey: String, modifier: Modifier = Modifier) {
    if (diagramKey.isBlank()) return
    when (diagramKey) {
        "cardiac_ap" -> CardiacApDiagram(modifier)
        "ans_receptors" -> AnsReceptorsDiagram(modifier)
        "respiratory_targets" -> RespiratoryTargetsDiagram(modifier)
        "antibiotic_targets" -> AntibioticTargetsDiagram(modifier)
        "gi_acid" -> GiAcidDiagram(modifier)
        "amr_mechanisms" -> AmrMechanismsDiagram(modifier)
        "mosquito_lifecycle" -> MosquitoLifecycleDiagram(modifier)
        "waterborne_barrier" -> WaterborneBarrierDiagram(modifier)
        "respiratory_spread" -> RespiratorySpreadDiagram(modifier)
    }
}

@Composable
private fun DiagramShell(title: String, caption: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = HubTheme.palette
    HubPanel(modifier = modifier, borderColor = p.teal.copy(alpha = 0.45f)) {
        Text(title, color = p.teal, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        content()
        Spacer(Modifier.height(8.dp))
        Text(caption, color = p.textMuted, fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun DiagramBadge(label: String, detail: String, tint: Color, modifier: Modifier = Modifier) {
    val p = HubTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, color = tint, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            if (detail.isNotBlank()) {
                Text(detail, color = p.text, fontSize = 10.5.sp, lineHeight = 13.5.sp)
            }
        }
    }
}

@Composable
private fun CardiacApDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Ventricular Action Potential & Vaughan Williams Classes",
        caption = "Schematic concept: Class I blocks Phase 0 Na+, Class II/IV slow SA/AV nodal Phase 4/0, Class III prolongs Phase 3 K+ repolarisation.",
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.bgElev)
                .padding(8.dp)
        ) {
            val w = size.width
            val h = size.height
            // Axes
            drawLine(p.border, Offset(24f, h - 18f), Offset(w - 10f, h - 18f), strokeWidth = 2f)
            drawLine(p.border, Offset(24f, 12f), Offset(24f, h - 18f), strokeWidth = 2f)

            val baseline = h - 30f
            val peak = 20f
            val plateau = 46f

            val path = Path().apply {
                moveTo(28f, baseline)
                lineTo(w * 0.18f, baseline)       // Phase 4
                lineTo(w * 0.23f, peak)           // Phase 0 upstroke (Na+)
                lineTo(w * 0.28f, plateau)        // Phase 1 notch
                lineTo(w * 0.56f, plateau + 8f)   // Phase 2 plateau (Ca2+ / K+)
                cubicTo(w * 0.68f, plateau + 10f, w * 0.72f, baseline, w * 0.80f, baseline) // Phase 3 (K+)
                lineTo(w - 12f, baseline)         // Phase 4
            }
            drawPath(path, color = p.accent, style = Stroke(width = 6f, cap = StrokeCap.Round))

            // Highlight Phase 0 (Class I)
            drawCircle(p.rose, radius = 9f, center = Offset(w * 0.205f, (baseline + peak) / 2f))
            // Highlight Phase 2 (Class IV Ca2+)
            drawCircle(p.emerald, radius = 9f, center = Offset(w * 0.42f, plateau + 4f))
            // Highlight Phase 3 (Class III K+)
            drawCircle(p.amber, radius = 9f, center = Offset(w * 0.68f, (plateau + baseline) / 2f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("Class I", "Phase 0 Na+ block", p.rose, Modifier.weight(1f))
            DiagramBadge("Class II/IV", "Nodal β / Ca2+", p.emerald, Modifier.weight(1f))
            DiagramBadge("Class III", "Phase 3 K+ delay", p.amber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AnsReceptorsDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "ANS Receptor Signalling Map",
        caption = "Dual autonomic control: Parasympathetic (ACh -> Muscarinic M1–M3) opposes Sympathetic (NA/Adr -> α/β) across major target organs.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("Parasympathetic (ACh)", "M2 (Gi): ↓HR / AV\nM3 (Gq): Bronchoconstriction, ↑GI, Miosis, Exocrine secretion\nNN/NM: Ganglia & NMJ", p.teal, Modifier.weight(1f))
            DiagramBadge("Sympathetic (NA / Adr)", "α1 (Gq): Vasoconstriction, Mydriasis, Bladder sphincter\nβ1 (Gs): ↑HR, ↑Contractility, ↑Renin\nβ2 (Gs): Bronchodilation, Vasodilation", p.rose, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RespiratoryTargetsDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Airway Smooth Muscle & Inflammation Targets",
        caption = "Bronchodilators act fast via cAMP (β2-agonists / PDE inhibition) or reduced IP3 (antimuscarinics). Anti-inflammatory agents suppress cytokine transcription.",
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                DiagramBadge("β2-Agonists (SABA/LABA)", "↑ cAMP -> Smooth muscle relaxation", p.emerald, Modifier.weight(1f))
                DiagramBadge("Antimuscarinics (M3)", "Blocks ACh -> ↓ Bronchospasm & mucus", p.teal, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                DiagramBadge("ICS / Systemic Steroids", "↓ NF-κB & eosinophilic inflammation", p.accent, Modifier.weight(1f))
                DiagramBadge("LTRAs & Methylxanthines", "CysLT1 block / PDE inhibition", p.amber, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AntibioticTargetsDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Major Antibacterial Sites of Action",
        caption = "Selective toxicity exploits structures absent or distinct in human cells: peptidoglycan cell wall, 70S ribosomes, nucleic acid enzymes, and folate synthesis.",
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.bgElev)
        ) {
            val padX = size.width * 0.12f
            val padY = size.height * 0.16f
            val bw = size.width - padX * 2
            val bh = size.height - padY * 2
            // Outer cell wall
            drawRoundRect(p.rose, Offset(padX, padY), Size(bw, bh), CornerRadius(36f, 36f), style = Stroke(width = 6f))
            // Inner cytoplasm
            drawRoundRect(p.teal.copy(alpha = 0.12f), Offset(padX + 10f, padY + 10f), Size(bw - 20f, bh - 20f), CornerRadius(28f, 28f))
            // Nucleoid DNA loop
            drawOval(p.amber, Offset(size.width * 0.28f, size.height * 0.34f), Size(size.width * 0.22f, size.height * 0.32f), style = Stroke(width = 4f))
            // Ribosome dots (30S/50S)
            drawCircle(p.emerald, 10f, Offset(size.width * 0.64f, size.height * 0.40f))
            drawCircle(p.accent, 10f, Offset(size.width * 0.72f, size.height * 0.56f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("Cell Wall", "β-Lactams, Vancomycin, INH/EMB", p.rose, Modifier.weight(1f))
            DiagramBadge("Protein (30S/50S)", "Macrolides, Tetra, Amino, Linezolid", p.emerald, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("DNA / RNA", "Quinolones, Rifampicin, Metronidazole", p.amber, Modifier.weight(1f))
            DiagramBadge("Folate Pathway", "TMP-SMX (DHPS + DHFR)", p.accent, Modifier.weight(1f))
        }
    }
}

@Composable
private fun GiAcidDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Gastric Parietal Cell Acid Secretion Targets",
        caption = "Three stimuli converge on the H+/K+-ATPase proton pump. Blocking the final pump (PPI) provides deeper suppression than blocking a single receptor (H2RA).",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("ACh (M3) / Gastrin", "↑ Ca2+ -> stimulates pump", p.textMuted, Modifier.weight(1f))
            DiagramBadge("Histamine (H2)", "Blocked by Famotidine", p.teal, Modifier.weight(1f))
            DiagramBadge("PGE1 / Protect", "Misoprostol ↑ mucus/HCO3-", p.emerald, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("Final Pump: H+/K+-ATPase", "Irreversibly blocked by PPIs (Omeprazole)", p.accent, Modifier.weight(1.2f))
            DiagramBadge("Lumen", "Antacids neutralise HCl · Sucralfate coats ulcer", p.amber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AmrMechanismsDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Four Classic Bacterial AMR Mechanisms",
        caption = "Resistance develops via spontaneous mutation or plasmid transfer and spreads rapidly under unnecessary antibiotic pressure and poor IPC.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("1. Enzymatic Destruction", "β-lactamases / ESBL / carbapenemases cleave drugs", p.rose, Modifier.weight(1f))
            DiagramBadge("2. Target Modification", "MRSA PBP2a, TB rpoB/inhA, VRE D-Ala-D-Lac", p.amber, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("3. Efflux Pumps", "Actively expel antibiotics out of cytoplasm", p.accent, Modifier.weight(1f))
            DiagramBadge("4. Reduced Permeability", "Altered outer-membrane porins block entry", p.teal, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MosquitoLifecycleDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Mosquito Life Cycle & Control Points (7–14 days)",
        caption = "Eggs, larvae, and pupae all require standing water. Eliminating aquatic breeding stops adult emergence before biting or pathogen transmission begins.",
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple("1. Egg", "Water surface", p.teal),
                Triple("2. Larva", "Drain / Bti", p.emerald),
                Triple("3. Pupa", "No feeding", p.amber),
                Triple("4. Adult", "ITN / IRS", p.rose)
            ).forEachIndexed { idx, (stage, action, color) ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stage, color = color, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Text(action, color = p.textMuted, fontSize = 9.5.sp, textAlign = TextAlign.Center)
                    }
                }
                if (idx < 3) Text("→", color = p.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WaterborneBarrierDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "The F-Diagram: Blocking Faecal–Oral Transmission",
        caption = "Safe toilets and handwashing with soap interrupt transmission at the primary barrier before pathogens reach water, flies, or food.",
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DiagramBadge("Source", "Faeces\n(Infected host)", p.rose, Modifier.weight(0.9f))
            Text("✕", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            DiagramBadge("Pathways (5 Fs)", "Fluids · Fingers\nFlies · Fields · Food", p.amber, Modifier.weight(1.25f))
            Text("✕", color = p.emerald, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            DiagramBadge("New Host", "Clean water\n+ Food safety", p.emerald, Modifier.weight(0.95f))
        }
        Spacer(Modifier.height(6.dp))
        Text("Primary barrier: Improved sanitation + Soap & water handwashing  ·  Secondary barrier: Boiled/chlorinated water + Covered food", color = p.text, fontSize = 11.sp)
    }
}

@Composable
private fun RespiratorySpreadDiagram(modifier: Modifier) {
    val p = HubTheme.palette
    DiagramShell(
        title = "Respiratory Infection Transmission vs Environmental Risks",
        caption = "Key teaching concept: Cold weather alone does NOT cause pneumonia — pathogens spread via droplets/aerosols, amplified indoors by crowding and smoke.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            DiagramBadge("Direct Cause", "Bacteria (S. pneumo)\nViruses (RSV/Flu)\nTB droplet nuclei", p.rose, Modifier.weight(1f))
            DiagramBadge("Amplifying Factors", "Crowding · Closed rooms\nBiomass smoke\nMalnutrition", p.amber, Modifier.weight(1f))
            DiagramBadge("Core Defences", "PCV / Hib / BCG\nVentilation · Masks\nClean cooking air", p.emerald, Modifier.weight(1f))
        }
    }
}
