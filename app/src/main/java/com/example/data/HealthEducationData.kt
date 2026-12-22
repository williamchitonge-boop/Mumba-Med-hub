package com.example.data

import kotlin.math.min

data class HealthEducationTopic(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val overview: String,
    val causesOrTransmission: List<String>,
    val riskFactors: List<String>,
    val preventionStrategies: List<String>,
    val publicHealthImportance: String,
    val misconceptions: List<Pair<String, String>>,
    val keyLearningPoints: List<String>,
    val diagramKey: String = "",
    val sourceMetadata: String,
    val reviewStatus: String = "Educational summary — awaiting clinical/public health faculty review",
    val searchTerms: List<String> = emptyList(),
    val abbreviations: List<String> = emptyList(),
    val relatedDrugIds: List<String> = emptyList(),
    val relatedDiseaseIds: List<String> = emptyList()
)

object HealthEducationData {

    const val DISCLAIMER =
        "Public health & preventive medicine educational resource only. Always verify national Ministry of Health and WHO technical guidance for clinical or outbreak response decisions."

    val categories: List<String> = listOf(
        "ALL",
        "Infectious Prevention",
        "Respiratory Health",
        "Vector & Waterborne",
        "Community & Maternal"
    )

    val topics: List<HealthEducationTopic> = listOf(
        HealthEducationTopic(
            id = "amr_education",
            category = "Infectious Prevention",
            title = "Antimicrobial Resistance (AMR)",
            subtitle = "Why antibiotics fail, how resistance spreads, and stewardship",
            overview = "Antimicrobial resistance (AMR) occurs when bacteria, viruses, fungi, or parasites evolve mechanisms that allow them to survive medicines previously capable of killing or inhibiting them. AMR turns routine infections into difficult-to-treat, costly, and potentially fatal illnesses across hospitals and communities.",
            causesOrTransmission = listOf(
                "Natural genetic mutation and horizontal gene transfer (plasmids, transposons, bacteriophages) between bacteria",
                "Selective pressure from unnecessary antibiotic exposure (e.g., treating viral colds/flu with antibacterials)",
                "Incomplete, sub-therapeutic, or poor-quality antimicrobial courses allowing partially resistant survivors to multiply",
                "Transmission of resistant organisms via contaminated hands, surfaces, water, and agricultural/One Health pathways"
            ),
            riskFactors = listOf(
                "Self-medication and unregulated over-the-counter antibiotic access",
                "Inadequate infection prevention and control (IPC) in healthcare facilities",
                "Overcrowding, poor sanitation, and contaminated water increasing infection burden",
                "Non-prescribed agricultural antimicrobial use driving environmental resistance reservoirs"
            ),
            preventionStrategies = listOf(
                "Use antibiotics strictly when indicated under qualified clinical guidance — never for uncomplicated viral illnesses",
                "Complete prescribed courses as advised and avoid sharing or saving leftover antibiotics",
                "Hand hygiene, safe sanitation, clean water, and facility IPC to prevent infections before drugs are needed",
                "Vaccination programmes to reduce both primary bacterial infections and secondary antibiotic demand",
                "Hospital antimicrobial stewardship (culture-guided narrowing, de-escalation, local antibiograms)"
            ),
            publicHealthImportance = "AMR undermines modern surgery, cancer chemotherapy, neonatal care, TB/HIV control, and routine maternal delivery. Preserving existing antimicrobials is an urgent global and national priority under the WHO Global Action Plan and One Health framework.",
            misconceptions = listOf(
                "\"My body becomes resistant to antibiotics.\"" to "People do not become resistant — bacteria and microbes acquire resistance genes and can spread from person to person.",
                "\"Leftover antibiotics help prevent future colds.\"" to "Colds are caused by viruses, not bacteria. Taking leftover antibiotics kills normal protective flora and selects resistant bacteria.",
                "\"Stopping early when feeling better is safer.\"" to "Prematurely stopping an indicated course can leave hardier subpopulations alive to rebound and mutate."
            ),
            keyLearningPoints = listOf(
                "Four classic bacterial AMR mechanisms: enzymatic destruction (β-lactamases), target modification (MRSA PBP2a, rpoB), efflux pumps, and decreased porin permeability",
                "WHO AWaRe classification guides stewardship: Access, Watch, and Reserve groups",
                "Infection prevention (WASH + vaccines) is the most scalable defence against AMR"
            ),
            diagramKey = "amr_mechanisms",
            sourceMetadata = "Aligned with WHO Global Action Plan on AMR & WHO AWaRe Concepts (check current editions online)",
            searchTerms = listOf("amr", "antimicrobial resistance", "superbug", "stewardship", "antibiotic resistance", "mrsa", "esbl", "aware", "one health"),
            abbreviations = listOf("AMR", "IPC", "WASH", "AWaRe"),
            relatedDrugIds = listOf("amoxicillin", "ciprofloxacin", "meropenem", "vancomycin"),
            relatedDiseaseIds = listOf("antibiotics", "tb")
        ),
        HealthEducationTopic(
            id = "pneumonia_resp",
            category = "Respiratory Health",
            title = "Pneumonia & Respiratory Health",
            subtitle = "Transmission, indoor air risks, vaccines & busting the cold-weather myth",
            overview = "Pneumonia is an acute lower respiratory tract infection causing inflammation and fluid/pus accumulation inside the pulmonary alveoli, impairing oxygen exchange. It is caused by pathogens — bacteria (e.g., Streptococcus pneumoniae), viruses (RSV, influenza, SARS-CoV-2), or fungi — NOT by cold temperatures alone.",
            causesOrTransmission = listOf(
                "Inhalation of infectious respiratory droplets or aerosols released by coughing, sneezing, or talking",
                "Micro-aspiration of colonising upper-airway flora into lower lungs when local defences are weakened",
                "Secondary bacterial pneumonia following viral respiratory tract infections",
                "Rarely, haematogenous spread from distant bloodstream infection"
            ),
            riskFactors = listOf(
                "Indoor air pollution (solid biomass smoke, charcoal cooking in poorly ventilated rooms) and tobacco smoke",
                "Malnutrition, lack of exclusive breastfeeding in infancy, and vitamin A/zinc deficiencies",
                "Incomplete childhood or adult immunisation (PCV, Hib, measles, influenza, pertussis)",
                "Immunosuppression (HIV, diabetes, chronic lung/heart disease) and extremes of age",
                "Overcrowded indoor spaces facilitating rapid droplet transmission"
            ),
            preventionStrategies = listOf(
                "Routine immunisation: Pneumococcal conjugate vaccine (PCV), Haemophilus influenzae type b (Hib), measles, pertussis, and seasonal influenza",
                "Reducing household air pollution via improved ventilation and cleaner cooking fuels",
                "Exclusive breastfeeding for the first 6 months and balanced childhood nutrition",
                "Frequent handwashing, cough/sneeze etiquette, and avoiding tobacco smoke exposure",
                "Early recognition of danger signs (fast breathing, lower chest wall indrawing, hypoxia/cyanosis, lethargy) for prompt clinical assessment"
            ),
            publicHealthImportance = "Pneumonia remains a leading preventable cause of under-five mortality globally and across sub-Saharan Africa. Combining vaccines, clean household air, nutrition, and early care-seeking sharply lowers morbidity and death.",
            misconceptions = listOf(
                "\"Cold weather, wet hair, or going outside without a jacket directly causes pneumonia.\"" to "FACT CHECK: Cold air itself CANNOT create an infection. Pneumonia is caused by bacteria, viruses, or fungi. Cases spike in cold or rainy seasons mainly because people crowd indoors with closed windows — raising droplet transmission — and dry/cold air may transiently slow nasal mucociliary clearance.",
                "\"Every cough or runny nose requires an antibiotic.\"" to "Most mild upper respiratory infections are viral and self-limiting; unnecessary antibiotics drive AMR without speeding viral recovery."
            ),
            keyLearningPoints = listOf(
                "Always separate direct microbial causes (pathogens) from environmental predisposing factors (smoke, crowding, poor ventilation)",
                "PCV and Hib vaccines target two of the historically deadliest bacterial causes of childhood pneumonia",
                "Community education correcting the cold-weather myth encourages ventilation and immunisation instead of ineffective remedies"
            ),
            diagramKey = "respiratory_spread",
            sourceMetadata = "WHO/UNICEF Integrated Global Action Plan for Pneumonia and Diarrhoea (GAPPD) concepts",
            searchTerms = listOf("pneumonia", "cold weather myth", "respiratory", "cough", "pcv", "hib", "ventilation", "biomass smoke", "indoor air", "droplet"),
            abbreviations = listOf("PCV", "Hib", "RSV", "GAPPD"),
            relatedDrugIds = listOf("amoxicillin", "azithromycin", "ceftriaxone"),
            relatedDiseaseIds = listOf("antibiotics", "asthma")
        ),
        HealthEducationTopic(
            id = "mosquitoes_vector",
            category = "Vector & Waterborne",
            title = "Mosquitoes & Mosquito-Borne Diseases",
            subtitle = "Life cycle, malaria/arbovirus vectors & integrated control",
            overview = "Mosquitoes act as biological vectors transmitting high-burden pathogens including Malaria (Plasmodium spp. via female Anopheles), Dengue, Zika, Chikungunya, and Yellow Fever (Aedes spp.), and Lymphatic Filariasis (Culex/Anopheles). Only female mosquitoes take blood meals to obtain protein for egg development.",
            causesOrTransmission = listOf(
                "Biological transmission: pathogen replicates or completes developmental stages inside the mosquito before entering a new host via saliva during biting",
                "Aquatic breeding: females lay eggs in stagnant water (Anopheles favours clean sunlit pools; Aedes breeds in small artificial containers/tyres/flowerpots; Culex prefers polluted drains)",
                "Biting rhythms differ by species: Anopheles typically bites dusk-to-dawn indoors/outdoors; Aedes bites mainly during daylight hours"
            ),
            riskFactors = listOf(
                "Standing rainwater, uncovered water-storage drums, clogged gutters, discarded tyres, and poor drainage",
                "Sleeping without intact insecticide-treated nets (ITNs/LLINs)",
                "Unscreened windows/doors and outdoor evening exposure in endemic regions",
                "Warm, humid climates and seasonal rainfall expanding aquatic larval habitats"
            ),
            preventionStrategies = listOf(
                "Insecticide-Treated Nets (ITNs/LLINs) every night — protects against night-biting Anopheles and provides community killing effect",
                "Indoor Residual Spraying (IRS) on interior walls where mosquitoes rest after blood meals",
                "Environmental source reduction: drain standing water, cover water jars, clear gutters, dispose of old tyres/cans weekly to break the 7–14 day egg-to-adult cycle",
                "Personal protection: protective clothing, window screens, and evidence-based topical repellents (especially for day-biting Aedes)",
                "Prompt parasitological testing and supervised care for febrile illness in endemic areas"
            ),
            publicHealthImportance = "Vector-borne diseases disproportionately affect tropical regions and children/pregnant women. Integrated Vector Management (IVM) combines physical, biological, environmental, and chemical tools while tracking insecticide resistance.",
            misconceptions = listOf(
                "\"All mosquitoes bite only at night, so daytime protection doesn't matter.\"" to "Aedes species (dengue, yellow fever, chikungunya) bite actively during early morning and late afternoon daylight hours.",
                "\"Cutting grass alone eliminates malaria.\"" to "Adult mosquitoes rest in shaded vegetation, but breeding strictly requires standing water. Eliminating aquatic larval sites is far more impactful."
            ),
            keyLearningPoints = listOf(
                "Four life-cycle stages: Egg -> Larva -> Pupa (all aquatic!) -> Flying Adult",
                "Interrupting stagnant water breaks transmission at the immobile larval stage before adults emerge",
                "Different vector genera have distinct breeding habitats and biting times — tailor prevention accordingly"
            ),
            diagramKey = "mosquito_lifecycle",
            sourceMetadata = "WHO Vector-Borne Diseases & Global Technical Strategy for Malaria concepts",
            searchTerms = listOf("mosquito", "malaria", "anopheles", "aedes", "culex", "dengue", "yellow fever", "itn", "irs", "breeding", "larva", "stagnant water", "vector"),
            abbreviations = listOf("ITN", "LLIN", "IRS", "IVM"),
            relatedDrugIds = listOf("artemether", "lumefantrine"),
            relatedDiseaseIds = listOf("malaria")
        ),
        HealthEducationTopic(
            id = "sanitation_hygiene",
            category = "Vector & Waterborne",
            title = "Sanitation, Hygiene & WASH",
            subtitle = "Interrupting faecal–oral transmission via the F-diagram barriers",
            overview = "Water, Sanitation, and Hygiene (WASH) interventions prevent enteric, parasitic, and respiratory infections by stopping pathogens present in human faeces from entering new hosts through Fluids, Fingers, Flies, Fields, and Food (the classic F-diagram).",
            causesOrTransmission = listOf(
                "Faecal–oral route via contaminated drinking water, unwashed hands, houseflies transferring pathogens to uncovered food, or soiled soil/fields",
                "Inadequate excreta disposal contaminating shallow wells, boreholes, or surface water during rainy runoff",
                "Poor food hygiene (cross-contamination between raw and cooked food, improper storage)"
            ),
            riskFactors = listOf(
                "Open defecation or overflowing unimproved pit latrines near water tables",
                "Lack of soap and running water at critical handwashing times",
                "Uncovered household water storage containers and dipping hands/cups inside",
                "High-density settlements without stormwater drainage or solid waste collection"
            ),
            preventionStrategies = listOf(
                "Primary barriers: safe improved toilets/latrines (fly-proof, properly sited away from water sources) and immediate handwashing with soap & water after toilet use / before handling food",
                "Secondary barriers: safe drinking water treatment (boiling, chlorination, filtration) and safe narrow-neck covered storage",
                "Food safety: keeping cooked food covered, thorough cooking, washing fruits/vegetables with safe water",
                "Household waste management and drainage to eliminate fly and rodent breeding sites"
            ),
            publicHealthImportance = "WASH is foundational primary prevention that dramatically reduces diarrhoeal deaths, cholera outbreaks, typhoid, soil-transmitted helminths, stunting/environmental enteropathy, and secondary antibiotic use.",
            misconceptions = listOf(
                "\"Clear water is always safe to drink.\"" to "Pathogenic bacteria, viruses, and protozoa are microscopic and invisible — water can look crystal clear while harbouring Vibrio cholerae or Salmonella.",
                "\"Rinsing hands quickly with plain water is as good as soap.\"" to "Soap disrupts lipid membranes of viruses/bacteria and lifts soil/oils so running water can physically remove pathogens."
            ),
            keyLearningPoints = listOf(
                "The F-diagram maps five faecal–oral pathways: Fluids, Fingers, Flies, Fields, Food",
                "Stopping faeces at the source (improved sanitation + handwashing with soap) protects all downstream pathways simultaneously",
                "Clean water must be protected from point-of-collection through point-of-use storage"
            ),
            diagramKey = "waterborne_barrier",
            sourceMetadata = "WHO/UNICEF Joint Monitoring Programme (JMP) & WASH Public Health Principles",
            searchTerms = listOf("sanitation", "hygiene", "wash", "handwashing", "soap", "f-diagram", "toilet", "latrine", "faecal oral", "clean water"),
            abbreviations = listOf("WASH", "JMP", "IPC"),
            relatedDrugIds = listOf("ors"),
            relatedDiseaseIds = listOf("gi_motility_secretions")
        ),
        HealthEducationTopic(
            id = "malaria_prevention",
            category = "Vector & Waterborne",
            title = "Malaria Prevention Strategies",
            subtitle = "Combined household, seasonal & pregnancy prevention",
            overview = "Malaria prevention blends vector control with targeted chemoprevention concepts (e.g., Intermittent Preventive Treatment in pregnancy — IPTp — in eligible endemic zones), rapid testing of fevers, and community mobilisation.",
            causesOrTransmission = listOf("Bite of infected female Anopheles mosquito carrying Plasmodium sporozoites", "Rare vertical or transfusion-associated transmission"),
            riskFactors = listOf("Children under five and pregnant women (lower acquired immunity / placental sequestration)", "Consistent non-use of ITNs and delayed care-seeking"),
            preventionStrategies = listOf("Consistent nightly use of intact LLINs/ITNs", "Targeted Indoor Residual Spraying (IRS)", "Larval source management around homes", "Routine antenatal care (ANC) including IPTp concepts where nationally recommended", "Test-before-treat: prompt rapid diagnostic testing (RDT) or microscopy for fever"),
            publicHealthImportance = "Reduces severe anaemia, maternal mortality, low birth weight, and under-five mortality while curbing antimalarial drug resistance.",
            misconceptions = listOf("\"All fevers are malaria and should get antimalarials automatically.\"" to "Confirming diagnosis with RDT/microscopy avoids missing bacterial sepsis, pneumonia, or meningitis and reduces unnecessary drug pressure."),
            keyLearningPoints = listOf("Layered prevention (ITN + IRS + ANC + prompt testing) outperforms any single measure", "Fever in a pregnant woman or child under five in an endemic zone requires urgent assessment"),
            diagramKey = "mosquito_lifecycle",
            sourceMetadata = "WHO Global Technical Strategy for Malaria & Zambia National Malaria Elimination concepts",
            searchTerms = listOf("malaria prevention", "itn", "iptp", "rdt", "pregnancy malaria", "llin"),
            abbreviations = listOf("IPTp", "RDT", "LLIN"),
            relatedDrugIds = listOf("artemether", "lumefantrine"),
            relatedDiseaseIds = listOf("malaria")
        ),
        HealthEducationTopic(
            id = "tb_prevention",
            category = "Infectious Prevention",
            title = "Tuberculosis (TB) Prevention & IPC",
            subtitle = "Airborne infection control, BCG & breaking transmission chains",
            overview = "TB spreads through airborne droplet nuclei suspended in air when a person with active pulmonary TB coughs, speaks, or sings. Prevention targets source control, ventilation, contact screening, and preventive therapy concepts.",
            causesOrTransmission = listOf("Inhalation of tiny airborne droplet nuclei containing Mycobacterium tuberculosis", "Close prolonged indoor contact with untreated smear-positive pulmonary TB"),
            riskFactors = listOf("HIV co-infection, diabetes, malnutrition, tobacco smoking, silicosis", "Crowded poorly ventilated dwellings, congregate settings, delayed diagnosis"),
            preventionStrategies = listOf("Early case finding, cough triage, and rapid initiation of effective supervised therapy (dramatically reduces infectiousness)", "Natural cross-ventilation and sunlight (UV) in waiting rooms and homes", "Respiratory etiquette (covering coughs, surgical masks on infectious patients)", "Household contact tracing and TB Preventive Treatment (TPT) concepts for eligible high-risk groups", "BCG vaccination protecting infants/young children against severe disseminated TB (meningitis/miliary)"),
            publicHealthImportance = "Each untreated infectious person can transmit TB to multiple household contacts over a year; airborne IPC protects both patients and healthcare workers.",
            misconceptions = listOf("\"TB spreads mainly by sharing plates or shaking hands.\"" to "TB is airborne (inhaled droplet nuclei), NOT spread by casual surface contact, utensils, or handshakes."),
            keyLearningPoints = listOf("Hierarchy of IPC: Administrative controls -> Environmental ventilation -> Personal respirators (N95/FFP2 for staff)", "BCG reduces severe childhood TB but does not prevent all adult pulmonary TB"),
            diagramKey = "respiratory_spread",
            sourceMetadata = "WHO TB Infection Prevention & Control Guidelines & NTLP Concepts",
            searchTerms = listOf("tb prevention", "tuberculosis", "bcg", "ventilation", "airborne", "tpt", "n95"),
            abbreviations = listOf("TB", "TPT", "BCG", "IPC"),
            relatedDrugIds = listOf("isoniazid", "rifampicin"),
            relatedDiseaseIds = listOf("tb")
        ),
        HealthEducationTopic(
            id = "cholera_prevention",
            category = "Vector & Waterborne",
            title = "Cholera Prevention & Outbreak Control",
            subtitle = "Vibrio cholerae, safe water, ORS readiness & community response",
            overview = "Cholera is an acute watery diarrhoeal disease caused by toxigenic Vibrio cholerae O1/O139 spreading rapidly through contaminated water or food, especially during rainy seasons, flooding, or sanitation breakdowns.",
            causesOrTransmission = listOf("Ingestion of water or food contaminated with infected faeces", "Rapid amplification in crowded settlements lacking safe sanitation"),
            riskFactors = listOf("Flooding contaminating shallow wells, broken pipes, open defecation", "Delayed oral rehydration leading to rapid severe hypovolaemic shock"),
            preventionStrategies = listOf("Safe chlorinated/boiled drinking water and protected household water storage", "Consistent handwashing with soap and safe improved sanitation", "Proper food handling (cook thoroughly, eat hot, peel/wash produce)", "Oral Cholera Vaccine (OCV) campaigns in targeted hotspots/outbreaks", "Immediate household ORS initiation and rapid transport for profuse watery diarrhoea"),
            publicHealthImportance = "Untreated severe cholera can kill within hours from dehydration, yet with rapid rehydration case-fatality rates drop below 1%.",
            misconceptions = listOf("\"Antibiotics replace rehydration in cholera.\"" to "Fluid and electrolyte replacement (ORS / IV fluids under care) is the life-saving cornerstone; antibiotics are strictly adjunctive in severe cases."),
            keyLearningPoints = listOf("Cholera outbreak control pairs immediate clinical rehydration with rapid WASH deployment", "SGLT1 cotransport allows ORS to hydrate even during massive secretory toxin diarrhoea"),
            diagramKey = "waterborne_barrier",
            sourceMetadata = "WHO Global Task Force on Cholera Control (GTFCC) concepts",
            searchTerms = listOf("cholera", "vibrio", "ocv", "outbreak", "ors", "rice water stool", "waterborne"),
            abbreviations = listOf("OCV", "ORS", "WASH"),
            relatedDrugIds = listOf("ors", "doxycycline"),
            relatedDiseaseIds = listOf("gi_motility_secretions")
        ),
        HealthEducationTopic(
            id = "diarrhoeal_prevention",
            category = "Vector & Waterborne",
            title = "Diarrhoeal Disease Prevention",
            subtitle = "Protect, Prevent & Treat framework (rotavirus, WASH, zinc + ORS)",
            overview = "Diarrhoeal illnesses arise from viral (rotavirus), bacterial, and protozoal enteric pathogens transmitted along faecal–oral routes. Prevention integrates nutrition, vaccination, safe water, and hygienic child care.",
            causesOrTransmission = listOf("Faecal–oral spread via contaminated bottles, water, hands, flies, and raw foods"),
            riskFactors = listOf("Lack of exclusive breastfeeding, malnutrition, poor hygiene, unimmunised infants"),
            preventionStrategies = listOf("Exclusive breastfeeding (0–6 months) and vitamin A supplementation", "Rotavirus vaccination during infancy", "Handwashing with soap, safe water, and sanitary disposal of infant faeces", "Early household low-osmolarity ORS + continued feeding (plus zinc concepts under guidelines)"),
            publicHealthImportance = "Repeated childhood diarrhoea causes acute dehydration and long-term stunting/malnutrition via mucosal damage.",
            misconceptions = listOf("\"Stop feeding and giving fluids during diarrhoea to 'rest the gut'.\"" to "Withholding food and fluids worsens dehydration and malnutrition — continue fluids (ORS) and age-appropriate feeding."),
            keyLearningPoints = listOf("WHO GAPPD pillars: Protect (breastfeeding), Prevent (rotavirus vaccine + WASH), Treat (ORS + zinc)", "Recognise red flags: bloody stool, persistent vomiting, lethargy, sunken eyes, inability to drink"),
            diagramKey = "waterborne_barrier",
            sourceMetadata = "WHO/UNICEF Diarrhoeal Disease Control Concepts",
            searchTerms = listOf("diarrhoea", "diarrhea", "rotavirus", "zinc", "ors", "breastfeeding", "stunting"),
            abbreviations = listOf("ORS", "GAPPD"),
            relatedDrugIds = listOf("ors"),
            relatedDiseaseIds = listOf("gi_motility_secretions")
        ),
        HealthEducationTopic(
            id = "vaccination_immunisation",
            category = "Infectious Prevention",
            title = "Vaccination & Immunisation",
            subtitle = "Active immunity, herd protection & cold-chain integrity",
            overview = "Vaccines safely train the adaptive immune system (B- and T-memory cells) to recognise pathogen antigens before natural exposure, preventing severe disease, disability, and death.",
            causesOrTransmission = listOf("Vaccine-preventable diseases span airborne (measles, pertussis), droplet (Hib, pneumococcus), faecal–oral (polio, rotavirus), blood/bodily fluids (HBV, HPV), and vector-borne (yellow fever)"),
            riskFactors = listOf("Missed routine schedule doses, cold-chain failure, misinformation/hesitancy lowering coverage below herd-immunity thresholds"),
            preventionStrategies = listOf("Completing national Expanded Programme on Immunisation (EPI) schedules on time", "Maintaining cold-chain storage (2–8 °C for most routine vaccines) and VVM monitoring", "Catch-up vaccination for missed children and recommended adult/pregnancy vaccines (e.g., tetanus-diphtheria)", "Respectful community communication addressing fears with transparent safety data"),
            publicHealthImportance = "Immunisation is one of the most cost-effective public health interventions, eradicating smallpox, nearly eliminating polio, and slashing measles and pneumonia deaths.",
            misconceptions = listOf("\"Vaccines overload an infant's immune system.\"" to "Infants routinely encounter thousands of environmental antigens daily; modern vaccines present a tiny, carefully calibrated fraction."),
            keyLearningPoints = listOf("Herd immunity protects newborns and immunocompromised neighbours who cannot receive live vaccines", "Passive immunity (maternal antibodies, immunoglobulins) offers immediate short-term protection; active vaccines build durable memory"),
            sourceMetadata = "WHO Expanded Programme on Immunisation (EPI) Principles (check national schedule updates)",
            searchTerms = listOf("vaccine", "vaccination", "immunisation", "epi", "herd immunity", "cold chain", "measles", "polio", "bcg", "hpv"),
            abbreviations = listOf("EPI", "VVM", "HPV", "HBV")
        ),
        HealthEducationTopic(
            id = "nutrition_education",
            category = "Community & Maternal",
            title = "Nutrition Education & Micronutrients",
            subtitle = "Balanced diets, first 1,000 days & hidden hunger prevention",
            overview = "Adequate macro- and micronutrient intake supports immune competence, physical growth, cognitive development, and chronic-disease prevention across the lifespan.",
            causesOrTransmission = listOf("Undernutrition arises from insufficient intake, monotonous diets lacking micronutrients, and repeated infections impairing absorption", "Double burden: rising processed/high-sugar/high-salt diets driving obesity, hypertension, and diabetes"),
            riskFactors = listOf("Food insecurity, short birth intervals, lack of dietary diversity, excessive ultra-processed foods, sedentary lifestyles"),
            preventionStrategies = listOf("First 1,000 days focus: maternal nutrition, exclusive breastfeeding (0–6 months), diverse complementary feeding thereafter", "Micronutrient density: iron/folate (anaemia/neural tube), vitamin A (immunity/vision), iodine (thyroid/brain), zinc (growth/gut repair)", "Limiting excess sodium, added sugars, and trans fats to reduce NCD risk"),
            publicHealthImportance = "Addresses both stunting/wasting/anaemia and emerging non-communicable diseases (hypertension, type 2 diabetes) in the same communities.",
            misconceptions = listOf("\"Eating large portions of staple starch guarantees good nutrition.\"" to "Calorie sufficiency without protein, vitamins, and minerals leads to 'hidden hunger' (micronutrient deficiencies)."),
            keyLearningPoints = listOf("Infection and malnutrition form a vicious bidirectional cycle", "Dietary diversity across food groups beats single-food reliance"),
            sourceMetadata = "WHO Healthy Diet & Nutrition Guidelines Concepts",
            searchTerms = listOf("nutrition", "diet", "micronutrient", "iron", "folate", "vitamin a", "iodine", "stunting", "breastfeeding", "ncd"),
            abbreviations = listOf("NCD", "SAM", "MAM")
        ),
        HealthEducationTopic(
            id = "maternal_child_health",
            category = "Community & Maternal",
            title = "Maternal & Child Health",
            subtitle = "Antenatal care, skilled birth attendance & postnatal continuity",
            overview = "Maternal and child health (MCH) tracks the continuum from pre-conception and pregnancy through safe delivery, newborn resuscitation/care, and early childhood development.",
            causesOrTransmission = listOf("Major preventable maternal mortality causes include postpartum haemorrhage, hypertensive disorders (pre-eclampsia/eclampsia), sepsis, and unsafe complications"),
            riskFactors = listOf("Three Delays: delay in deciding to seek care, delay in reaching a facility, delay in receiving quality care", "Unattended home deliveries, severe anaemia, teenage pregnancy, short inter-pregnancy spacing"),
            preventionStrategies = listOf("Early and regular Antenatal Care (ANC): BP screening, HIV/syphilis/anaemia testing, iron-folate, tetanus immunisation, malaria IPTp where indicated", "Skilled birth attendance at equipped facilities with uterotonic readiness", "Essential newborn care: warmth/skin-to-skin, early breastfeeding initiation, clean cord care", "Birth spacing/family planning and danger-sign counselling (bleeding, severe headache, fever, decreased foetal movement)"),
            publicHealthImportance = "Healthy mothers anchor healthy families and communities; investing in ANC/skilled delivery dramatically lowers both maternal and neonatal mortality.",
            misconceptions = listOf("\"If a previous pregnancy went fine, antenatal check-ups aren't needed.\"" to "Dangerous complications like pre-eclampsia or placental problems can appear silently in any pregnancy and are caught early through routine ANC."),
            keyLearningPoints = listOf("The Three Delays framework maps actionable community & health-system barriers", "Immediate skin-to-skin contact and early breastfeeding support neonatal thermoregulation and immunity"),
            sourceMetadata = "WHO Safe Motherhood & Antenatal Care Guidelines Concepts",
            searchTerms = listOf("maternal", "child health", "anc", "antenatal", "pregnancy", "pph", "eclampsia", "three delays", "newborn"),
            abbreviations = listOf("MCH", "ANC", "PNC", "PPH"),
            relatedDrugIds = listOf("oxytocin"),
            relatedDiseaseIds = listOf("repro_pph")
        ),
        HealthEducationTopic(
            id = "vector_control",
            category = "Vector & Waterborne",
            title = "Integrated Vector Management (IVM)",
            subtitle = "Combining environmental, biological & chemical vector control",
            overview = "Integrated Vector Management coordinates evidence-based interventions against mosquitoes, flies, ticks, snails (schistosomiasis), and tsetse flies while monitoring insecticide resistance and environmental impact.",
            causesOrTransmission = listOf("Arthropod and snail vectors flourish where water management, waste disposal, and housing barriers break down"),
            riskFactors = listOf("Monoculture reliance on a single insecticide class driving rapid vector resistance", "Climate shifts expanding vector geographic range"),
            preventionStrategies = listOf("Environmental modification (drainage, improved housing screens, waste removal)", "Chemical tools rotated strategically (ITNs, IRS, larvicides) guided by resistance surveillance", "Biological approaches (larvivorous fish, Bti biolarvicides)", "Community engagement for sustainable weekly habitat checks"),
            publicHealthImportance = "Sustains long-term suppression of malaria, dengue, yellow fever, schistosomiasis, and sleeping sickness across changing climates.",
            misconceptions = listOf("\"Fogging streets once a year eliminates mosquitoes permanently.\"" to "Space spraying only kills exposed adults temporarily; eggs and larvae quickly repopulate without ongoing habitat elimination."),
            keyLearningPoints = listOf("IVM matches control tools to local vector species biology and biting behaviour", "Rotating insecticide classes preserves chemical efficacy"),
            diagramKey = "mosquito_lifecycle",
            sourceMetadata = "WHO Global Vector Control Response Concepts",
            searchTerms = listOf("ivm", "vector control", "larvicide", "insecticide resistance", "schistosomiasis", "tsetse", "housing screens"),
            abbreviations = listOf("IVM", "IRS", "ITN", "Bti")
        ),
        HealthEducationTopic(
            id = "community_disease_prevention",
            category = "Community & Maternal",
            title = "Community Disease Prevention & Primary Health",
            subtitle = "Primordial, primary, secondary & tertiary prevention levels",
            overview = "Preventive medicine organises community action into four levels: preventing risk factors from emerging (primordial), stopping disease before onset (primary), early detection (secondary), and limiting disability/rehabilitation (tertiary).",
            causesOrTransmission = listOf("Health outcomes reflect social determinants (education, income, housing, food systems, water infrastructure) alongside individual behaviours and pathogens"),
            riskFactors = listOf("Limited access to preventive screening, misinformation, fragmented health communication, environmental hazards"),
            preventionStrategies = listOf("Primordial: clean air policies, safe urban drainage, sugar/salt reformulation", "Primary: vaccines, ITNs, WASH, tobacco cessation, regular physical activity", "Secondary: screening for hypertension, diabetes, cervical cancer, HIV, TB", "Tertiary: supervised chronic disease care, cardiac/stroke rehabilitation, complication prevention"),
            publicHealthImportance = "Empowers communities and health workers to invest upstream — preventing illness is far more humane and cost-effective than treating late-stage complications.",
            misconceptions = listOf("\"Prevention only means getting vaccines as a child.\"" to "Prevention spans every life stage — from safe water and healthy diets to adult blood-pressure screening and rehabilitation."),
            keyLearningPoints = listOf("Know all four prevention levels with concrete medical examples for exams", "Social determinants strongly shape who faces exposure and who can access care"),
            sourceMetadata = "WHO Primary Health Care & Alma-Ata / Astana Declaration Concepts",
            searchTerms = listOf("prevention", "primary health care", "screening", "primordial", "secondary", "tertiary", "social determinants", "community health"),
            abbreviations = listOf("PHC", "NCD")
        )
    )

    fun byId(id: String): HealthEducationTopic? = topics.find { it.id == id }

    fun search(query: String, category: String = "ALL"): List<HealthEducationTopic> {
        val q = query.trim().lowercase()
        return topics.filter { t ->
            val catOk = category == "ALL" || t.category == category
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true
            val blob = buildString {
                append(t.title).append(' ')
                append(t.subtitle).append(' ')
                append(t.overview).append(' ')
                append(t.publicHealthImportance).append(' ')
                append(t.searchTerms.joinToString(" ")).append(' ')
                append(t.abbreviations.joinToString(" ")).append(' ')
                append(t.causesOrTransmission.joinToString(" ")).append(' ')
                append(t.preventionStrategies.joinToString(" ")).append(' ')
                append(t.keyLearningPoints.joinToString(" ")).append(' ')
                t.misconceptions.forEach { (m, f) -> append(m).append(' ').append(f).append(' ') }
            }.lowercase()
            q.split(Regex("\\s+")).all { tok -> blob.contains(tok) }
        }
    }
}
