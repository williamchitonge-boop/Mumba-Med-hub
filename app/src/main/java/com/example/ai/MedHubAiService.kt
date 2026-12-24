package com.example.ai

import android.util.Log
import com.example.data.ClinicalCase
import com.example.data.Course
import com.example.data.DrugLibraryData
import com.example.data.DrugProfile
import com.example.data.LEVEL_YEAR_2
import com.example.data.PathwayStep
import com.example.data.shortLabelForLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "MedHubAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedFlashcard(
    val front: String,
    val back: String,
    val extra: String = "",
    val topicTag: String = ""
)

data class GeneratedDictEntry(
    val term: String,
    val abbr: String,
    val pron: String,
    val subject: String,
    val category: String,
    val def: String,
    val related: List<String>
)

data class AiChatMessage(
    val id: String,
    val role: String, // "user" | "model"
    val text: String
)

data class GeneratedMcq(
    val stem: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val topic: String = ""
)

data class ExamPrepQuestion(
    val title: String,
    val scenario: String,
    val prompt: String,
    val marks: Int = 10,
    val keyHints: List<String> = emptyList()
)

data class ExamPrepFeedback(
    val score: Int,
    val maxScore: Int = 10,
    val verdict: String,
    val strengths: List<String>,
    val missedPoints: List<String>,
    val modelAnswer: String,
    val studyTip: String
)

class MedHubAiService {

    private val systemText = """
        You are Mumba AI, MEDHUB's medical education assistant for Copperbelt University (CBU) School of Medicine students (2nd and 3rd year).
        Follow these strict rules:
        - Introduce or refer to yourself as Mumba AI when appropriate.
        - Produce accurate, clear, high-yield academic medical explanations tailored to the student's active year.
        - All clinical cases MUST be clearly fictional educational scenarios (never real patient records).
        - Emphasize mechanisms, pathophysiology, clinical reasoning, and pharmacology concepts — never autonomous prescribing or patient-specific medical advice.
        - Remind students concisely where appropriate to verify guidelines, dosing, and exam specifics with faculty notes/official textbooks.
        Formatting rules (VERY IMPORTANT):
        - NEVER bold single letters inside a word (write **Rifampicin (R)**, NEVER **R**ifampicin).
        - Use clean short headings starting with ## for major sections.
        - Use simple dash bullets (- ) for lists and nested two-space indents for sub-points.
        - Use exact labeled lines when highlighting pearls so the app can color-code them:
          Side Effects: ...
          Contraindications: ...
          Monitoring: ...
          Mechanism: ...
          High-Yield: ...
          CBU Study Tip: ...
        - Do NOT put raw asterisks around entire headings or overuse bold/italic clutter. Keep paragraphs crisp and scannable.
    """.trimIndent()

    // ----- Schemas (using Schema.obj, never Schema.object) -----

    private val flashcardListSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Clear active-recall question prompt"),
                        "back" to Schema.string(description = "Concise, accurate answer"),
                        "extra" to Schema.string(description = "Short clinical pearl, mnemonic, or mechanism note"),
                        "topicTag" to Schema.string(description = "Short 1-3 word topic label")
                    ),
                    optionalProperties = listOf("extra", "topicTag")
                ),
                description = "List of medical study flashcards"
            )
        )
    )

    private val dictEntrySchema = Schema.obj(
        properties = mapOf(
            "term" to Schema.string(description = "Canonical medical term"),
            "abbr" to Schema.string(description = "Common abbreviation or empty string"),
            "pron" to Schema.string(description = "Simple phonetic pronunciation guide"),
            "subject" to Schema.string(description = "Relevant CBU medical course name"),
            "category" to Schema.enumeration(
                values = listOf("Anatomy", "Physiology", "Pathology", "Pharmacology", "Root/Prefix/Suffix", "General"),
                description = "Medical dictionary category"
            ),
            "def" to Schema.string(description = "Clear, exam-ready medical definition with a brief clinical correlate"),
            "related" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 closely related medical terms"
            )
        ),
        optionalProperties = listOf("abbr", "pron", "related")
    )

    private val clinicalCaseSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short fictional case title"),
            "specialty" to Schema.enumeration(
                values = listOf(
                    "Cardiovascular", "Respiratory", "Gastrointestinal", "Endocrine",
                    "Renal", "Neurological", "Haematology", "Infectious Diseases", "Other"
                )
            ),
            "difficulty" to Schema.enumeration(values = listOf("Beginner", "Intermediate", "Advanced")),
            "duration" to Schema.string(description = "Estimated study duration such as 15 min"),
            "presentation" to Schema.string(description = "Step 1: Fictional patient presentation with age, sex, chief complaint, and duration"),
            "history" to Schema.string(description = "Step 2: Focused history of presenting illness, past medical/drug history, and red flags"),
            "exam" to Schema.string(description = "Step 3: Vital signs and key physical examination findings"),
            "investigations" to Schema.string(description = "Step 4: Relevant bedside, laboratory, and imaging findings"),
            "reasoning" to Schema.string(description = "Step 5: 4 to 5 targeted clinical reasoning questions WITH concise model answers beneath each question"),
            "differential" to Schema.string(description = "Step 6: Prioritized differential diagnoses explaining why each fits or does not fit"),
            "pathophysiology" to Schema.string(description = "Step 7: Mechanism of disease and pharmacological rationale/drug mechanisms where applicable"),
            "explanation" to Schema.string(description = "Step 8: Final unifying diagnosis, high-yield teaching points, drug adverse effects/interactions/monitoring (if 3rd year/pharmacology), and educational disclaimer")
        )
    )

    private val mcqListSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stem" to Schema.string(description = "Exam-style multiple choice question stem"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 distinct, plausible answer options (no letter prefixes like A.)"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0, 1, 2, or 3) of the single best answer"),
                        "explanation" to Schema.string(description = "Clear rationale explaining why the correct answer is right and key distractors are wrong"),
                        "topic" to Schema.string(description = "Short 1-3 word topic label")
                    ),
                    optionalProperties = listOf("topic")
                )
            )
        )
    )

    private val drugDraftListSchema = Schema.obj(
        properties = mapOf(
            "drugs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "genericName" to Schema.string(description = "Standard INN/generic drug name"),
                        "pharmacologicalClass" to Schema.string(description = "Primary pharmacological class"),
                        "classification" to Schema.string(description = "Concise classification summary"),
                        "subclass" to Schema.string(description = "Specific subclass or generation"),
                        "molecularTargets" to Schema.string(description = "Receptor, enzyme, channel, or pathogen target"),
                        "mechanismOfAction" to Schema.string(description = "Clear mechanism of action"),
                        "pharmacodynamics" to Schema.string(description = "Core pharmacodynamic effects"),
                        "pharmacokinetics" to Schema.string(description = "ADME summary: absorption, distribution, metabolism, excretion, key half-life concepts"),
                        "educationalIndications" to Schema.string(description = "Major educational/guideline indications (no patient-specific dosing prescriptions)"),
                        "adverseEffectConcepts" to Schema.string(description = "Classic and serious adverse effects"),
                        "contraindicationsPrecautions" to Schema.string(description = "Major contraindications and high-risk groups"),
                        "drugInteractionConcepts" to Schema.string(description = "Key PK/PD drug interactions"),
                        "monitoringPrinciples" to Schema.string(description = "Clinical and lab monitoring concepts"),
                        "pharmacologicalComparisons" to Schema.string(description = "Brief comparison to similar agents"),
                        "terminology" to Schema.array(items = Schema.string(), description = "3-6 key pharmacology terms"),
                        "relatedClasses" to Schema.array(items = Schema.string(), description = "2-4 related drug classes"),
                        "searchTerms" to Schema.array(items = Schema.string(), description = "4-8 search keywords, disease names, or abbreviations"),
                        "mechanismSteps" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "title" to Schema.string(description = "Short step title"),
                                    "detail" to Schema.string(description = "One-sentence step detail")
                                )
                            ),
                            description = "3 to 5 sequential mechanism pathway steps"
                        )
                    ),
                    optionalProperties = listOf("subclass", "molecularTargets", "pharmacologicalComparisons", "terminology", "relatedClasses", "searchTerms", "mechanismSteps")
                )
            )
        )
    )

    private val examPrepQuestionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short station or question title"),
            "scenario" to Schema.string(description = "Brief fictional clinical vignette or background context (empty if pure SAQ)"),
            "prompt" to Schema.string(description = "Exact OSCE/Viva examiner question or structured written exam question"),
            "marks" to Schema.integer(description = "Total marks for this question, usually 10"),
            "keyHints" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 short direction hints without giving away the answer"
            )
        ),
        optionalProperties = listOf("scenario", "keyHints")
    )

    private val examPrepFeedbackSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Numeric score awarded between 0 and maxScore"),
            "maxScore" to Schema.integer(description = "Maximum marks (usually 10)"),
            "verdict" to Schema.string(description = "Short label: Distinction, Strong Pass, Borderline, or Needs Revision"),
            "strengths" to Schema.array(items = Schema.string(), description = "2 to 4 points the student got right"),
            "missedPoints" to Schema.array(items = Schema.string(), description = "2 to 4 important exam points missed or inaccurate"),
            "modelAnswer" to Schema.string(description = "Concise, structured exam-ready model answer"),
            "studyTip" to Schema.string(description = "One actionable CBU exam preparation tip")
        )
    )

    // ----- Lazy Model Instances -----

    private fun tutorConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig { thinkingLevel = level }
        maxOutputTokens = 2048
    }

    private fun jsonConfig(schema: Schema, maxTokens: Int, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = tutorConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackTutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = tutorConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryFlashcardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(flashcardListSchema, 8192, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackFlashcardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(flashcardListSchema, 8192, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryDictModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(dictEntrySchema, 4096, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackDictModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(dictEntrySchema, 4096, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryCaseModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(clinicalCaseSchema, 8192, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackCaseModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(clinicalCaseSchema, 8192, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryMcqModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(mcqListSchema, 8192, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackMcqModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(mcqListSchema, 8192, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryDrugModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(drugDraftListSchema, 8192, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackDrugModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(drugDraftListSchema, 8192, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryExamQModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(examPrepQuestionSchema, 4096, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackExamQModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(examPrepQuestionSchema, 4096, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryExamGradeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(examPrepFeedbackSchema, 4096, ThinkingLevel.LOW),
            systemInstruction = content { text(systemText) }
        )
    }

    private val fallbackExamGradeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(examPrepFeedbackSchema, 4096, ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemText) }
        )
    }

    // ----- Failover Engine -----

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // ----- 1. AI Flashcard Generator -----

    suspend fun generateFlashcards(
        academicLevel: String,
        course: Course,
        topic: String,
        notesText: String,
        count: Int,
        difficulty: String
    ): List<GeneratedFlashcard> {
        val safeCount = count.coerceIn(3, 15)
        val prompt = buildString {
            appendLine("Create exactly $safeCount active-recall medical flashcards.")
            appendLine("Academic level: ${shortLabelForLevel(academicLevel)}")
            appendLine("Course: ${course.code} — ${course.name}")
            if (topic.isNotBlank()) appendLine("Target topic: $topic")
            appendLine("Style/focus: $difficulty")
            if (notesText.isNotBlank()) {
                appendLine("Base the cards strictly on these student-provided notes first (supplement gently only if needed for clarity):")
                appendLine(notesText.take(6000))
            } else {
                appendLine("Cover the highest-yield exam concepts for this CBU course and topic.")
            }
            appendLine("Keep each front prompt unambiguous and each back answer concise, accurate, and exam-focused.")
        }

        val rawJson = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty response.")
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("cards") ?: JSONArray()
        val results = mutableListOf<GeneratedFlashcard>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val front = obj.optString("front").trim()
            val back = obj.optString("back").trim()
            if (front.isNotEmpty() && back.isNotEmpty()) {
                results.add(
                    GeneratedFlashcard(
                        front = front,
                        back = back,
                        extra = obj.optString("extra").trim(),
                        topicTag = obj.optString("topicTag").trim().ifBlank { topic.trim() }
                    )
                )
            }
        }
        if (results.isEmpty()) throw IllegalStateException("No flashcards could be parsed from the response.")
        return results
    }

    // ----- 2. Smart Medical Dictionary Lookup -----

    suspend fun lookupDictionaryTerm(
        query: String,
        academicLevel: String,
        yearCourseNames: List<String>
    ): GeneratedDictEntry {
        val levelDesc = if (academicLevel == LEVEL_YEAR_2) {
            "2nd Year Medical Student (Anatomy, Physiology, Biochemistry, Behavioural Sciences, Public Health Foundations)"
        } else {
            "3rd Year Medical Student (Applied Medical Sciences including Pathology, Therapeutics/Pharmacology, Diagnostics, Lab Sciences, Clinical Sciences)"
        }
        val prompt = buildString {
            appendLine("Define the medical term: \"${query.trim()}\"")
            appendLine("Audience: $levelDesc")
            if (yearCourseNames.isNotEmpty()) {
                appendLine("Preferred subject names if relevant: ${yearCourseNames.joinToString(", ")}")
            }
            appendLine("Include a clear definition and 1 short high-yield clinical or exam pearl inside 'def'.")
        }

        val rawJson = runWithFallback(primaryDictModel, fallbackDictModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty definition.")
        val json = JSONObject(rawJson)
        val relatedArr = json.optJSONArray("related") ?: JSONArray()
        val related = (0 until relatedArr.length()).mapNotNull { idx ->
            relatedArr.optString(idx).trim().takeIf { it.isNotEmpty() }
        }.take(5)

        return GeneratedDictEntry(
            term = json.optString("term").trim().ifBlank { query.trim() },
            abbr = json.optString("abbr").trim(),
            pron = json.optString("pron").trim(),
            subject = json.optString("subject").trim().ifBlank { yearCourseNames.firstOrNull() ?: "General Medicine" },
            category = json.optString("category").trim().ifBlank { "General" },
            def = json.optString("def").trim(),
            related = related
        )
    }

    // ----- 3. 8-Step AI Clinical Case Generator -----

    suspend fun generateClinicalCase(
        academicLevel: String,
        coveredTopics: List<String>,
        focusTopic: String,
        specialtyHint: String,
        difficulty: String,
        includeDrugs: Boolean,
        selectedDrugsSummary: List<String>
    ): ClinicalCase {
        val isYear3 = academicLevel != LEVEL_YEAR_2
        val prompt = buildString {
            appendLine("Generate ONE realistic, strictly FICTIONAL 8-step educational clinical case for a medical student.")
            appendLine("Academic level: ${shortLabelForLevel(academicLevel)}")
            appendLine("Difficulty: $difficulty")
            if (specialtyHint != "Any") appendLine("Preferred specialty: $specialtyHint")
            if (focusTopic.isNotBlank()) appendLine("Specific focus topic: $focusTopic")
            if (coveredTopics.isNotEmpty()) {
                appendLine("Topics the student has already covered (anchor the case around these):")
                appendLine(coveredTopics.take(20).joinToString("; "))
            }
            if (isYear3 && includeDrugs && selectedDrugsSummary.isNotEmpty()) {
                appendLine("IMPORTANT (3rd Year Pharmacology Integration): Incorporate relevant medications from the student's Drug Library below — test mechanism of action, indications, classic adverse effects, contraindications, drug interactions, and monitoring principles in Steps 2, 5, 7, and 8 (WITHOUT giving autonomous patient dosing prescriptions):")
                appendLine(selectedDrugsSummary.joinToString("\n"))
            } else if (isYear3 && includeDrugs) {
                appendLine("IMPORTANT (3rd Year): Integrate core pharmacology / Therapeutics reasoning (drug classes, mechanisms, adverse effects, interactions, monitoring principles) into Steps 5, 7, and 8.")
            } else {
                appendLine("Keep clinical reasoning appropriate for a 2nd-year foundational medical student (anatomy, physiology, biochemistry, and basic clinical correlation).")
            }
            appendLine("In Step 5 ('reasoning'), write 4-5 numbered clinical reasoning questions each followed immediately by a clear 'Answer:' line so the student can test themselves across the 8 steps.")
        }

        val rawJson = runWithFallback(primaryCaseModel, fallbackCaseModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty clinical case.")
        val json = JSONObject(rawJson)
        return ClinicalCase(
            id = "aicase_${System.currentTimeMillis()}",
            title = json.optString("title").trim().ifBlank { "AI Educational Case" },
            specialty = json.optString("specialty").trim().ifBlank { "Other" },
            difficulty = json.optString("difficulty").trim().ifBlank { difficulty },
            duration = json.optString("duration").trim().ifBlank { "15 min" },
            status = "Not Started",
            presentation = json.optString("presentation").trim(),
            history = json.optString("history").trim(),
            exam = json.optString("exam").trim(),
            investigations = json.optString("investigations").trim(),
            reasoning = json.optString("reasoning").trim(),
            differential = json.optString("differential").trim(),
            pathophysiology = json.optString("pathophysiology").trim(),
            explanation = json.optString("explanation").trim()
        )
    }

    // ----- 4. Streaming Multi-Turn AI Tutor -----

    suspend fun streamTutorReply(
        history: List<AiChatMessage>,
        userMessage: String,
        academicLevel: String,
        courseContext: Course?,
        coveredTopics: List<String>,
        onDelta: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history.takeLast(14).map { msg ->
            content(role = msg.role) { text(msg.text) }
        }
        val contextualPrompt = buildString {
            append("[Context: ${shortLabelForLevel(academicLevel)}")
            if (courseContext != null) append(" · Course: ${courseContext.code} ${courseContext.name}")
            if (coveredTopics.isNotEmpty()) append(" · Covered topics: ${coveredTopics.take(8).joinToString(", ")}")
            appendLine("]")
            append(userMessage.trim())
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    // ----- 5. AI MCQ Generator from Notes or Topics -----

    suspend fun generateMcqs(
        academicLevel: String,
        course: Course,
        topic: String,
        notesText: String,
        count: Int
    ): List<GeneratedMcq> {
        val safeCount = count.coerceIn(3, 12)
        val prompt = buildString {
            appendLine("Generate exactly $safeCount high-yield exam-style single-best-answer MCQs with 4 options each.")
            appendLine("Academic level: ${shortLabelForLevel(academicLevel)}")
            appendLine("Course: ${course.code} — ${course.name}")
            if (topic.isNotBlank()) appendLine("Topic: $topic")
            if (notesText.isNotBlank()) {
                appendLine("Base the MCQs strictly on these student notes first:")
                appendLine(notesText.take(6500))
            } else {
                appendLine("Target the highest-yield CBU exam concepts for this course and topic.")
            }
            appendLine("Do NOT prefix options with A., B., C., or D. Set correctIndex strictly between 0 and 3.")
        }

        val rawJson = runWithFallback(primaryMcqModel, fallbackMcqModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("Mumba AI returned an empty MCQ list.")
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("questions") ?: JSONArray()
        val out = mutableListOf<GeneratedMcq>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val stem = obj.optString("stem").trim()
            val optsArr = obj.optJSONArray("options") ?: continue
            val opts = (0 until optsArr.length()).mapNotNull { j ->
                optsArr.optString(j).trim().takeIf { it.isNotEmpty() }
            }.take(4)
            if (stem.isNotEmpty() && opts.size >= 2) {
                val cIdx = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
                out.add(
                    GeneratedMcq(
                        stem = stem,
                        options = opts,
                        correctIndex = cIdx,
                        explanation = obj.optString("explanation").trim(),
                        topic = obj.optString("topic").trim().ifBlank { topic.trim().ifBlank { "General" } }
                    )
                )
            }
        }
        if (out.isEmpty()) throw IllegalStateException("No MCQs could be parsed from Mumba AI's response.")
        return out
    }

    // ----- 6. Admin AI Drug Library Draft Generator -----

    suspend fun generateDrugDrafts(
        requestPrompt: String,
        diseaseCategoryId: String,
        count: Int
    ): List<DrugProfile> {
        val safeCount = count.coerceIn(1, 5)
        val categoryLabel = DrugLibraryData.categories.find { it.id == diseaseCategoryId }?.name
        val existingNames = DrugLibraryData.allDrugs.map { it.genericName.lowercase() }.take(80).joinToString(", ")

        val prompt = buildString {
            appendLine("Draft $safeCount complete, textbook-accurate educational pharmacology DrugProfile entries matching MEDHUB's Drug Library format.")
            appendLine("Admin request (specific drug name(s), drug class, body system, or disease): ${requestPrompt.trim()}")
            if (categoryLabel != null) {
                appendLine("Body system / category hint: $categoryLabel")
            }
            if (existingNames.isNotBlank()) {
                appendLine("Unless the admin explicitly asked for one by name, avoid duplicating drugs already in the library (sample): $existingNames")
            }
            appendLine("Keep entries strictly educational (NO autonomous patient-specific dosing prescriptions). Provide 3-5 clear mechanismSteps per drug.")
        }

        val rawJson = runWithFallback(primaryDrugModel, fallbackDrugModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("Mumba AI returned an empty drug draft.")
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("drugs") ?: JSONArray()

        fun strList(obj: JSONObject, key: String): List<String> {
            val ja = obj.optJSONArray(key) ?: return emptyList()
            return (0 until ja.length()).mapNotNull { idx ->
                ja.optString(idx).trim().takeIf { it.isNotEmpty() }
            }
        }

        val relatedDiseaseIds = if (diseaseCategoryId != "ALL") {
            DrugLibraryData.diseaseTopics.filter { it.categoryId == diseaseCategoryId }.map { it.id }.take(2)
        } else emptyList()

        val out = mutableListOf<DrugProfile>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("genericName").trim()
            val pharmClass = o.optString("pharmacologicalClass").trim()
            val moa = o.optString("mechanismOfAction").trim()
            if (name.isEmpty() || pharmClass.isEmpty() || moa.isEmpty()) continue

            val safeId = "cloud_" + name.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(40)
                .ifBlank { "drug_${System.currentTimeMillis()}_$i" }

            val stepsArr = o.optJSONArray("mechanismSteps") ?: JSONArray()
            val steps = (0 until stepsArr.length()).mapNotNull { j ->
                val so = stepsArr.optJSONObject(j) ?: return@mapNotNull null
                val t = so.optString("title").trim()
                val d = so.optString("detail").trim()
                if (t.isNotEmpty() || d.isNotEmpty()) PathwayStep(t, d) else null
            }

            out.add(
                DrugProfile(
                    id = safeId,
                    genericName = name,
                    pharmacologicalClass = pharmClass,
                    classification = o.optString("classification").trim().ifBlank { pharmClass },
                    mechanismOfAction = moa,
                    pharmacodynamics = o.optString("pharmacodynamics").trim(),
                    pharmacokinetics = o.optString("pharmacokinetics").trim(),
                    educationalIndications = o.optString("educationalIndications").trim(),
                    adverseEffectConcepts = o.optString("adverseEffectConcepts").trim(),
                    contraindicationsPrecautions = o.optString("contraindicationsPrecautions").trim(),
                    drugInteractionConcepts = o.optString("drugInteractionConcepts").trim(),
                    monitoringPrinciples = o.optString("monitoringPrinciples").trim(),
                    terminology = strList(o, "terminology"),
                    relatedClasses = strList(o, "relatedClasses"),
                    relatedDiseaseIds = relatedDiseaseIds,
                    relatedPrincipleIds = emptyList(),
                    references = listOf("Admin-published Cloud Drug Library entry — verify with official guidelines"),
                    mechanismSteps = steps,
                    searchTerms = strList(o, "searchTerms"),
                    subject = "Therapeutics",
                    subclass = o.optString("subclass").trim(),
                    molecularTargets = o.optString("molecularTargets").trim(),
                    pharmacologicalComparisons = o.optString("pharmacologicalComparisons").trim(),
                    reviewStatus = "AI-drafted · Admin published — verify with official guidelines",
                    lastReviewDate = "Cloud Library",
                    jurisdictionNote = "General established pharmacology (not jurisdiction-specific dosing)"
                )
            )
        }
        if (out.isEmpty()) throw IllegalStateException("No drug profiles could be parsed from Mumba AI's response.")
        return out
    }

    // ----- 7. Exam Preparation Mode (OSCE / Viva & Written SAQ) -----

    suspend fun generateExamPrepQuestion(
        academicLevel: String,
        courseLabel: String,
        mode: String, // "OSCE / Viva" | "Written SAQ"
        topic: String
    ): ExamPrepQuestion {
        val prompt = buildString {
            appendLine("Create ONE realistic CBU medical school $mode exam question worth 10 marks.")
            appendLine("Academic level: ${shortLabelForLevel(academicLevel)}")
            appendLine("Course scope: $courseLabel")
            if (topic.isNotBlank()) appendLine("Target topic: ${topic.trim()}")
            if (mode.contains("OSCE", ignoreCase = true) || mode.contains("Viva", ignoreCase = true)) {
                appendLine("Style: Spoken examiner station — include a brief fictional bedside or lab vignette and ask clear structured oral sub-questions.")
            } else {
                appendLine("Style: Structured short-answer / mini-essay university exam question broken into (a), (b), (c) parts totaling 10 marks.")
            }
            appendLine("Keep scenario strictly fictional and educational.")
        }

        val rawJson = runWithFallback(primaryExamQModel, fallbackExamQModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("Mumba AI returned an empty exam question.")
        val json = JSONObject(rawJson)
        val hintsArr = json.optJSONArray("keyHints") ?: JSONArray()
        val hints = (0 until hintsArr.length()).mapNotNull { hintsArr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        return ExamPrepQuestion(
            title = json.optString("title").trim().ifBlank { "$mode Station" },
            scenario = json.optString("scenario").trim(),
            prompt = json.optString("prompt").trim(),
            marks = json.optInt("marks", 10).coerceIn(5, 20),
            keyHints = hints
        )
    }

    suspend fun gradeExamPrepAnswer(
        academicLevel: String,
        courseLabel: String,
        mode: String,
        question: ExamPrepQuestion,
        studentAnswer: String
    ): ExamPrepFeedback {
        val prompt = buildString {
            appendLine("Act as a fair, encouraging CBU medical school examiner grading a $mode response out of ${question.marks} marks.")
            appendLine("Academic level: ${shortLabelForLevel(academicLevel)} | Course: $courseLabel")
            if (question.scenario.isNotBlank()) appendLine("Scenario: ${question.scenario}")
            appendLine("Question: ${question.prompt}")
            appendLine("Student's Answer: ${studentAnswer.trim().take(4000)}")
            appendLine("Award an honest mark out of ${question.marks}, highlight strengths, list specific missed points, provide a crisp structured modelAnswer using plain clean formatting (no mid-word bolding), and give one actionable studyTip.")
        }

        val rawJson = runWithFallback(primaryExamGradeModel, fallbackExamGradeModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val txt = chunk.text
                if (!txt.isNullOrEmpty()) buf.append(txt)
            }
            buf.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("Mumba AI returned empty grading feedback.")
        val json = JSONObject(rawJson)
        fun strList(key: String): List<String> {
            val ja = json.optJSONArray(key) ?: return emptyList()
            return (0 until ja.length()).mapNotNull { ja.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        }
        val maxScore = json.optInt("maxScore", question.marks).coerceIn(5, 20)
        return ExamPrepFeedback(
            score = json.optInt("score", 0).coerceIn(0, maxScore),
            maxScore = maxScore,
            verdict = json.optString("verdict").trim().ifBlank { "Reviewed" },
            strengths = strList("strengths"),
            missedPoints = strList("missedPoints"),
            modelAnswer = json.optString("modelAnswer").trim(),
            studyTip = json.optString("studyTip").trim()
        )
    }
}
