package com.example.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.LocalFileStorage
import com.example.models.DateTimeHelper
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Subject
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.CategoryGym
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun QuickItemDetailViewer(
    item: QuickItem,
    subject: Subject?,
    todayIso: String,
    fileStorage: LocalFileStorage,
    onDismiss: () -> Unit,
    onToggleCompleted: (QuickItem) -> Unit,
    onEdit: (QuickItem) -> Unit,
    onDelete: (QuickItem) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    photoGalleryItems: List<QuickItem> = emptyList(),
    subjectsById: Map<Long, Subject> = emptyMap()
) {
    val context = LocalContext.current
    var pendingDeleteItem by remember { mutableStateOf<QuickItem?>(null) }

    val hasValidPhoto = item.type == QuickItemType.PHOTO &&
        !item.localFilePath.isNullOrBlank() &&
        File(item.localFilePath).exists()

    if (hasValidPhoto) {
        val gallery = remember(item.id, photoGalleryItems) {
            val validGallery = photoGalleryItems.filter {
                it.type == QuickItemType.PHOTO &&
                    !it.localFilePath.isNullOrBlank() &&
                    File(it.localFilePath).exists()
            }
            if (validGallery.any { it.id == item.id }) {
                validGallery
            } else {
                listOf(item)
            }
        }
        FullScreenPhotoDetailDialog(
            initialItem = item,
            galleryItems = gallery,
            subjectsById = subjectsById,
            fallbackSubject = subject,
            todayIso = todayIso,
            onDismiss = onDismiss,
            onToggleCompleted = onToggleCompleted,
            onShare = { target ->
                shareLocalFile(context, fileStorage, target, onFeedbackMessage)
            },
            onEdit = onEdit,
            onRequestDelete = { target -> pendingDeleteItem = target }
        )
    } else {
        QuickItemDetailSheet(
            item = item,
            subject = subject,
            todayIso = todayIso,
            onDismiss = onDismiss,
            onToggleCompleted = { onToggleCompleted(item) },
            onOpenFile = {
                openLocalFile(context, fileStorage, item, onFeedbackMessage)
            },
            onShareFile = {
                shareLocalFile(context, fileStorage, item, onFeedbackMessage)
            },
            onEdit = { onEdit(item) },
            onRequestDelete = { pendingDeleteItem = item }
        )
    }

    val deleteTarget = pendingDeleteItem
    if (deleteTarget != null) {
        ConfirmDeleteDialog(
            title = "Eliminar apunte",
            message = "¿Seguro que deseas eliminar \"${deleteTarget.title}\"? Si tiene un archivo o foto local, también se borrará del teléfono.",
            onDismiss = { pendingDeleteItem = null },
            onConfirm = {
                pendingDeleteItem = null
                onDelete(deleteTarget)
            }
        )
    }
}

@Composable
private fun FullScreenPhotoDetailDialog(
    initialItem: QuickItem,
    galleryItems: List<QuickItem>,
    subjectsById: Map<Long, Subject>,
    fallbackSubject: Subject?,
    todayIso: String,
    onDismiss: () -> Unit,
    onToggleCompleted: (QuickItem) -> Unit,
    onShare: (QuickItem) -> Unit,
    onEdit: (QuickItem) -> Unit,
    onRequestDelete: (QuickItem) -> Unit
) {
    val safeGallery = galleryItems.ifEmpty { listOf(initialItem) }
    val initialPage = remember(initialItem.id) {
        safeGallery.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, (safeGallery.size - 1).coerceAtLeast(0)),
        pageCount = { safeGallery.size }
    )
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }

    val activeItem = safeGallery.getOrElse(pagerState.currentPage) { initialItem }
    val activeSubject = activeItem.subjectId?.let { subjectsById[it] } ?: fallbackSubject

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Swipeable & Zoomable gallery pager
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("photo_viewer_pager")
            ) { pageIndex ->
                val pageItem = safeGallery[pageIndex]
                ZoomablePhotoPage(
                    item = pageItem,
                    isActivePage = pagerState.currentPage == pageIndex,
                    onZoomChanged = { zoomed ->
                        if (pagerState.currentPage == pageIndex) {
                            isCurrentPageZoomed = zoomed
                        }
                    }
                )
            }

            // Top controls overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(AppBackground.copy(alpha = 0.82f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("photo_viewer_close")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar visor",
                        tint = TextPrimary
                    )
                }

                if (safeGallery.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CardSurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.testTag("photo_viewer_counter")
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${safeGallery.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onShare(activeItem) },
                        modifier = Modifier.testTag("photo_viewer_share")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Compartir foto",
                            tint = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = { onEdit(activeItem) },
                        modifier = Modifier.testTag("photo_viewer_edit")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar apunte",
                            tint = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = { onRequestDelete(activeItem) },
                        modifier = Modifier.testTag("photo_viewer_delete")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar apunte",
                            tint = DangerRed
                        )
                    }
                }
            }

            // Bottom metadata overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(AppBackground.copy(alpha = 0.90f))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeItem.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeSubject != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(activeSubject.colorHex))
                                    )
                                    Text(
                                        text = activeSubject.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            ActionTagPill(tag = activeItem.actionTag)
                            if (!activeItem.dueDateIso.isNullOrBlank()) {
                                Text(
                                    text = DateTimeHelper.formatRelativeDueDate(activeItem.dueDateIso, todayIso),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeItem.isCompleted) CategoryGym.copy(alpha = 0.22f) else CardSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (activeItem.isCompleted) CategoryGym else CardBorder
                        ),
                        modifier = Modifier
                            .clickable { onToggleCompleted(activeItem) }
                            .testTag("photo_viewer_toggle_complete")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = if (activeItem.isCompleted) CategoryGym else TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeItem.isCompleted) "Listo" else "Completar",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (activeItem.isCompleted) CategoryGym else TextPrimary
                            )
                        }
                    }
                }

                if (activeItem.notes.isNotBlank()) {
                    Text(
                        text = activeItem.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Text(
                    text = if (safeGallery.size > 1) {
                        "Desliza para ver más fotos · Pellizca o haz doble toque para acercar"
                    } else {
                        "Pellizca o haz doble toque para acercar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    item: QuickItem,
    isActivePage: Boolean,
    onZoomChanged: (Boolean) -> Unit
) {
    var scale by remember(item.id) { mutableFloatStateOf(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && (scale != 1f || offset != Offset.Zero)) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.05f)
    }

    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1.05f) {
            Offset(
                x = (offset.x + panChange.x).coerceIn(-650f, 650f),
                y = (offset.y + panChange.y).coerceIn(-850f, 850f)
            )
        } else {
            Offset.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.id) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                        }
                    }
                )
            }
            .transformable(
                state = transformableState,
                canPan = { scale > 1.05f }
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = File(item.localFilePath.orEmpty()),
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickItemDetailSheet(
    item: QuickItem,
    subject: Subject?,
    todayIso: String,
    onDismiss: () -> Unit,
    onToggleCompleted: () -> Unit,
    onOpenFile: () -> Unit,
    onShareFile: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasFile = !item.localFilePath.isNullOrBlank() && File(item.localFilePath).exists()
    val isPdf = item.mimeType?.contains("pdf", ignoreCase = true) == true ||
        item.fileName?.endsWith(".pdf", ignoreCase = true) == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppBackground)
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (item.type) {
                            QuickItemType.FILE -> if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description
                            QuickItemType.TASK -> Icons.Outlined.TaskAlt
                            QuickItemType.NOTE -> Icons.Outlined.StickyNote2
                            QuickItemType.PHOTO -> Icons.Outlined.Description
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (item.type == QuickItemType.FILE && isPdf) ActionPrint else TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subject != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(subject.colorHex))
                                )
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar apunte",
                            tint = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar apunte",
                            tint = DangerRed
                        )
                    }
                }
            }

            // Metadata row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ActionTagPill(tag = item.actionTag)
                if (!item.dueDateIso.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = DateTimeHelper.formatRelativeDueDate(item.dueDateIso, todayIso),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (hasFile && !item.fileName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = ActionPrint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = item.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (item.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            HorizontalDivider(color = DividerSubtle, thickness = 1.dp)

            if (hasFile) {
                Button(
                    onClick = onOpenFile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("detail_open_file_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CategoryClass,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Abrir / Imprimir archivo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasFile) {
                    OutlinedButton(
                        onClick = onShareFile,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_share_file_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir")
                    }
                }

                OutlinedButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_toggle_complete_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item.isCompleted) CategoryGym else CardBorder
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (item.isCompleted) CategoryGym else TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (item.isCompleted) "Completado" else "Marcar listo")
                }
            }
        }
    }
}

private fun openLocalFile(
    context: Context,
    fileStorage: LocalFileStorage,
    item: QuickItem,
    onFeedbackMessage: (String) -> Unit
) {
    val path = item.localFilePath
    if (path.isNullOrBlank()) {
        onFeedbackMessage("Este apunte no tiene un archivo adjunto.")
        return
    }
    val uri = fileStorage.getContentUriForFile(path)
    if (uri == null) {
        onFeedbackMessage("No se encontró el archivo local.")
        return
    }
    val mime = item.mimeType ?: "*/*"
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(viewIntent, "Abrir o imprimir con"))
    }.onFailure {
        onFeedbackMessage("No hay una app instalada para abrir este tipo de archivo.")
    }
}

private fun shareLocalFile(
    context: Context,
    fileStorage: LocalFileStorage,
    item: QuickItem,
    onFeedbackMessage: (String) -> Unit
) {
    val path = item.localFilePath
    if (path.isNullOrBlank()) {
        onFeedbackMessage("Este apunte no tiene archivo para compartir.")
        return
    }
    val uri = fileStorage.getContentUriForFile(path)
    if (uri == null) {
        onFeedbackMessage("No se encontró el archivo local.")
        return
    }
    val mime = item.mimeType ?: "*/*"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        clipData = ClipData.newRawUri(item.fileName ?: item.title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Compartir archivo"))
    }.onFailure {
        onFeedbackMessage("No se pudo abrir el menú de compartir.")
    }
}
