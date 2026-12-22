package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class StudyRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val stateFile: File
        get() = File(context.filesDir, "mumba_med_state.json")

    private val vaultDir: File
        get() = File(context.filesDir, "vault").apply { mkdirs() }

    private val cardImgDir: File
        get() = File(vaultDir, "card_images").apply { mkdirs() }

    suspend fun loadState(): AppState = withContext(Dispatchers.IO) {
        try {
            if (!stateFile.exists()) return@withContext AppState()
            val raw = stateFile.readText(Charsets.UTF_8)
            val decoded = json.decodeFromString<AppState>(raw)
            migrateAppState(decoded)
        } catch (_: Exception) {
            AppState()
        }
    }

    /** Atomic write via temp file to protect saved study data from partial writes. */
    suspend fun saveState(state: AppState) = withContext(Dispatchers.IO) {
        try {
            val tmp = File(context.filesDir, "mumba_med_state.json.tmp")
            tmp.writeText(json.encodeToString(state), Charsets.UTF_8)
            if (!tmp.renameTo(stateFile)) {
                stateFile.writeText(json.encodeToString(state), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Exception) {
            // Keep prior intact file on failure
        }
    }

    fun exportStateJson(state: AppState): String = json.encodeToString(state)

    fun parseStateJson(raw: String): AppState? = try {
        migrateAppState(json.decodeFromString<AppState>(raw))
    } catch (_: Exception) {
        null
    }

    fun exportFlashcardsJson(cards: List<Flashcard>): String = json.encodeToString(cards)

    fun parseFlashcardsJson(raw: String): List<Flashcard>? = try {
        json.decodeFromString<List<Flashcard>>(raw)
    } catch (_: Exception) {
        null
    }

    fun isLocalFileAvailable(path: String): Boolean {
        if (path.isBlank()) return false
        return try {
            val f = File(path)
            f.exists() && f.length() > 0L
        } catch (_: Exception) {
            false
        }
    }

    fun vaultTotalBytes(): Long {
        return try {
            vaultDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun copyUriToVault(
        uri: Uri,
        courseId: String,
        topicId: String,
        category: String
    ): VaultFile? = withContext(Dispatchers.IO) {
        try {
            val cr = context.contentResolver
            var displayName = "study_file"
            var size = 0L
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx)
                }
            }
            val mime = cr.getType(uri) ?: guessMimeFromName(displayName)
            val id = "f_${System.currentTimeMillis()}_${(1000..9999).random()}"
            val safeExt = displayName.substringAfterLast('.', "").take(10).filter { it.isLetterOrDigit() }
            val dest = File(vaultDir, if (safeExt.isNotEmpty()) "$id.$safeExt" else id)
            cr.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            val finalSize = if (size > 0L) size else dest.length()
            VaultFile(
                id = id,
                name = displayName,
                courseId = courseId,
                topicId = topicId,
                category = category,
                mime = mime,
                size = finalSize,
                addedAt = todayIso(),
                localPath = dest.absolutePath
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun guessMimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "html", "htm" -> "text/html"
            "txt" -> "text/plain"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            else -> "application/octet-stream"
        }
    }

    suspend fun copyImageToVault(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val id = "cimg_${System.currentTimeMillis()}_${(100..999).random()}.jpg"
            val dest = File(cardImgDir, id)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readTextFromUri(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val cr = context.contentResolver
            var name = "deck.csv"
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && !c.isNull(idx)) name = c.getString(idx)
                }
            }
            val text = cr.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: return@withContext null
            name to text
        } catch (_: Exception) {
            null
        }
    }

    suspend fun writeTextToUri(uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(content)
            } ?: return@withContext false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun deleteLocalFile(path: String) {
        if (path.isBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
        }
    }

    fun openVaultFileExternal(file: VaultFile): Boolean {
        return try {
            val target = File(file.localPath)
            if (!target.exists()) return false
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                target
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, file.mime.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
