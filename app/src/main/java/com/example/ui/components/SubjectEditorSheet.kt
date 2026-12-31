package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.models.Subject
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SubjectPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val QuickKitSuggestions = listOf(
    "Bata",
    "Guantes",
    "Guía",
    "Calculadora",
    "Libro",
    "Portátil",
    "Cargador",
    "Cuaderno",
    "Regla"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectEditorSheet(
    initialSubject: Subject?,
    onDismiss: () -> Unit,
    onSave: (Subject) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialSubject != null

    var name by remember(initialSubject) { mutableStateOf(initialSubject?.name.orEmpty()) }
    var courseCode by remember(initialSubject) { mutableStateOf(initialSubject?.courseCode.orEmpty()) }
    var groupLabel by remember(initialSubject) { mutableStateOf(initialSubject?.groupLabel.orEmpty()) }
    var professorName by remember(initialSubject) { mutableStateOf(initialSubject?.professorName.orEmpty()) }
    var professorContact by remember(initialSubject) { mutableStateOf(initialSubject?.professorContact.orEmpty()) }
    var credits by remember(initialSubject) { mutableStateOf(initialSubject?.credits.orEmpty()) }
    var room by remember(initialSubject) { mutableStateOf(initialSubject?.room.orEmpty()) }
    var selectedColor by remember(initialSubject) {
        mutableLongStateOf(initialSubject?.colorHex ?: SubjectPalette.first())
    }
    val kitItems = remember(initialSubject) {
        mutableStateListOf<String>().apply {
            addAll(initialSubject?.kitItems.orEmpty())
        }
    }
    var customKitInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun addKitItem(raw: String) {
        val clean = raw.trim()
        if (clean.isNotEmpty() && kitItems.none { it.equals(clean, ignoreCase = true) }) {
            kitItems.add(clean)
        }
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditing) "Editar materia" else "Nueva materia",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (initialSubject != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_subject_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar materia",
                            tint = DangerRed
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Nombre de la materia") },
                placeholder = { Text("Ej. Lab. Química, Cálculo II") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_name_input"),
                colors = darkTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = room,
                onValueChange = { room = it },
                label = { Text("Salón habitual (opcional)") },
                placeholder = { Text("Ej. Salón B-204") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_room_input"),
                colors = darkTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text("Código / Número") },
                    placeholder = { Text("Ej. MAT-201") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subject_code_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = groupLabel,
                    onValueChange = { groupLabel = it },
                    label = { Text("Grupo") },
                    placeholder = { Text("Ej. G-02") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subject_group_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = professorName,
                    onValueChange = { professorName = it },
                    label = { Text("Profesor (opcional)") },
                    placeholder = { Text("Ej. Dra. M. Torres") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.6f)
                        .testTag("subject_professor_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = credits,
                    onValueChange = { credits = it },
                    label = { Text("Créditos") },
                    placeholder = { Text("Ej. 4") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("subject_credits_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = professorContact,
                onValueChange = { professorContact = it },
                label = { Text("Contacto del profesor (opcional)") },
                placeholder = { Text("Ej. mtorres@uni.edu o correo / oficina") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_contact_input"),
                colors = darkTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )

            // Color selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color identificador",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectPalette.forEach { colorLong ->
                        val isSelected = selectedColor == colorLong
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColor = colorLong }
                                .testTag("subject_color_${colorLong.toString(16)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorLong))
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = if (isSelected) TextPrimary else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Color seleccionado",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pre-class kit editor
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Kit pre-clase (aparece en Mochila de hoy)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )

                // Current kit items
                if (kitItems.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        kitItems.forEach { item ->
                            val accent = Color(selectedColor)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { kitItems.remove(item) }
                                    .testTag("subject_kit_active_$item")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Quitar $item",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom kit input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customKitInput,
                        onValueChange = { customKitInput = it },
                        placeholder = { Text("Agregar elemento (ej. Gafas)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                addKitItem(customKitInput)
                                customKitInput = ""
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_kit_input"),
                        colors = darkTextFieldColors(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    IconButton(
                        onClick = {
                            addKitItem(customKitInput)
                            customKitInput = ""
                        },
                        modifier = Modifier.testTag("subject_kit_add_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CategoryClass.copy(alpha = 0.2f))
                                .border(1.dp, CategoryClass.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Agregar al kit",
                                tint = CategoryClass,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Quick suggestion chips
                Text(
                    text = "Chips rápidos",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickKitSuggestions.forEach { suggestion ->
                        val alreadyAdded = kitItems.any { it.equals(suggestion, ignoreCase = true) }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (alreadyAdded) Color(selectedColor).copy(alpha = 0.12f) else AppBackground,
                            border = BorderStroke(
                                1.dp,
                                if (alreadyAdded) Color(selectedColor).copy(alpha = 0.45f) else CardBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    if (alreadyAdded) {
                                        kitItems.removeAll { it.equals(suggestion, ignoreCase = true) }
                                    } else {
                                        kitItems.add(suggestion)
                                    }
                                }
                                .testTag("subject_kit_chip_$suggestion")
                        ) {
                            Text(
                                text = if (alreadyAdded) "✓ $suggestion" else "+ $suggestion",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (alreadyAdded) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Text("Cancelar")
                }

                Button(
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            validationError = "Escribe el nombre de la materia."
                            return@Button
                        }
                        onSave(
                            Subject(
                                id = initialSubject?.id ?: 0L,
                                name = trimmed,
                                colorHex = selectedColor,
                                room = room.trim(),
                                kitItems = kitItems.toList(),
                                courseCode = courseCode.trim(),
                                groupLabel = groupLabel.trim(),
                                professorName = professorName.trim(),
                                professorContact = professorContact.trim(),
                                credits = credits.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_subject_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CategoryClass,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(if (isEditing) "Guardar" else "Crear materia")
                }
            }
        }
    }

    if (showDeleteConfirm && initialSubject != null) {
        ConfirmDeleteDialog(
            title = "Eliminar materia",
            message = "¿Seguro que deseas eliminar \"${initialSubject.name}\"? Los bloques y apuntes vinculados se conservarán sin materia asignada.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDelete(initialSubject.id)
            }
        )
    }
}
