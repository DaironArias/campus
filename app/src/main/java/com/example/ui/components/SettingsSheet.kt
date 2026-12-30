package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BackupSummary
import com.example.data.LocalFileStorage
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.CategoryGym
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    todayIso: String,
    subjectsCount: Int,
    blocksCount: Int,
    quickItemsCount: Int,
    activeRemindersCount: Int,
    fileStorage: LocalFileStorage,
    onLoadStorageBytes: suspend () -> Long,
    onExportBackup: (Uri, (Result<BackupSummary>) -> Unit) -> Unit,
    onImportBackup: (Uri, (Result<BackupSummary>) -> Unit) -> Unit,
    onClearAllData: (onComplete: () -> Unit) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var storageBytes by remember { mutableLongStateOf(0L) }
    var isBusy by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showConfirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(subjectsCount, quickItemsCount) {
        storageBytes = onLoadStorageBytes()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isBusy = true
            onExportBackup(uri) { result ->
                isBusy = false
                result.onSuccess { summary ->
                    onFeedbackMessage(
                        "Respaldo guardado (${summary.subjectsCount} materias, ${summary.blocksCount} bloques, ${summary.quickItemsCount} apuntes)"
                    )
                }.onFailure { err ->
                    onFeedbackMessage(err.message ?: "No se pudo exportar el respaldo")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Ajustes y respaldo local",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "100% offline • Tus datos viven únicamente en este teléfono",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = CategoryClass,
                    trackColor = CardBorder
                )
            }

            // Local storage summary card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderZip,
                                contentDescription = null,
                                tint = CategoryClass,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Almacenamiento de adjuntos",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = fileStorage.formatBytesFriendly(storageBytes),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = CategoryGym,
                            modifier = Modifier.testTag("settings_storage_size")
                        )
                    }

                    HorizontalDivider(color = DividerSubtle, thickness = 1.dp)

                    Text(
                        text = "$subjectsCount materias • $blocksCount bloques • $quickItemsCount apuntes • $activeRemindersCount alertas activas",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Backup & Restore section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Respaldo JSON",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )

                SettingsActionRow(
                    icon = Icons.Outlined.Upload,
                    iconTint = CategoryClass,
                    title = "Exportar respaldo (.json)",
                    subtitle = "Guarda materias, horario, apuntes y recordatorios",
                    enabled = !isBusy,
                    testTag = "settings_export_button",
                    onClick = {
                        exportLauncher.launch("campus_respaldo_$todayIso.json")
                    }
                )

                SettingsActionRow(
                    icon = Icons.Outlined.Download,
                    iconTint = CategoryGym,
                    title = "Importar respaldo (.json)",
                    subtitle = "Restaura tus datos locales y reprograma tus alertas",
                    enabled = !isBusy,
                    testTag = "settings_import_button",
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                )

                Text(
                    text = "El respaldo exporta la estructura y metadatos en JSON ligero; las fotos o PDFs físicos no se incrustan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            HorizontalDivider(color = DividerSubtle, thickness = 1.dp)

            // Fresh start section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Nuevo semestre",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )

                SettingsActionRow(
                    icon = Icons.Outlined.DeleteSweep,
                    iconTint = DangerRed,
                    title = "Empezar en blanco",
                    subtitle = "Elimina datos de ejemplo, adjuntos y alarmas activas",
                    borderColor = DangerRed.copy(alpha = 0.35f),
                    titleColor = DangerRed,
                    enabled = !isBusy,
                    testTag = "settings_reset_button",
                    onClick = { showConfirmReset = true }
                )
            }
        }
    }

    val uriToImport = pendingImportUri
    if (uriToImport != null) {
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = CardSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "¿Importar respaldo?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Esto reemplazará tus materias, horario, apuntes y recordatorios actuales por los del archivo seleccionado y reprogramará las alarmas activas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportUri = null
                        isBusy = true
                        onImportBackup(uriToImport) { result ->
                            isBusy = false
                            result.onSuccess { summary ->
                                onFeedbackMessage(
                                    "Respaldo restaurado (${summary.subjectsCount} materias, ${summary.blocksCount} bloques)"
                                )
                                onDismiss()
                            }.onFailure { err ->
                                onFeedbackMessage(err.message ?: "Archivo JSON inválido")
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_import_button")
                ) {
                    Text(
                        text = "Restaurar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = CategoryClass
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingImportUri = null },
                    modifier = Modifier.testTag("cancel_import_button")
                ) {
                    Text(
                        text = "Cancelar",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
            }
        )
    }

    if (showConfirmReset) {
        ConfirmDeleteDialog(
            title = "¿Empezar en blanco?",
            message = "Se eliminarán todas tus materias, bloques de horario, apuntes, archivos adjuntos locales y recordatorios activos para iniciar tu semestre desde cero.",
            confirmLabel = "Empezar en blanco",
            onDismiss = { showConfirmReset = false },
            onConfirm = {
                showConfirmReset = false
                isBusy = true
                onClearAllData {
                    isBusy = false
                    onFeedbackMessage("Campus reiniciado en blanco")
                    onDismiss()
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    testTag: String,
    borderColor: Color = CardBorder,
    titleColor: Color = TextPrimary,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppBackground,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) titleColor else TextMuted
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
