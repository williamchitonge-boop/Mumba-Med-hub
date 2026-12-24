package com.example.data

import kotlin.math.min

data class DiseaseCategory(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String
)

data class DiseaseTopic(
    val id: String,
    val categoryId: String,
    val title: String,
    val overview: String,
    val pharmacologyRationale: String,
    val keyDrugClasses: List<String>,
    val drugIds: List<String>,
    val adverseEffectConcepts: List<String>,
    val precautionConcepts: List<String>,
    val principleIds: List<String>,
    val guidelineIds: List<String>,
    val searchTerms: List<String> = emptyList(),
    val abbreviations: List<String> = emptyList(),
    val diagramKey: String = "",
    val comparisonSummary: String = "",
    val reviewStatus: String = "Educational summary — awaiting clinical faculty review",
    val references: List<String> = emptyList()
)

data class PathwayStep(val title: String, val detail: String)

data class DrugProfile(
    val id: String,
    val genericName: String,
    val pharmacologicalClass: String,
    val classification: String,
    val mechanismOfAction: String,
    val pharmacodynamics: String,
    val pharmacokinetics: String,
    val educationalIndications: String,
    val adverseEffectConcepts: String,
    val contraindicationsPrecautions: String,
    val drugInteractionConcepts: String,
    val monitoringPrinciples: String,
    val terminology: List<String>,
    val relatedClasses: List<String>,
    val relatedDiseaseIds: List<String>,
    val relatedPrincipleIds: List<String>,
    val references: List<String>,
    val mechanismSteps: List<PathwayStep> = emptyList(),
    val searchTerms: List<String> = emptyList(),
    val subject: String = "Therapeutics",
    val subclass: String = "",
    val molecularTargets: String = "",
    val pharmacologicalComparisons: String = "",
    val reviewStatus: String = "Educational summary — awaiting clinical faculty review",
    val lastReviewDate: String = "Not clinically reviewed",
    val jurisdictionNote: String = "General established pharmacology (not jurisdiction-specific dosing)",
    val accessTier: String = "free"
)

data class PharmPrinciple(
    val id: String,
    val title: String,
    val summary: String,
    val explanation: String,
    val keyTakeaways: List<String>,
    val relatedDrugIds: List<String> = emptyList(),
    val relatedDiseaseIds: List<String> = emptyList()
)

data class GuidelineRef(
    val id: String,
    val title: String,
    val organisation: String,
    val jurisdiction: String,
    val publicationDate: String,
    val lastReviewDate: String,
    val sourceUrl: String,
    val reviewStatus: String,
    val note: String
)

sealed class DrugSearchHit(val score: Int) {
    data class DiseaseHit(val topic: DiseaseTopic, val rank: Int) : DrugSearchHit(rank)
    data class DrugHit(val drug: DrugProfile, val rank: Int) : DrugSearchHit(rank)
    data class PrincipleHit(val principle: PharmPrinciple, val rank: Int) : DrugSearchHit(rank)
    data class GuidelineHit(val guideline: GuidelineRef, val rank: Int) : DrugSearchHit(rank)
}

object DrugLibraryData {

    const val ACADEMIC_DISCLAIMER =
        "Academic learning resource only — not for autonomous prescribing, dosing, or patient-specific treatment decisions. Always verify current editions of official guidelines under qualified clinical supervision."

    private val baseCategories: List<DiseaseCategory> = listOf(
        DiseaseCategory("infectious", "Infectious Diseases", "Antibiotics, antifungals, antimycobacterials & antimalarials", "shield"),
        DiseaseCategory("respiratory", "Respiratory Diseases", "Asthma, respiratory steroids, cough & cold pharmacology", "air"),
        DiseaseCategory("cardiovascular", "Cardiovascular Diseases", "Antihypertensives, heart failure, antiarrhythmics, angina & lipids", "heart"),
        DiseaseCategory("gastrointestinal", "Gastrointestinal Diseases", "PUD, antiemetics, IBD, motility, laxatives & antidiarrhoeals", "gi"),
        DiseaseCategory("endocrine", "Endocrine Disorders", "Glycaemic control, thyroid, adrenal & bone metabolism concepts", "bolt"),
        DiseaseCategory("neurological", "Neurological Disorders", "Analgesics, antiseizure & CNS pharmacology", "brain"),
        DiseaseCategory("haematological", "Haematological Conditions", "Anticoagulants, antiplatelets, fibrinolytics & haematinics", "blood"),
        DiseaseCategory("renal", "Renal Conditions", "Diuretics, electrolyte balance & renal-dose adjustment principles", "water"),
        DiseaseCategory("reproductive", "Reproductive Health", "Hormonal modulation, uterotonics & maternal pharmacology concepts", "repro"),
        DiseaseCategory("musculoskeletal", "Musculoskeletal Conditions", "Anti-inflammatories, DMARDs & urate-lowering pharmacology", "bone"),
        DiseaseCategory("dermatological", "Dermatological Conditions", "Topical anti-inflammatories, retinoids & cutaneous antimicrobials", "skin")
    )

    val categories: List<DiseaseCategory> =
        (DrugLibraryExpandedA.categories + baseCategories).distinctBy { it.id }

    private val baseDiseaseTopics: List<DiseaseTopic> = listOf(
        DiseaseTopic(
            id = "tb",
            categoryId = "infectious",
            title = "Tuberculosis (TB) Pharmacology",
            overview = "Mycobacterium tuberculosis is a slow-growing, acid-fast intracellular bacillus with a lipid-rich mycolic acid cell wall. Because mycobacteria replicate slowly and exist in metabolically distinct populations (rapidly dividing extracellular, semi-dormant intracellular, and dormant in caseous lesions), educational pharmacology emphasizes multi-target combination therapy to eradicate all populations and suppress resistance.",
            pharmacologyRationale = "Combining agents with distinct mechanisms (cell-wall synthesis, RNA transcription, membrane/acidic pH disruption, and arabinosyltransferase inhibition) lowers the probability that spontaneous chromosomal mutations confer simultaneous survival. Consult current Zambia MoH NTLP and WHO guidelines for actual regimens and durations.",
            keyDrugClasses = listOf(
                "Mycolic acid synthesis inhibitors (Isoniazid)",
                "Bacterial RNA polymerase inhibitors (Rifamycins: Rifampicin)",
                "Intracellular acidic-environment disruptors (Pyrazinamide)",
                "Arabinosyltransferase inhibitors (Ethambutol)",
                "Fluoroquinolones & bedaquiline (concept overview for drug-resistant TB)"
            ),
            drugIds = listOf("isoniazid", "rifampicin", "pyrazinamide", "ethambutol"),
            adverseEffectConcepts = listOf(
                "Hepatotoxicity concepts (shared across isoniazid, rifampicin, and pyrazinamide)",
                "Peripheral neuropathy related to pyridoxine (vitamin B6) depletion with isoniazid",
                "CYP450 enzyme induction and body fluid discoloration with rifampicin",
                "Hyperuricaemia and arthralgia concepts with pyrazinamide",
                "Optic neuritis / colour-vision disturbance concepts with ethambutol"
            ),
            precautionConcepts = listOf(
                "Baseline and periodic assessment of liver function, renal clearance (especially ethambutol), and visual acuity as described in supervision protocols",
                "Awareness of drug–drug interactions in co-infection (e.g., HIV antiretroviral therapy and hormonal contraception) due to rifampicin enzyme induction",
                "Risk factors for resistance include incomplete adherence and monotherapy concepts"
            ),
            principleIds = listOf("antimicrobial_resistance", "metabolism", "drug_interactions", "adr", "pharmacovigilance"),
            guidelineIds = listOf("zambia_ntlp", "who_tb_consolidated", "zambia_stg"),
            searchTerms = listOf("tuberculosis", "mycobacterium", "koch", "acid fast", "mycolic acid", "ripe", "hrze", "rifampin", "mtb", "pulmonary tb", "mdr-tb"),
            abbreviations = listOf("TB", "MTB", "MDR-TB", "XDR-TB", "NTLP", "DOTS")
        ),
        DiseaseTopic(
            id = "malaria",
            categoryId = "infectious",
            title = "Malaria Pharmacology",
            overview = "Plasmodium species infect hepatocytes and erythrocytes, where haemoglobin digestion produces toxic free haem that the parasite detoxifies into haemozoin. Antimalarial pharmacology targets distinct parasite life-cycle stages and haem detoxification pathways.",
            pharmacologyRationale = "Pairing a fast-acting short-half-life endoperoxide with a longer-acting partner drug reduces parasite biomass rapidly while protecting against recrudescence and resistance. Always follow current national malaria guidelines for clinical care.",
            keyDrugClasses = listOf(
                "Artemisinin derivatives (endoperoxide bridge free-radical generation)",
                "Quinoline / arylaminoalcohol partner agents (haem detoxification inhibition)",
                "Antifolate concepts (DHFR/DHPS inhibition)"
            ),
            drugIds = listOf("artemether", "lumefantrine"),
            adverseEffectConcepts = listOf("QTc prolongation concepts with certain partner agents", "Transient haemolysis or neurotoxicity concepts (class-specific)"),
            precautionConcepts = listOf("Species differentiation, severe-disease triage, and pregnancy-safety verification against current official guidelines"),
            principleIds = listOf("half_life", "bioavailability", "antimicrobial_resistance", "pharmacodynamics"),
            guidelineIds = listOf("who_malaria", "zambia_stg"),
            searchTerms = listOf("malaria", "plasmodium", "falciparum", "haemozoin", "act", "artemisinin"),
            abbreviations = listOf("ACT", "G6PD")
        ),
        DiseaseTopic(
            id = "asthma",
            categoryId = "respiratory",
            title = "Asthma & Airway Inflammation",
            overview = "Asthma combines reversible bronchial smooth-muscle constriction with chronic eosinophilic airway inflammation and hyperresponsiveness. Pharmacology separates rapid smooth-muscle relaxation from long-term modulation of inflammatory gene transcription.",
            pharmacologyRationale = "Targeting beta-2 adrenergic receptors increases intracellular cAMP causing bronchodilation, while inhaled corticosteroids bind intracellular glucocorticoid receptors to reduce transcription of pro-inflammatory cytokines.",
            keyDrugClasses = listOf(
                "Beta-2 adrenergic agonists (bronchodilation)",
                "Inhaled corticosteroids (anti-inflammatory control)",
                "Antimuscarinics & leukotriene receptor antagonists (adjunctive concepts)"
            ),
            drugIds = listOf("salbutamol", "beclometasone"),
            adverseEffectConcepts = listOf(
                "Beta-2 systemic spillover: tremor, tachycardia, and intracellular potassium shift",
                "Local inhaled corticosteroid effects: oropharyngeal candidiasis and dysphonia"
            ),
            precautionConcepts = listOf("Spacer/inhaler technique education and distinguishing airway inflammation control from acute bronchodilation concepts"),
            principleIds = listOf("receptors", "agonists_antagonists", "bioavailability", "pharmacodynamics"),
            guidelineIds = listOf("gina_asthma", "zambia_stg"),
            searchTerms = listOf("asthma", "bronchospasm", "wheeze", "bronchodilator", "inhaler", "copd", "beta 2", "corticosteroid"),
            abbreviations = listOf("SABA", "LABA", "ICS")
        ),
        DiseaseTopic(
            id = "hypertension",
            categoryId = "cardiovascular",
            title = "Hypertension & Vascular Tone",
            overview = "Mean arterial pressure depends on cardiac output and systemic vascular resistance. Antihypertensive pharmacology modulates the renin–angiotensin–aldosterone system (RAAS), voltage-gated calcium channels, renal sodium reabsorption, and sympathetic drive.",
            pharmacologyRationale = "Understanding which haemodynamic determinant each class modifies (preload, afterload, heart rate, or extracellular fluid volume) explains both antihypertensive efficacy and class-specific side-effect concepts.",
            keyDrugClasses = listOf(
                "ACE inhibitors (block angiotensin I to II conversion)",
                "Calcium channel blockers (dihydropyridine arterial vasodilation)",
                "Thiazide / thiazide-like diuretics (distal tubular Na+/Cl- inhibition)"
            ),
            drugIds = listOf("enalapril", "amlodipine", "hydrochlorothiazide"),
            adverseEffectConcepts = listOf(
                "ACE inhibitor bradykinin accumulation (dry cough, angioedema concept), hyperkalaemia, efferent arteriole dilation",
                "Dihydropyridine peripheral oedema, flushing, headache",
                "Thiazide electrolyte shifts (hypokalaemia, hyponatraemia) and hyperuricaemia"
            ),
            precautionConcepts = listOf("Teratogenicity concepts of RAAS inhibitors in pregnancy; renal function & electrolyte monitoring principles"),
            principleIds = listOf("pharmacodynamics", "clearance", "drug_interactions", "adr"),
            guidelineIds = listOf("who_htn", "zambia_stg"),
            searchTerms = listOf("hypertension", "blood pressure", "raas", "acei", "ccb", "vasodilation", "high blood pressure"),
            abbreviations = listOf("HTN", "ACEI", "ARB", "CCB", "RAAS")
        ),
        DiseaseTopic(
            id = "peptic_ulcer",
            categoryId = "gastrointestinal",
            title = "Peptic Ulcer & Acid-Related Disorders",
            overview = "Mucosal integrity depends on the balance between aggressive factors (gastric acid, pepsin, NSAIDs, Helicobacter pylori) and defensive factors (mucus, bicarbonate, prostaglandins, mucosal blood flow).",
            pharmacologyRationale = "Suppressing parietal-cell H+/K+-ATPase irreversibly reduces both basal and stimulated acid secretion, creating an environment favourable for mucosal healing.",
            keyDrugClasses = listOf("Proton pump inhibitors (PPIs)", "H2 receptor antagonists", "Mucosal protectants & antacids"),
            drugIds = listOf("omeprazole"),
            adverseEffectConcepts = listOf("Reduced acid barrier effects on calcium/magnesium/B12 absorption concepts and enteric infection susceptibility"),
            precautionConcepts = listOf("Evaluating alarm symptoms and potential CYP2C19 drug interactions"),
            principleIds = listOf("metabolism", "bioavailability", "receptors"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("ulcer", "gerd", "gastritis", "acid", "stomach", "pud", "reflux", "ppi"),
            abbreviations = listOf("PUD", "GERD", "PPI", "H2RA")
        ),
        DiseaseTopic(
            id = "diabetes",
            categoryId = "endocrine",
            title = "Diabetes Mellitus Pharmacology",
            overview = "Diabetes involves impaired insulin secretion, peripheral insulin resistance, or both, causing chronic hyperglycaemia. Educational pharmacology differentiates insulin-sensitising, insulin-releasing, renal-excreting, and exogenous insulin replacement strategies.",
            pharmacologyRationale = "Metformin lowers hepatic gluconeogenesis via AMPK-related pathways without stimulating pancreatic insulin release, avoiding isolated hypoglycaemia concepts.",
            keyDrugClasses = listOf("Biguanides (Metformin)", "Insulin formulations (receptor tyrosine kinase activation)", "Sulfonylureas & SGLT2 inhibitors (class concepts)"),
            drugIds = listOf("metformin", "insulin_regular"),
            adverseEffectConcepts = listOf("GI intolerance, vitamin B12 reduction & rare lactic acidosis concept with metformin", "Hypoglycaemia & lipodystrophy concepts with insulin"),
            precautionConcepts = listOf("Assessing renal clearance (eGFR) for renally cleared drugs and understanding sick-day principles under supervision"),
            principleIds = listOf("clearance", "excretion", "receptors", "therapeutic_index"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("diabetes", "hyperglycaemia", "glucose", "insulin", "glycaemic", "t2dm", "t1dm", "sugar"),
            abbreviations = listOf("DM", "T1DM", "T2DM", "HbA1c", "DKA")
        ),
        DiseaseTopic(
            id = "epilepsy",
            categoryId = "neurological",
            title = "Seizure & Epilepsy Pharmacology",
            overview = "Seizures reflect excessive, synchronous neuronal discharge arising from imbalanced excitatory (glutamate, voltage-gated Na+/Ca2+) and inhibitory (GABA) signalling.",
            pharmacologyRationale = "Antiseizure medications suppress repetitive firing by stabilising inactivated voltage-gated sodium channels, enhancing GABAergic inhibition, or modulating synaptic vesicle release.",
            keyDrugClasses = listOf("Voltage-gated sodium channel modulators", "GABA enhancers", "Broad-spectrum antiseizure agents"),
            drugIds = listOf("carbamazepine"),
            adverseEffectConcepts = listOf("CNS sedation, ataxia, diplopia, SIADH/hyponatraemia, autoinduction, and HLA-associated severe cutaneous reactions"),
            precautionConcepts = listOf("Narrow therapeutic index concepts, enzyme induction interactions, and teratogenicity counselling principles"),
            principleIds = listOf("therapeutic_index", "metabolism", "drug_interactions", "half_life"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("epilepsy", "seizure", "convulsion", "anticonvulsant", "sodium channel", "trigeminal"),
            abbreviations = listOf("ASM", "AED", "SIADH")
        ),
        DiseaseTopic(
            id = "thrombosis",
            categoryId = "haematological",
            title = "Coagulation & Thrombosis",
            overview = "Pathological thrombosis involves platelet adhesion/aggregation and the coagulation cascade leading to fibrin formation. Pharmacology distinguishes antiplatelet, anticoagulant, and fibrinolytic mechanisms.",
            pharmacologyRationale = "Warfarin inhibits vitamin K epoxide reductase (VKORC1), impairing gamma-carboxylation of clotting factors II, VII, IX, and X, while heparin potentiates antithrombin III.",
            keyDrugClasses = listOf("Vitamin K antagonists (Warfarin)", "Parenteral anticoagulants (Heparin/LMWH)", "Antiplatelets (Aspirin/clopidogrel)"),
            drugIds = listOf("warfarin", "aspirin"),
            adverseEffectConcepts = listOf("Bleeding risk, narrow therapeutic index, protein-binding & CYP450 interactions, teratogenicity concept of warfarin"),
            precautionConcepts = listOf("Laboratory monitoring concepts (INR for warfarin; aPTT for unfractionated heparin) and diet/drug consistency"),
            principleIds = listOf("therapeutic_index", "distribution", "drug_interactions", "half_life"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("thrombosis", "anticoagulant", "blood thinner", "clot", "dvt", "pe", "inr", "bleeding", "coagulation"),
            abbreviations = listOf("DVT", "PE", "INR", "VKA", "LMWH")
        ),
        DiseaseTopic(
            id = "aki_diuretics",
            categoryId = "renal",
            title = "Oedema & Loop Diuretic Physiology",
            overview = "Fluid overload states (heart failure, nephrotic syndrome, cirrhosis) engage renal sodium-retaining mechanisms. Diuretics target specific tubular transporters along the nephron to induce natriuresis.",
            pharmacologyRationale = "Loop diuretics inhibit the NKCC2 cotransporter in the thick ascending limb of the loop of Henle, where ~25% of filtered sodium is reabsorbed, producing high-ceiling diuresis.",
            keyDrugClasses = listOf("Loop diuretics (Furosemide)", "Thiazide diuretics", "Potassium-sparing diuretics"),
            drugIds = listOf("furosemide", "hydrochlorothiazide"),
            adverseEffectConcepts = listOf("Hypokalaemia, metabolic alkalosis, volume depletion, ototoxicity concept (high-dose/rapid loop diuretic), hyperuricaemia"),
            precautionConcepts = listOf("Monitoring serum electrolytes, renal function, fluid status, and sulfonamide hypersensitivity concepts"),
            principleIds = listOf("excretion", "clearance", "pharmacokinetics", "adr"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("renal", "kidney", "diuretic", "oedema", "edema", "nkcc2", "furosemide", "fluid overload"),
            abbreviations = listOf("AKI", "CKD", "NKCC2", "GFR")
        ),
        DiseaseTopic(
            id = "repro_pph",
            categoryId = "reproductive",
            title = "Uterotonic Pharmacology",
            overview = "Uterine smooth-muscle contraction is driven by intracellular calcium signalling downstream of oxytocin GPCR activation. Uterotonic pharmacology focuses on physiological postpartum haemostasis concepts.",
            pharmacologyRationale = "Activation of Gq-coupled oxytocin receptors increases IP3 and intracellular calcium, promoting coordinated myometrial contraction that compresses spiral arteries.",
            keyDrugClasses = listOf("Oxytocin receptor agonists", "Prostaglandin analogues & ergot alkaloids (class concepts)"),
            drugIds = listOf("oxytocin"),
            adverseEffectConcepts = listOf("Uterine tachysystole concept, hypotension, and water-intoxication/ADH-like effect with prolonged high-volume infusion"),
            precautionConcepts = listOf("Cold-chain storage/quality considerations and strict obstetric supervision requirements"),
            principleIds = listOf("receptors", "pharmacodynamics", "half_life"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("reproductive", "obstetric", "uterotonic", "oxytocin", "postpartum", "labour", "uterus"),
            abbreviations = listOf("PPH", "GPCR")
        ),
        DiseaseTopic(
            id = "msk_inflam",
            categoryId = "musculoskeletal",
            title = "Inflammation & Analgesia (NSAIDs)",
            overview = "Tissue injury liberates arachidonic acid, converted by cyclooxygenase (COX-1/COX-2) into prostaglandins mediating pain sensitisation, fever, and inflammation. COX-1 also maintains gastric mucosal defence and renal afferent arteriolar perfusion.",
            pharmacologyRationale = "NSAIDs inhibit COX enzymes, demonstrating how a single biochemical pathway explains both therapeutic anti-inflammatory effects and GI/renal adverse-effect concepts.",
            keyDrugClasses = listOf("Non-selective NSAIDs", "COX-2 selective inhibitors", "Non-opioid central analgesics (Paracetamol)"),
            drugIds = listOf("ibuprofen", "aspirin"),
            adverseEffectConcepts = listOf("GI mucosal injury/ulceration, reduced renal perfusion (afferent arteriole vasoconstriction), platelet inhibition, bronchospasm in sensitive individuals"),
            precautionConcepts = listOf("Triple whammy interaction concept (ACEI + diuretic + NSAID), renal impairment, and late-pregnancy ductus arteriosus precautions"),
            principleIds = listOf("pharmacodynamics", "drug_interactions", "adr"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("musculoskeletal", "arthritis", "pain", "nsaid", "cox", "prostaglandin", "inflammation", "fever"),
            abbreviations = listOf("NSAID", "COX", "DMARD")
        ),
        DiseaseTopic(
            id = "derm_eczema",
            categoryId = "dermatological",
            title = "Cutaneous Inflammation & Barrier Concepts",
            overview = "Topical dermatological pharmacology balances anti-inflammatory potency against epidermal absorption and systemic exposure, determined by vehicle formulation, skin thickness, and occlusion.",
            pharmacologyRationale = "Lipophilic topical corticosteroids diffuse across the stratum corneum to reduce local cytokine production; vehicle choice (ointment vs cream vs lotion) alters penetration and comfort.",
            keyDrugClasses = listOf("Topical corticosteroids (potency tiers)", "Emollients & barrier repair", "Topical antimicrobials/antifungals"),
            drugIds = listOf("hydrocortisone_topical"),
            adverseEffectConcepts = listOf("Local skin atrophy, telangiectasia, striae, masking of superficial fungal infection, and rare systemic HPA-axis suppression with high potency/occlusion"),
            precautionConcepts = listOf("Avoiding unverified prolonged potent steroid use on thin skin (face/flexures) and ruling out untreated cutaneous infections"),
            principleIds = listOf("absorption", "distribution", "adr"),
            guidelineIds = listOf("zambia_stg"),
            searchTerms = listOf("dermatology", "skin", "eczema", "dermatitis", "rash", "topical", "steroid", "hydrocortisone"),
            abbreviations = listOf("HPA")
        )
    )

    val diseaseTopics: List<DiseaseTopic> = (
        DrugLibraryExpandedA.diseaseTopics +
            DrugLibraryExpandedB.diseaseTopics +
            DrugLibraryExpandedC.diseaseTopics +
            baseDiseaseTopics
        ).distinctBy { it.id }

    private val baseDrugs: List<DrugProfile> = listOf(
        DrugProfile(
            id = "isoniazid",
            genericName = "Isoniazid (INH)",
            pharmacologicalClass = "Antimycobacterial — Mycolic acid synthesis inhibitor",
            classification = "First-line TB drug class (academic classification); hydrazide derivative of isonicotinic acid",
            mechanismOfAction = "Prodrug activated by the mycobacterial catalase-peroxidase enzyme (KatG). The activated metabolite forms an adduct with NAD that inhibits InhA (enoyl-ACP reductase), blocking synthesis of mycolic acids — essential components of the mycobacterial cell wall.",
            pharmacodynamics = "Potent bactericidal activity against actively dividing extracellular mycobacteria; bacteriostatic against resting organisms. Resistance arises primarily from katG mutations (loss of activation) or inhA promoter mutations (target overexpression).",
            pharmacokinetics = "Well absorbed orally; widely distributed including CSF and macrophages. Metabolised predominantly in the liver by N-acetyltransferase 2 (NAT2) — displaying genetic polymorphism (fast vs slow acetylators). Excreted renally as metabolites.",
            educationalIndications = "Academic cornerstone of combination antimycobacterial pharmacology for Mycobacterium tuberculosis infection and latent TB concepts.",
            adverseEffectConcepts = "Hepatotoxicity (idiosyncratic/metabolic), peripheral neuropathy via competitive depletion of pyridoxine (vitamin B6), CNS effects, and rare drug-induced lupus.",
            contraindicationsPrecautions = "Acute liver disease or prior severe drug-induced liver injury concepts; caution in slow acetylators, malnutrition, alcohol use, and chronic kidney disease (neuropathy risk).",
            drugInteractionConcepts = "Inhibits certain hepatic CYP enzymes (e.g., CYP2C19, CYP3A4 concepts), potentially raising levels of co-administered narrow-index substrates such as phenytoin or carbamazepine.",
            monitoringPrinciples = "Clinical awareness of hepatitis symptoms (jaundice, nausea, persistent fatigue), liver function trend concepts, and sensory neuropathy checks during supervised therapy.",
            terminology = listOf("Prodrug", "KatG", "InhA", "Mycolic acid", "NAT2 acetylation", "Pyridoxine"),
            relatedClasses = listOf("Rifamycins", "Pyrazinamide", "Ethambutol"),
            relatedDiseaseIds = listOf("tb"),
            relatedPrincipleIds = listOf("metabolism", "antimicrobial_resistance", "adr", "drug_interactions"),
            references = listOf("WHO Consolidated Guidelines on Tuberculosis", "Zambia MoH NTLP Guidelines"),
            mechanismSteps = listOf(
                PathwayStep("1. Prodrug Entry", "Inactive INH diffuses across the mycobacterial envelope"),
                PathwayStep("2. KatG Activation", "Bacterial catalase-peroxidase converts INH to reactive radical"),
                PathwayStep("3. InhA Inhibition", "INH–NAD adduct blocks enoyl-ACP reductase"),
                PathwayStep("4. Wall Collapse", "Mycolic acid synthesis halts -> loss of cell-wall integrity")
            ),
            searchTerms = listOf("inh", "isoniazid", "katg", "inha", "mycolic acid", "tb", "tuberculosis", "nat2", "acetylator", "b6", "pyridoxine")
        ),
        DrugProfile(
            id = "rifampicin",
            genericName = "Rifampicin (Rifampin, RIF)",
            pharmacologicalClass = "Rifamycin — Bacterial RNA polymerase inhibitor",
            classification = "First-line TB drug class (academic classification); macrocyclic ansamycin antibiotic",
            mechanismOfAction = "Binds the beta subunit (rpoB) of bacterial DNA-dependent RNA polymerase, sterically blocking elongation of nascent mRNA chains and halting bacterial protein synthesis.",
            pharmacodynamics = "Bactericidal against both rapidly dividing and semi-dormant mycobacterial populations ('sterilising activity' concept). High-level resistance commonly involves rpoB point mutations.",
            pharmacokinetics = "Good oral bioavailability; high lipid solubility allowing penetration into CSF, cavities, and macrophages. Undergoes hepatic deacetylation and enterohepatic recycling; excreted mainly in bile/faeces and partially in urine.",
            educationalIndications = "Studied for sterilising antimycobacterial action in TB combination concepts and select non-mycobacterial bacterial infections (e.g., meningococcal chemoprophylaxis concepts).",
            adverseEffectConcepts = "Harmless orange-red discoloration of urine, tears, sweat, and contact lenses; hepatotoxicity; GI upset; rare immune-mediated thrombocytopaenia or flu-like syndrome.",
            contraindicationsPrecautions = "Hypersensitivity to rifamycins and severe hepatic dysfunction concepts. Requires thorough medication reconciliation before supervised use due to enzyme induction.",
            drugInteractionConcepts = "Potent broad-spectrum inducer of CYP3A4, CYP2C9, CYP2C19, and P-glycoprotein — markedly accelerates clearance of hormonal contraceptives, warfarin, certain antiretrovirals, corticosteroids, and oral hypoglycaemics.",
            monitoringPrinciples = "Liver function awareness, blood-count awareness for rare haematological reactions, and proactive review of ALL concurrent medicines for reduced efficacy.",
            terminology = listOf("rpoB", "RNA polymerase", "CYP450 induction", "Enterohepatic recycling", "Sterilising activity"),
            relatedClasses = listOf("Isoniazid", "Rifabutin", "Rifapentine"),
            relatedDiseaseIds = listOf("tb"),
            relatedPrincipleIds = listOf("drug_interactions", "metabolism", "antimicrobial_resistance", "pharmacovigilance"),
            references = listOf("WHO Consolidated Guidelines on Tuberculosis", "Zambia MoH NTLP Guidelines"),
            mechanismSteps = listOf(
                PathwayStep("1. Intracellular Entry", "Lipophilic RIF enters host macrophages and bacilli"),
                PathwayStep("2. rpoB Binding", "Attaches to beta subunit of bacterial RNA polymerase"),
                PathwayStep("3. Transcription Block", "Halts mRNA chain elongation"),
                PathwayStep("4. Bactericidal Effect", "Protein synthesis stops in active & semi-dormant bacilli")
            ),
            searchTerms = listOf("rifampicin", "rifampin", "rif", "rpob", "rna polymerase", "orange urine", "enzyme inducer", "cyp3a4", "tb", "tuberculosis")
        ),
        DrugProfile(
            id = "pyrazinamide",
            genericName = "Pyrazinamide (PZA)",
            pharmacologicalClass = "Antimycobacterial — Acidic intracellular sterilising agent",
            classification = "First-line TB drug class (academic classification); nicotinamide analogue",
            mechanismOfAction = "Prodrug converted inside mycobacteria by pyrazinamidase (pncA) to pyrazinoic acid (POA). In acidic environments (such as macrophage phagolysosomes), POA accumulates, disrupting membrane potential, energy metabolism, and fatty acid/trans-translation processes.",
            pharmacodynamics = "Uniquely active at acidic pH against semi-dormant intracellular bacilli residing in caseous/inflamed lesions. Mutations in pncA abolish prodrug activation and cause resistance.",
            pharmacokinetics = "Well absorbed orally; distributes widely into tissues and CNS. Hepatically hydrolysed by microsomal deaminase and oxidised by xanthine oxidase; metabolites excreted renally.",
            educationalIndications = "Key textbook example of pH-dependent intracellular drug activation contributing to sterilising concepts in combination TB pharmacology.",
            adverseEffectConcepts = "Hepatotoxicity; hyperuricaemia (metabolites compete with uric acid secretion in renal tubules) leading to arthralgia/gout-flare concepts; nausea; photosensitivity.",
            contraindicationsPrecautions = "Severe hepatic disease and acute gout concepts; renal impairment warrants academic review of metabolite accumulation.",
            drugInteractionConcepts = "Combined hepatotoxic burden with other hepatically metabolised antimycobacterials; potential antagonism with uricosuric agents (probenecid concepts).",
            monitoringPrinciples = "Understanding hepatic symptom vigilance and clinical context of serum uric acid elevation (isolated asymptomatic elevation vs symptomatic arthralgia).",
            terminology = listOf("pncA", "Pyrazinoic acid", "Acidic pH trapping", "Hyperuricaemia", "Sterilising phase"),
            relatedClasses = listOf("Isoniazid", "Rifamycins", "Ethambutol"),
            relatedDiseaseIds = listOf("tb"),
            relatedPrincipleIds = listOf("absorption", "metabolism", "excretion", "antimicrobial_resistance"),
            references = listOf("WHO Consolidated Guidelines on Tuberculosis", "Zambia MoH NTLP Guidelines"),
            mechanismSteps = listOf(
                PathwayStep("1. Macrophage Uptake", "PZA enters acidic phagolysosomes containing TB bacilli"),
                PathwayStep("2. pncA Conversion", "Pyrazinamidase activates PZA to pyrazinoic acid"),
                PathwayStep("3. Acidic Trapping", "Protonated POA re-enters bacillus and accumulates"),
                PathwayStep("4. Energy Collapse", "Disrupts membrane energetics of dormant bacilli")
            ),
            searchTerms = listOf("pyrazinamide", "pza", "pnca", "hyperuricaemia", "gout", "tb", "tuberculosis", "acidic")
        ),
        DrugProfile(
            id = "ethambutol",
            genericName = "Ethambutol (EMB)",
            pharmacologicalClass = "Antimycobacterial — Arabinosyltransferase inhibitor",
            classification = "First-line TB drug class (academic classification)",
            mechanismOfAction = "Inhibits arabinosyltransferase (encoded by embB), preventing polymerisation of arabinogalactan and lipoarabinomannan — key structural polysaccharides anchoring mycolic acids in the mycobacterial cell wall.",
            pharmacodynamics = "Primarily bacteriostatic; studied for its role in preventing emergence of resistance to companion bactericidal drugs in combination therapy concepts.",
            pharmacokinetics = "Well absorbed orally; distributes well into most tissues, with limited CSF penetration unless meninges are inflamed. Excreted largely unchanged in urine (~80%), making renal function critical.",
            educationalIndications = "Academic example of combination resistance-prevention pharmacology and renal-clearance considerations in antimycobacterial teaching.",
            adverseEffectConcepts = "Dose- and duration-related retrobulbar optic neuritis presenting as decreased visual acuity or red-green colour-vision impairment concepts; hyperuricaemia; rash.",
            contraindicationsPrecautions = "Pre-existing optic neuritis or inability to report/test visual changes (academic paediatric counselling concept); caution in renal impairment.",
            drugInteractionConcepts = "Aluminium-containing antacids may reduce GI absorption if co-administered simultaneously.",
            monitoringPrinciples = "Baseline and periodic visual acuity and colour-vision awareness (Ishihara chart principle) and renal function assessment.",
            terminology = listOf("embB", "Arabinosyltransferase", "Arabinogalactan", "Optic neuritis", "Renal clearance"),
            relatedClasses = listOf("Isoniazid", "Rifamycins", "Pyrazinamide"),
            relatedDiseaseIds = listOf("tb"),
            relatedPrincipleIds = listOf("excretion", "clearance", "adr"),
            references = listOf("WHO Consolidated Guidelines on Tuberculosis", "Zambia MoH NTLP Guidelines"),
            mechanismSteps = listOf(
                PathwayStep("1. Wall Target", "Reaches outer mycobacterial cell-wall assembly site"),
                PathwayStep("2. embB Block", "Inhibits arabinosyltransferase enzyme"),
                PathwayStep("3. Weakened Anchor", "Arabinogalactan layer fails to polymerise properly"),
                PathwayStep("4. Resistance Guard", "Slows replication while companion drugs clear bacilli")
            ),
            searchTerms = listOf("ethambutol", "emb", "embb", "optic neuritis", "colour vision", "red green", "tb", "tuberculosis")
        ),
        DrugProfile(
            id = "artemether",
            genericName = "Artemether",
            pharmacologicalClass = "Artemisinin derivative — Endoperoxide antimalarial",
            classification = "Blood schizonticide (paired in ACT combinations)",
            mechanismOfAction = "Contains an endoperoxide bridge cleaved by haem iron released during Plasmodium haemoglobin digestion, generating carbon-centred free radicals that alkylate and damage parasite proteins and membranes.",
            pharmacodynamics = "Extremely rapid parasite clearance (fastest-acting blood schizonticide class). Very short half-life mandates pairing with a longer-acting partner drug in ACT concepts.",
            pharmacokinetics = "Rapidly absorbed orally (enhanced by fatty food) and metabolised via CYP3A4 to active dihydroartemisinin (DHA); very short elimination half-life (~1–3 hours).",
            educationalIndications = "Model compound for rapid biomass reduction paired with long-acting partner drugs to suppress resistance.",
            adverseEffectConcepts = "Generally well tolerated; GI upset, dizziness; rare delayed post-treatment haemolysis concept with parenteral artemisinin class.",
            contraindicationsPrecautions = "Hypersensitivity concepts; verify pregnancy trimester and severe-malaria guidance in current official MoH/WHO documents.",
            drugInteractionConcepts = "CYP3A4 substrate — strong inducers (e.g., rifampicin) may significantly reduce plasma exposure.",
            monitoringPrinciples = "Clinical and parasitological clearance awareness; review of interacting CYP3A4 inducers.",
            terminology = listOf("Endoperoxide bridge", "Free radicals", "ACT", "Dihydroartemisinin"),
            relatedClasses = listOf("Artesunate", "Lumefantrine"),
            relatedDiseaseIds = listOf("malaria"),
            relatedPrincipleIds = listOf("half_life", "bioavailability", "antimicrobial_resistance"),
            references = listOf("WHO Guidelines for Malaria", "Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("artemether", "artemisinin", "malaria", "act", "endoperoxide", "dha")
        ),
        DrugProfile(
            id = "lumefantrine",
            genericName = "Lumefantrine",
            pharmacologicalClass = "Arylaminoalcohol antimalarial (ACT partner)",
            classification = "Long-acting blood schizonticide",
            mechanismOfAction = "Inhibits formation of inert beta-haematin/haemozoin crystals inside the parasite food vacuole, causing toxic free haem accumulation and membrane lysis.",
            pharmacodynamics = "Slower onset than artemether, but prolonged systemic persistence clears residual parasites after the short-acting artemisinin clears.",
            pharmacokinetics = "Highly lipophilic; oral absorption increases markedly when taken with dietary lipids. High protein binding; hepatic CYP3A4 metabolism; long half-life (~3–6 days).",
            educationalIndications = "Textbook example of food-dependent bioavailability and pharmacokinetic mismatch protection in combination chemotherapy.",
            adverseEffectConcepts = "Headache, dizziness, GI upset, and potential QTc interval prolongation concept.",
            contraindicationsPrecautions = "Known congenital long-QT concepts or concomitant strong QT-prolonging drugs; severe CYP3A4 interactions.",
            drugInteractionConcepts = "CYP3A4 substrate and moderate CYP2D6 inhibitor; additive QT prolongation with certain macrolides/fluoroquinolones/antiarrhythmics.",
            monitoringPrinciples = "Understanding food-absorption teaching concepts and ECG/electrolyte awareness in cardiac-risk contexts.",
            terminology = listOf("Haemozoin", "Food-dependent absorption", "QTc prolongation", "Long half-life"),
            relatedClasses = listOf("Artemether", "Mefloquine", "Quinine"),
            relatedDiseaseIds = listOf("malaria"),
            relatedPrincipleIds = listOf("bioavailability", "half_life", "drug_interactions"),
            references = listOf("WHO Guidelines for Malaria", "Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("lumefantrine", "malaria", "coartem", "haemozoin", "qtc", "act")
        ),
        DrugProfile(
            id = "salbutamol",
            genericName = "Salbutamol (Albuterol)",
            pharmacologicalClass = "Short-acting beta-2 adrenergic agonist (SABA)",
            classification = "Sympathomimetic bronchodilator (Gs-coupled GPCR agonist)",
            mechanismOfAction = "Selectively activates beta-2 adrenergic receptors (Gs) on bronchial smooth muscle, stimulating adenylyl cyclase -> raising cAMP -> activating protein kinase A -> inhibiting myosin light-chain kinase and lowering intracellular Ca2+ -> bronchodilation.",
            pharmacodynamics = "Rapid onset of smooth-muscle relaxation via inhalation; minimal direct anti-inflammatory effect.",
            pharmacokinetics = "Inhaled route delivers drug directly to airway receptors with lower systemic exposure than oral routes; swallowed fraction undergoes first-pass hepatic conjugation.",
            educationalIndications = "Prototypical GPCR Gs-pathway bronchodilator illustrating local vs systemic exposure and receptor selectivity.",
            adverseEffectConcepts = "Dose-related beta-2 tremor (skeletal muscle), reflex/direct tachycardia (residual beta-1 spillover), headache, and transient hypokalaemia (Na+/K+-ATPase shift).",
            contraindicationsPrecautions = "Tachyarrhythmia concepts; excessive reliance on pure bronchodilation without addressing underlying airway inflammation.",
            drugInteractionConcepts = "Non-selective beta-blockers pharmacologically antagonise bronchodilation; loop/thiazide diuretics may compound hypokalaemia.",
            monitoringPrinciples = "Symptom relief concepts, inhaler/spacer technique education, heart rate and serum potassium awareness with heavy exposure.",
            terminology = listOf("GPCR", "Gs protein", "cAMP", "Beta-2 selectivity", "First-pass metabolism"),
            relatedClasses = listOf("LABA", "Antimuscarinics", "Inhaled corticosteroids"),
            relatedDiseaseIds = listOf("asthma"),
            relatedPrincipleIds = listOf("receptors", "agonists_antagonists", "bioavailability"),
            references = listOf("GINA Global Strategy for Asthma Management", "Zambia MoH Standard Treatment Guidelines"),
            mechanismSteps = listOf(
                PathwayStep("1. Beta-2 Binding", "Activates Gs-coupled receptor on airway smooth muscle"),
                PathwayStep("2. cAMP Surge", "Adenylyl cyclase converts ATP -> cAMP"),
                PathwayStep("3. PKA Activation", "Protein kinase A phosphorylates MLCK"),
                PathwayStep("4. Relaxation", "Reduced actin-myosin cross-bridging widens airways")
            ),
            searchTerms = listOf("salbutamol", "albuterol", "saba", "asthma", "bronchodilator", "beta 2", "camp", "gpcr")
        ),
        DrugProfile(
            id = "beclometasone",
            genericName = "Beclometasone",
            pharmacologicalClass = "Inhaled corticosteroid (ICS)",
            classification = "Glucocorticoid anti-inflammatory controller",
            mechanismOfAction = "Diffuses across cell membranes to bind intracellular glucocorticoid receptors; translocates to nucleus to repress NF-kB / pro-inflammatory cytokine genes and upregulate anti-inflammatory mediators, reducing eosinophilic airway inflammation and mucosal oedema.",
            pharmacodynamics = "Slow genomic onset; reduces airway hyperresponsiveness and structural remodelling concepts over time.",
            pharmacokinetics = "Inhaled delivery concentrates drug locally in lung tissue; prodrug activation (beclometasone dipropionate -> monopropionate) and hepatic first-pass inactivation limit systemic exposure.",
            educationalIndications = "Core pharmacology example of genomic nuclear-receptor signalling and topical-to-systemic selectivity via inhalation.",
            adverseEffectConcepts = "Local: oropharyngeal candidiasis and dysphonia. High prolonged exposure: potential HPA-axis suppression and bone-density concepts.",
            contraindicationsPrecautions = "Untreated active oral/pulmonary infections as an academic precaution concept.",
            drugInteractionConcepts = "Strong CYP3A4 inhibitors may increase systemic corticosteroid exposure.",
            monitoringPrinciples = "Rinsing mouth after inhalation concept (prevents candidiasis), spacer use, and growth-tracking principles in paediatrics.",
            terminology = listOf("Nuclear receptor", "NF-kB", "Genomic effect", "Candidiasis", "HPA axis"),
            relatedClasses = listOf("SABA", "LABA", "Systemic corticosteroids"),
            relatedDiseaseIds = listOf("asthma"),
            relatedPrincipleIds = listOf("receptors", "pharmacodynamics", "bioavailability"),
            references = listOf("GINA Global Strategy for Asthma Management"),
            searchTerms = listOf("beclometasone", "beclomethasone", "ics", "steroid", "asthma", "corticosteroid", "anti-inflammatory")
        ),
        DrugProfile(
            id = "enalapril",
            genericName = "Enalapril",
            pharmacologicalClass = "ACE inhibitor (RAAS blocker)",
            classification = "Prodrug antihypertensive & afterload reducer",
            mechanismOfAction = "Hydrolysed to active enalaprilat, which competitively inhibits angiotensin-converting enzyme (ACE), blocking conversion of angiotensin I to angiotensin II (vasoconstrictor + aldosterone trigger) and inhibiting bradykinin degradation.",
            pharmacodynamics = "Reduces systemic vascular resistance (afterload), decreases aldosterone-mediated sodium/water retention, and dilates the renal efferent arteriole (reducing intraglomerular pressure).",
            pharmacokinetics = "Oral prodrug converted by hepatic esterases to active enalaprilat; predominantly excreted unchanged via the kidneys.",
            educationalIndications = "Foundational cardiovascular/renal drug illustrating RAAS modulation, prodrug activation, and efferent arteriolar haemodynamics.",
            adverseEffectConcepts = "Dry persistent cough and rare angioedema (bradykinin accumulation), hyperkalaemia (lower aldosterone), hypotension, and acute GFR rise in bilateral renal artery stenosis.",
            contraindicationsPrecautions = "Pregnancy (foetal renal dysgenesis concept), history of angioedema, and bilateral renal artery stenosis.",
            drugInteractionConcepts = "Potassium-sparing diuretics/supplements increase hyperkalaemia risk; NSAIDs attenuate antihypertensive benefit and increase AKI risk ('triple whammy').",
            monitoringPrinciples = "Serum creatinine/eGFR, potassium trends, blood pressure response, and screening for cough/angioedema.",
            terminology = listOf("RAAS", "Bradykinin", "Efferent arteriole", "Angioedema", "Hyperkalaemia"),
            relatedClasses = listOf("ARBs", "CCBs", "Thiazides"),
            relatedDiseaseIds = listOf("hypertension"),
            relatedPrincipleIds = listOf("pharmacodynamics", "drug_interactions", "clearance", "adr"),
            references = listOf("WHO Guideline for Pharmacological Treatment of Hypertension", "Zambia MoH Standard Treatment Guidelines"),
            mechanismSteps = listOf(
                PathwayStep("1. Esterase Activation", "Liver converts enalapril prodrug -> enalaprilat"),
                PathwayStep("2. ACE Blockade", "Prevents Ang I -> Ang II & spares bradykinin"),
                PathwayStep("3. Lower Aldosterone", "Reduced Na+/water retention & K+ retention"),
                PathwayStep("4. Vasodilation", "Decreased SVR and efferent glomerular pressure")
            ),
            searchTerms = listOf("enalapril", "ace inhibitor", "acei", "raas", "cough", "bradykinin", "hypertension", "angioedema")
        ),
        DrugProfile(
            id = "amlodipine",
            genericName = "Amlodipine",
            pharmacologicalClass = "Dihydropyridine calcium channel blocker (CCB)",
            classification = "Vascular-selective L-type Ca2+ channel antagonist",
            mechanismOfAction = "Blocks L-type voltage-gated calcium channels preferentially in vascular smooth muscle cells, lowering intracellular Ca2+ and causing peripheral arterial vasodilation (decreased afterload).",
            pharmacodynamics = "Smooth gradual onset with minimal reflex tachycardia compared to short-acting dihydropyridines.",
            pharmacokinetics = "High oral bioavailability (~65–80%), extensive hepatic CYP3A4 metabolism, very long elimination half-life (~30–50 hours).",
            educationalIndications = "Classic example of vascular vs cardiac calcium channel selectivity and steady-state pharmacokinetics with long half-life.",
            adverseEffectConcepts = "Ankle/peripheral oedema (precapillary arteriolar dilation exceeding venular dilation), flushing, headache, dizziness.",
            contraindicationsPrecautions = "Severe hypotension or cardiogenic shock concepts.",
            drugInteractionConcepts = "CYP3A4 inhibitors (e.g., certain macrolides/azoles) increase plasma levels; additive BP lowering with other antihypertensives.",
            monitoringPrinciples = "Blood pressure trend and assessment for peripheral oedema vs true heart failure.",
            terminology = listOf("L-type Ca2+ channel", "Afterload", "Precapillary dilation", "Long half-life"),
            relatedClasses = listOf("Non-dihydropyridine CCBs", "ACE inhibitors", "Thiazides"),
            relatedDiseaseIds = listOf("hypertension"),
            relatedPrincipleIds = listOf("half_life", "pharmacodynamics", "metabolism"),
            references = listOf("WHO Guideline for Hypertension", "Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("amlodipine", "ccb", "calcium channel", "dihydropyridine", "hypertension", "oedema", "ankle")
        ),
        DrugProfile(
            id = "hydrochlorothiazide",
            genericName = "Hydrochlorothiazide (HCTZ)",
            pharmacologicalClass = "Thiazide diuretic",
            classification = "Distal convoluted tubule Na+/Cl- cotransporter inhibitor",
            mechanismOfAction = "Inhibits the NCC (Na+/Cl-) cotransporter in the early distal convoluted tubule, reducing sodium/water reabsorption initially and inducing long-term mild reduction in systemic vascular resistance.",
            pharmacodynamics = "Moderate natriuresis (ceiling lower than loop diuretics); enhances distal Ca2+ reabsorption (calcium-sparing effect).",
            pharmacokinetics = "Orally absorbed; secreted via organic anion transporters into proximal tubules to reach luminal site of action; excreted largely unchanged renally.",
            educationalIndications = "Core renal-cardiovascular teaching drug linking tubular transporter physiology to electrolyte outcomes.",
            adverseEffectConcepts = "Hypokalaemia, hyponatraemia, hyperuricaemia (gout concept), hypercalcaemia, mild hyperglycaemia/dyslipidaemia concepts.",
            contraindicationsPrecautions = "Anuria, severe electrolyte derangement, and sulfonamide allergy concepts.",
            drugInteractionConcepts = "Reduced lithium renal clearance (toxicity risk!); hypokalaemia sensitises myocardium to digoxin toxicity.",
            monitoringPrinciples = "Serum electrolytes (Na+, K+), creatinine, blood pressure, and uric acid/glucose awareness.",
            terminology = listOf("NCC cotransporter", "Natriuresis", "Hyperuricaemia", "Calcium-sparing"),
            relatedClasses = listOf("Loop diuretics", "Potassium-sparing diuretics", "ACE inhibitors"),
            relatedDiseaseIds = listOf("hypertension", "aki_diuretics"),
            relatedPrincipleIds = listOf("excretion", "drug_interactions", "adr"),
            references = listOf("WHO Guideline for Hypertension", "Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("hydrochlorothiazide", "hctz", "thiazide", "diuretic", "hypertension", "hypokalaemia", "ncc")
        ),
        DrugProfile(
            id = "furosemide",
            genericName = "Furosemide",
            pharmacologicalClass = "Loop diuretic ('high-ceiling' diuretic)",
            classification = "NKCC2 cotransporter inhibitor (thick ascending limb)",
            mechanismOfAction = "Reversibly inhibits the luminal Na+/K+/2Cl- (NKCC2) cotransporter in the thick ascending limb of the loop of Henle, abolishing the medullary osmotic gradient and promoting brisk natriuresis and water excretion.",
            pharmacodynamics = "Highest fractional sodium excretion among diuretic classes; also increases renal prostaglandin-mediated venodilation.",
            pharmacokinetics = "Variable oral bioavailability (~50%); highly protein bound; secreted into tubular lumen by organic anion transporters (competes with NSAIDs and uric acid).",
            educationalIndications = "Canonical nephron pharmacology drug explaining countercurrent multiplier disruption and tubular competition.",
            adverseEffectConcepts = "Hypokalaemia, hypomagnesaemia, contraction metabolic alkalosis, hypotension, hyperuricaemia, and reversible/permanent ototoxicity concept (high-dose/rapid IV).",
            contraindicationsPrecautions = "Anuria and severe uncorrected hypovolaemia/electrolyte depletion.",
            drugInteractionConcepts = "NSAIDs blunt diuretic efficacy; aminoglycosides compound ototoxicity; hypokalaemia raises digoxin arrhythmia risk.",
            monitoringPrinciples = "Daily fluid balance/weight concepts, serum electrolytes, renal function, and hearing awareness with high exposures.",
            terminology = listOf("NKCC2", "Medullary gradient", "Ototoxicity", "Metabolic alkalosis"),
            relatedClasses = listOf("Thiazides", "Spironolactone"),
            relatedDiseaseIds = listOf("aki_diuretics"),
            relatedPrincipleIds = listOf("excretion", "bioavailability", "distribution", "adr"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("furosemide", "lasix", "loop diuretic", "nkcc2", "oedema", "edema", "ototoxicity")
        ),
        DrugProfile(
            id = "omeprazole",
            genericName = "Omeprazole",
            pharmacologicalClass = "Proton pump inhibitor (PPI)",
            classification = "Irreversible gastric H+/K+-ATPase inhibitor",
            mechanismOfAction = "Weak-base prodrug that accumulates in acidic parietal-cell canaliculi, converts to an active sulphenamide, and forms a covalent disulphide bond irreversibly inhibiting the H+/K+-ATPase proton pump.",
            pharmacodynamics = "Prolonged suppression of gastric acid (24+ hours despite short plasma half-life!) until new proton pumps are synthesised ('hit-and-run' kinetics).",
            pharmacokinetics = "Enteric-coated to prevent premature gastric acid activation; hepatically metabolised primarily via CYP2C19 and CYP3A4.",
            educationalIndications = "Classic example of acid-trapping prodrug activation and covalent irreversible enzyme inhibition.",
            adverseEffectConcepts = "GI upset, headache; prolonged acid suppression concepts include reduced B12/Mg2+/Ca2+ absorption and enteric infection susceptibility.",
            contraindicationsPrecautions = "Investigating alarm features (weight loss, dysphagia, bleeding) rather than masking symptoms.",
            drugInteractionConcepts = "CYP2C19 inhibition can reduce bioactivation of clopidogrel; elevated gastric pH decreases absorption of pH-dependent drugs (e.g., certain antifungals).",
            monitoringPrinciples = "Reviewing ongoing indication duration and checking interacting CYP2C19/pH-dependent drugs.",
            terminology = listOf("H+/K+-ATPase", "Sulphenamide", "Irreversible inhibition", "CYP2C19"),
            relatedClasses = listOf("H2 receptor antagonists", "Antacids"),
            relatedDiseaseIds = listOf("peptic_ulcer"),
            relatedPrincipleIds = listOf("bioavailability", "metabolism", "drug_interactions"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("omeprazole", "ppi", "proton pump", "ulcer", "gerd", "acid", "cyp2c19")
        ),
        DrugProfile(
            id = "metformin",
            genericName = "Metformin",
            pharmacologicalClass = "Biguanide antihyperglycaemic",
            classification = "Insulin-sensitising oral agent",
            mechanismOfAction = "Activates AMP-activated protein kinase (AMPK)-related signalling and inhibits mitochondrial complex I, lowering hepatic gluconeogenesis, mildly reducing intestinal glucose absorption, and improving peripheral insulin sensitivity.",
            pharmacodynamics = "Lowers fasting and postprandial glucose without stimulating pancreatic beta-cell insulin secretion (minimal isolated hypoglycaemia risk).",
            pharmacokinetics = "Oral bioavailability ~50–60%; negligible plasma protein binding; NOT hepatically metabolised — excreted entirely unchanged via renal tubular secretion.",
            educationalIndications = "Benchmark metabolic pharmacology drug illustrating pure renal unchanged elimination and mitochondrial complex I concepts.",
            adverseEffectConcepts = "GI upset (nausea, diarrhoea, metallic taste), vitamin B12 depletion over time, and rare metformin-associated lactic acidosis (MALA) concept during severe tissue hypoxia/renal failure.",
            contraindicationsPrecautions = "Severe renal impairment (reduced eGFR) and acute hypoxic/shock states concepts.",
            drugInteractionConcepts = "Caution with iodinated contrast concepts (renal perfusion check) and drugs impairing renal elimination.",
            monitoringPrinciples = "Renal function (eGFR), periodic vitamin B12 awareness, and glycaemic trend concepts (HbA1c).",
            terminology = listOf("AMPK", "Gluconeogenesis", "Unchanged renal excretion", "Lactic acidosis"),
            relatedClasses = listOf("Insulin", "SGLT2 inhibitors", "Sulfonylureas"),
            relatedDiseaseIds = listOf("diabetes"),
            relatedPrincipleIds = listOf("excretion", "clearance", "bioavailability"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("metformin", "biguanide", "diabetes", "ampk", "lactic acidosis", "b12", "glucose")
        ),
        DrugProfile(
            id = "insulin_regular",
            genericName = "Insulin (Regular / Soluble)",
            pharmacologicalClass = "Peptide hormone — Insulin receptor agonist",
            classification = "Receptor tyrosine kinase (RTK) agonist",
            mechanismOfAction = "Binds extracellular alpha subunits of the tetrameric insulin receptor, triggering intracellular tyrosine kinase autophosphorylation -> IRS/PI3K/Akt cascade -> GLUT4 vesicle translocation to skeletal muscle/adipocyte membranes, glycogenesis, and inhibition of lipolysis/gluconeogenesis.",
            pharmacodynamics = "Anabolic hormone promoting cellular uptake of glucose, amino acids, and potassium (stimulates Na+/K+-ATPase).",
            pharmacokinetics = "Peptide destroyed by GI proteases -> requires parenteral delivery. Degraded by liver and kidneys.",
            educationalIndications = "Essential example of receptor tyrosine kinase signalling and membrane-transporter (GLUT4) regulation.",
            adverseEffectConcepts = "Hypoglycaemia (neuroglycopenic and autonomic warning signs), hypokalaemia, weight gain, local lipodystrophy.",
            contraindicationsPrecautions = "Baseline hypoglycaemia concepts; requires careful supervision and structured blood-glucose monitoring.",
            drugInteractionConcepts = "Beta-blockers may mask adrenergic hypoglycaemia warning symptoms (except sweating); corticosteroids antagonise glycaemic lowering.",
            monitoringPrinciples = "Blood glucose monitoring, potassium awareness during IV/acute concepts, and injection-site rotation.",
            terminology = listOf("RTK", "GLUT4", "PI3K/Akt", "Lipodystrophy", "Hypokalaemia"),
            relatedClasses = listOf("Metformin", "Basal/rapid insulin analogues"),
            relatedDiseaseIds = listOf("diabetes"),
            relatedPrincipleIds = listOf("receptors", "therapeutic_index", "pharmacodynamics"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("insulin", "glut4", "rtk", "diabetes", "hypoglycaemia", "potassium")
        ),
        DrugProfile(
            id = "carbamazepine",
            genericName = "Carbamazepine",
            pharmacologicalClass = "Antiseizure medication (Na+ channel blocker)",
            classification = "Narrow therapeutic index enzyme-inducing anticonvulsant",
            mechanismOfAction = "Binds preferentially to the inactivated state of voltage-gated sodium channels, prolonging refractory period and selectively dampening high-frequency repetitive neuronal firing.",
            pharmacodynamics = "Stabilises hyperexcitable neuronal membranes while permitting normal low-frequency signalling.",
            pharmacokinetics = "Hepatically metabolised by CYP3A4 to active carbamazepine-10,11-epoxide. Classic textbook example of **autoinduction** (induces its own metabolism over weeks, shortening its own half-life!).",
            educationalIndications = "Prototypical pharmacology model of use-dependent ion-channel blockade, autoinduction, and narrow therapeutic index.",
            adverseEffectConcepts = "Diplopia, ataxia, sedation, SIADH/hyponatraemia, aplastic anaemia/agranulocytosis concepts, and severe cutaneous reactions (SJS/TEN associated with HLA-B*1502).",
            contraindicationsPrecautions = "AV block, bone-marrow suppression history, and pregnancy teratogenicity risk concepts.",
            drugInteractionConcepts = "Potent CYP450 inducer reducing levels of oral contraceptives, warfarin, and many other drugs; macrolides/azoles inhibit its clearance causing toxicity.",
            monitoringPrinciples = "Therapeutic drug monitoring concepts, CBC/Na+/LFT trends, and screening for rash.",
            terminology = listOf("Autoinduction", "Use-dependent block", "SIADH", "Narrow therapeutic index", "SJS/TEN"),
            relatedClasses = listOf("Phenytoin", "Lamotrigine", "Valproate"),
            relatedDiseaseIds = listOf("epilepsy"),
            relatedPrincipleIds = listOf("therapeutic_index", "metabolism", "drug_interactions", "half_life"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("carbamazepine", "epilepsy", "seizure", "autoinduction", "sodium channel", "siadh", "sjs")
        ),
        DrugProfile(
            id = "warfarin",
            genericName = "Warfarin",
            pharmacologicalClass = "Oral anticoagulant — Vitamin K antagonist",
            classification = "VKORC1 inhibitor; narrow therapeutic index",
            mechanismOfAction = "Inhibits vitamin K epoxide reductase (VKORC1), preventing regeneration of reduced vitamin K required for hepatic gamma-carboxylation of clotting factors II, VII, IX, and X (plus anticoagulant proteins C and S).",
            pharmacodynamics = "Delayed onset reflecting half-lives of pre-formed circulating clotting factors; initial protein C drop produces a theoretical transient hypercoagulable window.",
            pharmacokinetics = "Almost completely absorbed; ~99% bound to plasma albumin (low volume of distribution); stereoselective CYP2C9 metabolism (S-enantiomer is far more potent).",
            educationalIndications = "Flagship pharmacology case study in plasma protein binding, genetic polymorphism (CYP2C9/VKORC1), and therapeutic index.",
            adverseEffectConcepts = "Major/minor haemorrhage, rare skin necrosis (protein C depletion concept), and teratogenicity (foetal warfarin syndrome).",
            contraindicationsPrecautions = "Pregnancy concepts, active major bleeding, and unmonitored clinical settings.",
            drugInteractionConcepts = "Extensive interactions: enzyme inhibitors/inducers (e.g., rifampicin reduces effect; metronidazole/amiodarone heighten bleeding), albumin displacement, antiplatelets, and fluctuating dietary vitamin K.",
            monitoringPrinciples = "INR (International Normalised Ratio) monitoring concept and vigilance for bleeding signs.",
            terminology = listOf("VKORC1", "Gamma-carboxylation", "Protein binding", "INR", "CYP2C9"),
            relatedClasses = listOf("Heparin / LMWH", "DOACs"),
            relatedDiseaseIds = listOf("thrombosis"),
            relatedPrincipleIds = listOf("therapeutic_index", "distribution", "drug_interactions", "pharmacokinetics"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("warfarin", "vkorc1", "vitamin k", "inr", "anticoagulant", "bleeding", "cyp2c9", "thrombosis")
        ),
        DrugProfile(
            id = "aspirin",
            genericName = "Aspirin (Acetylsalicylic Acid)",
            pharmacologicalClass = "Irreversible COX inhibitor / Antiplatelet & NSAID",
            classification = "Salicylate non-selective cyclooxygenase inhibitor",
            mechanismOfAction = "Irreversibly acetylates serine residues in COX-1 and COX-2. Anucleate platelets cannot resynthesise COX-1, halting thromboxane A2 (TXA2) production for the platelet's entire 7–10 day lifespan; nucleated endothelial cells regenerate COX/PGI2.",
            pharmacodynamics = "Displays dose-dependent pharmacology concepts (antiplatelet vs analgesic/antipyretic vs anti-inflammatory spectra).",
            pharmacokinetics = "Weak acid absorbed in stomach/small intestine; hydrolysed to salicylate; renal excretion increased by urinary alkalinisation (ion trapping concept!).",
            educationalIndications = "Landmark example of irreversible covalent inhibition, ion-trapping excretion, and zero-order kinetics at toxic exposures.",
            adverseEffectConcepts = "GI mucosal erosion/bleeding, tinnitus/salicylism, respiratory alkalosis/metabolic acidosis in toxicity, bronchospasm in aspirin-exacerbated respiratory disease, and Reye syndrome concept in children with viral illness.",
            contraindicationsPrecautions = "Peptic ulcer disease, bleeding disorders, and paediatric viral fever precautions.",
            drugInteractionConcepts = "Additive bleeding with anticoagulants/other NSAIDs; ibuprofen can sterically interfere with COX-1 binding site.",
            monitoringPrinciples = "GI protection awareness and monitoring for mucosal bleeding or tinnitus.",
            terminology = listOf("Acetylation", "TXA2", "Ion trapping", "Zero-order kinetics", "Reye syndrome"),
            relatedClasses = listOf("Ibuprofen", "Clopidogrel", "Warfarin"),
            relatedDiseaseIds = listOf("thrombosis", "msk_inflam"),
            relatedPrincipleIds = listOf("absorption", "excretion", "pharmacodynamics", "adr"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("aspirin", "asa", "salicylate", "txa2", "cox1", "antiplatelet", "ion trapping", "reye")
        ),
        DrugProfile(
            id = "ibuprofen",
            genericName = "Ibuprofen",
            pharmacologicalClass = "Non-selective NSAID",
            classification = "Reversible COX-1 / COX-2 inhibitor (propionic acid derivative)",
            mechanismOfAction = "Reversibly inhibits COX-1 and COX-2 enzymes, decreasing synthesis of prostaglandins that mediate pain sensitisation, fever, and inflammation.",
            pharmacodynamics = "Analgesic, antipyretic, and anti-inflammatory; reversible inhibition contrasts with aspirin's irreversible platelet effect.",
            pharmacokinetics = "Well absorbed orally; high plasma protein binding; hepatically metabolised via CYP2C9; excreted renally.",
            educationalIndications = "Key teaching contrast between reversible competitive and irreversible covalent enzyme inhibition.",
            adverseEffectConcepts = "Dyspepsia/GI ulceration, decreased renal blood flow (loss of prostaglandin-mediated afferent vasodilation), sodium retention, mild antiplatelet effect.",
            contraindicationsPrecautions = "Active peptic ulceration, severe renal failure, decompensated heart failure, and late-trimester pregnancy concepts.",
            drugInteractionConcepts = "'Triple whammy' AKI risk with ACE inhibitors + diuretics; impairs lithium excretion; additive GI bleeding with corticosteroids/anticoagulants.",
            monitoringPrinciples = "Awareness of GI bleeding signs, renal function, blood pressure, and shortest-effective-duration principles.",
            terminology = listOf("Reversible inhibition", "Afferent arteriole", "Triple whammy", "Prostaglandins"),
            relatedClasses = listOf("Aspirin", "COX-2 inhibitors", "Paracetamol"),
            relatedDiseaseIds = listOf("msk_inflam"),
            relatedPrincipleIds = listOf("pharmacodynamics", "drug_interactions", "adr"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("ibuprofen", "nsaid", "cox", "prostaglandin", "pain", "inflammation", "triple whammy")
        ),
        DrugProfile(
            id = "oxytocin",
            genericName = "Oxytocin",
            pharmacologicalClass = "Uterotonic — Oxytocin receptor agonist",
            classification = "Posterior pituitary nonapeptide hormone (Gq GPCR agonist)",
            mechanismOfAction = "Binds Gq-coupled oxytocin receptors on uterine myometrium -> phospholipase C -> IP3/DAG -> increased intracellular Ca2+ -> rhythmic coordinated smooth-muscle contraction compressing uterine blood vessels.",
            pharmacodynamics = "Uterine receptor density increases markedly near term under oestrogen influence (receptor upregulation concept).",
            pharmacokinetics = "Peptide degraded orally; given parenterally in supervised obstetric care; very short plasma half-life (~3–5 minutes).",
            educationalIndications = "Textbook demonstration of Gq-IP3 signalling and physiological hormone receptor upregulation.",
            adverseEffectConcepts = "Uterine hyperstimulation/tachysystole concept, hypotension, and ADH-like water retention/hyponatraemia at prolonged high volumes.",
            contraindicationsPrecautions = "Requires qualified obstetric supervision and cold-chain product-quality awareness.",
            drugInteractionConcepts = "Additive vasodilation or pressor interactions with certain anaesthetic/vasoactive agents.",
            monitoringPrinciples = "Supervised physiological haemodynamic, uterine-tone, and fluid-balance awareness.",
            terminology = listOf("Gq protein", "IP3/DAG", "Receptor upregulation", "Uterotonic"),
            relatedClasses = listOf("Prostaglandins", "Ergot alkaloids"),
            relatedDiseaseIds = listOf("reproductive", "repro_pph"),
            relatedPrincipleIds = listOf("receptors", "pharmacodynamics", "half_life"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("oxytocin", "uterotonic", "gq", "ip3", "pph", "reproductive", "labour")
        ),
        DrugProfile(
            id = "hydrocortisone_topical",
            genericName = "Hydrocortisone (Topical)",
            pharmacologicalClass = "Low-potency topical corticosteroid",
            classification = "Cutaneous anti-inflammatory glucocorticoid",
            mechanismOfAction = "Crosses keratinocyte and immune-cell membranes to activate cytosolic glucocorticoid receptors, suppressing local phospholipase A2 and pro-inflammatory cytokine gene transcription.",
            pharmacodynamics = "Mild anti-inflammatory, antipruritic, and local vasoconstrictor effects with lower atrophy risk than potent fluorinated steroids.",
            pharmacokinetics = "Percutaneous absorption depends on anatomical skin thickness (higher on face/eyelids/flexures), skin barrier damage, vehicle (ointment > cream), and occlusion.",
            educationalIndications = "Ideal dermatological example of how formulation, skin thickness, and occlusion shape local vs systemic absorption.",
            adverseEffectConcepts = "With excessive/prolonged use: epidermal thinning, striae, telangiectasia, worsened/masked superficial fungal infection (tinea incognito).",
            contraindicationsPrecautions = "Untreated bacterial, viral, or fungal skin infections without appropriate supervised diagnosis.",
            drugInteractionConcepts = "Minimal systemic interactions with appropriate limited topical exposure.",
            monitoringPrinciples = "Evaluating skin-barrier improvement, checking for secondary infection, and respecting site-appropriate potency.",
            terminology = listOf("Stratum corneum", "Vehicle potency", "Tinea incognito", "Percutaneous absorption"),
            relatedClasses = listOf("Beclometasone", "Topical calcineurin inhibitors"),
            relatedDiseaseIds = listOf("derm_eczema"),
            relatedPrincipleIds = listOf("absorption", "distribution", "adr"),
            references = listOf("Zambia MoH Standard Treatment Guidelines"),
            searchTerms = listOf("hydrocortisone", "topical", "steroid", "eczema", "dermatology", "skin", "tinea incognito")
        )
    )

    val drugs: List<DrugProfile> = (
        baseDrugs +
            DrugLibraryExpandedA.drugs +
            DrugLibraryExpandedB.drugs +
            DrugLibraryExpandedC.drugs
        ).distinctBy { it.id }

    @Volatile
    private var cloudDrugs: List<DrugProfile> = emptyList()

    fun setCloudDrugs(list: List<DrugProfile>) {
        cloudDrugs = list
    }

    val allDrugs: List<DrugProfile>
        get() = (drugs + cloudDrugs).distinctBy { it.id }

    val principles: List<PharmPrinciple> = listOf(
        PharmPrinciple("pharmacokinetics", "Pharmacokinetics (PK)", "What the body does to the drug — ADME.", "Covers the time course of drug concentration in plasma and tissues through absorption, distribution, metabolism, and excretion.", listOf("Determines onset, peak, and duration", "Includes F, Vd, CL, and t1/2")),
        PharmPrinciple("pharmacodynamics", "Pharmacodynamics (PD)", "What the drug does to the body.", "Describes biochemical and physiological effects, receptor interactions, signalling cascades, and concentration-effect relationships.", listOf("Connects molecular target to clinical effect", "Explains both therapeutic & adverse actions")),
        PharmPrinciple("absorption", "Drug Absorption", "Movement from site of administration into systemic circulation.", "Governed by lipid solubility, pKa/pH ionisation (Henderson–Hasselbalch), surface area, blood flow, and GI/formulation factors.", listOf("Unionised drug crosses membranes more easily", "Food and gastric pH can shift absorption"), listOf("lumefantrine", "aspirin", "hydrocortisone_topical")),
        PharmPrinciple("distribution", "Distribution", "Reversible transfer of drug from blood into tissues.", "Driven by blood flow, capillary permeability, plasma protein binding (albumin, alpha-1 acid glycoprotein), and tissue affinity.", listOf("Only unbound (free) drug is pharmacologically active", "Inflammation can increase CNS penetration"), listOf("warfarin", "furosemide")),
        PharmPrinciple("metabolism", "Metabolism (Biotransformation)", "Enzymatic conversion to more polar metabolites.", "Phase I (oxidation/reduction/hydrolysis — CYP450) introduces/exposes polar groups; Phase II (conjugation: glucuronidation, acetylation) increases water solubility. Genetic polymorphism (e.g., NAT2, CYP2C9) alters response.", listOf("Can activate prodrugs (isoniazid, enalapril)", "Induction accelerates clearance; inhibition raises toxicity"), listOf("isoniazid", "rifampicin", "carbamazepine"), listOf("tb")),
        PharmPrinciple("excretion", "Excretion", "Irreversible removal of drug/metabolites from the body.", "Primarily renal (glomerular filtration, active tubular secretion, passive reabsorption) and biliary/faecal; urinary pH affects reabsorption of weak acids/bases (ion trapping).", listOf("Weak acids trapped in alkaline urine (aspirin concept)", "Renally cleared drugs accumulate in CKD"), listOf("metformin", "ethambutol", "hydrochlorothiazide")),
        PharmPrinciple("bioavailability", "Bioavailability (F)", "Fraction of unchanged drug reaching systemic circulation.", "IV administration has F = 1.0 (100%). Oral F is reduced by incomplete GI absorption and hepatic first-pass metabolism.", listOf("F = AUC_oral / AUC_IV", "Inhaled/topical delivery minimises unwanted systemic F"), listOf("salbutamol", "lumefantrine", "omeprazole")),
        PharmPrinciple("first_pass", "First-Pass Metabolism", "Presystemic drug extraction in the gut wall and liver.", "Orally absorbed drugs pass through portal circulation to the liver before reaching systemic blood. High first-pass drugs (e.g., GTN, morphine, naloxone, budesonide) show low oral F or are designed for local/non-oral delivery.", listOf("Budesonide exploits high first-pass to reduce systemic steroid toxicity", "Sublingual/inhaled routes bypass hepatic first-pass"), listOf("budesonide", "glyceryl_trinitrate", "morphine", "naloxone")),
        PharmPrinciple("half_life", "Half-Life (t1/2)", "Time required for plasma drug concentration to fall by 50%.", "In first-order kinetics, t1/2 = (0.693 × Vd) / CL. Steady state is reached in approximately 4–5 half-lives.", listOf("Prolonged when Vd rises or CL falls", "Guides dosing-interval concepts & washout"), listOf("amlodipine", "artemether", "lumefantrine", "amiodarone")),
        PharmPrinciple("vd", "Volume of Distribution (Vd)", "Apparent volume relating amount of drug in body to plasma concentration.", "Vd = Amount in body / Plasma concentration. High albumin binding or hydrophilic drugs show small Vd; lipid-soluble/tissue-sequestered drugs show large Vd.", listOf("High Vd limits efficiency of dialysis removal", "Determines loading-dose concept")),
        PharmPrinciple("clearance", "Clearance (CL)", "Volume of plasma completely cleared of drug per unit time.", "CL = Rate of elimination / Plasma concentration. Total clearance is additive across organs (CL_renal + CL_hepatic + other).", listOf("Governs maintenance-rate concept", "First-order kinetics: constant fraction cleared per time"), listOf("ethambutol", "metformin", "enalapril")),
        PharmPrinciple("renal_clearance", "Renal Clearance & Adjustment", "Impact of GFR and tubular secretion on drug accumulation.", "Drugs excreted largely unchanged in urine (e.g., gentamicin, vancomycin, digoxin, gabapentin, metformin, ethambutol) accumulate dangerously in acute or chronic kidney disease unless carefully supervised.", listOf("Assess eGFR/creatinine before renally cleared agents", "Doxycycline and ceftriaxone offer non-renal clearance alternatives"), listOf("gentamicin", "vancomycin", "digoxin", "gabapentin")),
        PharmPrinciple("receptors", "Receptors & Interactions", "Macromolecular targets translating chemical binding into cellular signalling.", "Major families: ligand-gated ion channels (ms), GPCRs (sec–min), receptor tyrosine kinases (min–hr), and intracellular nuclear receptors (hr–days).", listOf("Selectivity reduces off-target effects", "Chronic exposure triggers up/downregulation"), listOf("salbutamol", "beclometasone", "insulin_regular", "oxytocin")),
        PharmPrinciple("selectivity", "Receptor & Species Selectivity", "Preferential binding to one target subtype or organism pathway.", "Selectivity is relative, not absolute — at high concentrations, selective drugs (e.g., β1-blockers) spill over to secondary receptors (β2 bronchospasm). Quaternary amines add anatomical selectivity by staying outside the CNS.", listOf("Higher dose reduces selectivity margin", "Chemical charge restricts blood-brain barrier entry"), listOf("metoprolol", "bisoprolol", "hyoscine_butylbromide", "aztreonam")),
        PharmPrinciple("agonists_antagonists", "Agonists & Antagonists", "Efficacy and affinity profiles at biological receptors.", "Full agonists yield maximal response; partial agonists have lower intrinsic efficacy; competitive antagonists shift dose-response curves right (surmountable); non-competitive lower Emax.", listOf("Affinity != Efficacy", "Reversible competitive block can be overcome by higher agonist"), listOf("salbutamol", "morphine", "naloxone", "atropine")),
        PharmPrinciple("desensitisation", "Tolerance & Desensitisation", "Diminished physiological response after repeated agonist exposure.", "Occurs via receptor phosphorylation/internalisation (β2-agonists), enzyme depletion (organic nitrate sulfhydryl groups), or homeostatic adaptation (opioids). Drug-free intervals help prevent nitrate tolerance.", listOf("Nitrate-free intervals preserve GTN efficacy", "Opioid tolerance spares constipation and miosis"), listOf("glyceryl_trinitrate", "salmeterol", "famotidine")),
        PharmPrinciple("autonomic_tone", "Autonomic Dual Innervation & Tone", "Baseline sympathetic vs parasympathetic balance on organs.", "Blocking the dominant baseline tone produces the biggest physiological shift (e.g., parasympathetic predominates at SA node/gut; sympathetic dominates vascular tone).", listOf("Ganglion/receptor block reveals opposite tone", "Explains reflex tachycardia vs bradycardia"), listOf("atropine", "prazosin", "propranolol")),
        PharmPrinciple("dose_response", "Dose–Response Concepts", "Graded vs quantal relationships linking exposure to effect.", "Potency reflects EC50 (horizontal position); Efficacy reflects Emax (maximal height). Quantal curves yield ED50, TD50, and LD50.", listOf("Higher potency does NOT mean greater maximum efficacy", "Useful for comparing drugs in the same class")),
        PharmPrinciple("therapeutic_index", "Therapeutic Index (TI)", "Safety margin separating effective and toxic exposures.", "TI = TD50 / ED50. Narrow TI drugs (e.g., warfarin, carbamazepine, theophylline, digoxin, gentamicin, vancomycin) show small margins between therapeutic benefit and toxicity.", listOf("Narrow TI warrants closer monitoring concepts", "Interactions rapidly destabilise narrow TI agents"), listOf("warfarin", "carbamazepine", "theophylline", "digoxin", "gentamicin")),
        PharmPrinciple("enzyme_inhibition", "Enzyme Inhibition", "Targeted blockade of metabolic or pathogen enzymes.", "Drugs may act reversibly (competitive: statins, famotidine) or irreversibly (covalent/suicide: omeprazole, aspirin, tazobactam). Inhibiting hepatic CYP450 enzymes raises plasma levels of co-administered substrates.", listOf("Irreversible inhibition lasts until new enzyme is synthesised", "CYP inhibition causes rapid toxicity rises"), listOf("omeprazole", "atorvastatin", "fluconazole", "aspirin")),
        PharmPrinciple("cyp_induction", "CYP450 Enzyme Induction", "Increased synthesis of hepatic drug-metabolising enzymes.", "Strong inducers (rifampicin, carbamazepine) accelerate clearance of substrates like hormonal contraceptives, warfarin, and ARVs — risking treatment failure. Induction develops over days to weeks.", listOf("Review ALL co-medications when starting inducers", "Carbamazepine autoinduces its own metabolism"), listOf("rifampicin", "carbamazepine")),
        PharmPrinciple("prodrugs", "Prodrugs & Bioactivation", "Inactive parent molecules converted in vivo to active metabolites.", "Enzymatic activation improves absorption (enalapril), targets tissues/pH (omeprazole, pyrazinamide), targets microbes (isoniazid, metronidazole), or depends on pharmacogenetics (codeine, tramadol).", listOf("Loss of activating enzyme causes failure/resistance (katG, pncA)", "CYP2D6 variability shifts prodrug response"), listOf("isoniazid", "enalapril", "omeprazole", "metronidazole", "azathioprine")),
        PharmPrinciple("pharmacogenetics", "Pharmacogenetics", "Inherited variation in drug-metabolising enzymes or targets.", "Polymorphisms in NAT2 (isoniazid acetylation), CYP2D6 (codeine/tramadol), CYP2C9/VKORC1 (warfarin), TPMT (azathioprine), G6PD (sulfonamides), and HLA-B*1502 (carbamazepine) explain inter-individual efficacy and toxicity.", listOf("Slow vs fast metabolisers alter drug safety", "Screening prevents severe predictable ADRs"), listOf("isoniazid", "codeine", "tramadol", "azathioprine", "cotrimoxazole")),
        PharmPrinciple("metabolism_toxicity", "Bioactivation Toxicity", "Formation of reactive toxic metabolites during Phase I metabolism.", "High-dose saturation of safe Phase II conjugation shunts drug into reactive intermediates (e.g., paracetamol -> CYP2E1 -> NAPQI depleting glutathione).", listOf("Antidote NAC replenishes hepatic glutathione", "Alcohol/malnutrition reduce protective stores"), listOf("paracetamol", "acetylcysteine")),
        PharmPrinciple("enterohepatic", "Enterohepatic Circulation", "Biliary excretion followed by intestinal reabsorption.", "Prolongs persistence of drugs and bile acids (e.g., rifampicin, ezetimibe, cholestyramine). Interrupting bile acid reabsorption lowers hepatic cholesterol via LDL-receptor upregulation.", listOf("Disrupts lipid absorption when blocked by sequestrants", "Extends apparent elimination half-life"), listOf("ezetimibe", "cholestyramine", "rifampicin")),
        PharmPrinciple("drug_interactions", "Drug Interactions", "Altered response when two or more substances co-exist.", "Pharmacokinetic (absorption/chelation, albumin displacement, CYP450 induction/inhibition, renal competition) vs Pharmacodynamic (synergy, antagonism, additive toxicity).", listOf("Rifampicin is a classic potent CYP inducer", "'Triple whammy': ACEI + diuretic + NSAID"), listOf("rifampicin", "warfarin", "ibuprofen", "enalapril")),
        PharmPrinciple("combination_therapy", "Combination Therapy Rationale", "Pairing drugs with complementary non-overlapping mechanisms.", "Used to suppress antimicrobial resistance (TB, malaria), achieve metabolic synergy (TMP-SMX, beta-lactam + BLI), or reduce single-drug toxicity with additive control (hypertension, heart failure, asthma).", listOf("Prevents single-mutation escape in TB/HIV", "Counters compensatory physiological feedback"), listOf("isoniazid", "cotrimoxazole", "piperacillin_tazobactam", "sacubitril_valsartan")),
        PharmPrinciple("antimicrobial_resistance", "Antimicrobial Resistance (AMR)", "Heritable reduction in microbial susceptibility.", "Mechanisms include enzymatic inactivation, target modification (rpoB, inhA, PBP2a), impaired prodrug activation (katG, pncA), efflux pumps, and decreased permeability.", listOf("Combination therapy lowers spontaneous resistance probability", "Incomplete exposure selects resistant subpopulations"), listOf("isoniazid", "rifampicin", "pyrazinamide", "meropenem"), listOf("tb", "malaria", "antibiotics")),
        PharmPrinciple("drug_resistance", "Antimicrobial Resistance Mechanisms", "Molecular routes by which pathogens evade antimicrobials.", "Includes β-lactamases/ESBL/carbapenemases, target mutations (mecA PBP2a, gyrase, rpoB, D-Ala-D-Lac), efflux pumps, porin loss, and lost prodrug activation.", listOf("Stewardship slows selection of resistant clones", "Pair with the Health Education AMR module"), listOf("amoxicillin", "ceftriaxone", "vancomycin", "bedaquiline"), listOf("antibiotics", "tb")),
        PharmPrinciple("monitoring_concepts", "Clinical & Lab Monitoring Concepts", "Structured surveillance for efficacy, adherence & toxicity.", "Focuses on target organ toxicity (LFTs, eGFR, electrolytes, CBC), narrow-index TDM (AUC/trough for vancomycin/gentamicin, INR for warfarin), ECG QTc checks, and visual/auditory safety.", listOf("Prevention beats late reversal of organ injury", "Baseline labs help attribute subsequent ADRs"), listOf("warfarin", "gentamicin", "vancomycin", "amiodarone", "azathioprine")),
        PharmPrinciple("adr", "Adverse Drug Reactions (ADRs)", "Unintended harmful responses at therapeutic exposure.", "Type A (Augmented — predictable, dose-related, e.g., tremor/hypokalaemia) vs Type B (Bizarre — idiosyncratic/immune, e.g., SJS/TEN, angioedema).", listOf("Majority of ADRs are Type A", "Recognising class mechanisms predicts ADRs"), listOf("enalapril", "furosemide", "ibuprofen", "isoniazid")),
        PharmPrinciple("pharmacovigilance", "Pharmacovigilance", "Science of detecting, assessing, understanding, and preventing ADRs.", "Involves spontaneous reporting, signal detection, risk–benefit evaluation, and post-marketing surveillance (Phase IV) to protect populations.", listOf("Clinical trials cannot detect rare/delayed ADRs", "Reporting strengthens national safety monitoring"), listOf("rifampicin", "carbamazepine"))
    )

    val guidelines: List<GuidelineRef> = listOf(
        GuidelineRef(
            id = "zambia_stg",
            title = "Zambia Standard Treatment Guidelines, Essential Medicines List & Essential Laboratory Supplies",
            organisation = "Ministry of Health — Republic of Zambia",
            jurisdiction = "Zambia",
            publicationDate = "Check latest MoH edition",
            lastReviewDate = "Verify on official portal",
            sourceUrl = "https://www.moh.gov.zm",
            reviewStatus = "Verify current edition",
            note = "Consult the official Ministry of Health portal for the current published national edition. Do not rely on static summaries for patient care."
        ),
        GuidelineRef(
            id = "zambia_ntlp",
            title = "National Tuberculosis and Leprosy Programme (NTLP) Guidelines",
            organisation = "Ministry of Health — Republic of Zambia",
            jurisdiction = "Zambia",
            publicationDate = "Check latest NTLP edition",
            lastReviewDate = "Verify on official portal",
            sourceUrl = "https://www.moh.gov.zm",
            reviewStatus = "Verify current edition",
            note = "Authoritative national source for TB screening, diagnosis, and supervised treatment policy in Zambia."
        ),
        GuidelineRef(
            id = "who_tb_consolidated",
            title = "WHO Consolidated Guidelines on Tuberculosis",
            organisation = "World Health Organization (WHO)",
            jurisdiction = "International",
            publicationDate = "Living guideline modules",
            lastReviewDate = "Verify latest module online",
            sourceUrl = "https://www.who.int/teams/global-tuberculosis-programme/tb-reports",
            reviewStatus = "Living guidance — check online",
            note = "International reference modules for TB prevention, diagnosis, drug-susceptible and drug-resistant TB pharmacology."
        ),
        GuidelineRef(
            id = "who_malaria",
            title = "WHO Guidelines for Malaria",
            organisation = "World Health Organization (WHO)",
            jurisdiction = "International",
            publicationDate = "Living guideline",
            lastReviewDate = "Verify latest update online",
            sourceUrl = "https://www.who.int/teams/global-malaria-programme/guidelines-for-malaria",
            reviewStatus = "Living guidance — check online",
            note = "Dynamic international reference; confirm current national adaptation for clinical decisions."
        ),
        GuidelineRef(
            id = "gina_asthma",
            title = "Global Strategy for Asthma Management and Prevention (GINA)",
            organisation = "Global Initiative for Asthma",
            jurisdiction = "International",
            publicationDate = "Annual updates",
            lastReviewDate = "Verify current annual report",
            sourceUrl = "https://ginasthma.org/reports/",
            reviewStatus = "Updated annually — verify online",
            note = "International educational reference explaining airway inflammation control and bronchodilator strategy."
        ),
        GuidelineRef(
            id = "who_htn",
            title = "WHO Guideline for the Pharmacological Treatment of Hypertension in Adults",
            organisation = "World Health Organization (WHO)",
            jurisdiction = "International",
            publicationDate = "2021 (verify updates)",
            lastReviewDate = "Verify online",
            sourceUrl = "https://www.who.int/publications/i/item/9789240033986",
            reviewStatus = "Verify current edition",
            note = "Educational international reference on antihypertensive class evidence and monitoring principles."
        )
    )

    val suggestions: List<String> = listOf(
        "Autonomic", "Tuberculosis", "Asthma", "Antibiotics", "Beta-blocker",
        "Heart failure", "Antiarrhythmic", "Angina", "Statin", "Peptic ulcer",
        "Antiemetic", "IBD", "Antifungal", "Opioid", "Amoxicillin",
        "Vancomycin", "Morphine", "Atropine", "Ondansetron", "Fluconazole",
        "AMR", "Metformin", "Warfarin", "Pharmacogenetics"
    )

    fun drugById(id: String): DrugProfile? = allDrugs.find { it.id == id }
    fun diseaseById(id: String): DiseaseTopic? = diseaseTopics.find { it.id == id }
    fun principleById(id: String): PharmPrinciple? = principles.find { it.id == id }
    fun guidelineById(id: String): GuidelineRef? = guidelines.find { it.id == id }

    /** Fuzzy Levenshtein distance for typo-tolerant matching on tokens >= 4 chars. */
    private fun editDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = IntArray(n + 1) { it }
        for (i in 1..m) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..n) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[n]
    }

    private fun fieldScore(query: String, tokens: List<String>, text: String, weight: Int): Int {
        val lower = text.lowercase()
        if (lower.isBlank()) return 0
        if (lower == query) return weight * 4
        if (lower.startsWith(query)) return weight * 3
        if (lower.contains(query)) return weight * 2
        val words = lower.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
        var score = 0
        for (tok in tokens) {
            if (tok.length < 2) continue
            if (words.any { it == tok }) {
                score += weight
            } else if (words.any { it.startsWith(tok) }) {
                score += (weight * 3) / 4
            } else if (tok.length >= 5) {
                val maxDist = if (tok.length >= 8) 2 else 1
                if (words.any { it.length >= 4 && editDistance(tok, it) <= maxDist }) {
                    score += weight / 2
                }
            }
        }
        return score
    }

    fun search(
        rawQuery: String,
        categoryFilter: String = "ALL",
        classFilter: String = "ALL",
        subjectFilter: String = "ALL"
    ): List<DrugSearchHit> {
        val q = rawQuery.trim().lowercase()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        val results = mutableListOf<DrugSearchHit>()

        // Diseases
        for (dt in diseaseTopics) {
            if (categoryFilter != "ALL" && dt.categoryId != categoryFilter) continue
            var score = if (q.isEmpty()) 10 else 0
            if (q.isNotEmpty()) {
                score += fieldScore(q, tokens, dt.title, 40)
                score += dt.abbreviations.sumOf { fieldScore(q, tokens, it, 45) }
                score += dt.searchTerms.sumOf { fieldScore(q, tokens, it, 22) }
                score += fieldScore(q, tokens, dt.overview, 10)
                score += fieldScore(q, tokens, dt.pharmacologyRationale, 8)
                score += fieldScore(q, tokens, dt.comparisonSummary, 10)
                score += dt.keyDrugClasses.sumOf { fieldScore(q, tokens, it, 12) }
                score += dt.adverseEffectConcepts.sumOf { fieldScore(q, tokens, it, 8) }
                score += dt.precautionConcepts.sumOf { fieldScore(q, tokens, it, 6) }
                score += dt.references.sumOf { fieldScore(q, tokens, it, 4) }
            }
            if (score > 0 && classFilter == "ALL") {
                results.add(DrugSearchHit.DiseaseHit(dt, score))
            }
        }

        // Drugs (built-in + Admin-published cloud drugs)
        for (dr in allDrugs) {
            val matchesCat = categoryFilter == "ALL" || dr.relatedDiseaseIds.any { diseaseById(it)?.categoryId == categoryFilter }
            val matchesClass = classFilter == "ALL" ||
                dr.pharmacologicalClass.contains(classFilter, ignoreCase = true) ||
                dr.subclass.contains(classFilter, ignoreCase = true)
            val matchesSub = subjectFilter == "ALL" || dr.subject.equals(subjectFilter, ignoreCase = true)
            if (!matchesCat || !matchesClass || !matchesSub) continue
            var score = if (q.isEmpty()) 8 else 0
            if (q.isNotEmpty()) {
                score += fieldScore(q, tokens, dr.genericName, 48)
                score += fieldScore(q, tokens, dr.pharmacologicalClass, 30)
                score += fieldScore(q, tokens, dr.subclass, 26)
                score += fieldScore(q, tokens, dr.classification, 20)
                score += dr.searchTerms.sumOf { fieldScore(q, tokens, it, 22) }
                score += dr.terminology.sumOf { fieldScore(q, tokens, it, 16) }
                score += dr.relatedClasses.sumOf { fieldScore(q, tokens, it, 12) }
                score += fieldScore(q, tokens, dr.mechanismOfAction, 12)
                score += fieldScore(q, tokens, dr.molecularTargets, 14)
                score += fieldScore(q, tokens, dr.pharmacologicalComparisons, 10)
                score += fieldScore(q, tokens, dr.pharmacodynamics, 8)
                score += fieldScore(q, tokens, dr.pharmacokinetics, 8)
                score += fieldScore(q, tokens, dr.educationalIndications, 10)
                score += fieldScore(q, tokens, dr.adverseEffectConcepts, 8)
                score += fieldScore(q, tokens, dr.contraindicationsPrecautions, 6)
                score += fieldScore(q, tokens, dr.drugInteractionConcepts, 6)
                score += fieldScore(q, tokens, dr.monitoringPrinciples, 5)
            }
            if (score > 0) {
                results.add(DrugSearchHit.DrugHit(dr, score))
            }
        }

        // Principles
        if (categoryFilter == "ALL" && classFilter == "ALL") {
            for (pr in principles) {
                var score = if (q.isEmpty()) 4 else 0
                if (q.isNotEmpty()) {
                    score += fieldScore(q, tokens, pr.title, 36)
                    score += fieldScore(q, tokens, pr.summary, 18)
                    score += fieldScore(q, tokens, pr.explanation, 10)
                    score += pr.keyTakeaways.sumOf { fieldScore(q, tokens, it, 8) }
                }
                if (score > 0) results.add(DrugSearchHit.PrincipleHit(pr, score))
            }
            for (gl in guidelines) {
                var score = if (q.isEmpty()) 2 else 0
                if (q.isNotEmpty()) {
                    score += fieldScore(q, tokens, gl.title, 28)
                    score += fieldScore(q, tokens, gl.organisation, 14)
                    score += fieldScore(q, tokens, gl.jurisdiction, 12)
                }
                if (score > 0) results.add(DrugSearchHit.GuidelineHit(gl, score))
            }
        }

        return results.sortedByDescending { it.score }
    }

    fun availableDrugClasses(): List<String> = listOf(
        "Muscarinic", "Cholinesterase", "Beta-Blocker", "Beta-2", "Alpha", "Antihistamine",
        "Decongestant", "Antitussive", "Expectorant", "Mucolytic", "Corticosteroid",
        "Antimycobacterial", "Penicillin", "Cephalosporin", "Carbapenem", "Monobactam",
        "Macrolide", "Tetracycline", "Aminoglycoside", "Fluoroquinolone", "Glycopeptide",
        "Lincosamide", "Oxazolidinone", "Nitroimidazole", "Sulfonamide",
        "Antifungal", "Triazole", "Polyene", "Echinocandin", "Allylamine",
        "ACE Inhibitor", "ARB", "Calcium Channel Blocker", "Diuretic", "ARNI", "SGLT2",
        "Antiarrhythmic", "Nitrate", "Statin", "Fibrate", "PCSK9",
        "Proton Pump", "H2 Receptor", "Antacid", "Mucosal Protectant", "Antiemetic",
        "5-HT3", "Aminosalicylate", "Immunomodulator", "Biologic", "Laxative",
        "Antimotility", "Antispasmodic", "NSAID", "Opioid", "Adjuvant",
        "Biguanide", "Insulin", "Antiseizure", "Anticoagulant", "Uterotonic"
    )
}
