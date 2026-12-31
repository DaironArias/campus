package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.models.ActionTag
import com.example.models.CustomBackpackItem
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.ReminderChannel
import com.example.models.ReminderTimeHelper
import com.example.models.ScheduleBlock
import com.example.models.ScheduleCategory
import com.example.models.Subject
import com.example.notifications.LocalReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UniRepository(
    context: Context,
    private val database: UniDatabase,
    private val fileStorage: LocalFileStorage,
    private val reminderScheduler: LocalReminderScheduler
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "uniflow_local_prefs",
        Context.MODE_PRIVATE
    )

    private val subjectDao = database.subjectDao()
    private val blockDao = database.scheduleBlockDao()
    private val quickItemDao = database.quickItemDao()
    private val reminderDao = database.reminderDao()
    private val dailyKitCheckDao = database.dailyKitCheckDao()
    private val customBackpackItemDao = database.customBackpackItemDao()
    private val noteGroupDao = database.noteGroupDao()

    val subjects: Flow<List<Subject>> = subjectDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val scheduleBlocks: Flow<List<ScheduleBlock>> = blockDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val quickItems: Flow<List<QuickItem>> = quickItemDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val noteGroups: Flow<List<NoteGroup>> = noteGroupDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val reminders: Flow<List<Reminder>> = reminderDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    fun observeKitChecks(dateIso: String = DateTimeHelper.todayIso()): Flow<Map<String, Boolean>> {
        return dailyKitCheckDao.observeForDate(dateIso).map { rows ->
            rows.associate { it.checkKey to it.isChecked }
        }
    }

    fun observeCustomBackpackItems(dateIso: String = DateTimeHelper.todayIso()): Flow<List<CustomBackpackItem>> {
        return customBackpackItemDao.observeForDate(dateIso).map { rows ->
            rows.map { it.toModel() }
        }
    }

    suspend fun addCustomBackpackItem(item: CustomBackpackItem): Long {
        return customBackpackItemDao.insert(item.toEntity())
    }

    suspend fun setCustomBackpackItemChecked(id: Long, isChecked: Boolean) {
        customBackpackItemDao.setChecked(id, isChecked)
    }

    suspend fun deleteCustomBackpackItem(id: Long) {
        customBackpackItemDao.deleteById(id)
    }

    suspend fun ensureSeededOnce() {
        val alreadySeeded = prefs.getBoolean(KEY_SEEDED_V1, false)
        if (alreadySeeded) return

        if (subjectDao.count() == 0 && blockDao.count() == 0) {
            val initialSubjects = SeedData.buildInitialSubjects()
            val insertedIds = initialSubjects.map { subjectDao.insert(it) }
            if (insertedIds.size >= 4) {
                val initialBlocks = SeedData.buildInitialBlocks(
                    labQuimicaId = insertedIds[0],
                    calculoId = insertedIds[1],
                    fisicaId = insertedIds[2],
                    progId = insertedIds[3]
                )
                blockDao.insertAll(initialBlocks)
            }
        }
        prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
    }

    suspend fun saveSubject(subject: Subject): Long {
        val savedId = if (subject.id == 0L) {
            subjectDao.insert(subject.toEntity())
        } else {
            subjectDao.update(subject.toEntity())
            subject.id
        }

        // Keep active pre-class reminders in sync with updated subject kit items
        val linkedBlocks = blockDao.getBySubjectId(savedId)
            .filter { it.category == ScheduleCategory.CLASS }
        if (linkedBlocks.isNotEmpty()) {
            val blockMap = linkedBlocks.associateBy { it.id }
            val linkedReminders = reminderDao.getByBlockIds(linkedBlocks.map { it.id })
            linkedReminders.forEach { entity ->
                val block = entity.linkedBlockId?.let { blockMap[it] } ?: return@forEach
                val newBody = buildBlockReminderBody(block.toModel(), subject)
                val newChannel = if (subject.kitItems.isNotEmpty()) {
                    ReminderChannel.URGENT_PREP
                } else {
                    entity.channel
                }
                val updated = entity.copy(body = newBody, channel = newChannel)
                reminderDao.update(updated)
                if (updated.isEnabled && updated.triggerAtMillis > System.currentTimeMillis()) {
                    reminderScheduler.schedule(updated.toModel())
                }
            }
        }
        return savedId
    }

    suspend fun deleteSubject(id: Long) {
        // Before deleting subject, strip kit text from reminders linked to its blocks
        // and downgrade channel to SCHEDULE_BLOCK, rescheduling active future alarms.
        val linkedBlocks = blockDao.getBySubjectId(id)
        if (linkedBlocks.isNotEmpty()) {
            val blockMap = linkedBlocks.associateBy { it.id }
            val linkedReminders = reminderDao.getByBlockIds(linkedBlocks.map { it.id })
            val now = System.currentTimeMillis()
            linkedReminders.forEach { entity ->
                val block = entity.linkedBlockId?.let { blockMap[it] } ?: return@forEach
                val strippedBody = buildBlockReminderBody(block.toModel(), subject = null)
                val updated = entity.copy(
                    body = strippedBody,
                    channel = ReminderChannel.SCHEDULE_BLOCK
                )
                reminderDao.update(updated)
                if (updated.isEnabled && updated.triggerAtMillis > now) {
                    reminderScheduler.schedule(updated.toModel())
                }
            }
        }
        subjectDao.deleteById(id)
    }

    suspend fun clearAllData() {
        reminderDao.getAllOnce().forEach { reminder ->
            reminderScheduler.cancel(reminder.nativeNotificationId)
        }
        fileStorage.deleteAllAttachments()
        database.withTransaction {
            reminderDao.deleteAll()
            customBackpackItemDao.deleteAll()
            dailyKitCheckDao.deleteAll()
            quickItemDao.deleteAll()
            noteGroupDao.deleteAll()
            blockDao.deleteAll()
            subjectDao.deleteAll()
        }
        prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
    }

    suspend fun getAttachmentsStorageBytes(): Long {
        return fileStorage.getAttachmentsStorageBytes()
    }

    suspend fun saveScheduleBlock(block: ScheduleBlock): Long {
        return if (block.id == 0L) {
            blockDao.insert(block.toEntity())
        } else {
            blockDao.update(block.toEntity())
            block.id
        }
    }

    suspend fun saveScheduleBlockWithReminder(
        block: ScheduleBlock,
        subject: Subject?,
        reminderEnabled: Boolean,
        reminderTriggerAtMillis: Long?,
        reminderDayOfWeek: Int?,
        reminderMinutesOfDay: Int?
    ): Long {
        val savedBlockId = saveScheduleBlock(block)
        val existingReminders = reminderDao.getByBlockId(savedBlockId)

        if (!reminderEnabled || reminderTriggerAtMillis == null) {
            existingReminders.forEach { reminderScheduler.cancel(it.nativeNotificationId) }
            reminderDao.deleteByBlockId(savedBlockId)
            return savedBlockId
        }

        val reuse = existingReminders.firstOrNull()
        // Cancel any extra duplicate reminders if present
        existingReminders.drop(1).forEach {
            reminderScheduler.cancel(it.nativeNotificationId)
            reminderDao.deleteById(it.id)
        }

        val isUrgentClassWithKit = block.category == ScheduleCategory.CLASS &&
            !subject?.kitItems.isNullOrEmpty()
        val channel = if (isUrgentClassWithKit) {
            ReminderChannel.URGENT_PREP
        } else {
            ReminderChannel.SCHEDULE_BLOCK
        }
        val title = if (block.category == ScheduleCategory.CLASS) {
            "Clase: ${block.title}"
        } else {
            block.title
        }
        val body = buildBlockReminderBody(block, subject)

        val reminder = Reminder(
            id = reuse?.id ?: 0L,
            title = title,
            body = body,
            channel = channel,
            triggerAtMillis = reminderTriggerAtMillis,
            linkedBlockId = savedBlockId,
            linkedQuickItemId = null,
            nativeNotificationId = reuse?.nativeNotificationId
                ?: ReminderTimeHelper.generateNotificationId(),
            isEnabled = true,
            isRecurringWeekly = block.isRecurring,
            dayOfWeek = if (block.isRecurring) reminderDayOfWeek else null,
            minutesOfDay = if (block.isRecurring) reminderMinutesOfDay else null
        )
        saveReminder(reminder)
        return savedBlockId
    }

    suspend fun deleteScheduleBlock(id: Long) {
        // Cancel all AlarmManager pending intents BEFORE deleting the block (prevents CASCADE ghost alarms)
        reminderDao.getByBlockId(id).forEach {
            reminderScheduler.cancel(it.nativeNotificationId)
        }
        blockDao.deleteById(id)
    }

    suspend fun setKitItemChecked(checkKey: String, dateIso: String, isChecked: Boolean) {
        dailyKitCheckDao.upsert(
            DailyKitCheckEntity(
                checkKey = checkKey,
                dateIso = dateIso,
                isChecked = isChecked
            )
        )
    }

    suspend fun saveQuickItem(item: QuickItem): Long {
        if (item.id != 0L) {
            val existing = quickItemDao.getById(item.id)
            if (existing != null &&
                !existing.localFilePath.isNullOrBlank() &&
                existing.localFilePath != item.localFilePath
            ) {
                fileStorage.deleteFileAtPath(existing.localFilePath)
            }
            quickItemDao.update(item.toEntity())
            return item.id
        }
        return quickItemDao.insert(item.toEntity())
    }

    suspend fun saveQuickItemWithReminder(
        item: QuickItem,
        subjectName: String?,
        reminderEnabled: Boolean,
        reminderTriggerAtMillis: Long?
    ): Long {
        val savedItemId = saveQuickItem(item)
        val existingReminders = reminderDao.getByQuickItemId(savedItemId)

        if (!reminderEnabled || reminderTriggerAtMillis == null || item.isCompleted) {
            existingReminders.forEach { reminderScheduler.cancel(it.nativeNotificationId) }
            reminderDao.deleteByQuickItemId(savedItemId)
            return savedItemId
        }

        val reuse = existingReminders.firstOrNull()
        existingReminders.drop(1).forEach {
            reminderScheduler.cancel(it.nativeNotificationId)
            reminderDao.deleteById(it.id)
        }

        val title = "${item.actionTag.label}: ${item.title}"
        val body = buildString {
            if (!subjectName.isNullOrBlank()) {
                append(subjectName)
            }
            if (item.notes.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(item.notes)
            }
            if (isEmpty()) {
                append("Toca para ver tu apunte en Campus")
            }
        }

        val reminder = Reminder(
            id = reuse?.id ?: 0L,
            title = title,
            body = body,
            channel = ReminderChannel.URGENT_PREP,
            triggerAtMillis = reminderTriggerAtMillis,
            linkedBlockId = null,
            linkedQuickItemId = savedItemId,
            nativeNotificationId = reuse?.nativeNotificationId
                ?: ReminderTimeHelper.generateNotificationId(),
            isEnabled = true,
            isRecurringWeekly = false,
            dayOfWeek = null,
            minutesOfDay = null
        )
        saveReminder(reminder)
        return savedItemId
    }

    suspend fun setQuickItemCompleted(id: Long, isCompleted: Boolean) {
        quickItemDao.setCompleted(id, isCompleted)
        val linked = reminderDao.getByQuickItemId(id)
        if (isCompleted) {
            linked.forEach { entity ->
                reminderScheduler.cancel(entity.nativeNotificationId)
                reminderDao.setEnabled(entity.id, false)
            }
        } else {
            val now = System.currentTimeMillis()
            linked.forEach { entity ->
                if (entity.triggerAtMillis > now) {
                    reminderDao.setEnabled(entity.id, true)
                    reminderScheduler.schedule(entity.toModel().copy(isEnabled = true))
                }
            }
        }
    }

    suspend fun deleteQuickItem(id: Long) {
        // Cancel linked alarms BEFORE deleting row (prevents CASCADE ghost alarms)
        reminderDao.getByQuickItemId(id).forEach {
            reminderScheduler.cancel(it.nativeNotificationId)
        }
        val existing = quickItemDao.getById(id)
        if (existing != null) {
            fileStorage.deleteFileAtPath(existing.localFilePath)
        }
        quickItemDao.deleteById(id)
    }

    suspend fun deleteFiles(paths: List<String>) {
        paths.forEach { fileStorage.deleteFileAtPath(it) }
    }

    suspend fun saveNoteGroup(group: NoteGroup): Long {
        return if (group.id == 0L) {
            noteGroupDao.insert(group.toEntity())
        } else {
            noteGroupDao.update(group.toEntity())
            group.id
        }
    }

    suspend fun deleteNoteGroup(groupId: Long, deleteItems: Boolean) {
        if (deleteItems) {
            val groupItems = quickItemDao.getByGroupId(groupId)
            val itemIds = groupItems.map { it.id }
            val alarmIds = if (itemIds.isNotEmpty()) {
                reminderDao.getByQuickItemIds(itemIds).map { it.nativeNotificationId }
            } else {
                emptyList()
            }
            val filePaths = groupItems.mapNotNull { it.localFilePath }

            database.withTransaction {
                quickItemDao.deleteByGroupId(groupId)
                noteGroupDao.deleteById(groupId)
            }

            alarmIds.forEach { reminderScheduler.cancel(it) }
            filePaths.forEach { fileStorage.deleteFileAtPath(it) }
        } else {
            database.withTransaction {
                quickItemDao.clearGroupId(groupId)
                noteGroupDao.deleteById(groupId)
            }
        }
    }

    suspend fun saveBatchPhotosToGroup(
        groupId: Long?,
        subjectId: Long?,
        actionTag: ActionTag,
        storedFiles: List<StoredFileResult>
    ): Int {
        if (storedFiles.isEmpty()) return 0
        val existingCount = if (groupId != null) {
            quickItemDao.getByGroupId(groupId).count { it.type == QuickItemType.PHOTO }
        } else {
            0
        }
        val baseTime = System.currentTimeMillis()
        val entities = storedFiles.mapIndexed { index, stored ->
            QuickItemEntity(
                id = 0L,
                subjectId = subjectId,
                groupId = groupId,
                type = QuickItemType.PHOTO,
                title = "Foto ${existingCount + index + 1}",
                actionTag = actionTag,
                localFilePath = stored.localFilePath,
                fileName = stored.fileName,
                mimeType = stored.mimeType,
                notes = "",
                isCompleted = false,
                dueDateIso = null,
                createdAtMillis = baseTime + index
            )
        }
        database.withTransaction {
            quickItemDao.insertAll(entities)
        }
        return entities.size
    }

    suspend fun saveReminder(reminder: Reminder): Long {
        val savedId = if (reminder.id == 0L) {
            reminderDao.insert(reminder.toEntity())
        } else {
            reminderDao.update(reminder.toEntity())
            reminder.id
        }
        val persisted = reminder.copy(id = savedId)
        if (persisted.isEnabled && persisted.triggerAtMillis > System.currentTimeMillis()) {
            reminderScheduler.schedule(persisted)
        } else {
            reminderScheduler.cancel(persisted.nativeNotificationId)
        }
        return savedId
    }

    suspend fun toggleReminderEnabled(reminder: Reminder) {
        val nextEnabled = !reminder.isEnabled
        if (!nextEnabled) {
            reminderScheduler.cancel(reminder.nativeNotificationId)
            reminderDao.setEnabled(reminder.id, false)
        } else {
            val now = System.currentTimeMillis()
            val adjustedTrigger = when {
                reminder.triggerAtMillis > now -> reminder.triggerAtMillis
                reminder.isRecurringWeekly && reminder.dayOfWeek != null && reminder.minutesOfDay != null -> {
                    ReminderTimeHelper.nextWeeklyOccurrenceMillis(
                        isoDayOfWeek = reminder.dayOfWeek,
                        minutesOfDay = reminder.minutesOfDay,
                        afterMillis = now
                    )
                }
                else -> now + 60L * 60L * 1000L // +1 hour fallback if re-enabling a past one-shot
            }
            val updated = reminder.copy(isEnabled = true, triggerAtMillis = adjustedTrigger)
            reminderDao.update(updated.toEntity())
            reminderScheduler.schedule(updated)
        }
    }

    suspend fun deleteReminder(id: Long) {
        val existing = reminderDao.getById(id)
        if (existing != null) {
            reminderScheduler.cancel(existing.nativeNotificationId)
        }
        reminderDao.deleteById(id)
    }

    private fun buildBlockReminderBody(block: ScheduleBlock, subject: Subject?): String {
        val timeRange = DateTimeHelper.formatRange(block.startMinutes, block.endMinutes)
        val room = block.location.ifBlank { subject?.room.orEmpty() }
        val kit = subject?.kitItems.orEmpty()
        return buildString {
            if (block.category == ScheduleCategory.CLASS && kit.isNotEmpty()) {
                append("Lleva: ")
                append(kit.joinToString(", "))
                if (room.isNotBlank()) {
                    append(" • ")
                    append(room)
                }
            } else {
                append(timeRange)
                if (room.isNotBlank()) {
                    append(" • ")
                    append(room)
                }
            }
        }
    }

    companion object {
        private const val KEY_SEEDED_V1 = "initial_seed_completed_v1"
    }
}
