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
