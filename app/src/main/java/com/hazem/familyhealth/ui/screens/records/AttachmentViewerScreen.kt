package com.hazem.familyhealth.ui.screens.records

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.files.PdfPages
import com.hazem.familyhealth.data.files.decodeSampled
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.util.Intents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** In-app viewer for photos and PDFs, with pinch/double-tap zoom, share and save to phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentViewerScreen(
    fileName: String,
    mimeType: String,
    displayName: String,
    onBack: () -> Unit,
) {
    val app = appContainer()
    val storage = app.attachmentStorage
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val savedText = stringResource(R.string.file_saved)
    val saveFailedText = stringResource(R.string.file_save_failed)

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { target ->
        if (target != null) scope.launch {
            val ok = runCatching { storage.exportTo(fileName, target) }.isSuccess
            snackbar.showSnackbar(if (ok) savedText else saveFailedText)
        }
    }

    Scaffold(
        containerColor = Color(0xFF0B1220),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val uri = withContext(Dispatchers.IO) { storage.shareUri(storage.resolve(fileName), displayName) }
                            Intents.share(context, displayName, null, listOf(uri), mimeType)
                        }
                    }) { Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.action_share)) }
                    IconButton(onClick = { saveLauncher.launch(displayName) }) {
                        Icon(Icons.Outlined.Download, contentDescription = stringResource(R.string.action_save_to_phone))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B1220),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val file = remember(fileName) { storage.resolve(fileName) }
            when {
                !file.exists() -> Message(stringResource(R.string.file_missing))
                mimeType.startsWith("image/") -> ZoomableImage(file)
                mimeType == "application/pdf" -> PdfPagesView(file)
                else -> Message(stringResource(R.string.file_no_preview))
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Outlined.Description, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(56.dp))
        Text(text, color = Color.White, modifier = Modifier.padding(16.dp))
    }
}

@Stable
private class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var offset by mutableStateOf(Offset.Zero)
    var size by mutableStateOf(IntSize.Zero)

    fun clamp(o: Offset): Offset {
        val maxX = size.width * (scale - 1f) / 2f
        val maxY = size.height * (scale - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    fun toggle() {
        if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f
    }
}

/**
 * Pinch to zoom (1x–5x), drag to move while zoomed, double tap to toggle.
 * At 1x, one-finger drags are left alone so lists underneath can still scroll.
 */
private fun Modifier.zoomGestures(state: ZoomState): Modifier = this
    .onSizeChanged { state.size = it }
    .pointerInput(state) { detectTapGestures(onDoubleTap = { state.toggle() }) }
    .pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                val fingers = event.changes.count { it.pressed }
                if (fingers >= 2 || state.scale > 1f) {
                    state.scale = (state.scale * event.calculateZoom()).coerceIn(1f, 5f)
                    state.offset = if (state.scale > 1f) state.clamp(state.offset + event.calculatePan()) else Offset.Zero
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

private fun Modifier.zoomed(state: ZoomState): Modifier = graphicsLayer {
    scaleX = state.scale
    scaleY = state.scale
    translationX = state.offset.x
    translationY = state.offset.y
}

@Composable
private fun ZoomableImage(file: java.io.File) {
    val state = remember { ZoomState() }
    val bitmap by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { decodeSampled(file, 2400)?.asImageBitmap() }.getOrNull() }
    }
    Box(Modifier.fillMaxSize().zoomGestures(state), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b == null) {
            CircularProgressIndicator(color = Color.White)
        } else {
            Image(b, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().zoomed(state))
        }
    }
}

@Composable
private fun PdfPagesView(file: java.io.File) {
    val state = remember { ZoomState() }
    val pageCount by produceState<Int?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { PdfPages.pageCount(file) }.getOrDefault(0) }
    }
    val count = pageCount
    when {
        count == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
        count == 0 -> Message(stringResource(R.string.file_no_preview))
        else -> BoxWithConstraints(Modifier.fillMaxSize().zoomGestures(state)) {
            val widthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
            LazyColumn(
                modifier = Modifier.fillMaxSize().zoomed(state),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(count, key = { it }, contentType = { "pdfpage" }) { index ->
                    // عرض الرندر محدود: 1.25× عرض الشاشة كحد أقصى بدل 1.6× لكل صفحة
                    PdfPage(file, index, minOf(widthPx * 1.25f, 1240f).toInt())
                }
            }
        }
    }
}

@Composable
private fun PdfPage(file: java.io.File, index: Int, renderWidth: Int) {
    val page by produceState<ImageBitmap?>(null, file, index) {
        value = withContext(Dispatchers.IO) { runCatching { PdfPages.render(file, index, renderWidth).asImageBitmap() }.getOrNull() }
    }
    val p = page
    if (p == null) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.707f).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
    } else {
        Image(p, contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().aspectRatio(p.width.toFloat() / p.height))
    }
}
