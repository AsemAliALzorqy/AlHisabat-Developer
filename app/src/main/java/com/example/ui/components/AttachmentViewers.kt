package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.data.local.entity.AttachmentEntity
import com.example.ui.theme.DeepPetrol
import com.example.ui.theme.NeutralBackground
import com.example.ui.theme.NeutralSurface
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AttachmentPreviewDialog(
    attachment: AttachmentEntity,
    localFile: File,
    onSaveCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPdf = attachment.mimeType.equals("application/pdf", ignoreCase = true)
    if (isPdf) {
        PdfViewerDialog(
            title = attachment.fileName,
            pdfFile = localFile,
            onSaveCopy = onSaveCopy,
            onDismiss = onDismiss
        )
    } else {
        ImagePreviewDialog(
            title = attachment.fileName,
            imageFile = localFile,
            onSaveCopy = onSaveCopy,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun ImagePreviewDialog(
    title: String,
    imageFile: File,
    onSaveCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = NeutralBackground
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ViewerTopBar(
                    title = title,
                    onSaveCopy = onSaveCopy,
                    onDismiss = onDismiss
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF101920))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                if (newScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!imageFile.exists()) {
                        ErrorPreviewBox("ملف الصورة غير موجود على الجهاز.")
                    } else {
                        val painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(imageFile)
                                .build()
                        )
                        Image(
                            painter = painter,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                        if (painter.state is AsyncImagePainter.State.Error) {
                            ErrorPreviewBox("تعذّر فتح الصورة المحلية.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfViewerDialog(
    title: String,
    pdfFile: File,
    onSaveCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    val rendererHolder = remember(pdfFile.absolutePath) {
        mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null)
    }

    DisposableEffect(pdfFile.absolutePath) {
        onDispose {
            try {
                rendererHolder.value?.second?.close()
                rendererHolder.value?.first?.close()
            } catch (_: Exception) {
            }
            rendererHolder.value = null
        }
    }

    LaunchedEffect(pdfFile.absolutePath, currentPageIndex) {
        isLoading = true
        errorMsg = null
        withContext(Dispatchers.IO) {
            try {
                if (!pdfFile.exists()) {
                    errorMsg = "ملف PDF غير موجود على الجهاز."
                    return@withContext
                }
                var holder = rendererHolder.value
                if (holder == null) {
                    val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(pfd)
                    holder = pfd to renderer
                    rendererHolder.value = holder
                }
                val renderer = holder.second
                totalPages = renderer.pageCount
                if (totalPages == 0) {
                    errorMsg = "ملف PDF لا يحتوي على صفحات."
                    return@withContext
                }
                val safeIndex = currentPageIndex.coerceIn(0, totalPages - 1)
                currentPageIndex = safeIndex
                renderer.openPage(safeIndex).use { page ->
                    val targetWidth = (page.width * 2).coerceIn(600, 1800)
                    val ratio = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                    val targetHeight = (page.height * ratio).toInt().coerceAtLeast(100)
                    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    canvas.drawColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    renderedBitmap = bmp
                }
            } catch (_: Exception) {
                errorMsg = "تعذّر فتح مستند PDF. قد يكون الملف تالفاً أو غير مدعوم."
            }
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = NeutralBackground
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ViewerTopBar(
                    title = title,
                    onSaveCopy = onSaveCopy,
                    onDismiss = onDismiss
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(NeutralBackground),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(color = DeepPetrol)
                        errorMsg != null -> ErrorPreviewBox(errorMsg!!)
                        renderedBitmap != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NeutralSurface,
                                    shadowElevation = 1.dp
                                ) {
                                    Image(
                                        bitmap = renderedBitmap!!.asImageBitmap(),
                                        contentDescription = "صفحة ${currentPageIndex + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                if (totalPages > 1) {
                    Surface(
                        color = NeutralSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SecondaryButton(
                                text = "السابق",
                                onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                                enabled = currentPageIndex > 0,
                                icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight
                            )
                            Text(
                                text = "صفحة ${currentPageIndex + 1} من $totalPages",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            SecondaryButton(
                                text = "التالي",
                                onClick = { if (currentPageIndex < totalPages - 1) currentPageIndex++ },
                                enabled = currentPageIndex < totalPages - 1,
                                icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerTopBar(
    title: String,
    onSaveCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = NeutralSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "إغلاق المعاينة", tint = PrimaryText)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onSaveCopy,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Download, contentDescription = "حفظ نسخة", tint = DeepPetrol)
            }
        }
    }
}

@Composable
private fun ErrorPreviewBox(message: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(24.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.BrokenImage,
            contentDescription = null,
            tint = StatusError,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = SecondaryText
        )
    }
}
