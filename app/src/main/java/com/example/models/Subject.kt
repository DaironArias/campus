package com.example.models

data class Subject(
    val id: Long = 0L,
    val name: String,
    val colorHex: Long,
    val room: String = "",
    val kitItems: List<String> = emptyList()
)
