package com.example.ai

import android.util.Log
import com.example.data.ClinicalCase
import com.example.data.Course
import com.example.data.DictTerm
import com.example.data.DrugLibraryData
import com.example.data.DrugProfile
import com.example.data.Flashcard
import com.example.data.LEVEL_YEAR_2
import com.example.data.QBankQuestion
import com.example.data.StudyTopic
import com.example.data.todayIso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MedHubAiController"

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class AiUiState(
    val flashcardState: AiTaskState<List<GeneratedFlashcard>> = AiTaskState.Idle,
    val dictState: AiTaskState<GeneratedDictEntry> = AiTaskState.Idle,
    val dictLastQuery: String = "",
    val caseState: AiTaskState<ClinicalCase> = AiTaskState.Idle,
    val mcqState: AiTaskState<List<GeneratedMcq>> = AiTaskState.Idle,
    val drugDraftState: AiTaskState<List<DrugProfile>> = AiTaskState.Idle,
    val tutorMessages: List<AiChatMessage> = emptyList(),
    val tutorStreamingText: String = "",
    val tutorLoading: Boolean = false,
    val tutorError: String? = null,
    val tutorCourseId: String = "ALL",
    val examPrepQuestionState: AiTaskState<ExamPrepQuestion> = AiTaskState.Idle,
    val examPrepFeedbackState: AiTaskState<ExamPrepFeedback> = AiTaskState.Idle,
    val adminCaseDraftState: AiTaskState<ClinicalCase> = AiTaskState.Idle
)

class MedHubAiController(
    private val scope: CoroutineScope,
    private val isSignedIn: () -> Boolean,
    private val canUseAiNow: () -> Pair<Boolean, String?> = { true to null },
    private val onConsumeAiCredit: () -> Unit = {},
    private val toast: (String) -> Unit,
    private val onSaveFlashcards: (courseId: String, cards: List<Flashcard>, deckLabel: String) -> Unit,
    private val onSaveDictTerm: (DictTerm) -> Unit,
    private val onSaveClinicalCase: (ClinicalCase, Boolean) -> Unit,
    private val onSaveMcqs: (courseId: String, questions: List<QBankQuestion>) -> Unit
) {
    private val service = MedHubAiService()

    private val _state = MutableStateFlow(AiUiState())
    val state: StateFlow<AiUiState> = _state.asStateFlow()

    private fun friendlyError(e: Exception, fallback: String): String {
        val raw = e.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        return when {
            raw.contains("403") || raw.contains("app check", ignoreCase = true) ->
                "App Check rejected this request. Make sure you're running an authorized build ($raw)."
            raw.contains("429") || raw.contains("quota", ignoreCase = true) || raw.contains("rate limit", ignoreCase = true) ->
                "Free-tier AI rate limit reached. Please wait a moment and try again."
            else -> raw
        }
    }

    // ===== 1. FLASHCARD GENERATOR =====

    fun generateFlashcards(
        academicLevel: String,
        course: Course,
        topic: String,
        notesText: String,
        count: Int,
        difficulty: String
    ) {
        if (!isSignedIn()) {
            _state.update { it.copy(flashcardState = AiTaskState.Error("Sign in with Google to use AI features (protects the free quota).")) }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(flashcardState = AiTaskState.Error(reason ?: "Daily free AI limit reached.")) }
            return
        }
        if (topic.isBlank() && notesText.isBlank()) {
            _state.update { it.copy(flashcardState = AiTaskState.Error("Enter a topic or paste your lecture notes first.")) }
            return
        }
        _state.update { it.copy(flashcardState = AiTaskState.Loading) }
        scope.launch {
            try {
                val cards = service.generateFlashcards(academicLevel, course, topic, notesText, count, difficulty)
                onConsumeAiCredit()
                _state.update { it.copy(flashcardState = AiTaskState.Success(cards)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Flashcard generation timed out", e)
                _state.update { it.copy(flashcardState = AiTaskState.Error("Generation timed out. Try fewer cards or a shorter note.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Flashcard generation failed", e)
                _state.update { it.copy(flashcardState = AiTaskState.Error(friendlyError(e, "Failed to generate flashcards."))) }
            }
        }
    }

    fun saveGeneratedFlashcards(courseId: String, selected: List<GeneratedFlashcard>, deckLabel: String) {
        if (selected.isEmpty()) {
            toast("Select at least one generated card")
            return
        }
        val today = todayIso()
        val mapped = selected.mapIndexed { idx, g ->
            Flashcard(
                id = "aifc_${System.currentTimeMillis()}_$idx",
                courseId = courseId,
                deckName = deckLabel.trim(),
                front = g.front.trim(),
                back = g.back.trim(),
                extra = g.extra.trim(),
                topicTag = g.topicTag.trim(),
                nextDue = today
            )
        }
        onSaveFlashcards(courseId, mapped, deckLabel.trim())
        _state.update { it.copy(flashcardState = AiTaskState.Idle) }
    }

    fun clearFlashcardState() = _state.update { it.copy(flashcardState = AiTaskState.Idle) }

    // ===== 2. SMART DICTIONARY =====

    fun lookupDictionaryTerm(query: String, academicLevel: String, courses: List<Course>) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        if (!isSignedIn()) {
            _state.update {
                it.copy(
                    dictLastQuery = clean,
                    dictState = AiTaskState.Error("Sign in with Google to look up terms with AI.")
                )
            }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(dictLastQuery = clean, dictState = AiTaskState.Error(reason ?: "Daily free AI limit reached.")) }
            return
        }
        _state.update { it.copy(dictLastQuery = clean, dictState = AiTaskState.Loading) }
        scope.launch {
            try {
                val entry = service.lookupDictionaryTerm(clean, academicLevel, courses.map { it.name })
                onConsumeAiCredit()
                _state.update { it.copy(dictState = AiTaskState.Success(entry)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Dictionary lookup timed out", e)
                _state.update { it.copy(dictState = AiTaskState.Error("Lookup timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dictionary lookup failed", e)
                _state.update { it.copy(dictState = AiTaskState.Error(friendlyError(e, "Failed to look up term."))) }
            }
        }
    }

    fun saveGeneratedDictEntry(entry: GeneratedDictEntry) {
        val term = DictTerm(
            id = "aidict_${System.currentTimeMillis()}",
            term = entry.term,
            abbr = entry.abbr,
            pron = entry.pron,
            subject = entry.subject,
            def = entry.def,
            related = entry.related,
            category = entry.category
        )
        onSaveDictTerm(term)
        _state.update { it.copy(dictState = AiTaskState.Idle) }
    }

    fun clearDictState() = _state.update { it.copy(dictState = AiTaskState.Idle, dictLastQuery = "") }

    // ===== 3. 8-STEP CLINICAL CASE GENERATOR =====

    fun generateClinicalCase(
        academicLevel: String,
        allTopics: List<StudyTopic>,
        levelCourseIds: Set<String>,
        focusTopic: String,
        specialtyHint: String,
        difficulty: String,
        includeDrugs: Boolean,
        selectedDrugIds: List<String>,
        openAfterSave: Boolean = true
    ) {
        if (!isSignedIn()) {
            _state.update { it.copy(caseState = AiTaskState.Error("Sign in with Google to generate AI clinical cases.")) }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(caseState = AiTaskState.Error(reason ?: "Daily free AI limit reached.")) }
            return
        }
        val coveredTopics = allTopics
            .filter { it.courseId in levelCourseIds && it.status != "Pending" }
            .map { it.title }
            .distinct()

        val isYear3 = academicLevel != LEVEL_YEAR_2
        val drugSummaries = if (isYear3 && includeDrugs) {
            val chosen = if (selectedDrugIds.isNotEmpty()) {
                DrugLibraryData.allDrugs.filter { it.id in selectedDrugIds }
            } else {
                // Sample diverse high-yield profiles from built-in + cloud Drug Library
                DrugLibraryData.allDrugs.shuffled().take(6)
            }
            chosen.map { d ->
                "- ${d.genericName} (${d.pharmacologicalClass}): MOA: ${d.mechanismOfAction.take(120)}; ADRs: ${d.adverseEffectConcepts.take(100)}; Monitoring/Precautions: ${d.monitoringPrinciples.take(90)}"
            }
        } else emptyList()

        _state.update { it.copy(caseState = AiTaskState.Loading) }
        scope.launch {
            try {
                val generated = service.generateClinicalCase(
                    academicLevel = academicLevel,
                    coveredTopics = coveredTopics,
                    focusTopic = focusTopic,
                    specialtyHint = specialtyHint,
                    difficulty = difficulty,
                    includeDrugs = includeDrugs,
                    selectedDrugsSummary = drugSummaries
                )
                onSaveClinicalCase(generated, openAfterSave)
                onConsumeAiCredit()
                _state.update { it.copy(caseState = AiTaskState.Success(generated)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Clinical case generation timed out", e)
                _state.update { it.copy(caseState = AiTaskState.Error("Case generation timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Clinical case generation failed", e)
                _state.update { it.copy(caseState = AiTaskState.Error(friendlyError(e, "Failed to generate clinical case."))) }
            }
        }
    }

    fun clearCaseState() = _state.update { it.copy(caseState = AiTaskState.Idle) }

    // ===== 4. AI STUDY TUTOR =====

    fun setTutorCourse(courseId: String) = _state.update { it.copy(tutorCourseId = courseId) }

    fun sendTutorMessage(
        text: String,
        academicLevel: String,
        courseContext: Course?,
        coveredTopics: List<String>
    ) {
        val clean = text.trim()
        if (clean.isEmpty() || _state.value.tutorLoading) return
        if (!isSignedIn()) {
            _state.update { it.copy(tutorError = "Sign in with Google to chat with Mumba AI.") }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(tutorError = reason ?: "Daily free AI limit reached.") }
            return
        }
        val priorHistory = _state.value.tutorMessages
        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            role = "user",
            text = clean
        )
        _state.update {
            it.copy(
                tutorMessages = priorHistory + userMsg,
                tutorStreamingText = "",
                tutorLoading = true,
                tutorError = null
            )
        }
        scope.launch {
            try {
                val reply = service.streamTutorReply(
                    history = priorHistory,
                    userMessage = clean,
                    academicLevel = academicLevel,
                    courseContext = courseContext,
                    coveredTopics = coveredTopics,
                    onDelta = { partial ->
                        _state.update { it.copy(tutorStreamingText = partial) }
                    }
                )
                if (reply.isNotBlank()) {
                    onConsumeAiCredit()
                    val modelMsg = AiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        role = "model",
                        text = reply
                    )
                    _state.update {
                        it.copy(
                            tutorMessages = it.tutorMessages + modelMsg,
                            tutorStreamingText = "",
                            tutorLoading = false
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            tutorLoading = false,
                            tutorStreamingText = "",
                            tutorError = "Mumba AI returned an empty reply. Please try again."
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor streaming timed out", e)
                _state.update {
                    it.copy(
                        tutorLoading = false,
                        tutorStreamingText = "",
                        tutorError = "Response timed out. Please ask again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor streaming failed", e)
                _state.update {
                    it.copy(
                        tutorLoading = false,
                        tutorStreamingText = "",
                        tutorError = friendlyError(e, "Failed to reach Mumba AI.")
                    )
                }
            }
        }
    }

    fun clearTutorChat() = _state.update {
        it.copy(tutorMessages = emptyList(), tutorStreamingText = "", tutorError = null, tutorLoading = false)
    }

    // ===== 5. AI MCQ GENERATOR FROM NOTES =====

    fun generateMcqs(
        academicLevel: String,
        course: Course,
        topic: String,
        notesText: String,
        count: Int
    ) {
        if (!isSignedIn()) {
            _state.update { it.copy(mcqState = AiTaskState.Error("Sign in with Google to generate MCQs with Mumba AI.")) }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(mcqState = AiTaskState.Error(reason ?: "Daily free AI limit reached.")) }
            return
        }
        if (topic.isBlank() && notesText.isBlank()) {
            _state.update { it.copy(mcqState = AiTaskState.Error("Enter a topic or paste/select study notes first.")) }
            return
        }
        _state.update { it.copy(mcqState = AiTaskState.Loading) }
        scope.launch {
            try {
                val list = service.generateMcqs(academicLevel, course, topic, notesText, count)
                onConsumeAiCredit()
                _state.update { it.copy(mcqState = AiTaskState.Success(list)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "MCQ generation timed out", e)
                _state.update { it.copy(mcqState = AiTaskState.Error("MCQ generation timed out. Try fewer questions.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MCQ generation failed", e)
                _state.update { it.copy(mcqState = AiTaskState.Error(friendlyError(e, "Failed to generate MCQs."))) }
            }
        }
    }

    fun saveGeneratedMcqs(courseId: String, selected: List<GeneratedMcq>) {
        if (selected.isEmpty()) {
            toast("Select at least one MCQ to save")
            return
        }
        val mapped = selected.mapIndexed { idx, m ->
            QBankQuestion(
                id = "aiq_${System.currentTimeMillis()}_$idx",
                courseId = courseId,
                topic = m.topic.ifBlank { "General" },
                stem = m.stem,
                options = m.options,
                correctIndex = m.correctIndex.coerceIn(0, m.options.lastIndex),
                explanation = m.explanation
            )
        }
        onSaveMcqs(courseId, mapped)
        _state.update { it.copy(mcqState = AiTaskState.Idle) }
    }

    fun clearMcqState() = _state.update { it.copy(mcqState = AiTaskState.Idle) }

    // ===== 6. ADMIN AI DRUG LIBRARY DRAFTER =====

    fun generateDrugDrafts(requestPrompt: String, categoryId: String, count: Int) {
        if (!isSignedIn()) {
            _state.update { it.copy(drugDraftState = AiTaskState.Error("Sign in as admin to draft drugs with Mumba AI.")) }
            return
        }
        if (requestPrompt.isBlank()) {
            _state.update { it.copy(drugDraftState = AiTaskState.Error("Enter drug name(s), a class, disease, or body system first.")) }
            return
        }
        _state.update { it.copy(drugDraftState = AiTaskState.Loading) }
        scope.launch {
            try {
                val drafts = service.generateDrugDrafts(requestPrompt, categoryId, count)
                _state.update { it.copy(drugDraftState = AiTaskState.Success(drafts)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Drug draft generation timed out", e)
                _state.update { it.copy(drugDraftState = AiTaskState.Error("Draft generation timed out. Try requesting 1–3 drugs at a time.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Drug draft generation failed", e)
                _state.update { it.copy(drugDraftState = AiTaskState.Error(friendlyError(e, "Failed to draft drug profiles."))) }
            }
        }
    }

    fun clearDrugDraftState() = _state.update { it.copy(drugDraftState = AiTaskState.Idle) }

    // ===== 7. EXAM PREPARATION MODE (OSCE / VIVA & WRITTEN SAQ) =====

    fun generateExamPrepQuestion(academicLevel: String, courseLabel: String, mode: String, topic: String) {
        if (!isSignedIn()) {
            _state.update { it.copy(examPrepQuestionState = AiTaskState.Error("Sign in with Google to start Exam Preparation Mode.")) }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(examPrepQuestionState = AiTaskState.Error(reason ?: "Daily free AI limit reached.")) }
            return
        }
        _state.update { it.copy(examPrepQuestionState = AiTaskState.Loading, examPrepFeedbackState = AiTaskState.Idle) }
        scope.launch {
            try {
                val q = service.generateExamPrepQuestion(academicLevel, courseLabel, mode, topic)
                onConsumeAiCredit()
                _state.update { it.copy(examPrepQuestionState = AiTaskState.Success(q)) }
            } catch (e: TimeoutCancellationException) {
                _state.update { it.copy(examPrepQuestionState = AiTaskState.Error("Question generation timed out. Try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(examPrepQuestionState = AiTaskState.Error(friendlyError(e, "Failed to generate question."))) }
            }
        }
    }

    fun gradeExamPrepAnswer(academicLevel: String, courseLabel: String, mode: String, question: ExamPrepQuestion, answer: String) {
        if (!isSignedIn()) {
            _state.update { it.copy(examPrepFeedbackState = AiTaskState.Error("Sign in with Google to grade your answer.")) }
            return
        }
        if (answer.isBlank()) {
            _state.update { it.copy(examPrepFeedbackState = AiTaskState.Error("Type your answer first before submitting.")) }
            return
        }
        val (allowed, reason) = canUseAiNow()
        if (!allowed) {
            _state.update { it.copy(examPrepFeedbackState = AiTaskState.Error(reason ?: "Daily free AI limit reached.")) }
            return
        }
        _state.update { it.copy(examPrepFeedbackState = AiTaskState.Loading) }
        scope.launch {
            try {
                val fb = service.gradeExamPrepAnswer(academicLevel, courseLabel, mode, question, answer)
                onConsumeAiCredit()
                _state.update { it.copy(examPrepFeedbackState = AiTaskState.Success(fb)) }
            } catch (e: TimeoutCancellationException) {
                _state.update { it.copy(examPrepFeedbackState = AiTaskState.Error("Grading timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(examPrepFeedbackState = AiTaskState.Error(friendlyError(e, "Failed to grade answer."))) }
            }
        }
    }

    fun clearExamPrep() = _state.update {
        it.copy(examPrepQuestionState = AiTaskState.Idle, examPrepFeedbackState = AiTaskState.Idle)
    }

    // ===== 8. ADMIN CLINICAL CASE DRAFTER =====

    fun draftClinicalCaseForAdmin(academicLevel: String, focusTopic: String, specialtyHint: String, difficulty: String) {
        if (!isSignedIn()) {
            _state.update { it.copy(adminCaseDraftState = AiTaskState.Error("Sign in as admin to draft cases.")) }
            return
        }
        _state.update { it.copy(adminCaseDraftState = AiTaskState.Loading) }
        scope.launch {
            try {
                val draft = service.generateClinicalCase(
                    academicLevel = academicLevel,
                    coveredTopics = emptyList(),
                    focusTopic = focusTopic,
                    specialtyHint = specialtyHint,
                    difficulty = difficulty,
                    includeDrugs = academicLevel != LEVEL_YEAR_2,
                    selectedDrugsSummary = emptyList()
                )
                _state.update { it.copy(adminCaseDraftState = AiTaskState.Success(draft)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(adminCaseDraftState = AiTaskState.Error(friendlyError(e, "Failed to draft case."))) }
            }
        }
    }

    fun clearAdminCaseDraft() = _state.update { it.copy(adminCaseDraftState = AiTaskState.Idle) }
}
