package com.example.data

import com.example.models.ScheduleCategory

object SeedData {
    fun buildInitialSubjects(): List<SubjectEntity> = listOf(
        SubjectEntity(
            name = "Lab. Química",
            colorHex = 0xFF6366F1L,
            room = "Salón B-204",
            kitItems = listOf("Bata", "Guantes", "Guía de laboratorio")
        ),
        SubjectEntity(
            name = "Cálculo II",
            colorHex = 0xFF3B82F6L,
            room = "Salón A-102",
            kitItems = listOf("Libro de Cálculo", "Calculadora")
        ),
        SubjectEntity(
            name = "Física Mecánica",
            colorHex = 0xFF8B5CF6L,
            room = "Salón C-305",
            kitItems = listOf("Formulario", "Regla")
        ),
        SubjectEntity(
            name = "Programación II",
            colorHex = 0xFF06B6D4L,
            room = "Lab. Sistemas 2",
            kitItems = listOf("Portátil", "Cargador")
        )
    )

    fun buildInitialBlocks(
        labQuimicaId: Long,
        calculoId: Long,
        fisicaId: Long,
        progId: Long
    ): List<ScheduleBlockEntity> = listOf(
        // Lunes (1)
        ScheduleBlockEntity(
            title = "Cálculo II",
            category = ScheduleCategory.CLASS,
            subjectId = calculoId,
            isRecurring = true,
            dayOfWeek = 1,
            specificDateIso = null,
            startMinutes = 8 * 60,
            endMinutes = 10 * 60,
            location = "Salón A-102"
        ),
        ScheduleBlockEntity(
            title = "Física Mecánica",
            category = ScheduleCategory.CLASS,
            subjectId = fisicaId,
            isRecurring = true,
            dayOfWeek = 1,
            specificDateIso = null,
            startMinutes = 10 * 60 + 30,
            endMinutes = 12 * 60,
            location = "Salón C-305"
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 1,
            specificDateIso = null,
            startMinutes = 12 * 60 + 30,
            endMinutes = 13 * 60 + 30,
            location = "Cafetería Central"
        ),
        ScheduleBlockEntity(
            title = "Lab. Química",
            category = ScheduleCategory.CLASS,
            subjectId = labQuimicaId,
            isRecurring = true,
            dayOfWeek = 1,
            specificDateIso = null,
            startMinutes = 15 * 60,
            endMinutes = 17 * 60,
            location = "Salón B-204"
        ),
        ScheduleBlockEntity(
            title = "Gym",
            category = ScheduleCategory.GYM,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 1,
            specificDateIso = null,
            startMinutes = 17 * 60 + 30,
            endMinutes = 19 * 60,
            location = "Gimnasio Campus"
        ),

        // Martes (2)
        ScheduleBlockEntity(
            title = "Programación II",
            category = ScheduleCategory.CLASS,
            subjectId = progId,
            isRecurring = true,
            dayOfWeek = 2,
            specificDateIso = null,
            startMinutes = 8 * 60,
            endMinutes = 10 * 60,
            location = "Lab. Sistemas 2"
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 2,
            specificDateIso = null,
            startMinutes = 12 * 60 + 30,
            endMinutes = 13 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Estudio: Taller Cálculo",
            category = ScheduleCategory.STUDY,
            subjectId = calculoId,
            isRecurring = true,
            dayOfWeek = 2,
            specificDateIso = null,
            startMinutes = 14 * 60 + 30,
            endMinutes = 16 * 60 + 30,
            location = "Biblioteca Piso 3"
        ),
        ScheduleBlockEntity(
            title = "Trámites y descanso",
            category = ScheduleCategory.PERSONAL,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 2,
            specificDateIso = null,
            startMinutes = 18 * 60,
            endMinutes = 19 * 60 + 30,
            location = ""
        ),

        // Miércoles (3)
        ScheduleBlockEntity(
            title = "Lab. Química",
            category = ScheduleCategory.CLASS,
            subjectId = labQuimicaId,
            isRecurring = true,
            dayOfWeek = 3,
            specificDateIso = null,
            startMinutes = 8 * 60,
            endMinutes = 10 * 60,
            location = "Salón B-204"
        ),
        ScheduleBlockEntity(
            title = "Cálculo II",
            category = ScheduleCategory.CLASS,
            subjectId = calculoId,
            isRecurring = true,
            dayOfWeek = 3,
            specificDateIso = null,
            startMinutes = 10 * 60 + 30,
            endMinutes = 12 * 60,
            location = "Salón A-102"
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 3,
            specificDateIso = null,
            startMinutes = 12 * 60 + 30,
            endMinutes = 13 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Estudio: Parcial",
            category = ScheduleCategory.STUDY,
            subjectId = calculoId,
            isRecurring = true,
            dayOfWeek = 3,
            specificDateIso = null,
            startMinutes = 15 * 60,
            endMinutes = 16 * 60 + 30,
            location = "Sala de estudio"
        ),
        ScheduleBlockEntity(
            title = "Gym",
            category = ScheduleCategory.GYM,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 3,
            specificDateIso = null,
            startMinutes = 17 * 60 + 30,
            endMinutes = 19 * 60,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Juego",
            category = ScheduleCategory.GAME,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 3,
            specificDateIso = null,
            startMinutes = 20 * 60,
            endMinutes = 21 * 60 + 30,
            location = ""
        ),

        // Jueves (4)
        ScheduleBlockEntity(
            title = "Programación II",
            category = ScheduleCategory.CLASS,
            subjectId = progId,
            isRecurring = true,
            dayOfWeek = 4,
            specificDateIso = null,
            startMinutes = 8 * 60,
            endMinutes = 10 * 60,
            location = "Lab. Sistemas 2"
        ),
        ScheduleBlockEntity(
            title = "Física Mecánica",
            category = ScheduleCategory.CLASS,
            subjectId = fisicaId,
            isRecurring = true,
            dayOfWeek = 4,
            specificDateIso = null,
            startMinutes = 10 * 60 + 30,
            endMinutes = 12 * 60,
            location = "Salón C-305"
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 4,
            specificDateIso = null,
            startMinutes = 12 * 60 + 30,
            endMinutes = 13 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Estudio: Laboratorio",
            category = ScheduleCategory.STUDY,
            subjectId = labQuimicaId,
            isRecurring = true,
            dayOfWeek = 4,
            specificDateIso = null,
            startMinutes = 15 * 60,
            endMinutes = 16 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Gym",
            category = ScheduleCategory.GYM,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 4,
            specificDateIso = null,
            startMinutes = 17 * 60 + 30,
            endMinutes = 19 * 60,
            location = ""
        ),

        // Viernes (5)
        ScheduleBlockEntity(
            title = "Cálculo II",
            category = ScheduleCategory.CLASS,
            subjectId = calculoId,
            isRecurring = true,
            dayOfWeek = 5,
            specificDateIso = null,
            startMinutes = 8 * 60,
            endMinutes = 10 * 60,
            location = "Salón A-102"
        ),
        ScheduleBlockEntity(
            title = "Lab. Química",
            category = ScheduleCategory.CLASS,
            subjectId = labQuimicaId,
            isRecurring = true,
            dayOfWeek = 5,
            specificDateIso = null,
            startMinutes = 10 * 60 + 30,
            endMinutes = 12 * 60,
            location = "Salón B-204"
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 5,
            specificDateIso = null,
            startMinutes = 12 * 60 + 30,
            endMinutes = 13 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Estudio: Repaso semanal",
            category = ScheduleCategory.STUDY,
            subjectId = fisicaId,
            isRecurring = true,
            dayOfWeek = 5,
            specificDateIso = null,
            startMinutes = 15 * 60,
            endMinutes = 16 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Juego",
            category = ScheduleCategory.GAME,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 5,
            specificDateIso = null,
            startMinutes = 20 * 60,
            endMinutes = 22 * 60,
            location = ""
        ),

        // Sábado (6)
        ScheduleBlockEntity(
            title = "Estudio: Parcial",
            category = ScheduleCategory.STUDY,
            subjectId = calculoId,
            isRecurring = true,
            dayOfWeek = 6,
            specificDateIso = null,
            startMinutes = 9 * 60,
            endMinutes = 11 * 60,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 6,
            specificDateIso = null,
            startMinutes = 12 * 60 + 30,
            endMinutes = 13 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Gym",
            category = ScheduleCategory.GYM,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 6,
            specificDateIso = null,
            startMinutes = 16 * 60,
            endMinutes = 17 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Juego",
            category = ScheduleCategory.GAME,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 6,
            specificDateIso = null,
            startMinutes = 20 * 60,
            endMinutes = 21 * 60 + 30,
            location = ""
        ),

        // Domingo (7)
        ScheduleBlockEntity(
            title = "Organizar semana",
            category = ScheduleCategory.PERSONAL,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 7,
            specificDateIso = null,
            startMinutes = 10 * 60,
            endMinutes = 11 * 60 + 30,
            location = ""
        ),
        ScheduleBlockEntity(
            title = "Almuerzo",
            category = ScheduleCategory.LUNCH,
            subjectId = null,
            isRecurring = true,
            dayOfWeek = 7,
            specificDateIso = null,
            startMinutes = 13 * 60,
            endMinutes = 14 * 60,
            location = ""
        )
    )
}
