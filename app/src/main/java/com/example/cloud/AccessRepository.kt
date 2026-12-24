package com.example.cloud

import android.content.Context
import com.example.R
import com.example.data.ClinicalCase
import com.example.data.todayIso
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Handles monetization config, entitlements, 2-device tracking, manual requests, AI credits, and cloud clinical cases. */
class AccessRepository(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    private val auth get() = Firebase.auth
    private fun currentUid(): String? = auth.currentUser?.uid
    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Medical Student"

    // ===== GLOBAL ACCESS CONFIG (/appConfig/access) =====

    fun observeAccessConfig(onError: (String) -> Unit): Flow<AccessConfig> = callbackFlow {
        if (currentUid() == null) {
            trySend(AccessConfig())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("appConfig").document("access")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, "appConfig/access"))
                    return@addSnapshotListener
                }
                val cfg = snap?.toObject(AccessConfig::class.java) ?: AccessConfig()
                trySend(cfg)
            }
        awaitClose { reg.remove() }
    }

    suspend fun adminUpdateAccessConfig(config: AccessConfig): CloudOpResult<Unit> {
        val uid = currentUid() ?: return CloudOpResult.Err("Admin sign-in required.")
        return try {
            val payload = hashMapOf<String, Any>(
                "accessMode" to (if (config.accessMode == "monetized") "monetized" else "free"),
                "promoActive" to config.promoActive,
                "promoEndsAtMillis" to config.promoEndsAtMillis.coerceAtLeast(0L),
                "promoLabel" to config.promoLabel.trim().take(160),
                "dailyFreeAiCredits" to config.dailyFreeAiCredits.coerceIn(1, 500),
                "maxDevices" to config.maxDevices.coerceIn(1, 5),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appConfig").document("access").set(payload).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "appConfig/access"))
        }
    }

    // ===== USER ENTITLEMENTS & 2-DEVICE LIMIT (/entitlements/{uid}) =====

    fun observeMyEntitlement(onError: (String) -> Unit): Flow<UserEntitlement?> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("entitlements").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, "entitlements/$uid"))
                    return@addSnapshotListener
                }
                val ent = snap?.takeIf { it.exists() }?.toObject(UserEntitlement::class.java)?.copy(id = snap.id)
                trySend(ent)
            }
        awaitClose { reg.remove() }
    }

    suspend fun ensureAndRegisterDevice(
        deviceId: String,
        deviceName: String,
        maxDevices: Int = 2
    ): CloudOpResult<Unit> {
        val user = auth.currentUser ?: return CloudOpResult.Err("Sign in required.")
        val uid = user.uid
        val code = AccessManager.studentCodeFor(uid)
        val docRef = db.collection("entitlements").document(uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "email" to user.email.orEmpty().take(200),
                    "displayName" to currentDisplayName().take(120),
                    "studentCode" to code,
                    "isPremium" to false,
                    "expiresAtMillis" to 0L,
                    "planLabel" to "Free",
                    "approvedDeviceIds" to listOf(deviceId),
                    "deviceNames" to mapOf(deviceId to deviceName.take(80)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val existing = snap.toObject(UserEntitlement::class.java) ?: UserEntitlement()
                val curDevices = existing.approvedDeviceIds.toMutableList()
                val curNames = existing.deviceNames.toMutableMap()
                if (deviceId !in curDevices && curDevices.size < maxDevices.coerceIn(1, 2)) {
                    curDevices.add(deviceId)
                }
                if (deviceId in curDevices) {
                    curNames[deviceId] = deviceName.take(80)
                }
                val updates = hashMapOf<String, Any>(
                    "email" to user.email.orEmpty().take(200),
                    "displayName" to currentDisplayName().take(120),
                    "studentCode" to code,
                    "approvedDeviceIds" to curDevices.take(2),
                    "deviceNames" to curNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "entitlements/$uid"))
        }
    }

    suspend fun removeMyDevice(deviceIdToRemove: String): CloudOpResult<Unit> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in required.")
        val docRef = db.collection("entitlements").document(uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) return CloudOpResult.Ok(Unit)
            val existing = snap.toObject(UserEntitlement::class.java) ?: return CloudOpResult.Ok(Unit)
            val updatedIds = existing.approvedDeviceIds.filterNot { it == deviceIdToRemove }.take(2)
            val updatedNames = existing.deviceNames.toMutableMap().apply { remove(deviceIdToRemove) }
            docRef.update(
                mapOf(
                    "approvedDeviceIds" to updatedIds,
                    "deviceNames" to updatedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "entitlements/$uid"))
        }
    }

    fun adminObserveAllEntitlements(onError: (String) -> Unit): Flow<List<UserEntitlement>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("entitlements")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "entitlements"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(UserEntitlement::class.java)?.copy(id = it.id)
                }?.sortedWith(
                    compareByDescending<UserEntitlement> { it.isPremium }
                        .thenByDescending { it.updatedAt?.seconds ?: 0L }
                ) ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun adminGrantPro(
        targetUid: String,
        days: Int,
        planLabel: String = "MEDHUB Pro",
        studentCode: String = "",
        email: String = "",
        displayName: String = ""
    ): CloudOpResult<Long> {
        return try {
            val docRef = db.collection("entitlements").document(targetUid)
            val snap = docRef.get().await()
            val now = System.currentTimeMillis()
            val existingExp = snap.getLong("expiresAtMillis") ?: 0L
            val base = if (snap.getBoolean("isPremium") == true && existingExp > now) existingExp else now
            val newExpiry = base + days.coerceAtLeast(1) * 86_400_000L
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "isPremium" to true,
                        "expiresAtMillis" to newExpiry,
                        "planLabel" to planLabel.trim().take(80).ifBlank { "MEDHUB Pro" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    hashMapOf<String, Any>(
                        "uid" to targetUid,
                        "email" to email.take(200),
                        "displayName" to displayName.take(120),
                        "studentCode" to studentCode.ifBlank { AccessManager.studentCodeFor(targetUid) },
                        "isPremium" to true,
                        "expiresAtMillis" to newExpiry,
                        "planLabel" to planLabel.trim().take(80).ifBlank { "MEDHUB Pro" },
                        "approvedDeviceIds" to emptyList<String>(),
                        "deviceNames" to emptyMap<String, String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            CloudOpResult.Ok(newExpiry)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "entitlements/$targetUid"))
        }
    }

    suspend fun adminRevokePro(targetUid: String): CloudOpResult<Unit> {
        return try {
            db.collection("entitlements").document(targetUid).update(
                mapOf(
                    "isPremium" to false,
                    "expiresAtMillis" to 0L,
                    "planLabel" to "Free",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "entitlements/$targetUid"))
        }
    }

    suspend fun adminResetDevices(targetUid: String): CloudOpResult<Unit> {
        return try {
            db.collection("entitlements").document(targetUid).update(
                mapOf(
                    "approvedDeviceIds" to emptyList<String>(),
                    "deviceNames" to emptyMap<String, String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "entitlements/$targetUid"))
        }
    }

    // ===== MANUAL ACCESS REQUESTS (/accessRequests/{reqId}) =====

    fun observeMyAccessRequests(onError: (String) -> Unit): Flow<List<AccessRequest>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("accessRequests")
            .whereEqualTo("uid", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "accessRequests"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(AccessRequest::class.java)?.copy(id = it.id)
                }?.sortedByDescending { it.createdAt?.seconds ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitAccessRequest(
        deviceId: String,
        deviceName: String,
        requestedDays: Int,
        paymentReference: String,
        note: String
    ): CloudOpResult<String> {
        val user = auth.currentUser ?: return CloudOpResult.Err("Sign in with Google first.")
        val validDays = when (requestedDays) {
            90 -> 90
            180 -> 180
            else -> 30
        }
        val docRef = db.collection("accessRequests").document()
        return try {
            val payload = hashMapOf<String, Any>(
                "uid" to user.uid,
                "email" to user.email.orEmpty().take(200),
                "displayName" to currentDisplayName().take(120),
                "studentCode" to AccessManager.studentCodeFor(user.uid),
                "deviceId" to deviceId.take(120),
                "deviceName" to deviceName.take(120),
                "requestedDays" to validDays,
                "paymentReference" to paymentReference.trim().take(160),
                "note" to note.trim().take(500),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            CloudOpResult.Ok(docRef.id)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "accessRequests"))
        }
    }

    fun adminObserveAllAccessRequests(onError: (String) -> Unit): Flow<List<AccessRequest>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("accessRequests")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "accessRequests"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull {
                    it.toObject(AccessRequest::class.java)?.copy(id = it.id)
                }?.sortedWith(
                    compareBy<AccessRequest> { if (it.status == "pending") 0 else 1 }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                ) ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun adminApproveRequest(req: AccessRequest, days: Int, adminNote: String = ""): CloudOpResult<Long> {
        val adminUid = currentUid() ?: return CloudOpResult.Err("Admin sign-in required.")
        val grantRes = adminGrantPro(
            targetUid = req.uid,
            days = days,
            planLabel = "MEDHUB Pro (${days}d)",
            studentCode = req.studentCode,
            email = req.email,
            displayName = req.displayName
        )
        if (grantRes is CloudOpResult.Err) return grantRes
        return try {
            db.collection("accessRequests").document(req.id).update(
                mapOf(
                    "status" to "approved",
                    "adminNote" to adminNote.trim().ifBlank { "Approved for $days days" }.take(300),
                    "reviewedByUid" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            grantRes
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "accessRequests/${req.id}"))
        }
    }

    suspend fun adminRejectRequest(req: AccessRequest, adminNote: String): CloudOpResult<Unit> {
        val adminUid = currentUid() ?: return CloudOpResult.Err("Admin sign-in required.")
        return try {
            db.collection("accessRequests").document(req.id).update(
                mapOf(
                    "status" to "rejected",
                    "adminNote" to adminNote.trim().ifBlank { "Payment not yet confirmed" }.take(300),
                    "reviewedByUid" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "accessRequests/${req.id}"))
        }
    }

    // ===== DAILY AI CREDITS (/aiUsage/{uid_date}) =====

    fun observeTodayAiUsage(onError: (String) -> Unit): Flow<Int> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(0)
            awaitClose { }
            return@callbackFlow
        }
        val docId = "${uid}_${todayIso()}"
        val reg = db.collection("aiUsage").document(docId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, "aiUsage/$docId"))
                    return@addSnapshotListener
                }
                val used = snap?.getLong("used")?.toInt() ?: 0
                trySend(used)
            }
        awaitClose { reg.remove() }
    }

    suspend fun consumeAiCredit(): CloudOpResult<Int> {
        val uid = currentUid() ?: return CloudOpResult.Err("Sign in required.")
        val dateIso = todayIso()
        val docId = "${uid}_$dateIso"
        val docRef = db.collection("aiUsage").document(docId)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    hashMapOf(
                        "uid" to uid,
                        "dateIso" to dateIso,
                        "used" to 1,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                CloudOpResult.Ok(1)
            } else {
                val cur = snap.getLong("used")?.toInt() ?: 0
                val next = cur + 1
                docRef.update(
                    mapOf(
                        "used" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                CloudOpResult.Ok(next)
            }
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "aiUsage/$docId"))
        }
    }

    // ===== OFFICIAL CLOUD CLINICAL CASES (/officialCases/{caseId}) =====

    fun observeOfficialCases(onError: (String) -> Unit): Flow<List<ClinicalCase>> = callbackFlow {
        if (currentUid() == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("officialCases")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "officialCases"))
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toClinicalCase() } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun adminPublishOfficialCase(caseItem: ClinicalCase): CloudOpResult<String> {
        val uid = currentUid() ?: return CloudOpResult.Err("Admin sign-in required.")
        if (caseItem.title.isBlank() || caseItem.presentation.isBlank()) {
            return CloudOpResult.Err("Case title and Step 1 presentation are required.")
        }
        val docRef = db.collection("officialCases").document()
        return try {
            val payload = hashMapOf<String, Any>(
                "title" to caseItem.title.trim().take(200),
                "specialty" to caseItem.specialty.trim().take(80).ifBlank { "Other" },
                "difficulty" to (if (caseItem.difficulty in listOf("Beginner", "Intermediate", "Advanced")) caseItem.difficulty else "Intermediate"),
                "duration" to caseItem.duration.trim().take(40).ifBlank { "15 min" },
                "academicLevel" to (if (caseItem.academicLevel in listOf("y2_med", "y3_med", "all")) caseItem.academicLevel else "all"),
                "presentation" to caseItem.presentation.trim().take(4000),
                "history" to caseItem.history.trim().take(4000),
                "exam" to caseItem.exam.trim().take(4000),
                "investigations" to caseItem.investigations.trim().take(4000),
                "reasoning" to caseItem.reasoning.trim().take(6000),
                "differential" to caseItem.differential.trim().take(4000),
                "pathophysiology" to caseItem.pathophysiology.trim().take(5000),
                "explanation" to caseItem.explanation.trim().take(5000),
                "accessTier" to (if (caseItem.accessTier == "premium") "premium" else "free"),
                "publishedByUid" to uid,
                "publishedByName" to currentDisplayName().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            CloudOpResult.Ok(docRef.id)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "officialCases"))
        }
    }

    suspend fun adminDeleteOfficialCase(cloudCaseId: String): CloudOpResult<Unit> {
        val cleanId = cloudCaseId.removePrefix("cloudcase_")
        return try {
            db.collection("officialCases").document(cleanId).delete().await()
            CloudOpResult.Ok(Unit)
        } catch (e: Exception) {
            CloudOpResult.Err(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "officialCases/$cleanId"))
        }
    }
}
