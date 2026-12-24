package com.example.data

import com.example.R
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
data class StudyWeights(
    val audio: Double = 0.5,
    val notes: Double = 1.0,
    val recall: Double = 1.5
)

@Serializable
data class Course(
    val id: String,
    val name: String,
    val code: String,
    val officialCode: String,
    val comboId: String? = null,
    val comboWeight: Double? = null,
    val semester: String,
    val priority: String,
    val imgKey: String = "hero_heart",
    val books: List<String> = emptyList(),
    val channels: List<String> = emptyList(),
    val tips: String = "",
    val curriculumGroup: String = "3rd Year Medicine — CBU Old Curriculum: Applied Medical Sciences",
    val description: String = ""
)

data class CurriculumProgram(
    val id: String,
    val title: String,
    val subtitle: String,
    val isActive: Boolean,
    val badge: String = if (isActive) "Active" else "Coming Soon"
)

data class CombinedPart(val id: String, val label: String, val weight: Double)

data class CombinedCourse(
    val id: String,
    val code: String,
    val name: String,
    val semester: String,
    val parts: List<CombinedPart>
)

data class CompartmentDef(
    val id: String,
    val label: String,
    val sub: String,
    val imgKey: String
)

data class GradeBand(val grade: String, val min: Int, val max: Int, val note: String)

data class DailyQuote(val q: String, val a: String)

@Serializable
data class CustomDeck(val id: String, val name: String)

@Serializable
data class VaultFile(
    val id: String,
    val name: String,
    val courseId: String,
    val topicId: String = "",
    val category: String, // notes | audio | video | exams
    val mime: String = "application/octet-stream",
    val size: Long = 0L,
    val addedAt: String = "",
    val localPath: String = "",
    val bookmarked: Boolean = false,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val progressPercent: Int = 0,
    val lastOpenedAt: String = "",
    val storageSource: String = "local", // local | cloud_personal | official_download | community_download
    val officialResourceId: String = "",
    val cloudStoragePath: String = "",
    val version: Int = 1,
    val tags: List<String> = emptyList(),
    val description: String = ""
)

@Serializable
data class StudyTopic(
    val id: String,
    val courseId: String,
    val title: String,
    val status: String = "Pending", // Pending | Notes Reviewed | Cards Made | Revised
    val lastReviewed: String = "",
    val nextDue: String = "",
    val interval: Int = 0
)

@Serializable
data class OcclusionBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val id: String = "",
    val label: String = ""
)

@Serializable
data class Flashcard(
    val id: String,
    val courseId: String,
    val deckName: String = "",
    val front: String,
    val back: String,
    val extra: String = "",
    val imgPath: String = "",
    val occBoxes: List<OcclusionBox> = emptyList(),
    val nextDue: String = "",
    val interval: Int = 0,
    val ease: Double = 2.5,
    val reviews: Int = 0,
    val lapses: Int = 0,
    val lastRatedHard: Boolean = false,
    val topicTag: String = "",
    val sourceDeckId: String = "",
    val sourceDeckVersion: Int = 0,
    val sourceCardKey: String = "",
    val official: Boolean = false
)

@Serializable
data class CalendarEvent(
    val id: String,
    val title: String,
    val date: String,
    val type: String, // CA Test | Exam | Assignment | Practical | Semester
    val courseId: String = ""
)

@Serializable
data class ClassSlot(
    val id: String,
    val day: String,
    val start: String,
    val end: String,
    val courseId: String,
    val room: String = ""
)

@Serializable
data class StudyBlock(
    val id: String,
    val day: String,
    val start: String,
    val end: String,
    val label: String,
    val courseId: String = ""
)

@Serializable
data class CaEntry(
    val test1: String = "",
    val test2: String = "",
    val assignment: String = "",
    val lab: String = "",
    val examScore: String = "",
    val wTest1: String = "20",
    val wTest2: String = "20",
    val wAssign: String = "0",
    val wLab: String = "0"
)

data class CaMetrics(
    val entry: CaEntry,
    val totalWeight: Double,
    val caScore: Double,
    val examContrib: Double
)

@Serializable
data class ClinicalCase(
    val id: String,
    val title: String,
    val specialty: String,
    val difficulty: String, // Beginner | Intermediate | Advanced
    val duration: String = "15 min",
    val status: String = "Not Started", // Not Started | In Progress | Completed
    val presentation: String = "",
    val history: String = "",
    val exam: String = "",
    val investigations: String = "",
    val reasoning: String = "",
    val differential: String = "",
    val pathophysiology: String = "",
    val explanation: String = "",
    val accessTier: String = "free",
    val academicLevel: String = "all",
    val isCloud: Boolean = false
)

@Serializable
data class DictTerm(
    val id: String,
    val term: String,
    val abbr: String = "",
    val pron: String = "",
    val subject: String,
    val def: String,
    val related: List<String> = emptyList(),
    val bookmarked: Boolean = false,
    val category: String = "General", // Anatomy | Physiology | Pathology | Pharmacology | Root/Prefix/Suffix | General
    val linkedDrugId: String = "",
    val linkedDiseaseId: String = ""
)

@Serializable
data class QuizAttempt(
    val id: String,
    val courseId: String,
    val topic: String = "General",
    val subtopic: String = "",
    val total: Int,
    val correct: Int,
    val type: String = "Quiz", // Quiz | CA Test | Past Paper | Exam Simulation
    val date: String = ""
)

@Serializable
data class StudyNote(
    val id: String,
    val courseId: String,
    val topic: String = "",
    val title: String,
    val content: String,
    val bookmarked: Boolean = false,
    val updatedAt: String = ""
)

@Serializable
data class QBankQuestion(
    val id: String,
    val courseId: String,
    val topic: String = "General",
    val stem: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val attempts: Int = 0,
    val lastCorrect: Boolean? = null
)

@Serializable
data class DrugState(
    val searchHistory: List<String> = emptyList(),
    val recentIds: List<String> = emptyList(), // e.g., "drug:isoniazid", "disease:tb"
    val bookmarkedIds: List<String> = emptyList()
)

@Serializable
data class HistoryItem(val text: String, val at: String)

data class Achievement(
    val id: String,
    val cat: String,
    val name: String,
    val desc: String,
    val cur: Int,
    val goal: Int
)

@Serializable
data class AppState(
    val theme: String = "dark",
    val studentName: String = "Medical Student",
    val stage: String = "MEDHUB · CBU-SOM",
    val personalCaTarget: Int = 25,
    val weights: StudyWeights = StudyWeights(),
    val courses: List<Course> = defaultCourses(),
    val customDecks: List<CustomDeck> = emptyList(),
    val files: List<VaultFile> = emptyList(),
    val topics: List<StudyTopic> = emptyList(),
    val cards: List<Flashcard> = emptyList(),
    val calendar: List<CalendarEvent> = defaultCalendar(),
    val classTimetable: List<ClassSlot> = emptyList(),
    val timetable: List<StudyBlock> = defaultTimetable(),
    val caData: Map<String, CaEntry> = emptyMap(),
    val cases: List<ClinicalCase> = emptyList(),
    val dictionary: List<DictTerm> = defaultDictionary(),
    val attempts: List<QuizAttempt> = emptyList(),
    val studyDates: List<String> = emptyList(),
    val unlockedBadges: List<String> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
    val notes: List<StudyNote> = emptyList(),
    val qbank: List<QBankQuestion> = emptyList(),
    val drugState: DrugState = DrugState(),
    val selectedAcademicLevel: String = "", // "" (not set yet) | "y2_med" | "y3_med"
    val onboardingCompleted: Boolean = false,
    val bookmarkedHealthIds: List<String> = emptyList()
)

enum class AppRoute {
    HOME, LIBRARY, COURSE, CARDS, CALENDAR, CALC,
    ACHIEVEMENTS, DICTIONARY, PERFORMANCE, CASES, SETTINGS,
    DRUGS, NOTES, QBANK, VIEWER, HEALTH_ED, ADMIN_UPLOAD, AI_TUTOR,
    PRO_ACCESS, EXAM_PREP
}

enum class DrawerPage { ROOT, COURSES, LIBRARY, CARDS }

data class ImportRow(
    val id: String,
    val cols: MutableList<String>,
    val duplicate: Boolean,
    val imgPath: String = "",
    val keep: Boolean = true,
    val selected: Boolean = false
)

data class ImportSummary(
    val imported: Int,
    val skipped: Int,
    val duplicates: Int,
    val invalid: Int
)

data class ImportDraft(
    val fileName: String,
    val rawText: String,
    val sep: Char,
    val maxCols: Int,
    val frontCol: Int,
    val backCol: Int,
    val extraCol: Int,
    val rows: List<ImportRow>,
    val targetDeck: String,
    val newDeckName: String = "",
    val skipDuplicates: Boolean = true
)

data class OcclusionDraft(
    val imagePath: String,
    val courseId: String,
    val title: String = "",
    val boxes: List<OcclusionBox> = emptyList(),
    val editingCardId: String? = null
)

fun imgResFor(key: String): Int = when (key) {
    "dna_lab" -> R.drawable.img_dna_lab
    "books_lamp" -> R.drawable.img_books_lamp
    "doc_tablet" -> R.drawable.img_doc_tablet
    else -> R.drawable.img_hero_heart
}

const val LEVEL_YEAR_2 = "y2_med"
const val LEVEL_YEAR_3 = "y3_med"
const val GROUP_YEAR_2 = "2nd Year Medicine — CBU New Curriculum"
const val GROUP_YEAR_3 = "3rd Year Medicine — CBU Old Curriculum: Applied Medical Sciences"

val CURRICULUM_PROGRAMS = listOf(
    CurriculumProgram(LEVEL_YEAR_2, GROUP_YEAR_2, "Semester 1 & 2 · 8 foundational courses", true),
    CurriculumProgram(LEVEL_YEAR_3, GROUP_YEAR_3, "7 official courses · 10 study tracks", true)
)

fun groupForLevel(level: String): String = when (level) {
    LEVEL_YEAR_2 -> GROUP_YEAR_2
    LEVEL_YEAR_3 -> GROUP_YEAR_3
    else -> GROUP_YEAR_3
}

fun shortLabelForLevel(level: String): String = when (level) {
    LEVEL_YEAR_2 -> "2nd Year Medicine · New Curriculum"
    LEVEL_YEAR_3 -> "3rd Year Medicine · Old Curriculum"
    else -> "Medical Student"
}

fun coursesForLevel(courses: List<Course>, level: String): List<Course> {
    if (level.isBlank()) return courses
    val grp = groupForLevel(level)
    return courses.filter { it.curriculumGroup == grp }
}

fun defaultYear2Courses(): List<Course> = listOf(
    Course(
        id = "mbs211", name = "Human Anatomy I", code = "MBS 211", officialCode = "MBS 211",
        semester = "Semester 1", priority = "High", imgKey = "hero_heart",
        curriculumGroup = GROUP_YEAR_2,
        description = "Foundational gross anatomy, histology, and embryology.",
        books = listOf("Netter's Atlas of Human Anatomy", "Junqueira's Basic Histology"),
        tips = "Pair regional anatomy diagrams with clinical correlates and daily recall."
    ),
    Course(
        id = "mbs221", name = "Human Physiology I", code = "MBS 221", officialCode = "MBS 221",
        semester = "Semester 1", priority = "High", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_2,
        description = "Cell physiology, membranes, excitable tissues, and homeostasis.",
        books = listOf("Guyton & Hall Textbook of Medical Physiology"),
        tips = "Map feedback loops and ion gradients before memorizing numbers."
    ),
    Course(
        id = "mbs231", name = "Medical Biochemistry I", code = "MBS 231", officialCode = "MBS 231",
        semester = "Semester 1", priority = "High", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_2,
        description = "Biomolecules, enzymes, bioenergetics, and core metabolism.",
        books = listOf("Lippincott Illustrated Reviews: Biochemistry"),
        tips = "Focus on rate-limiting steps, cofactors, and enzyme kinetics."
    ),
    Course(
        id = "mps241", name = "Medical Sociology and Behavioural Sciences", code = "MPS 241", officialCode = "MPS 241",
        semester = "Semester 1", priority = "Medium", imgKey = "books_lamp",
        curriculumGroup = GROUP_YEAR_2,
        description = "Social determinants of health, psychology, and medical ethics.",
        tips = "Link behavioural models to doctor–patient communication scenarios."
    ),
    Course(
        id = "mbs212", name = "Human Anatomy II", code = "MBS 212", officialCode = "MBS 212",
        semester = "Semester 2", priority = "High", imgKey = "hero_heart",
        curriculumGroup = GROUP_YEAR_2,
        description = "Continued systemic & regional anatomy, neuroanatomy, and clinical integration.",
        books = listOf("Gray's Anatomy for Students", "Langman's Medical Embryology"),
        tips = "Use image occlusion cards on neuroanatomy tracts and vascular supply."
    ),
    Course(
        id = "mbs222", name = "Human Physiology II", code = "MBS 222", officialCode = "MBS 222",
        semester = "Semester 2", priority = "High", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_2,
        description = "Cardiopulmonary, renal, endocrine, and GI system physiology.",
        books = listOf("Ganong's Review of Medical Physiology"),
        tips = "Practice pressure-volume loops, nephron transport, and hormone axes."
    ),
    Course(
        id = "mbs232", name = "Medical Biochemistry II", code = "MBS 232", officialCode = "MBS 232",
        semester = "Semester 2", priority = "High", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_2,
        description = "Integrated metabolism, molecular biology, genetics, and nutrition.",
        tips = "Connect pathway defects directly to clinical lab findings."
    ),
    Course(
        id = "mps242", name = "Public Health: Foundations of Public Health Practice", code = "MPS 242", officialCode = "MPS 242",
        semester = "Semester 2", priority = "Medium", imgKey = "books_lamp",
        curriculumGroup = GROUP_YEAR_2,
        description = "Epidemiology foundations, prevention levels, and community health systems.",
        tips = "Drill incidence/prevalence, screening metrics, and study design strengths."
    )
)

fun defaultYear3Courses(): List<Course> = listOf(
    Course(
        id = "anatomy", name = "Human Anatomy 2", code = "MBS 300", officialCode = "MBS 300",
        semester = "Semester 1", priority = "High", imgKey = "hero_heart",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Junqueira's Basic Histology", "Langman's Medical Embryology", "Netter's Atlas of Human Anatomy", "Gray's Anatomy for Students"),
        channels = listOf("Ninja Nerd", "Adeel Bandock"),
        tips = "Prioritize spatial orientation, clinical correlates, and daily visual flashcards."
    ),
    Course(
        id = "physiology", name = "Human Physiology 2", code = "MBS 310", officialCode = "MBS 310",
        semester = "Semester 1", priority = "High", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Medical Physiology (Guyton & Hall / Ganong)"),
        channels = listOf("Ninja Nerd"),
        tips = "Focus on mechanisms, feedback loops, and normal vs. altered pressure/volume curves."
    ),
    Course(
        id = "clinical_sci", name = "Clinical Sciences 2", code = "MCS 300", officialCode = "MCS 300",
        semester = "Semester 1", priority = "Medium", imgKey = "doc_tablet",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add clinical examination guide"),
        channels = emptyList(),
        tips = "Practice structured history taking and differential diagnosis trees."
    ),
    Course(
        id = "public_health", name = "Public Health", code = "MCS 310 (65%)", officialCode = "MCS 310",
        comboId = "mcs310", comboWeight = 0.65,
        semester = "Semester 1", priority = "Medium", imgKey = "books_lamp",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add epidemiology / public health notes"),
        channels = emptyList(),
        tips = "Drill biostats formulas, sensitivity/specificity, and outbreak study designs."
    ),
    Course(
        id = "society", name = "Society & Medicine", code = "MCS 310 (35%)", officialCode = "MCS 310",
        comboId = "mcs310", comboWeight = 0.35,
        semester = "Semester 1", priority = "Low", imgKey = "books_lamp",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add course handouts or recommended reading"),
        channels = emptyList(),
        tips = "Review ethics frameworks, communication models, and social determinant pathways."
    ),
    Course(
        id = "pathology", name = "Human Pathology 2", code = "MBS 320", officialCode = "MBS 320",
        semester = "Semester 2", priority = "High", imgKey = "hero_heart",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add pathology atlas or core textbook"),
        channels = listOf("Ninja Nerd"),
        tips = "Pair gross/microscopic descriptions directly with pathogenesis and clinical signs."
    ),
    Course(
        id = "biochemistry", name = "Biochemistry", code = "MBS 330 (50%)", officialCode = "MBS 330",
        comboId = "mbs330", comboWeight = 0.50,
        semester = "Semester 2", priority = "High", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add recommended biochemistry text"),
        channels = listOf("Ninja Nerd"),
        tips = "Link rate-limiting enzymes to clinical deficiencies and energy yield."
    ),
    Course(
        id = "therapeutics", name = "Therapeutics", code = "MBS 330 (50%)", officialCode = "MBS 330",
        comboId = "mbs330", comboWeight = 0.50,
        semester = "Semester 2", priority = "High", imgKey = "doc_tablet",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add pharmacology / therapeutics text"),
        channels = listOf("Ninja Nerd"),
        tips = "Group drugs by mechanism of action, classic adverse effects, and Drug Library profiles."
    ),
    Course(
        id = "lab_science", name = "Laboratory Sciences", code = "MBS 340 (60%)", officialCode = "MBS 340",
        comboId = "mbs340", comboWeight = 0.60,
        semester = "Semester 2", priority = "Medium", imgKey = "dna_lab",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add lab manual or bench protocols"),
        channels = emptyList(),
        tips = "Memorize specimen requirements, reference ranges, and staining patterns."
    ),
    Course(
        id = "diagnostics", name = "Diagnostics", code = "MBS 340 (40%)", officialCode = "MBS 340",
        comboId = "mbs340", comboWeight = 0.40,
        semester = "Semester 2", priority = "Medium", imgKey = "doc_tablet",
        curriculumGroup = GROUP_YEAR_3,
        books = listOf("Add imaging & diagnostic reference"),
        channels = emptyList(),
        tips = "Learn when to order each test and how to interpret key classic findings."
    )
)

fun defaultCourses(): List<Course> = defaultYear2Courses() + defaultYear3Courses()

/** Backward-compatible migration: merges missing 2nd-year/3rd-year courses into saved state without altering user data. */
fun migrateAppState(loaded: AppState): AppState {
    val existingIds = loaded.courses.map { it.id }.toSet()
    val missing = defaultCourses().filter { it.id !in existingIds }
    val updatedCourses = loaded.courses.map { c ->
        if (c.curriculumGroup.isBlank()) {
            c.copy(curriculumGroup = GROUP_YEAR_3)
        } else c
    } + missing

    val existingDictIds = loaded.dictionary.map { it.id }.toSet()
    val missingDict = defaultDictionary().filter { it.id !in existingDictIds }

    val upgradedCards = loaded.cards.mapIndexed { cIdx, cd ->
        if (cd.occBoxes.any { it.id.isBlank() }) {
            cd.copy(
                occBoxes = cd.occBoxes.mapIndexed { bIdx, b ->
                    if (b.id.isBlank()) b.copy(id = "box_${cIdx}_$bIdx") else b
                }
            )
        } else cd
    }

    val universalName = if (loaded.studentName.equals("Mumba Chitonge", ignoreCase = true) || loaded.studentName.isBlank()) {
        "Medical Student"
    } else loaded.studentName
    val universalStage = if (loaded.stage.contains("MedHub Vault", ignoreCase = true) || loaded.stage.contains("3rd year student", ignoreCase = true) || loaded.stage.isBlank()) {
        shortLabelForLevel(loaded.selectedAcademicLevel)
    } else loaded.stage

    return loaded.copy(
        studentName = universalName,
        stage = universalStage,
        courses = updatedCourses,
        dictionary = loaded.dictionary + missingDict,
        cards = upgradedCards
    )
}

val COMBINED_COURSES = listOf(
    CombinedCourse(
        id = "mcs310", code = "MCS 310",
        name = "Introduction to Public Health and Society and Medicine 2",
        semester = "Semester 1",
        parts = listOf(CombinedPart("public_health", "Public Health", 0.65), CombinedPart("society", "Society & Medicine", 0.35))
    ),
    CombinedCourse(
        id = "mbs330", code = "MBS 330",
        name = "Biochemistry and Therapeutics 2",
        semester = "Semester 2",
        parts = listOf(CombinedPart("biochemistry", "Biochemistry", 0.50), CombinedPart("therapeutics", "Therapeutics", 0.50))
    ),
    CombinedCourse(
        id = "mbs340", code = "MBS 340",
        name = "System Based study of Laboratory Sciences and Diagnostics 2",
        semester = "Semester 2",
        parts = listOf(CombinedPart("lab_science", "Laboratory Sciences", 0.60), CombinedPart("diagnostics", "Diagnostics", 0.40))
    )
)

val COMPARTMENTS = listOf(
    CompartmentDef("notes", "Lecture Notes", "PDF, PPT & Word docs", "books_lamp"),
    CompartmentDef("audio", "Lecture Recordings", "Voice & class audio", "dna_lab"),
    CompartmentDef("video", "Explanatory Media", "Videos & visual guides", "hero_heart"),
    CompartmentDef("exams", "Tests & Exam Papers", "Past papers & quizzes", "doc_tablet"),
    CompartmentDef("topics", "Topics Learned", "Pending -> Revised tracker", "books_lamp"),
    CompartmentDef("cards", "Flashcards", "Q&A, Cloze & Anki import", "doc_tablet"),
    CompartmentDef("books", "Recommended Books", "Texts & channels", "books_lamp"),
    CompartmentDef("calc", "CA & Exam Calc", "40% CA / 60% Final", "dna_lab"),
    CompartmentDef("tips", "Study Tips & Motivation", "High-yield strategy", "hero_heart")
)

val GRADE_SCALE = listOf(
    GradeBand("A+", 86, 100, "Distinction"),
    GradeBand("A", 76, 85, "Merit / High Pass"),
    GradeBand("B+", 68, 75, "Strong Pass"),
    GradeBand("B", 62, 67, "Credit"),
    GradeBand("C+", 56, 61, "Clear Pass"),
    GradeBand("C", 50, 55, "Pass"),
    GradeBand("D+", 0, 49, "Below Pass")
)

val CASE_CATEGORIES = listOf(
    "Cardiovascular", "Respiratory", "Gastrointestinal", "Endocrine",
    "Renal", "Neurological", "Haematology", "Infectious Diseases", "Other"
)

fun defaultCalendar(): List<CalendarEvent> = listOf(
    CalendarEvent("ev1", "Semester I Classes Begin", "2027-01-11", "Semester"),
    CalendarEvent("ev2", "CA Test 1 Window", "2027-02-22", "CA Test"),
    CalendarEvent("ev3", "CA Test 2 Window", "2027-04-05", "CA Test"),
    CalendarEvent("ev4", "Semester I Final Exams", "2027-05-10", "Exam")
)

fun defaultTimetable(): List<StudyBlock> = listOf(
    StudyBlock("tt1", "Daily", "08:00", "10:00", "Anki Active Recall Block"),
    StudyBlock("tt2", "Daily", "19:00", "02:00", "Core Evening Study Session")
)

fun defaultDictionary(): List<DictTerm> = listOf(
    DictTerm("d1", "Apoptosis", "", "ap-oh-TOH-sis", "Human Pathology 2", "Programmed, energy-dependent cell death characterized by cell shrinkage, chromatin condensation, and absence of acute inflammation.", listOf("Necrosis", "Caspase"), category = "Pathology"),
    DictTerm("d2", "Autoregulation", "", "aw-toh-reg-yoo-LAY-shun", "Human Physiology 2", "The intrinsic ability of an organ or tissue to maintain a relatively constant blood flow despite changes in arterial perfusion pressure.", listOf("GFR", "Homeostasis"), category = "Physiology"),
    DictTerm("d3", "Bioavailability", "F", "by-oh-uh-vay-luh-BIL-ih-tee", "Therapeutics", "The fraction of an administered dose of a drug that reaches the systemic circulation in an unchanged, pharmacologically active form.", listOf("First-pass metabolism", "Half-life"), category = "Pharmacology", linkedDrugId = "lumefantrine"),
    DictTerm("d4", "Glomerular Filtration Rate", "GFR", "gloh-MER-yoo-lar", "Human Physiology 2", "The volume of plasma filtered from the glomerular capillaries into Bowman capsule per unit time, commonly used to assess renal function.", listOf("Autoregulation", "Creatinine"), category = "Physiology"),
    DictTerm("d5", "Homeostasis", "", "hoh-mee-oh-STAY-sis", "Human Physiology 2", "Maintenance of a stable internal physiological environment through coordinated negative and positive feedback mechanisms.", listOf("Autoregulation"), category = "Physiology"),
    DictTerm("d6", "Hypertrophy", "", "hy-PER-troh-fee", "Human Pathology 2", "An increase in the size of individual cells resulting in an increase in the overall size of the organ or tissue.", listOf("Hyperplasia", "Atrophy"), category = "Pathology"),
    DictTerm("d7", "Incidence", "", "IN-sih-dens", "Public Health", "The number of new cases of a disease developing in a defined population at risk over a specified period of time.", listOf("Prevalence"), category = "General"),
    DictTerm("d8", "Km (Michaelis Constant)", "Km", "kay-EM", "Biochemistry", "The substrate concentration at which an enzymatic reaction proceeds at half of its maximum velocity (Vmax); inversely related to binding affinity.", listOf("Vmax"), category = "General"),
    DictTerm("d9", "Necrosis", "", "neh-KROH-sis", "Human Pathology 2", "Unregulated cell death following irreversible injury, typically accompanied by membrane rupture, enzymatic digestion, and local inflammation.", listOf("Apoptosis"), category = "Pathology"),
    DictTerm("d10", "Prevalence", "", "PREV-uh-lens", "Public Health", "The total proportion of a population living with a given condition at a specific point in time or over a defined period.", listOf("Incidence"), category = "General"),
    DictTerm("d11", "Sensitivity", "SN", "sen-sih-TIV-ih-tee", "Diagnostics", "The ability of a diagnostic test to correctly identify individuals who have the disease (true positive rate).", listOf("Specificity"), category = "General"),
    DictTerm("d12", "Specificity", "SP", "spes-ih-FIS-ih-tee", "Diagnostics", "The ability of a diagnostic test to correctly identify individuals who do not have the disease (true negative rate).", listOf("Sensitivity"), category = "General"),
    DictTerm("d13", "Prodrug", "", "PRO-drug", "Therapeutics", "A pharmacologically inactive compound converted in vivo by enzymatic or chemical processes into its active metabolite (e.g., isoniazid, enalapril, omeprazole).", listOf("Isoniazid", "Enalapril"), category = "Pharmacology", linkedDrugId = "isoniazid", linkedDiseaseId = "tb"),
    DictTerm("d14", "Autoinduction", "", "aw-toh-in-DUK-shun", "Therapeutics", "A phenomenon in which a drug stimulates hepatic enzymes responsible for its own metabolism, shortening its half-life over time (e.g., carbamazepine).", listOf("Half-life", "CYP450"), category = "Pharmacology", linkedDrugId = "carbamazepine", linkedDiseaseId = "epilepsy"),
    DictTerm("d15", "brady- (Prefix)", "brady-", "BRAY-dee", "Human Anatomy 2", "Prefix denoting slow (e.g., bradycardia = slow heart rate, bradykinesia = slow movement).", listOf("tachy-"), category = "Root/Prefix/Suffix"),
    DictTerm("d16", "tachy- (Prefix)", "tachy-", "TAK-ee", "Human Physiology 2", "Prefix denoting rapid or fast (e.g., tachycardia, tachypnoea).", listOf("brady-"), category = "Root/Prefix/Suffix"),
    DictTerm("d17", "-itis (Suffix)", "-itis", "EYE-tis", "Human Pathology 2", "Suffix indicating inflammation of a tissue or organ (e.g., hepatitis, optic neuritis, gastritis).", listOf("Necrosis"), category = "Root/Prefix/Suffix"),
    DictTerm("d18", "nephr/o (Root)", "nephr/o", "NEF-roh", "Human Anatomy 2", "Combining root referring to the kidney (e.g., nephron, nephritis, nephrotoxicity).", listOf("GFR"), category = "Root/Prefix/Suffix", linkedDiseaseId = "aki_diuretics"),
    DictTerm("d19", "hepat/o (Root)", "hepat/o", "HEP-ah-toh", "Human Anatomy 2", "Combining root referring to the liver (e.g., hepatotoxicity, hepatocyte).", listOf("Isoniazid", "Rifampicin"), category = "Root/Prefix/Suffix", linkedDrugId = "isoniazid"),
    DictTerm("d20", "Therapeutic Index", "TI", "ther-ah-PYOO-tik IN-deks", "Therapeutics", "Ratio comparing the toxic dose (TD50) to the effective dose (ED50); a narrow TI indicates a small margin of safety (e.g., warfarin, carbamazepine).", listOf("Warfarin", "Carbamazepine"), category = "Pharmacology", linkedDrugId = "warfarin")
)

val DAILY_QUOTES = listOf(
    DailyQuote("The good physician treats the disease; the great physician treats the patient who has the disease.", "William Osler"),
    DailyQuote("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Will Durant"),
    DailyQuote("He who has a why to live can bear almost any how.", "Friedrich Nietzsche"),
    DailyQuote("Wherever the art of medicine is loved, there is also a love of humanity.", "Hippocrates"),
    DailyQuote("Small daily improvements over time lead to stunning results.", "Robin Sharma"),
    DailyQuote("To study the phenomena of disease without books is to sail an uncharted sea.", "William Osler"),
    DailyQuote("Discipline is choosing between what you want now and what you want most.", "Abraham Lincoln"),
    DailyQuote("The obstacle is the way.", "Marcus Aurelius"),
    DailyQuote("Medicine is a science of uncertainty and an art of probability.", "William Osler"),
    DailyQuote("Luck is what happens when preparation meets opportunity.", "Seneca"),
    DailyQuote("Consistency compounds quietly until the day everyone calls it talent.", "Study Reflection"),
    DailyQuote("Cure sometimes, treat often, comfort always.", "Hippocratic Tradition"),
    DailyQuote("Focus on being productive instead of busy.", "Tim Ferriss"),
    DailyQuote("Hard choices, easy life. Easy choices, hard life.", "Jerzy Gregorek"),
    DailyQuote("You do not rise to the level of your goals. You fall to the level of your systems.", "James Clear")
)

fun getDailyQuote(): DailyQuote {
    val dayOfYear = LocalDate.now().dayOfYear
    return DAILY_QUOTES[dayOfYear % DAILY_QUOTES.size]
}

fun todayIso(): String = LocalDate.now().toString()

fun addDaysIso(days: Int): String = LocalDate.now().plusDays(days.toLong()).toString()

fun daysUntil(iso: String): Long {
    return try {
        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(iso))
    } catch (_: Exception) {
        -1L
    }
}

fun nowReadable(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))

fun fmtSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    if (bytes < 1024L * 1024L) return "${max(1L, (bytes / 1024.0).roundToInt().toLong())} KB"
    return String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

fun gradeFor(pct: Double): String {
    for (g in GRADE_SCALE) {
        if (pct >= g.min) return g.grade
    }
    return "D+"
}

fun calcStreak(studyDates: List<String>): Int {
    if (studyDates.isEmpty()) return 0
    val set = studyDates.toSet()
    var streak = 0
    var d = LocalDate.now()
    while (set.contains(d.toString())) {
        streak++
        d = d.minusDays(1)
    }
    return streak
}

fun getCaMetrics(caData: Map<String, CaEntry>, cid: String): CaMetrics {
    val d = caData[cid] ?: CaEntry()
    val w1 = d.wTest1.toDoubleOrNull() ?: 0.0
    val w2 = d.wTest2.toDoubleOrNull() ?: 0.0
    val wA = d.wAssign.toDoubleOrNull() ?: 0.0
    val wL = d.wLab.toDoubleOrNull() ?: 0.0
    val t1 = d.test1.toDoubleOrNull() ?: 0.0
    val t2 = d.test2.toDoubleOrNull() ?: 0.0
    val a = d.assignment.toDoubleOrNull() ?: 0.0
    val l = d.lab.toDoubleOrNull() ?: 0.0
    val ex = d.examScore.toDoubleOrNull() ?: 0.0
    val totalW = w1 + w2 + wA + wL
    val caScore = (t1 / 100.0) * w1 + (t2 / 100.0) * w2 + (a / 100.0) * wA + (l / 100.0) * wL
    val examContrib = (ex / 100.0) * 60.0
    return CaMetrics(d, totalW, caScore, examContrib)
}

fun computeAchievements(state: AppState): List<Achievement> {
    val revisedTopics = state.topics.count { it.status == "Revised" }
    val totalReviews = state.cards.sumOf { it.reviews }
    val streak = calcStreak(state.studyDates)
    val highQuiz = state.attempts.count { it.total > 0 && (it.correct.toDouble() / it.total) >= 0.8 }
    val examSims = state.attempts.count { it.type == "Exam Simulation" }
    val completedCases = state.cases.count { it.status == "Completed" }
    val drugExplored = state.drugState.recentIds.size
    val qbankMastered = state.qbank.count { it.lastCorrect == true }
    val improvedSubject = state.attempts.groupBy { it.courseId }.values.any { arr ->
        arr.size >= 2 &&
            (arr.last().let { if (it.total > 0) it.correct.toDouble() / it.total else 0.0 }) >=
            (arr.first().let { if (it.total > 0) it.correct.toDouble() / it.total else 0.0 }) + 0.15
    }
    return listOf(
        Achievement("topic_1", "Topics", "First Topic Revised", "Complete and mark your first study topic as Revised.", revisedTopics, 1),
        Achievement("topic_10", "Topics", "Momentum Builder", "Mark 10 study topics as Revised.", revisedTopics, 10),
        Achievement("streak_3", "Consistency", "3-Day Streak", "Log real study activity on 3 consecutive days.", streak, 3),
        Achievement("streak_7", "Consistency", "Weekly Discipline", "Maintain a 7-day study streak.", streak, 7),
        Achievement("fc_10", "Flashcards", "Active Recall Starter", "Complete 10 flashcard reviews.", totalReviews, 10),
        Achievement("fc_50", "Flashcards", "Anki Machine", "Complete 50 flashcard reviews.", totalReviews, 50),
        Achievement("quiz_80", "Quizzes", "High Scorer", "Score 80% or higher on a logged quiz or test.", highQuiz, 1),
        Achievement("exam_sim", "Quizzes", "Exam Ready", "Complete an Exam Simulation entry.", examSims, 1),
        Achievement("improve_1", "Improvement", "Comeback Kid", "Improve a subject score by at least +15% across attempts.", if (improvedSubject) 1 else 0, 1),
        Achievement("case_1", "Milestones", "Bedside Thinker", "Complete your first interactive clinical case.", completedCases, 1),
        Achievement("vault_5", "Milestones", "Library Curator", "Upload 5 study files into your course vault.", state.files.size, 5),
        Achievement("deck_25", "Milestones", "Deck Architect", "Build or import 25 flashcards into your collection.", state.cards.size, 25),
        Achievement("drug_5", "Pharmacology", "Pharmacology Explorer", "Study 5 Drug Library topics or drug profiles.", drugExplored, 5),
        Achievement("notes_3", "Milestones", "Note Maker", "Create 3 personal study notes linked to your courses.", state.notes.size, 3),
        Achievement("qbank_5", "Quizzes", "Question Bank Builder", "Answer 5 Question Bank items correctly.", qbankMastered, 5)
    )
}

fun detectSeparator(text: String): Char {
    val sample = text.lineSequence().take(8).joinToString("\n")
    val tabs = sample.count { it == '\t' }
    val commas = sample.count { it == ',' }
    val semis = sample.count { it == ';' }
    return when {
        tabs >= commas && tabs >= semis && tabs > 0 -> '\t'
        semis > commas -> ';'
        else -> ','
    }
}

fun parseDelimitedText(text: String, delim: Char): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        val next = if (i + 1 < text.length) text[i + 1] else null
        if (inQuotes) {
            if (ch == '"' && next == '"') {
                field.append('"')
                i++
            } else if (ch == '"') {
                inQuotes = false
            } else {
                field.append(ch)
            }
        } else {
            when {
                ch == '"' -> inQuotes = true
                ch == delim -> {
                    row.add(field.toString())
                    field.clear()
                }
                ch == '\r' && next == '\n' -> {
                    row.add(field.toString())
                    rows.add(row)
                    row = mutableListOf()
                    field.clear()
                    i++
                }
                ch == '\n' || ch == '\r' -> {
                    row.add(field.toString())
                    rows.add(row)
                    row = mutableListOf()
                    field.clear()
                }
                else -> field.append(ch)
            }
        }
        i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) {
        row.add(field.toString())
        rows.add(row)
    }
    return rows.filter { r -> r.any { it.trim().isNotEmpty() } }
}
