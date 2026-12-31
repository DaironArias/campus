package com.example.models

data class NoteGroup(
    val id: Long = 0L,
    val title: String,
    val subjectId: Long? = null,
    val sessionDateIso: String = DateTimeHelper.todayIso(),
    val createdAtMillis: Long = System.currentTimeMillis()
)
