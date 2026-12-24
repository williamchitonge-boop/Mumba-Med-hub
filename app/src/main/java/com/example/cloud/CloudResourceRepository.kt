package com.example.cloud

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.R
import com.example.data.Flashcard
import com.example.data.VaultFile
import com.example.data.todayIso
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

sealed interface CloudOpResult<out T> {
    data class Ok<T>(val data: T) : CloudOpResult<T>
    data class Err(val message: String, val storageMissing: Boolean = false) : CloudOpResult<Nothing>
}

class CloudResourceRepository(private val context: Context) {

    val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    private val storage get() = Firebase.storage
    private val auth get() = Firebase.auth

    private val officialDownloadDir: File
        get() = File(context.filesDir, "official_vault").apply { mkdirs() }

    private fun currentUid(): String? = auth.currentUser?.uid
    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Medical Student"

    /** Checks admin privileges from Firestore /admins/{uid} or verified bootstrap admin email. */
    suspend fun checkAdminStatus(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    // ===== REAL-TIME OBSERVERS =====

    fun observeOfficialResources(onError: (String) -> Unit): Flow<List<OfficialResource>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("officialResources")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "officialResources"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toOfficialResource()
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeOfficialDecks(onError: (String) -> Unit): Flow<List<OfficialDeck>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("officialDecks")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "officialDecks"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toOfficialDeck()
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observePersonalCloudFiles(onError: (String) -> Unit): Flow<List<PersonalCloudFile>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val path = "users/$uid/personalFiles"
        val reg = db.collection(path)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, path))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(PersonalCloudFile::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeApprovedCommunity(onError: (String) -> Unit): Flow<List<CommunitySubmission>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("communitySubmissions")
            .whereEqualTo("status", "approved")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "communitySubmissions"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(CommunitySubmission::class.java) }
                    ?.sortedByDescending { it.reviewedAt?.seconds ?: it.submittedAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyCommunitySubmissions(onError: (String) -> Unit): Flow<List<CommunitySubmission>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("communitySubmissions")
            .whereEqualTo("submittedBy", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "communitySubmissions"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(CommunitySubmission::class.java) }
                    ?.sortedByDescending { it.submittedAt?.seconds ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllCommunityForAdmin(onError: (String) -> Unit): Flow<List<CommunitySubmission>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("communitySubmissions")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "communitySubmissions"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(CommunitySubmission::class.java) }
                    ?.sortedWith(compareBy<CommunitySubmission> { if (it.status == "pending") 0 else 1 }.thenByDescending { it.submittedAt?.seconds ?: 0L })
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // ===== OFFICIAL RESOURCE ADMIN ACTIONS =====

    suspend fun uploadOfficialResource(
        uri: Uri,
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        courseId: String,
        topic: String,
        fileType: String,
        tags: List<String>,
        accessTier: String = "free",
        onProgress: (Float) -> Unit
    ): CloudOpResult<String> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in with Google as admin first.")
        val meta = readUriMeta(uri) ?: return CloudOpResult.Err("Could not read selected file.")
        if (meta.size > MAX_CHUNKED_FILE_BYTES) {
            return CloudOpResult.Err("Free cloud limit is 15 MB per file (${String.format("%.1f", meta.size / (1024.0 * 1024.0))} MB selected). Compress PDF/audio and try again.")
        }
        val docRef = db.collection("officialResources").document()
        val chunkPath = "officialResources/${docRef.id}/chunks"

        val chunkRes = uploadFileAsFirestoreChunks(uri, chunkPath, version = 1, ownerUid = uid, onProgress = onProgress)
        val chunkCount = when (chunkRes) {
            is CloudOpResult.Ok -> chunkRes.data
            is CloudOpResult.Err -> return chunkRes
        }

        return try {
            val payload = mapOf(
                "title" to title.trim().take(200),
                "description" to description.trim().take(2000),
                "academicLevel" to academicLevel,
                "semester" to semester,
                "courseId" to courseId,
                "topic" to topic.trim().take(160),
                "fileType" to normalizeOfficialType(fileType),
                "mimeType" to meta.mime,
                "fileName" to meta.name.take(240),
                "fileSize" to meta.size,
                "storagePath" to chunkPath,
                "downloadUrl" to "",
                "storageMode" to "firestore_chunks",
                "chunkCount" to chunkCount,
                "uploadedByUid" to uid,
                "uploadedByName" to currentDisplayName().take(120),
                "version" to 1,
                "downloadCount" to 0L,
                "tags" to tags.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "sha256" to meta.sha256,
                "accessTier" to (if (accessTier == "premium") "premium" else "free"),
                "uploadedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            docRef.set(payload).await()
            CloudOpResult.Ok(docRef.id)
        } catch (e: Exception) {
            deleteChunksAt(chunkPath)
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "officialResources/${docRef.id}"))
        }
    }

    suspend fun updateOfficialResourceMetadata(
        resourceId: String,
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        courseId: String,
        topic: String,
        fileType: String,
        tags: List<String>,
        accessTier: String = "free"
    ): CloudOpResult<Unit> {
        return try {
            val updates = mapOf(
                "title" to title.trim().take(200),
                "description" to description.trim().take(2000),
                "academicLevel" to academicLevel,
                "semester" to semester,
                "courseId" to courseId,
                "topic" to topic.trim().take(160),
                "fileType" to normalizeOfficialType(fileType),
                "tags" to tags.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "accessTier" to (if (accessTier == "premium") "premium" else "free"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("officialResources").document(resourceId).update(updates).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "officialResources/$resourceId"))
        }
    }

    suspend fun replaceOfficialResourceFile(
        existing: OfficialResource,
        newUri: Uri,
        changeNote: String,
        onProgress: (Float) -> Unit
    ): CloudOpResult<Int> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in with Google as admin first.")
        val meta = readUriMeta(newUri) ?: return CloudOpResult.Err("Could not read replacement file.")
        if (meta.size > MAX_CHUNKED_FILE_BYTES) {
            return CloudOpResult.Err("Free cloud limit is 15 MB per file. Compress the file and try again.")
        }
        val nextVer = existing.version + 1
        val chunkPath = "officialResources/${existing.id}/chunks"

        // Archive previous metadata, then replace chunks cleanly to stay within free 1 GiB quota
        deleteChunksAt(chunkPath)
        val chunkRes = uploadFileAsFirestoreChunks(newUri, chunkPath, version = nextVer, ownerUid = uid, onProgress = onProgress)
        val newChunkCount = when (chunkRes) {
            is CloudOpResult.Ok -> chunkRes.data
            is CloudOpResult.Err -> return chunkRes
        }

        return try {
            val verPayload = mapOf(
                "version" to existing.version,
                "fileName" to existing.fileName,
                "fileSize" to existing.fileSize,
                "storagePath" to existing.storagePath,
                "downloadUrl" to "",
                "note" to changeNote.trim().ifEmpty { "Replaced by v$nextVer" },
                "replacedByUid" to uid,
                "replacedAt" to FieldValue.serverTimestamp()
            )
            db.collection("officialResources").document(existing.id)
                .collection("versions").document("v${existing.version}").set(verPayload).await()

            val updates = mapOf(
                "fileName" to meta.name.take(240),
                "fileSize" to meta.size,
                "mimeType" to meta.mime,
                "storagePath" to chunkPath,
                "downloadUrl" to "",
                "storageMode" to "firestore_chunks",
                "chunkCount" to newChunkCount,
                "sha256" to meta.sha256,
                "version" to nextVer,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("officialResources").document(existing.id).update(updates).await()
            CloudOpResult.Ok(nextVer)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "officialResources/${existing.id}"))
        }
    }

    suspend fun fetchResourceVersions(resourceId: String): CloudOpResult<List<OfficialResourceVersion>> {
        return try {
            val snap = db.collection("officialResources").document(resourceId)
                .collection("versions")
                .orderBy("version", Query.Direction.DESCENDING)
                .get().await()
            CloudOpResult.Ok(snap.documents.mapNotNull { it.toObject(OfficialResourceVersion::class.java) })
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "officialResources/$resourceId/versions"))
        }
    }

    suspend fun deleteOfficialResource(resource: OfficialResource): CloudOpResult<Unit> {
        return try {
            if (resource.storageMode == "firestore_chunks" || resource.chunkCount > 0) {
                deleteChunksAt("officialResources/${resource.id}/chunks")
            } else if (resource.storagePath.isNotBlank()) {
                try { storage.reference.child(resource.storagePath).delete().await() } catch (_: Exception) {}
            }
            db.collection("officialResources").document(resource.id).delete().await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "officialResources/${resource.id}"))
        }
    }

    // ===== DOWNLOAD & OFFLINE CACHE =====

    suspend fun downloadOfficialToVault(
        resource: OfficialResource,
        onProgress: (Float) -> Unit
    ): CloudOpResult<VaultFile> = withContext(Dispatchers.IO) {
        try {
            val safeExt = resource.fileName.substringAfterLast('.', "").take(10).filter { it.isLetterOrDigit() }
            val dest = File(officialDownloadDir, "off_${resource.id}_v${resource.version}${if (safeExt.isNotEmpty()) ".$safeExt" else ""}")
            if (resource.storageMode == "firestore_chunks" || resource.chunkCount > 0) {
                val res = downloadFileFromFirestoreChunks("officialResources/${resource.id}/chunks", resource.chunkCount, dest, onProgress)
                if (res is CloudOpResult.Err) return@withContext res
            } else if (resource.storagePath.isNotBlank()) {
                val ref = storage.reference.child(resource.storagePath)
                val task = ref.getFile(dest)
                task.addOnProgressListener { snap ->
                    val total = snap.totalByteCount
                    if (total > 0L) onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                }
                task.await()
            } else {
                return@withContext CloudOpResult.Err("This resource does not have an attached file yet.")
            }

            try {
                db.collection("officialResources").document(resource.id)
                    .update("downloadCount", FieldValue.increment(1)).await()
            } catch (_: Exception) {
            }

            val mappedCat = when (resource.fileType) {
                "audio" -> "audio"
                "video" -> "video"
                "exams" -> "exams"
                else -> "notes"
            }
            CloudOpResult.Ok(
                VaultFile(
                    id = "off_${resource.id}",
                    name = resource.fileName.ifBlank { resource.title },
                    courseId = resource.courseId,
                    topicId = resource.topic,
                    category = mappedCat,
                    mime = resource.mimeType.ifBlank { "application/octet-stream" },
                    size = dest.length(),
                    addedAt = todayIso(),
                    localPath = dest.absolutePath,
                    storageSource = "official_download",
                    officialResourceId = resource.id,
                    cloudStoragePath = resource.storagePath,
                    version = resource.version,
                    tags = resource.tags,
                    description = resource.description
                )
            )
        } catch (e: Exception) {
            CloudOpResult.Err(mapStorageError(e), false)
        }
    }

    suspend fun downloadCommunityToVault(
        sub: CommunitySubmission,
        onProgress: (Float) -> Unit
    ): CloudOpResult<VaultFile> = withContext(Dispatchers.IO) {
        try {
            val safeExt = sub.fileName.substringAfterLast('.', "").take(10).filter { it.isLetterOrDigit() }
            val dest = File(officialDownloadDir, "comm_${sub.id}${if (safeExt.isNotEmpty()) ".$safeExt" else ""}")
            if (sub.storageMode == "firestore_chunks" || sub.chunkCount > 0) {
                val res = downloadFileFromFirestoreChunks("communitySubmissions/${sub.id}/chunks", sub.chunkCount, dest, onProgress)
                if (res is CloudOpResult.Err) return@withContext res
            } else if (sub.storagePath.isNotBlank()) {
                val ref = storage.reference.child(sub.storagePath)
                val task = ref.getFile(dest)
                task.addOnProgressListener { snap ->
                    val total = snap.totalByteCount
                    if (total > 0L) onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                }
                task.await()
            } else {
                return@withContext CloudOpResult.Err("This community resource has no attached file.")
            }

            try {
                db.collection("communitySubmissions").document(sub.id)
                    .update("downloadCount", FieldValue.increment(1)).await()
            } catch (_: Exception) {
            }

            CloudOpResult.Ok(
                VaultFile(
                    id = "comm_${sub.id}",
                    name = sub.fileName.ifBlank { sub.title },
                    courseId = sub.courseId,
                    topicId = sub.topic,
                    category = sub.category,
                    mime = sub.mimeType.ifBlank { "application/octet-stream" },
                    size = dest.length(),
                    addedAt = todayIso(),
                    localPath = dest.absolutePath,
                    storageSource = "community_download",
                    officialResourceId = sub.id,
                    cloudStoragePath = sub.storagePath,
                    tags = sub.tags,
                    description = sub.description
                )
            )
        } catch (e: Exception) {
            CloudOpResult.Err(mapStorageError(e), false)
        }
    }

    // ===== PERSONAL CLOUD BACKUP (OPTIONAL) =====

    suspend fun backupPersonalFileToCloud(
        file: VaultFile,
        academicLevel: String,
        semester: String,
        onProgress: (Float) -> Unit
    ): CloudOpResult<PersonalCloudFile> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in with Google to back up personal files.")
        val local = File(file.localPath)
        if (!local.exists()) return CloudOpResult.Err("Local file missing on device.")
        if (local.length() > MAX_CHUNKED_FILE_BYTES) {
            return CloudOpResult.Err("Free cloud limit is 15 MB per file. Compress the file before backing up.")
        }

        val docRef = db.collection("users/$uid/personalFiles").document()
        val chunkPath = "users/$uid/personalFiles/${docRef.id}/chunks"
        val chunkRes = uploadFileAsFirestoreChunks(Uri.fromFile(local), chunkPath, version = 1, ownerUid = uid, onProgress = onProgress)
        val chunkCount = when (chunkRes) {
            is CloudOpResult.Ok -> chunkRes.data
            is CloudOpResult.Err -> return chunkRes
        }

        return try {
            val payload = mapOf(
                "ownerUid" to uid,
                "title" to file.name.take(200),
                "fileName" to file.name.take(240),
                "academicLevel" to academicLevel,
                "semester" to semester,
                "courseId" to file.courseId,
                "topic" to file.topicId.take(160),
                "category" to file.category,
                "mimeType" to file.mime,
                "fileSize" to local.length(),
                "storagePath" to chunkPath,
                "downloadUrl" to "",
                "storageMode" to "firestore_chunks",
                "chunkCount" to chunkCount,
                "tags" to file.tags.take(20),
                "description" to file.description.take(2000),
                "uploadedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            CloudOpResult.Ok(
                PersonalCloudFile(
                    id = docRef.id,
                    ownerUid = uid,
                    title = file.name,
                    fileName = file.name,
                    academicLevel = academicLevel,
                    semester = semester,
                    courseId = file.courseId,
                    topic = file.topicId,
                    category = file.category,
                    mimeType = file.mime,
                    fileSize = local.length(),
                    storagePath = chunkPath,
                    downloadUrl = "",
                    storageMode = "firestore_chunks",
                    chunkCount = chunkCount
                )
            )
        } catch (e: Exception) {
            deleteChunksAt(chunkPath)
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "users/$uid/personalFiles/${docRef.id}"))
        }
    }

    // ===== COMMUNITY SUBMISSIONS =====

    suspend fun submitPersonalToCommunity(
        file: VaultFile,
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        tags: List<String>,
        onProgress: (Float) -> Unit
    ): CloudOpResult<String> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in with Google to submit a community resource.")
        val local = File(file.localPath)
        if (!local.exists()) return CloudOpResult.Err("Local file missing on device.")
        if (local.length() > MAX_CHUNKED_FILE_BYTES) {
            return CloudOpResult.Err("Free cloud limit is 15 MB per file.")
        }

        val docRef = db.collection("communitySubmissions").document()
        val chunkPath = "communitySubmissions/${docRef.id}/chunks"
        val chunkRes = uploadFileAsFirestoreChunks(Uri.fromFile(local), chunkPath, version = 1, ownerUid = uid, onProgress = onProgress)
        val chunkCount = when (chunkRes) {
            is CloudOpResult.Ok -> chunkRes.data
            is CloudOpResult.Err -> return chunkRes
        }

        return try {
            val payload = mapOf(
                "title" to title.trim().ifEmpty { file.name }.take(200),
                "description" to description.trim().take(2000),
                "academicLevel" to academicLevel,
                "semester" to semester,
                "courseId" to file.courseId,
                "topic" to file.topicId.take(160),
                "category" to file.category,
                "fileName" to file.name.take(240),
                "mimeType" to file.mime,
                "fileSize" to local.length(),
                "storagePath" to chunkPath,
                "downloadUrl" to "",
                "storageMode" to "firestore_chunks",
                "chunkCount" to chunkCount,
                "tags" to tags.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "submittedBy" to uid,
                "submittedByName" to currentDisplayName().take(120),
                "status" to "pending",
                "downloadCount" to 0L,
                "submittedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            CloudOpResult.Ok(docRef.id)
        } catch (e: Exception) {
            deleteChunksAt(chunkPath)
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "communitySubmissions/${docRef.id}"))
        }
    }

    suspend fun moderateCommunitySubmission(
        submissionId: String,
        newStatus: String,
        note: String
    ): CloudOpResult<Unit> {
        val uid = currentUid() ?: return CloudOpResult.Err("Admin sign-in required.")
        return try {
            val updates = mapOf(
                "status" to newStatus,
                "reviewNote" to note.trim().take(1000),
                "reviewedByUid" to uid,
                "reviewedAt" to FieldValue.serverTimestamp()
            )
            db.collection("communitySubmissions").document(submissionId).update(updates).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "communitySubmissions/$submissionId"))
        }
    }

    suspend fun deleteCommunitySubmission(sub: CommunitySubmission): CloudOpResult<Unit> {
        return try {
            if (sub.storageMode == "firestore_chunks" || sub.chunkCount > 0) {
                deleteChunksAt("communitySubmissions/${sub.id}/chunks")
            } else if (sub.storagePath.isNotBlank()) {
                try { storage.reference.child(sub.storagePath).delete().await() } catch (_: Exception) {}
            }
            db.collection("communitySubmissions").document(sub.id).delete().await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "communitySubmissions/${sub.id}"))
        }
    }

    // ===== OFFICIAL FLASHCARD DECKS =====

    suspend fun publishOfficialDeck(
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        courseId: String,
        topic: String,
        tags: List<String>,
        cards: List<Triple<String, String, String>>, // front, back, extra
        accessTier: String = "free"
    ): CloudOpResult<String> {
        val uid = currentUid() ?: return CloudOpResult.Err("Admin sign-in required.")
        if (cards.isEmpty()) return CloudOpResult.Err("Add at least one card before publishing.")

        val deckRef = db.collection("officialDecks").document()
        return try {
            val payload = mapOf(
                "title" to title.trim().take(200),
                "description" to description.trim().take(2000),
                "academicLevel" to academicLevel,
                "semester" to semester,
                "courseId" to courseId,
                "accessTier" to (if (accessTier == "premium") "premium" else "free"),
                "topic" to topic.trim().take(160),
                "version" to 1,
                "cardCount" to cards.size,
                "tags" to tags.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "publishedByUid" to uid,
                "publishedByName" to currentDisplayName().take(120),
                "downloadCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            deckRef.set(payload).await()

            cards.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, (front, back, extra) ->
                    val cardNum = chunkIdx * 400 + idx + 1
                    val key = stableCardKey(deckRef.id, cardNum, front)
                    val cRef = deckRef.collection("cards").document(key)
                    batch.set(
                        cRef,
                        mapOf(
                            "cardKey" to key,
                            "front" to front.trim().take(2000),
                            "back" to back.trim().take(4000),
                            "extra" to extra.trim().take(2000),
                            "topicTag" to topic.trim().take(120),
                            "versionAdded" to 1,
                            "removed" to false
                        )
                    )
                }
                batch.commit().await()
            }
            CloudOpResult.Ok(deckRef.id)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "officialDecks/${deckRef.id}"))
        }
    }

    suspend fun fetchDeckCards(deckId: String): CloudOpResult<List<OfficialDeckCard>> {
        return try {
            val snap = db.collection("officialDecks").document(deckId).collection("cards").get().await()
            val list = snap.documents.mapNotNull { it.toObject(OfficialDeckCard::class.java) }
            CloudOpResult.Ok(list)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "officialDecks/$deckId/cards"))
        }
    }

    suspend fun incrementDeckDownloadCount(deckId: String) {
        try {
            db.collection("officialDecks").document(deckId)
                .update("downloadCount", FieldValue.increment(1)).await()
        } catch (_: Exception) {
        }
    }

    /** Computes a non-destructive diff preserving SM-2 review history on matching cards. */
    fun computeDeckDiff(
        deck: OfficialDeck,
        incomingAll: List<OfficialDeckCard>,
        existingCards: List<Flashcard>
    ): DeckImportDiff {
        val activeIncoming = incomingAll.filterNot { it.removed }
        val localFromDeck = existingCards.filter { it.sourceDeckId == deck.id }
        val byKey = localFromDeck.associateBy { it.sourceCardKey }.toMutableMap()
        val alreadySameVer = localFromDeck.isNotEmpty() && localFromDeck.all { it.sourceDeckVersion >= deck.version }

        var unchanged = 0
        val newCards = mutableListOf<OfficialDeckCard>()
        val modified = mutableListOf<Pair<Flashcard, OfficialDeckCard>>()
        val matchedKeys = mutableSetOf<String>()

        activeIncoming.forEach { inc ->
            val key = inc.cardKey.ifBlank { inc.id }
            val match = byKey[key] ?: existingCards.find {
                it.sourceDeckId.isBlank() &&
                    it.front.trim().equals(inc.front.trim(), ignoreCase = true) &&
                    it.back.trim().equals(inc.back.trim(), ignoreCase = true)
            }
            if (match == null) {
                newCards.add(inc)
            } else {
                matchedKeys.add(match.id)
                val sameContent = match.front.trim() == inc.front.trim() &&
                    match.back.trim() == inc.back.trim() &&
                    match.extra.trim() == inc.extra.trim()
                if (sameContent) unchanged++
                else modified.add(match to inc)
            }
        }

        val removedLocal = localFromDeck.filter { it.id !in matchedKeys }
        return DeckImportDiff(
            deck = deck,
            incomingCards = activeIncoming,
            unchangedCount = unchanged,
            newCards = newCards,
            modifiedCards = modified,
            removedLocalCards = removedLocal,
            alreadySameVersion = alreadySameVer && newCards.isEmpty() && modified.isEmpty()
        )
    }

    // ===== FREE IN-APP FIRESTORE CHUNKED STORAGE HELPERS =====

    private suspend fun uploadFileAsFirestoreChunks(
        uri: Uri,
        chunksCollectionPath: String,
        version: Int,
        ownerUid: String,
        onProgress: (Float) -> Unit
    ): CloudOpResult<Int> = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext CloudOpResult.Err("Could not read file bytes.")
            if (bytes.isEmpty()) return@withContext CloudOpResult.Err("Selected file is empty.")
            if (bytes.size.toLong() > MAX_CHUNKED_FILE_BYTES) {
                return@withContext CloudOpResult.Err("Free cloud limit is 15 MB per file.")
            }

            val totalChunks = ((bytes.size + CHUNK_RAW_BYTES - 1) / CHUNK_RAW_BYTES).coerceAtLeast(1)
            val colRef = db.collection(chunksCollectionPath)
            var idx = 0
            while (idx < totalChunks) {
                val start = idx * CHUNK_RAW_BYTES
                val end = minOf(start + CHUNK_RAW_BYTES, bytes.size)
                val slice = bytes.copyOfRange(start, end)
                val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)
                val payload = mapOf(
                    "index" to idx,
                    "data" to b64,
                    "version" to version,
                    "ownerUid" to ownerUid
                )
                colRef.document("c_$idx").set(payload).await()
                idx++
                onProgress(idx.toFloat() / totalChunks.toFloat())
            }
            CloudOpResult.Ok(totalChunks)
        } catch (e: Exception) {
            deleteChunksAt(chunksCollectionPath)
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, chunksCollectionPath))
        }
    }

    private suspend fun downloadFileFromFirestoreChunks(
        chunksCollectionPath: String,
        expectedCount: Int,
        dest: File,
        onProgress: (Float) -> Unit
    ): CloudOpResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val colRef = db.collection(chunksCollectionPath)
            val count = if (expectedCount > 0) expectedCount else colRef.get().await().size()
            if (count <= 0) return@withContext CloudOpResult.Err("No file data found in cloud library.")

            dest.parentFile?.mkdirs()
            dest.outputStream().use { out ->
                for (idx in 0 until count) {
                    val snap = colRef.document("c_$idx").get().await()
                    val b64 = snap.getString("data")
                        ?: return@withContext CloudOpResult.Err("Missing file segment ${idx + 1}/$count.")
                    val raw = Base64.decode(b64, Base64.NO_WRAP)
                    out.write(raw)
                    onProgress((idx + 1).toFloat() / count.toFloat())
                }
            }
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            if (dest.exists()) dest.delete()
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, chunksCollectionPath))
        }
    }

    private suspend fun deleteChunksAt(chunksCollectionPath: String) {
        try {
            val snap = db.collection(chunksCollectionPath).get().await()
            snap.documents.chunked(400).forEach { batchDocs ->
                val batch = db.batch()
                batchDocs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        } catch (_: Exception) {
        }
    }

    private fun mapStorageError(e: Exception): String {
        val code = (e as? StorageException)?.errorCode
        return when (code) {
            StorageException.ERROR_NOT_AUTHENTICATED -> "Please sign in with Google first."
            StorageException.ERROR_NOT_AUTHORIZED -> "Not authorized to access this cloud file."
            StorageException.ERROR_OBJECT_NOT_FOUND -> "File was not found in cloud storage."
            StorageException.ERROR_QUOTA_EXCEEDED -> "Cloud storage quota exceeded."
            else -> e.message?.take(160) ?: "Cloud file operation failed."
        }
    }

    private data class UriMeta(val name: String, val mime: String, val size: Long, val sha256: String)

    private suspend fun readUriMeta(uri: Uri): UriMeta? = withContext(Dispatchers.IO) {
        try {
            val cr = context.contentResolver
            var name = "resource_${System.currentTimeMillis()}"
            var size = 0L
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
            val mime = cr.getType(uri) ?: "application/octet-stream"
            val digest = MessageDigest.getInstance("SHA-256")
            var counted = 0L
            cr.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(8192)
                var read = stream.read(buf)
                while (read > 0) {
                    counted += read
                    if (counted <= 25L * 1024L * 1024L) digest.update(buf, 0, read)
                    read = stream.read(buf)
                }
            } ?: return@withContext null
            val hex = digest.digest().joinToString("") { "%02x".format(it) }.take(32)
            UriMeta(name, mime, if (size > 0L) size else counted, hex)
        } catch (_: Exception) {
            null
        }
    }

    private fun safeStorageName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80).ifBlank { "file" }

    private fun normalizeOfficialType(raw: String): String =
        if (raw in listOf("notes", "audio", "video", "exams", "ppt", "doc", "image", "other")) raw else "other"

    private fun stableCardKey(deckId: String, index: Int, front: String): String {
        val hash = MessageDigest.getInstance("SHA-1")
            .digest("${front.trim().lowercase()}".toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(10)
        return "${deckId.take(10)}_${index}_$hash"
    }

    private fun DocumentSnapshot.toOfficialResource(): OfficialResource? =
        try {
            toObject(OfficialResource::class.java)?.copy(id = id)
        } catch (_: Exception) {
            null
        }

    private fun DocumentSnapshot.toOfficialDeck(): OfficialDeck? =
        try {
            toObject(OfficialDeck::class.java)?.copy(id = id)
        } catch (_: Exception) {
            null
        }

    // ===== OFFICIAL CLOUD DRUG LIBRARY =====

    fun observeOfficialDrugs(onError: (String) -> Unit): Flow<List<com.example.data.DrugProfile>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("officialDrugs")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "officialDrugs"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toDrugProfile() } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun publishOfficialDrugs(drugs: List<com.example.data.DrugProfile>): CloudOpResult<Int> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in with an admin Google account first.")
        if (drugs.isEmpty()) return CloudOpResult.Err("No drugs selected to publish.")
        val pubName = currentDisplayName()
        return try {
            var count = 0
            for (d in drugs) {
                val safeId = d.id.ifBlank {
                    "cloud_" + d.genericName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
                }
                val data = hashMapOf<String, Any>(
                    "genericName" to d.genericName.trim().take(160),
                    "pharmacologicalClass" to d.pharmacologicalClass.trim().take(200),
                    "classification" to d.classification.trim().take(240),
                    "subclass" to d.subclass.trim().take(200),
                    "molecularTargets" to d.molecularTargets.trim().take(500),
                    "mechanismOfAction" to d.mechanismOfAction.trim().take(2000),
                    "pharmacodynamics" to d.pharmacodynamics.trim().take(2000),
                    "pharmacokinetics" to d.pharmacokinetics.trim().take(2000),
                    "educationalIndications" to d.educationalIndications.trim().take(2000),
                    "adverseEffectConcepts" to d.adverseEffectConcepts.trim().take(2000),
                    "contraindicationsPrecautions" to d.contraindicationsPrecautions.trim().take(2000),
                    "drugInteractionConcepts" to d.drugInteractionConcepts.trim().take(2000),
                    "monitoringPrinciples" to d.monitoringPrinciples.trim().take(2000),
                    "pharmacologicalComparisons" to d.pharmacologicalComparisons.trim().take(1500),
                    "terminology" to d.terminology.take(20),
                    "relatedClasses" to d.relatedClasses.take(20),
                    "relatedDiseaseIds" to d.relatedDiseaseIds.take(20),
                    "relatedPrincipleIds" to d.relatedPrincipleIds.take(20),
                    "searchTerms" to d.searchTerms.take(25),
                    "mechanismSteps" to d.mechanismSteps.take(12).map { mapOf("title" to it.title.take(120), "detail" to it.detail.take(400)) },
                    "subject" to d.subject.trim().take(100).ifBlank { "Therapeutics" },
                    "reviewStatus" to d.reviewStatus.trim().take(240).ifBlank { "AI-drafted · Admin published — verify with official guidelines" },
                    "accessTier" to (if (d.accessTier == "premium") "premium" else "free"),
                    "publishedByUid" to uid,
                    "publishedByName" to pubName.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("officialDrugs").document(safeId).set(data).await()
                count++
            }
            CloudOpResult.Ok(count)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "officialDrugs"))
        }
    }

    suspend fun deleteOfficialDrug(drugId: String): CloudOpResult<Unit> {
        return try {
            db.collection("officialDrugs").document(drugId).delete().await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "officialDrugs/$drugId"))
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "williamchitonge@gmail.com"
        const val CHUNK_RAW_BYTES = 512 * 1024 // 512 KB raw -> ~683 KB Base64 (under 1 MiB doc limit)
        const val MAX_CHUNKED_FILE_BYTES = 15L * 1024L * 1024L // 15 MB per file on free Firestore tier
    }
}
