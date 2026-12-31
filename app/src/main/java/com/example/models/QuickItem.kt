package com.example.models

enum class QuickItemType(val label: String) {
    PHOTO("Foto"),
    FILE("Archivo"),
    TASK("Tarea"),
    NOTE("Nota")
}

enum class ActionTag(val label: String, val colorHex: Long) {
    PRINT("Imprimir", 0xFFEF4444L),
    BRING("Llevar", 0xFF06B6D4L),
    SUBMIT("Entregar", 0xFFF59E0BL),
    REVIEW("Repasar", 0xFF94A3B8L)
}

data class QuickItem(
    val id: Long = 0L,
    val subjectId: Long? = null,
    val groupId: Long? = null,
    val type: QuickItemType,
    val title: String,
    val actionTag: ActionTag,
    val localFilePath: String? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val dueDateIso: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
