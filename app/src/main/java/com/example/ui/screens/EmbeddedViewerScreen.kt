package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import android.webkit.WebView
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.findActivity
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.rememberAsyncImagePainter
import com.example.data.VaultFile
import com.example.data.fmtSize
import com.example.ui.MainViewModel
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.HubPanel
import com.example.ui.components.HubPill
import com.example.ui.components.PillTone
import com.example.ui.theme.HubTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun EmbeddedViewerScreen(
    file: VaultFile,
    vm: MainViewModel
) {
    val p = HubTheme.palette
    val context = LocalContext.current
    val isProtected = file.storageSource == "official_download" || file.storageSource == "community_download"
    val cloudState by vm.cloudState.collectAsState()
    val watermarkText = cloudState.user?.email?.takeIf { it.isNotBlank() }?.let { "MEDHUB · $it" } ?: "MEDHUB · In-App Only"

    // Block screenshots & screen recording while viewing protected official/community resources
    DisposableEffect(isProtected) {
        val window = context.findActivity()?.window
        if (isProtected && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (isProtected && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    BackHandler { vm.closeEmbeddedViewer() }

    val target = remember(file.localPath) { File(file.localPath) }
    val exists = target.exists() && target.length() > 0L
    val ext = file.name.substringAfterLast('.', "").lowercase()
    val mime = file.mime.lowercase()

    Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
        // Viewer Action Bar
        Surface(color = p.bgElev, border = BorderStroke(0.5.dp, p.border)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.closeEmbeddedViewer() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = p.text)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(file.name, color = p.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        buildString {
                            append(if (exists) "Offline Ready" else "Missing locally")
                            append(" · ${fmtSize(file.size)}")
                            if (isProtected) append(" · In-App Only")
                        },
                        color = if (!exists) p.rose else if (isProtected) p.accent else p.emerald,
                        fontSize = 11.sp
                    )
                }
                if (isProtected) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Protected in-app resource",
                        tint = p.accent,
                        modifier = Modifier.padding(end = 4.dp).size(18.dp)
                    )
                }
                IconButton(onClick = { vm.toggleFileBookmark(file.id) }) {
                    Icon(
                        if (file.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark document",
                        tint = if (file.bookmarked) p.accent else p.textMuted
                    )
                }
                if (!isProtected) {
                    IconButton(onClick = { vm.openFileExternal(file) }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open externally", tint = p.text)
                    }
                }
            }
        }

        if (!exists) {
            EmptyStateBox(
                title = "Document not available offline",
                message = "This file is missing from local app storage. Download it again from MEDHUB Library to restore offline viewing.",
                actionLabel = "Go Back",
                onAction = { vm.closeEmbeddedViewer() }
            )
            return
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                mime == "application/pdf" || ext == "pdf" -> EmbeddedPdfViewer(file, target, vm)
                mime.startsWith("image/") || ext in listOf("jpg", "jpeg", "png", "webp", "gif") -> {
                    LaunchedEffect(file.id) { vm.updateFileProgress(file.id, 1, 1) }
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0B0B0F)), contentAlignment = Alignment.Center) {
                        Image(
                            painter = rememberAsyncImagePainter(target),
                            contentDescription = file.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(8.dp)
                        )
                    }
                }
                mime == "text/html" || ext in listOf("html", "htm") -> EmbeddedHtmlViewer(file, target, vm)
                mime.startsWith("text/") || ext in listOf("txt", "csv", "tsv", "md") -> EmbeddedTextViewer(file, target, vm)
                mime.startsWith("audio/") || ext in listOf("mp3", "m4a", "wav", "ogg") -> EmbeddedAudioPlayer(file, target, vm)
                mime.startsWith("video/") || ext in listOf("mp4", "webm", "mov", "3gp") -> EmbeddedVideoPlayer(target)
                else -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        EmptyStateBox(
                            title = "Embedded preview not available for .$ext",
                            message = if (isProtected) {
                                "This official file is locked to MEDHUB and cannot be opened in external apps. Ask your administrator to upload it as a PDF for full protected in-app viewing."
                            } else {
                                "PDF, images, HTML, plain text, audio, and video open right inside MEDHUB. You can open this file with another installed app."
                            },
                            actionLabel = if (isProtected) "Go Back" else "Open Externally",
                            onAction = {
                                if (isProtected) vm.closeEmbeddedViewer()
                                else vm.openFileExternal(file)
                            }
                        )
                    }
                }
            }

            if (isProtected) {
                Surface(
                    color = Color(0x55000000),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 10.dp, vertical = 68.dp)
                ) {
                    Text(
                        text = watermarkText,
                        color = Color(0x99FFFFFF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmbeddedPdfViewer(file: VaultFile, target: File, vm: MainViewModel) {
    val p = HubTheme.palette
    var pageIdx by remember(file.id) { mutableStateOf(file.lastPage.coerceAtLeast(0)) }
    var pageCount by remember(file.id) { mutableStateOf(0) }
    var bitmap by remember(file.id) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(file.id) { mutableStateOf<String?>(null) }
    var loading by remember(file.id) { mutableStateOf(true) }

    LaunchedEffect(file.id, pageIdx) {
        loading = true
        errorMsg = null
        withContext(Dispatchers.IO) {
            try {
                ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        pageCount = total
                        if (total == 0) {
                            errorMsg = "PDF contains no pages."
                            return@withContext
                        }
                        val safeIdx = pageIdx.coerceIn(0, total - 1)
                        renderer.openPage(safeIdx).use { page ->
                            val scale = 2
                            val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap = bmp
                            pageIdx = safeIdx
                        }
                    }
                }
            } catch (e: Exception) {
                errorMsg = "Could not render PDF: ${e.message ?: "unsupported or protected file"}"
            }
        }
        loading = false
        if (pageCount > 0) vm.updateFileProgress(file.id, pageIdx, pageCount)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF121218)),
            contentAlignment = Alignment.Center
        ) {
            when {
                loading -> CircularProgressIndicator(color = p.accent)
                errorMsg != null -> EmptyStateBox(
                    title = "PDF Preview Error",
                    message = errorMsg ?: "",
                    actionLabel = "Open Externally",
                    onAction = { vm.openFileExternal(file) }
                )
                bitmap != null -> Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Page ${pageIdx + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
            }
        }
        if (pageCount > 0) {
            Surface(color = p.bgElev, border = BorderStroke(0.5.dp, p.border)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (pageIdx > 0) pageIdx-- },
                        enabled = pageIdx > 0
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page", tint = if (pageIdx > 0) p.text else p.textMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Page ${pageIdx + 1} of $pageCount", color = p.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        val pct = (((pageIdx + 1).toFloat() / pageCount) * 100).toInt()
                        Text("$pct% read", color = p.accent, fontSize = 11.sp)
                    }
                    IconButton(
                        onClick = { if (pageIdx < pageCount - 1) pageIdx++ },
                        enabled = pageIdx < pageCount - 1
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page", tint = if (pageIdx < pageCount - 1) p.text else p.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedHtmlViewer(file: VaultFile, target: File, vm: MainViewModel) {
    LaunchedEffect(file.id) { vm.updateFileProgress(file.id, 1, 1) }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                loadUrl(Uri.fromFile(target).toString())
            }
        }
    )
}

@Composable
private fun EmbeddedTextViewer(file: VaultFile, target: File, vm: MainViewModel) {
    val p = HubTheme.palette
    var text by remember(file.id) { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    LaunchedEffect(file.id) {
        text = withContext(Dispatchers.IO) {
            try { target.readText(Charsets.UTF_8).take(100_000) } catch (_: Exception) { "Could not read text file." }
        }
        vm.updateFileProgress(file.id, 1, 1)
    }
    val matches = remember(text, search) {
        if (search.isBlank()) 0 else Regex(Regex.escape(search), RegexOption.IGNORE_CASE).findAll(text).count()
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                placeholder = { Text("Find in document...") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            if (search.isNotBlank()) HubPill("$matches hits", PillTone.ACCENT)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(text, color = p.text, fontSize = 13.5.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun EmbeddedAudioPlayer(file: VaultFile, target: File, vm: MainViewModel) {
    val p = HubTheme.palette
    var isPlaying by remember { mutableStateOf(false) }
    var posMs by remember { mutableStateOf(0) }
    var durMs by remember { mutableStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val player = remember(target.absolutePath) {
        MediaPlayer().apply {
            try {
                setDataSource(target.absolutePath)
                prepare()
            } catch (e: Exception) {
                errorMsg = "Could not load audio: ${e.message ?: "unsupported format"}"
            }
        }
    }

    LaunchedEffect(player) {
        if (errorMsg == null) {
            durMs = player.duration.coerceAtLeast(1)
            vm.updateFileProgress(file.id, 1, 1)
        }
        while (true) {
            if (player.isPlaying) {
                posMs = player.currentPosition
            }
            isPlaying = player.isPlaying
            delay(400L)
        }
    }

    DisposableEffect(player) {
        onDispose {
            try { player.stop() } catch (_: Exception) {}
            try { player.release() } catch (_: Exception) {}
        }
    }

    Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
        if (errorMsg != null) {
            EmptyStateBox("Audio Error", errorMsg ?: "", "Open Externally", { vm.openFileExternal(file) })
        } else {
            HubPanel {
                Icon(Icons.Default.Mic, contentDescription = null, tint = p.teal, modifier = Modifier.size(44.dp).align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(10.dp))
                Text(file.name, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2)
                Spacer(Modifier.height(14.dp))
                Slider(
                    value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                    onValueChange = { player.seekTo(it.toInt()); posMs = it.toInt() },
                    valueRange = 0f..durMs.toFloat()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmtMs(posMs), color = p.textMuted, fontSize = 12.sp)
                    Text(fmtMs(durMs), color = p.textMuted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Button(
                        onClick = {
                            if (player.isPlaying) player.pause() else player.start()
                            isPlaying = player.isPlaying
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentStrong, contentColor = Color.White),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause" else "Play Audio")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedVideoPlayer(target: File) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoURI(Uri.fromFile(target))
                    start()
                }
            }
        )
    }
}

private fun fmtMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
