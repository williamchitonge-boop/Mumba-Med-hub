package com.example.cloud

import android.content.Context
import android.net.Uri
import com.example.data.Flashcard
import com.example.data.VaultFile
import com.example.data.todayIso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CloudUiState(
    val user: CloudUserSummary? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val cloudError: String? = null,
    val storageSetupNotice: String? = null,
    val officialResources: List<OfficialResource> = emptyList(),
    val officialDecks: List<OfficialDeck> = emptyList(),
    val officialDrugs: List<com.example.data.DrugProfile> = emptyList(),
    val personalCloudFiles: List<PersonalCloudFile> = emptyList(),
    val approvedCommunity: List<CommunitySubmission> = emptyList(),
    val mySubmissions: List<CommunitySubmission> = emptyList(),
    val adminCommunityQueue: List<CommunitySubmission> = emptyList(),
    val downloadProgress: Map<String, Float> = emptyMap(),
    val uploadProgress: Float? = null,
    val busy: Boolean = false,
    val previewDeck: OfficialDeck? = null,
    val previewDeckCards: List<OfficialDeckCard> = emptyList(),
    val previewLoading: Boolean = false,
    val deckDiff: DeckImportDiff? = null,
    val versionHistoryTarget: OfficialResource? = null,
    val versionHistory: List<OfficialResourceVersion> = emptyList(),
    val versionHistoryLoading: Boolean = false,
    val accessConfig: AccessConfig = AccessConfig(),
    val myEntitlement: UserEntitlement? = null,
    val myAccessRequests: List<AccessRequest> = emptyList(),
    val aiCreditsUsedToday: Int = 0,
    val officialCases: List<com.example.data.ClinicalCase> = emptyList(),
    val adminAccessRequests: List<AccessRequest> = emptyList(),
    val adminEntitlements: List<UserEntitlement> = emptyList(),
    val deviceId: String = "",
    val deviceName: String = ""
)

class CloudStateController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val toast: (String) -> Unit,
    private val getCurrentCards: () -> List<Flashcard>,
    private val onAddDownloadedVaultFile: (VaultFile) -> Unit,
    private val onMarkPersonalFileCloudBacked: (fileId: String, storagePath: String) -> Unit,
    private val onApplyDeckCardsUpdate: (
        toAdd: List<Flashcard>,
        toReplace: Map<String, Flashcard>,
        toRemoveIds: Set<String>,
        deckTitle: String,
        newCount: Int,
        updatedCount: Int,
        unchangedCount: Int
    ) -> Unit
) {
    val authManager = AuthManager(appContext)
    val repo = CloudResourceRepository(appContext)
    val accessRepo = AccessRepository(appContext)

    private val deviceId: String = AccessManager.getOrCreateDeviceId(appContext)
    private val deviceName: String = AccessManager.currentDeviceName()

    private val _state = MutableStateFlow(CloudUiState(deviceId = deviceId, deviceName = deviceName))
    val state: StateFlow<CloudUiState> = _state.asStateFlow()

    private var streamJobs: List<Job> = emptyList()

    init {
        val current = authManager.currentUser()
        if (current != null) {
            scope.launch { hydrateUserAndStreams(current) }
        }
    }

    fun attemptAutoSignIn(activityContext: Context) {
        if (authManager.currentUser() != null) return
        scope.launch {
            val user = authManager.attemptAutoSignIn(activityContext)
            if (user != null) {
                hydrateUserAndStreams(user)
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_state.value.authLoading) return
        _state.update { it.copy(authLoading = true, authError = null) }
        scope.launch {
            when (val res = authManager.signInWithGoogle(activityContext)) {
                is AuthResult.Success -> {
                    hydrateUserAndStreams(res.user)
                    _state.update { it.copy(authLoading = false, authError = null) }
                    toast("Signed in as ${res.user.displayName ?: res.user.email ?: "Student"}")
                }
                is AuthResult.Cancelled -> {
                    _state.update { it.copy(authLoading = false) }
                }
                is AuthResult.Failure -> {
                    _state.update { it.copy(authLoading = false, authError = res.message) }
                    toast(res.message)
                }
            }
        }
    }

    fun signOut() {
        cancelStreams()
        scope.launch {
            authManager.signOut()
            com.example.data.DrugLibraryData.setCloudDrugs(emptyList())
            _state.value = CloudUiState(deviceId = deviceId, deviceName = deviceName)
            toast("Signed out of MEDHUB Cloud")
        }
    }

    private suspend fun hydrateUserAndStreams(fbUser: com.google.firebase.auth.FirebaseUser) {
        val admin = repo.checkAdminStatus()
        _state.update {
            it.copy(
                user = CloudUserSummary(
                    uid = fbUser.uid,
                    displayName = fbUser.displayName?.takeIf { n -> n.isNotBlank() } ?: fbUser.email?.substringBefore("@") ?: "Medical Student",
                    email = fbUser.email.orEmpty(),
                    emailVerified = fbUser.isEmailVerified,
                    adminAccess = admin
                ),
                cloudError = null,
                deviceId = deviceId,
                deviceName = deviceName
            )
        }
        startStreams(admin)
        scope.launch {
            accessRepo.ensureAndRegisterDevice(deviceId, deviceName, _state.value.accessConfig.maxDevices)
        }
    }

    private fun cancelStreams() {
        streamJobs.forEach { it.cancel() }
        streamJobs = emptyList()
    }

    private fun startStreams(isAdmin: Boolean) {
        cancelStreams()
        val jobs = mutableListOf<Job>()
        jobs += scope.launch {
            repo.observeOfficialResources { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list -> _state.update { it.copy(officialResources = list) } }
        }
        jobs += scope.launch {
            repo.observeOfficialDecks { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list -> _state.update { it.copy(officialDecks = list) } }
        }
        jobs += scope.launch {
            repo.observeOfficialDrugs { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list ->
                    com.example.data.DrugLibraryData.setCloudDrugs(list)
                    _state.update { it.copy(officialDrugs = list) }
                }
        }
        jobs += scope.launch {
            repo.observePersonalCloudFiles { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list -> _state.update { it.copy(personalCloudFiles = list) } }
        }
        jobs += scope.launch {
            repo.observeApprovedCommunity { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list -> _state.update { it.copy(approvedCommunity = list) } }
        }
        jobs += scope.launch {
            repo.observeMyCommunitySubmissions { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list -> _state.update { it.copy(mySubmissions = list) } }
        }
        jobs += scope.launch {
            accessRepo.observeAccessConfig { /* stay resilient with defaults */ }
                .collect { cfg -> _state.update { it.copy(accessConfig = cfg) } }
        }
        jobs += scope.launch {
            accessRepo.observeMyEntitlement { /* optional */ }
                .collect { ent -> _state.update { it.copy(myEntitlement = ent) } }
        }
        jobs += scope.launch {
            accessRepo.observeMyAccessRequests { /* optional */ }
                .collect { list -> _state.update { it.copy(myAccessRequests = list) } }
        }
        jobs += scope.launch {
            accessRepo.observeTodayAiUsage { /* optional */ }
                .collect { used -> _state.update { it.copy(aiCreditsUsedToday = used) } }
        }
        jobs += scope.launch {
            accessRepo.observeOfficialCases { err -> _state.update { it.copy(cloudError = err) } }
                .collect { list -> _state.update { it.copy(officialCases = list) } }
        }
        if (isAdmin) {
            jobs += scope.launch {
                repo.observeAllCommunityForAdmin { err -> _state.update { it.copy(cloudError = err) } }
                    .collect { list -> _state.update { it.copy(adminCommunityQueue = list) } }
            }
            jobs += scope.launch {
                accessRepo.adminObserveAllAccessRequests { err -> _state.update { it.copy(cloudError = err) } }
                    .collect { list -> _state.update { it.copy(adminAccessRequests = list) } }
            }
            jobs += scope.launch {
                accessRepo.adminObserveAllEntitlements { err -> _state.update { it.copy(cloudError = err) } }
                    .collect { list -> _state.update { it.copy(adminEntitlements = list) } }
            }
        }
        streamJobs = jobs
    }

    fun clearNotices() = _state.update { it.copy(cloudError = null, storageSetupNotice = null, authError = null) }

    // ===== DOWNLOAD OFFICIAL & COMMUNITY =====

    fun downloadOfficialResource(res: OfficialResource, onDone: (VaultFile) -> Unit = {}) {
        if (_state.value.downloadProgress.containsKey(res.id)) return
        _state.update { it.copy(downloadProgress = it.downloadProgress + (res.id to 0.05f), storageSetupNotice = null) }
        scope.launch {
            val result = repo.downloadOfficialToVault(res) { prog ->
                _state.update { it.copy(downloadProgress = it.downloadProgress + (res.id to prog)) }
            }
            _state.update { it.copy(downloadProgress = it.downloadProgress - res.id) }
            when (result) {
                is CloudOpResult.Ok -> {
                    onAddDownloadedVaultFile(result.data)
                    toast("Saved \"${res.title}\" offline")
                    onDone(result.data)
                }
                is CloudOpResult.Err -> {
                    if (result.storageMissing) _state.update { it.copy(storageSetupNotice = result.message) }
                    toast(result.message)
                }
            }
        }
    }

    fun downloadCommunityResource(sub: CommunitySubmission, onDone: (VaultFile) -> Unit = {}) {
        val key = "comm_${sub.id}"
        if (_state.value.downloadProgress.containsKey(key)) return
        _state.update { it.copy(downloadProgress = it.downloadProgress + (key to 0.05f), storageSetupNotice = null) }
        scope.launch {
            val result = repo.downloadCommunityToVault(sub) { prog ->
                _state.update { it.copy(downloadProgress = it.downloadProgress + (key to prog)) }
            }
            _state.update { it.copy(downloadProgress = it.downloadProgress - key) }
            when (result) {
                is CloudOpResult.Ok -> {
                    onAddDownloadedVaultFile(result.data)
                    toast("Saved \"${sub.title}\" offline")
                    onDone(result.data)
                }
                is CloudOpResult.Err -> {
                    if (result.storageMissing) _state.update { it.copy(storageSetupNotice = result.message) }
                    toast(result.message)
                }
            }
        }
    }

    // ===== PERSONAL BACKUP & COMMUNITY SUBMIT =====

    fun backupPersonalFileToCloud(file: VaultFile, academicLevel: String, semester: String) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, uploadProgress = 0.05f, storageSetupNotice = null) }
        scope.launch {
            val res = repo.backupPersonalFileToCloud(file, academicLevel, semester) { prog ->
                _state.update { it.copy(uploadProgress = prog) }
            }
            _state.update { it.copy(busy = false, uploadProgress = null) }
            when (res) {
                is CloudOpResult.Ok -> {
                    onMarkPersonalFileCloudBacked(file.id, res.data.storagePath)
                    toast("Backed up \"${file.name}\" to your private cloud vault")
                }
                is CloudOpResult.Err -> {
                    if (res.storageMissing) _state.update { it.copy(storageSetupNotice = res.message) }
                    toast(res.message)
                }
            }
        }
    }

    fun submitPersonalToCommunity(
        file: VaultFile,
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        tagsRaw: String,
        onComplete: () -> Unit = {}
    ) {
        if (_state.value.busy) return
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _state.update { it.copy(busy = true, uploadProgress = 0.05f, storageSetupNotice = null) }
        scope.launch {
            val res = repo.submitPersonalToCommunity(file, title, description, academicLevel, semester, tags) { prog ->
                _state.update { it.copy(uploadProgress = prog) }
            }
            _state.update { it.copy(busy = false, uploadProgress = null) }
            when (res) {
                is CloudOpResult.Ok -> {
                    toast("Submitted for admin review before publication")
                    onComplete()
                }
                is CloudOpResult.Err -> {
                    if (res.storageMissing) _state.update { it.copy(storageSetupNotice = res.message) }
                    toast(res.message)
                }
            }
        }
    }

    // ===== OFFICIAL FLASHCARD DECKS & NON-DESTRUCTIVE IMPORT =====

    fun openDeckPreview(deck: OfficialDeck) {
        _state.update { it.copy(previewDeck = deck, previewDeckCards = emptyList(), previewLoading = true) }
        scope.launch {
            when (val res = repo.fetchDeckCards(deck.id)) {
                is CloudOpResult.Ok -> _state.update {
                    it.copy(previewDeckCards = res.data.filterNot { c -> c.removed }, previewLoading = false)
                }
                is CloudOpResult.Err -> {
                    _state.update { it.copy(previewLoading = false) }
                    toast(res.message)
                }
            }
        }
    }

    fun dismissDeckPreview() = _state.update { it.copy(previewDeck = null, previewDeckCards = emptyList(), previewLoading = false) }

    fun prepareDeckImportDiff(deck: OfficialDeck) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            when (val res = repo.fetchDeckCards(deck.id)) {
                is CloudOpResult.Ok -> {
                    val diff = repo.computeDeckDiff(deck, res.data, getCurrentCards())
                    _state.update { it.copy(busy = false, deckDiff = diff, previewDeck = null) }
                }
                is CloudOpResult.Err -> {
                    _state.update { it.copy(busy = false) }
                    toast(res.message)
                }
            }
        }
    }

    fun dismissDeckDiff() = _state.update { it.copy(deckDiff = null) }

    fun applyDeckDiff(diff: DeckImportDiff, overwriteModified: Boolean, removeDeleted: Boolean) {
        val deck = diff.deck
        val today = todayIso()
        val toAdd = diff.newCards.mapIndexed { idx, inc ->
            Flashcard(
                id = "offc_${deck.id.take(8)}_${System.currentTimeMillis()}_$idx",
                courseId = deck.courseId,
                deckName = deck.title,
                front = inc.front,
                back = inc.back,
                extra = inc.extra,
                topicTag = inc.topicTag.ifBlank { deck.topic },
                nextDue = today,
                sourceDeckId = deck.id,
                sourceDeckVersion = deck.version,
                sourceCardKey = inc.cardKey.ifBlank { inc.id },
                official = true
            )
        }
        val toReplace = mutableMapOf<String, Flashcard>()
        if (overwriteModified) {
            diff.modifiedCards.forEach { (local, inc) ->
                // Preserve SM-2 review progress completely!
                toReplace[local.id] = local.copy(
                    front = inc.front,
                    back = inc.back,
                    extra = inc.extra,
                    topicTag = inc.topicTag.ifBlank { local.topicTag },
                    sourceDeckId = deck.id,
                    sourceDeckVersion = deck.version,
                    sourceCardKey = inc.cardKey.ifBlank { inc.id },
                    official = true
                )
            }
        }
        val toRemove = if (removeDeleted) diff.removedLocalCards.map { it.id }.toSet() else emptySet()

        onApplyDeckCardsUpdate(
            toAdd,
            toReplace,
            toRemove,
            deck.title,
            toAdd.size,
            toReplace.size,
            diff.unchangedCount
        )
        _state.update { it.copy(deckDiff = null) }
        scope.launch { repo.incrementDeckDownloadCount(deck.id) }
    }

    // ===== ADMIN ACTIONS =====

    fun adminUploadOfficialResources(
        uris: List<Uri>,
        titlePrefix: String,
        description: String,
        academicLevel: String,
        semester: String,
        courseId: String,
        topic: String,
        fileType: String,
        tagsRaw: String,
        accessTier: String = "free",
        onComplete: () -> Unit = {}
    ) {
        if (uris.isEmpty() || _state.value.busy) return
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _state.update { it.copy(busy = true, uploadProgress = 0.05f, storageSetupNotice = null) }
        scope.launch {
            var okCount = 0
            var lastErr: String? = null
            var missingStorage = false
            uris.forEachIndexed { idx, uri ->
                val computedTitle = when {
                    titlePrefix.isBlank() -> "Official Resource ${idx + 1}"
                    uris.size == 1 -> titlePrefix.trim()
                    else -> "${titlePrefix.trim()} (${idx + 1})"
                }
                val res = repo.uploadOfficialResource(
                    uri = uri,
                    title = computedTitle,
                    description = description,
                    academicLevel = academicLevel,
                    semester = semester,
                    courseId = courseId,
                    topic = topic,
                    fileType = fileType,
                    tags = tags,
                    accessTier = accessTier
                ) { p ->
                    val overall = (idx.toFloat() + p) / uris.size.toFloat()
                    _state.update { it.copy(uploadProgress = overall.coerceIn(0f, 1f)) }
                }
                when (res) {
                    is CloudOpResult.Ok -> okCount++
                    is CloudOpResult.Err -> {
                        lastErr = res.message
                        if (res.storageMissing) missingStorage = true
                    }
                }
            }
            _state.update {
                it.copy(
                    busy = false,
                    uploadProgress = null,
                    storageSetupNotice = if (missingStorage) lastErr else it.storageSetupNotice
                )
            }
            if (okCount > 0) {
                toast("Published $okCount official resource(s)")
                onComplete()
            } else if (lastErr != null) {
                toast(lastErr!!)
            }
        }
    }

    fun adminUpdateOfficialMetadata(
        resourceId: String,
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        courseId: String,
        topic: String,
        fileType: String,
        tagsRaw: String,
        accessTier: String = "free",
        onComplete: () -> Unit = {}
    ) {
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.updateOfficialResourceMetadata(
                resourceId, title, description, academicLevel, semester, courseId, topic, fileType, tags, accessTier
            )
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> {
                    toast("Resource metadata updated")
                    onComplete()
                }
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminReplaceOfficialFile(existing: OfficialResource, newUri: Uri, note: String) {
        _state.update { it.copy(busy = true, uploadProgress = 0.05f, storageSetupNotice = null) }
        scope.launch {
            val res = repo.replaceOfficialResourceFile(existing, newUri, note) { prog ->
                _state.update { it.copy(uploadProgress = prog) }
            }
            _state.update { it.copy(busy = false, uploadProgress = null) }
            when (res) {
                is CloudOpResult.Ok -> toast("Updated to v${res.data} (previous version archived)")
                is CloudOpResult.Err -> {
                    if (res.storageMissing) _state.update { it.copy(storageSetupNotice = res.message) }
                    toast(res.message)
                }
            }
        }
    }

    fun adminLoadVersionHistory(resource: OfficialResource) {
        _state.update { it.copy(versionHistoryTarget = resource, versionHistory = emptyList(), versionHistoryLoading = true) }
        scope.launch {
            when (val res = repo.fetchResourceVersions(resource.id)) {
                is CloudOpResult.Ok -> _state.update { it.copy(versionHistory = res.data, versionHistoryLoading = false) }
                is CloudOpResult.Err -> {
                    _state.update { it.copy(versionHistoryLoading = false) }
                    toast(res.message)
                }
            }
        }
    }

    fun dismissVersionHistory() = _state.update { it.copy(versionHistoryTarget = null, versionHistory = emptyList()) }

    fun adminDeleteOfficialResource(resource: OfficialResource) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.deleteOfficialResource(resource)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Removed \"${resource.title}\" from official library")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminModerateCommunity(sub: CommunitySubmission, status: String, note: String) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.moderateCommunitySubmission(sub.id, status, note)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Submission marked $status")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminDeleteCommunity(sub: CommunitySubmission) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.deleteCommunitySubmission(sub)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Removed community submission")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminPublishOfficialDeck(
        title: String,
        description: String,
        academicLevel: String,
        semester: String,
        courseId: String,
        topic: String,
        tagsRaw: String,
        rawLines: String,
        accessTier: String = "free",
        onComplete: () -> Unit = {}
    ) {
        val parsed = rawLines.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && (it.contains('|') || it.contains('\t')) }
            .map { line ->
                val sep = if (line.contains('\t')) '\t' else '|'
                val parts = line.split(sep).map { it.trim() }
                Triple(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" })
            }
            .filter { it.first.isNotBlank() && it.second.isNotBlank() }

        if (title.isBlank() || parsed.isEmpty()) {
            toast("Enter deck title and at least one Front | Back line")
            return
        }
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.publishOfficialDeck(title, description, academicLevel, semester, courseId, topic, tags, parsed, accessTier)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> {
                    toast("Published official deck \"${title.trim()}\" (${parsed.size} cards)")
                    onComplete()
                }
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminPublishOfficialDrugs(drugs: List<com.example.data.DrugProfile>, onComplete: () -> Unit = {}) {
        if (drugs.isEmpty() || _state.value.busy) return
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.publishOfficialDrugs(drugs)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> {
                    toast("Published ${res.data} drug(s) to Cloud Drug Library!")
                    onComplete()
                }
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminDeleteOfficialDrug(drug: com.example.data.DrugProfile) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = repo.deleteOfficialDrug(drug.id)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Removed ${drug.genericName} from Cloud Drug Library")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    // ===== MONETIZATION, ENTITLEMENTS, CREDITS & DEVICES =====

    fun isProUnlocked(): Boolean {
        val s = _state.value
        return AccessManager.isProUnlocked(
            config = s.accessConfig,
            entitlement = s.myEntitlement,
            isAdmin = s.user?.adminAccess == true,
            currentDeviceId = s.deviceId
        )
    }

    fun isContentLocked(accessTier: String): Boolean {
        val s = _state.value
        return AccessManager.isContentLocked(
            accessTier = accessTier,
            config = s.accessConfig,
            entitlement = s.myEntitlement,
            isAdmin = s.user?.adminAccess == true,
            currentDeviceId = s.deviceId
        )
    }

    fun remainingAiCredits(): Int? {
        val s = _state.value
        return AccessManager.remainingAiCredits(
            config = s.accessConfig,
            entitlement = s.myEntitlement,
            usedToday = s.aiCreditsUsedToday,
            isAdmin = s.user?.adminAccess == true,
            currentDeviceId = s.deviceId
        )
    }

    fun statusBadgeLabel(): String {
        val s = _state.value
        return AccessManager.statusBadgeLabel(
            config = s.accessConfig,
            entitlement = s.myEntitlement,
            usedToday = s.aiCreditsUsedToday,
            isAdmin = s.user?.adminAccess == true,
            currentDeviceId = s.deviceId
        )
    }

    fun canUseAiNow(): Pair<Boolean, String?> {
        val s = _state.value
        if (s.user == null) return false to "Sign in with Google to use Mumba AI."
        if (AccessManager.isDeviceCapBlocked(s.myEntitlement, s.accessConfig, s.deviceId, s.user.adminAccess)) {
            return false to "This account is already active on ${s.accessConfig.maxDevices} devices. Remove an old device in MEDHUB Pro."
        }
        val rem = remainingAiCredits()
        return if (rem == null || rem > 0) {
            true to null
        } else {
            false to "You've used all ${s.accessConfig.dailyFreeAiCredits} free Mumba AI credits today. Upgrade in MEDHUB Pro for unlimited access or wait until tomorrow."
        }
    }

    fun recordAiCreditUsage() {
        val s = _state.value
        if (s.user == null || isProUnlocked()) return
        // Optimistic increment so rapid taps respect the limit immediately
        _state.update { it.copy(aiCreditsUsedToday = it.aiCreditsUsedToday + 1) }
        scope.launch {
            val res = accessRepo.consumeAiCredit()
            if (res is CloudOpResult.Ok) {
                _state.update { it.copy(aiCreditsUsedToday = res.data) }
            }
        }
    }

    fun submitProAccessRequest(requestedDays: Int, paymentRef: String, note: String, onComplete: () -> Unit = {}) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.submitAccessRequest(deviceId, deviceName, requestedDays, paymentRef, note)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> {
                    toast("Access request sent! Admin will confirm and approve shortly.")
                    onComplete()
                }
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun removeMyDeviceSlot(deviceIdToRemove: String) {
        scope.launch {
            val res = accessRepo.removeMyDevice(deviceIdToRemove)
            when (res) {
                is CloudOpResult.Ok -> toast("Device removed from your account")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun registerCurrentDeviceNow() {
        scope.launch {
            val res = accessRepo.ensureAndRegisterDevice(deviceId, deviceName, _state.value.accessConfig.maxDevices)
            when (res) {
                is CloudOpResult.Ok -> toast("This device registered")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    // ===== ADMIN PLANS & MONETIZATION ACTIONS =====

    fun adminSaveAccessConfig(config: AccessConfig, successMsg: String = "Access settings saved") {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminUpdateAccessConfig(config)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast(successMsg)
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminApproveAccessRequest(req: AccessRequest, days: Int) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminApproveRequest(req, days)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Approved ${req.studentCode} for $days days!")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminRejectAccessRequest(req: AccessRequest, note: String = "") {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminRejectRequest(req, note)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Request rejected")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminExtendPro(ent: UserEntitlement, days: Int) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminGrantPro(ent.uid, days, "MEDHUB Pro (${days}d)", ent.studentCode, ent.email, ent.displayName)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Extended ${ent.studentCode.ifBlank { ent.email }} by +$days days")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminRevokePro(ent: UserEntitlement) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminRevokePro(ent.uid)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Revoked Pro for ${ent.studentCode.ifBlank { ent.email }}")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminResetUserDevices(ent: UserEntitlement) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminResetDevices(ent.uid)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Reset device slots for ${ent.studentCode.ifBlank { ent.email }}")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    // ===== ADMIN CLOUD CLINICAL CASES =====

    fun adminPublishOfficialCase(caseItem: com.example.data.ClinicalCase, onComplete: () -> Unit = {}) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminPublishOfficialCase(caseItem)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> {
                    toast("Published case \"${caseItem.title}\" to Clinical Case Library!")
                    onComplete()
                }
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }

    fun adminDeleteOfficialCase(caseItem: com.example.data.ClinicalCase) {
        _state.update { it.copy(busy = true) }
        scope.launch {
            val res = accessRepo.adminDeleteOfficialCase(caseItem.id)
            _state.update { it.copy(busy = false) }
            when (res) {
                is CloudOpResult.Ok -> toast("Removed case \"${caseItem.title}\"")
                is CloudOpResult.Err -> toast(res.message)
            }
        }
    }
}
