package com.example.models

data class Subject(
    val id: Long = 0L,
    val name: String,
    val colorHex: Long,
    val room: String = "",
    val kitItems: List<String> = emptyList(),
    val courseCode: String = "",
    val groupLabel: String = "",
    val professorName: String = "",
    val professorContact: String = "",
    val credits: String = ""
)
