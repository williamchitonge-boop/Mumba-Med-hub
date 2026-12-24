package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class OfficialResource(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val academicLevel: String = "y3_med",
    val semester: String = "Semester 1",
    val courseId: String = "anatomy",
    val topic: String = "",
    val fileType: String = "notes", // notes | audio | video | exams | ppt | doc | image | other
    val mimeType: String = "application/octet-stream",
    val fileName: String = "",
    val fileSize: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val storageMode: String = "firestore_chunks",
    val chunkCount: Int = 0,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    val version: Int = 1,
    val downloadCount: Long = 0L,
    val tags: List<String> = emptyList(),
    val sha256: String = "",
    val accessTier: String = "free",
    val uploadedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficialResourceVersion(
    @DocumentId val id: String = "",
    val version: Int = 1,
    val fileName: String = "",
    val fileSize: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val note: String = "",
    val replacedByUid: String = "",
    val replacedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficialDeck(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val academicLevel: String = "y3_med",
    val semester: String = "Semester 1",
    val courseId: String = "anatomy",
    val topic: String = "",
    val version: Int = 1,
    val cardCount: Int = 0,
    val tags: List<String> = emptyList(),
    val publishedByUid: String = "",
    val publishedByName: String = "",
    val downloadCount: Long = 0L,
    val accessTier: String = "free",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficialDeckCard(
    @DocumentId val id: String = "",
    val cardKey: String = "",
    val front: String = "",
    val back: String = "",
    val extra: String = "",
    val topicTag: String = "",
    val versionAdded: Int = 1,
    val removed: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PersonalCloudFile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val fileName: String = "",
    val academicLevel: String = "y3_med",
    val semester: String = "Semester 1",
    val courseId: String = "anatomy",
    val topic: String = "",
    val category: String = "notes",
    val mimeType: String = "application/octet-stream",
    val fileSize: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val storageMode: String = "firestore_chunks",
    val chunkCount: Int = 0,
    val tags: List<String> = emptyList(),
    val description: String = "",
    val uploadedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunitySubmission(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val academicLevel: String = "y3_med",
    val semester: String = "Semester 1",
    val courseId: String = "anatomy",
    val topic: String = "",
    val category: String = "notes",
    val fileName: String = "",
    val mimeType: String = "application/octet-stream",
    val fileSize: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val storageMode: String = "firestore_chunks",
    val chunkCount: Int = 0,
    val tags: List<String> = emptyList(),
    val submittedBy: String = "",
    val submittedByName: String = "",
    val status: String = "pending", // pending | approved | rejected
    val reviewNote: String = "",
    val reviewedByUid: String = "",
    val submittedAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null,
    val downloadCount: Long = 0L
)

/** Computed diff before importing or updating an official flashcard deck. */
data class DeckImportDiff(
    val deck: OfficialDeck,
    val incomingCards: List<OfficialDeckCard>,
    val unchangedCount: Int,
    val newCards: List<OfficialDeckCard>,
    val modifiedCards: List<Pair<com.example.data.Flashcard, OfficialDeckCard>>,
    val removedLocalCards: List<com.example.data.Flashcard>,
    val alreadySameVersion: Boolean
)

/** Converts a Firestore DocumentSnapshot from /officialDrugs into a full DrugProfile. */
fun com.google.firebase.firestore.DocumentSnapshot.toDrugProfile(): com.example.data.DrugProfile? {
    val name = getString("genericName")?.trim().orEmpty()
    val pharmClass = getString("pharmacologicalClass")?.trim().orEmpty()
    val moa = getString("mechanismOfAction")?.trim().orEmpty()
    if (name.isEmpty() || pharmClass.isEmpty() || moa.isEmpty()) return null

    @Suppress("UNCHECKED_CAST")
    fun strList(key: String): List<String> =
        (get(key) as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } } ?: emptyList()

    val steps = (get("mechanismSteps") as? List<*>)?.mapNotNull { item ->
        val map = item as? Map<*, *> ?: return@mapNotNull null
        val t = (map["title"] as? String)?.trim().orEmpty()
        val d = (map["detail"] as? String)?.trim().orEmpty()
        if (t.isNotEmpty() || d.isNotEmpty()) com.example.data.PathwayStep(t, d) else null
    } ?: emptyList()

    return com.example.data.DrugProfile(
        id = id,
        genericName = name,
        pharmacologicalClass = pharmClass,
        classification = getString("classification")?.trim().orEmpty().ifBlank { pharmClass },
        mechanismOfAction = moa,
        pharmacodynamics = getString("pharmacodynamics")?.trim().orEmpty(),
        pharmacokinetics = getString("pharmacokinetics")?.trim().orEmpty(),
        educationalIndications = getString("educationalIndications")?.trim().orEmpty(),
        adverseEffectConcepts = getString("adverseEffectConcepts")?.trim().orEmpty(),
        contraindicationsPrecautions = getString("contraindicationsPrecautions")?.trim().orEmpty(),
        drugInteractionConcepts = getString("drugInteractionConcepts")?.trim().orEmpty(),
        monitoringPrinciples = getString("monitoringPrinciples")?.trim().orEmpty(),
        terminology = strList("terminology"),
        relatedClasses = strList("relatedClasses"),
        relatedDiseaseIds = strList("relatedDiseaseIds"),
        relatedPrincipleIds = strList("relatedPrincipleIds"),
        references = listOf("Admin-published Cloud Drug Library entry — verify with current guidelines"),
        mechanismSteps = steps,
        searchTerms = strList("searchTerms"),
        subject = getString("subject")?.trim().orEmpty().ifBlank { "Therapeutics" },
        subclass = getString("subclass")?.trim().orEmpty(),
        molecularTargets = getString("molecularTargets")?.trim().orEmpty(),
        pharmacologicalComparisons = getString("pharmacologicalComparisons")?.trim().orEmpty(),
        reviewStatus = getString("reviewStatus")?.trim().orEmpty().ifBlank { "Admin published — verify with official guidelines" },
        lastReviewDate = "Cloud Library",
        jurisdictionNote = "General established pharmacology (not jurisdiction-specific dosing)",
        accessTier = getString("accessTier")?.trim().orEmpty().ifBlank { "free" }
    )
}

@Keep
@IgnoreExtraProperties
data class AccessConfig(
    val accessMode: String = "free", // "free" | "monetized"
    val promoActive: Boolean = false,
    val promoEndsAtMillis: Long = 0L,
    val promoLabel: String = "",
    val dailyFreeAiCredits: Int = 5,
    val maxDevices: Int = 2,
    val updatedByUid: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserEntitlement(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val studentCode: String = "",
    val isPremium: Boolean = false,
    val expiresAtMillis: Long = 0L,
    val planLabel: String = "Free",
    val approvedDeviceIds: List<String> = emptyList(),
    val deviceNames: Map<String, String> = emptyMap(),
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AccessRequest(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val studentCode: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val requestedDays: Int = 30,
    val paymentReference: String = "",
    val note: String = "",
    val status: String = "pending", // pending | approved | rejected
    val adminNote: String = "",
    val reviewedByUid: String = "",
    val createdAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiUsageRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val dateIso: String = "",
    val used: Int = 0,
    val updatedAt: Timestamp? = null
)

/** Converts a Firestore DocumentSnapshot from /officialCases into a ClinicalCase. */
fun com.google.firebase.firestore.DocumentSnapshot.toClinicalCase(): com.example.data.ClinicalCase? {
    val title = getString("title")?.trim().orEmpty()
    val presentation = getString("presentation")?.trim().orEmpty()
    if (title.isEmpty() || presentation.isEmpty()) return null
    return com.example.data.ClinicalCase(
        id = "cloudcase_$id",
        title = title,
        specialty = getString("specialty")?.trim().orEmpty().ifBlank { "Other" },
        difficulty = getString("difficulty")?.trim().orEmpty().ifBlank { "Intermediate" },
        duration = getString("duration")?.trim().orEmpty().ifBlank { "15 min" },
        status = "Not Started",
        presentation = presentation,
        history = getString("history")?.trim().orEmpty(),
        exam = getString("exam")?.trim().orEmpty(),
        investigations = getString("investigations")?.trim().orEmpty(),
        reasoning = getString("reasoning")?.trim().orEmpty(),
        differential = getString("differential")?.trim().orEmpty(),
        pathophysiology = getString("pathophysiology")?.trim().orEmpty(),
        explanation = getString("explanation")?.trim().orEmpty(),
        accessTier = getString("accessTier")?.trim().orEmpty().ifBlank { "free" },
        academicLevel = getString("academicLevel")?.trim().orEmpty().ifBlank { "all" },
        isCloud = true
    )
}
