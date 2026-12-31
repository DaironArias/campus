package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.models.ActionTag
import com.example.models.ScheduleBlock
import com.example.models.ScheduleCategory
import com.example.models.Subject
import com.example.ui.theme.ActionBring
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddBackpackItemDialog(
    todayBlocks: List<ScheduleBlock>,
    subjectsById: Map<Long, Subject>,
    onDismiss: () -> Unit,
    onAdd: (
        label: String,
        linkedBlockId: Long?,
        linkedSubjectName: String?,
        actionTag: ActionTag
    ) -> Unit
) {
    val todayClassBlocks = remember(todayBlocks) {
        todayBlocks.filter { it.category == ScheduleCategory.CLASS }
    }

    var label by remember { mutableStateOf("") }
    var selectedBlockId by remember { mutableStateOf<Long?>(null) }
    var selectedTag by remember { mutableStateOf(ActionTag.BRING) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Añadir a Mochila de hoy",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Solo aplica para hoy y no modifica el kit fijo de tus materias.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        validationError = null
                    },
                    label = { Text("Elemento puntual") },
                    placeholder = { Text("Ej. Cargador portátil, Fotocopias taller") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backpack_extra_label_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Scope selector: General or linked to one of today's classes
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "¿Para qué clase?",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackpackScopeChip(
                            label = "Solo hoy (General)",
                            dotColor = TextMuted,
                            selected = selectedBlockId == null,
                            onClick = { selectedBlockId = null },
                            testTag = "backpack_scope_general"
                        )
                        todayClassBlocks.forEach { block ->
                            val subject = block.subjectId?.let { subjectsById[it] }
                            val dotColor = Color(subject?.colorHex ?: block.category.colorHex)
                            BackpackScopeChip(
                                label = block.title,
                                dotColor = dotColor,
                                selected = selectedBlockId == block.id,
                                onClick = { selectedBlockId = block.id },
                                testTag = "backpack_scope_block_${block.id}"
                            )
                        }
                    }
                }

                // Tag selector: Solo hoy (BRING) vs Imprimir (PRINT)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Etiqueta",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackpackTagChoiceChip(
                            label = "Solo hoy",
                            accent = ActionBring,
                            selected = selectedTag == ActionTag.BRING,
                            onClick = { selectedTag = ActionTag.BRING },
                            testTag = "backpack_tag_only_today"
                        )
                        BackpackTagChoiceChip(
                            label = "Imprimir",
                            accent = ActionPrint,
                            selected = selectedTag == ActionTag.PRINT,
                            onClick = { selectedTag = ActionTag.PRINT },
                            testTag = "backpack_tag_print"
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = label.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "Escribe qué necesitas llevar hoy."
                        return@Button
                    }
                    val chosenBlock = selectedBlockId?.let { id ->
                        todayClassBlocks.firstOrNull { it.id == id }
                    }
                    val linkedName = chosenBlock?.let { blk ->
                        blk.subjectId?.let { subjectsById[it]?.name } ?: blk.title
                    }
                    onAdd(trimmed, chosenBlock?.id, linkedName, selectedTag)
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CategoryClass,
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("backpack_extra_save_button")
            ) {
                Text("Añadir")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                modifier = Modifier.height(44.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun BackpackScopeChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CardSurfaceElevated else AppBackground,
        border = BorderStroke(1.dp, if (selected) dotColor else CardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BackpackTagChoiceChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else AppBackground,
        border = BorderStroke(1.dp, if (selected) accent else CardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) accent else TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
