package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.models.ActionTag
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.ReminderChannel
import com.example.models.ReminderTimeHelper
import com.example.models.ScheduleCategory
import com.example.notifications.LocalReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val subjectsCount: Int,
    val blocksCount: Int,
    val quickItemsCount: Int,
    val remindersCount: Int
)

class LocalBackupManager(
    private val context: Context,
    private val database: UniDatabase,
    private val reminderScheduler: LocalReminderScheduler
) {

    suspend fun exportBackupToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val subjects = database.subjectDao().getAllOnce()
            val blocks = database.scheduleBlockDao().getAllOnce()
            val noteGroups = database.noteGroupDao().getAllOnce()
            val quickItems = database.quickItemDao().getAllOnce()
            val reminders = database.reminderDao().getAllOnce()
            val customBackpackItems = database.customBackpackItemDao().getAllOnce()

            val root = JSONObject().apply {
                put("app", "Campus")
                put("schemaVersion", BACKUP_SCHEMA_VERSION)
                put("exportedAtMillis", System.currentTimeMillis())

                put("subjects", JSONArray().apply {
                    subjects.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("colorHex", s.colorHex)
                            put("room", s.room)
                            put("courseCode", s.courseCode)
                            put("groupLabel", s.groupLabel)
                            put("professorName", s.professorName)
                            put("professorContact", s.professorContact)
                            put("credits", s.credits)
                            put("kitItems", JSONArray().apply {
                                s.kitItems.forEach { put(it) }
                            })
                        })
                    }
                })

                put("scheduleBlocks", JSONArray().apply {
                    blocks.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("title", b.title)
                            put("category", b.category.name)
                            put("subjectId", b.subjectId ?: JSONObject.NULL)
                            put("isRecurring", b.isRecurring)
                            put("dayOfWeek", b.dayOfWeek)
                            put("specificDateIso", b.specificDateIso ?: JSONObject.NULL)
                            put("startMinutes", b.startMinutes)
                            put("endMinutes", b.endMinutes)
                            put("location", b.location)
                        })
                    }
                })

                put("noteGroups", JSONArray().apply {
                    noteGroups.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("title", g.title)
                            put("subjectId", g.subjectId ?: JSONObject.NULL)
                            put("sessionDateIso", g.sessionDateIso)
                            put("createdAtMillis", g.createdAtMillis)
                        })
                    }
                })

                put("quickItems", JSONArray().apply {
                    quickItems.forEach { q ->
                        put(JSONObject().apply {
                            put("id", q.id)
                            put("subjectId", q.subjectId ?: JSONObject.NULL)
                            put("groupId", q.groupId ?: JSONObject.NULL)
                            put("type", q.type.name)
                            put("title", q.title)
                            put("actionTag", q.actionTag.name)
                            put("localFilePath", q.localFilePath ?: JSONObject.NULL)
                            put("fileName", q.fileName ?: JSONObject.NULL)
                            put("mimeType", q.mimeType ?: JSONObject.NULL)
                            put("notes", q.notes)
                            put("isCompleted", q.isCompleted)
                            put("dueDateIso", q.dueDateIso ?: JSONObject.NULL)
                            put("createdAtMillis", q.createdAtMillis)
                        })
                    }
                })

                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("title", r.title)
                            put("body", r.body)
                            put("channel", r.channel.name)
                            put("triggerAtMillis", r.triggerAtMillis)
                            put("linkedBlockId", r.linkedBlockId ?: JSONObject.NULL)
                            put("linkedQuickItemId", r.linkedQuickItemId ?: JSONObject.NULL)
                            put("nativeNotificationId", r.nativeNotificationId)
                            put("isEnabled", r.isEnabled)
                            put("isRecurringWeekly", r.isRecurringWeekly)
                            put("dayOfWeek", r.dayOfWeek ?: JSONObject.NULL)
                            put("minutesOfDay", r.minutesOfDay ?: JSONObject.NULL)
                        })
                    }
                })

                put("customBackpackItems", JSONArray().apply {
                    customBackpackItems.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("label", item.label)
                            put("dateIso", item.dateIso)
                            put("linkedBlockId", item.linkedBlockId ?: JSONObject.NULL)
                            put("linkedSubjectName", item.linkedSubjectName ?: JSONObject.NULL)
                            put("actionTag", item.actionTag.name)
                            put("isChecked", item.isChecked)
                            put("createdAtMillis", item.createdAtMillis)
                        })
                    }
                })
            }

            val outStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("No se pudo abrir el archivo de destino.")
            outStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
                writer.flush()
            }

            BackupSummary(
                subjectsCount = subjects.size,
                blocksCount = blocks.size,
                quickItemsCount = quickItems.size,
                remindersCount = reminders.size
            )
        }
    }

    suspend fun importBackupFromUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")

            val root = JSONObject(rawJson)
            if (!root.has("subjects") || !root.has("scheduleBlocks")) {
                throw IllegalArgumentException("El archivo no es un respaldo válido de Campus.")
            }

            val subjectsArr = root.optJSONArray("subjects") ?: JSONArray()
            val blocksArr = root.optJSONArray("scheduleBlocks") ?: JSONArray()
            val noteGroupsArr = root.optJSONArray("noteGroups") ?: JSONArray()
            val quickItemsArr = root.optJSONArray("quickItems") ?: JSONArray()
            val remindersArr = root.optJSONArray("reminders") ?: JSONArray()
            val customBackpackArr = root.optJSONArray("customBackpackItems") ?: JSONArray()

            // Capture old notification IDs before transaction; cancel ONLY after transaction commits.
            val oldNotificationIds = database.reminderDao().getAllOnce().map { it.nativeNotificationId }

            val now = System.currentTimeMillis()
            val remindersToSchedule = mutableListOf<Reminder>()
            var insertedSubjects = 0
            var insertedBlocks = 0
            var insertedQuickItems = 0
            var insertedReminders = 0

            database.withTransaction {
                database.reminderDao().deleteAll()
                database.customBackpackItemDao().deleteAll()
                database.dailyKitCheckDao().deleteAll()
                database.quickItemDao().deleteAll()
                database.noteGroupDao().deleteAll()
                database.scheduleBlockDao().deleteAll()
                database.subjectDao().deleteAll()

                val subjectIdMap = mutableMapOf<Long, Long>()
                for (i in 0 until subjectsArr.length()) {
                    val obj = subjectsArr.optJSONObject(i) ?: continue
                    val oldId = obj.optLong("id", 0L)
                    val kitArr = obj.optJSONArray("kitItems") ?: JSONArray()
                    val kitList = buildList {
                        for (k in 0 until kitArr.length()) {
                            val item = kitArr.optString(k, "").trim()
                            if (item.isNotEmpty()) add(item)
                        }
                    }
                    val entity = SubjectEntity(
                        id = 0L,
                        name = obj.optString("name", "Materia").ifBlank { "Materia" },
                        colorHex = obj.optLong("colorHex", 0xFF6366F1),
                        room = obj.optString("room", ""),
                        kitItems = kitList,
                        courseCode = obj.optString("courseCode", ""),
                        groupLabel = obj.optString("groupLabel", ""),
                        professorName = obj.optString("professorName", ""),
                        professorContact = obj.optString("professorContact", ""),
                        credits = obj.optString("credits", "")
                    )
                    val newId = database.subjectDao().insert(entity)
                    if (oldId > 0L) subjectIdMap[oldId] = newId
                    insertedSubjects++
                }

                val blockIdMap = mutableMapOf<Long, Long>()
                for (i in 0 until blocksArr.length()) {
                    val obj = blocksArr.optJSONObject(i) ?: continue
                    val oldId = obj.optLong("id", 0L)
                    val oldSubjectId = obj.optNullableLong("subjectId")
                    val mappedSubjectId = oldSubjectId?.let { subjectIdMap[it] }
                    val category = enumValueOrDefault(
                        obj.optString("category", ""),
                        ScheduleCategory.CLASS
                    )
                    val entity = ScheduleBlockEntity(
                        id = 0L,
                        title = obj.optString("title", "Bloque").ifBlank { "Bloque" },
                        category = category,
                        subjectId = mappedSubjectId,
                        isRecurring = obj.optBoolean("isRecurring", true),
                        dayOfWeek = obj.optInt("dayOfWeek", 1).coerceIn(1, 7),
                        specificDateIso = obj.optNullableString("specificDateIso"),
                        startMinutes = obj.optInt("startMinutes", 8 * 60).coerceIn(0, 23 * 60 + 59),
                        endMinutes = obj.optInt("endMinutes", 9 * 60).coerceIn(1, 23 * 60 + 59),
                        location = obj.optString("location", "")
                    )
                    val newId = database.scheduleBlockDao().insert(entity)
                    if (oldId > 0L) blockIdMap[oldId] = newId
                    insertedBlocks++
                }

                val noteGroupIdMap = mutableMapOf<Long, Long>()
                for (i in 0 until noteGroupsArr.length()) {
                    val obj = noteGroupsArr.optJSONObject(i) ?: continue
                    val oldId = obj.optLong("id", 0L)
                    val oldSubjectId = obj.optNullableLong("subjectId")
                    val mappedSubjectId = oldSubjectId?.let { subjectIdMap[it] }
                    val entity = NoteGroupEntity(
                        id = 0L,
                        title = obj.optString("title", "Clase").ifBlank { "Clase" },
                        subjectId = mappedSubjectId,
                        sessionDateIso = obj.optString("sessionDateIso", "").ifBlank {
                            com.example.models.DateTimeHelper.todayIso()
                        },
                        createdAtMillis = obj.optLong("createdAtMillis", now)
                    )
                    val newId = database.noteGroupDao().insert(entity)
                    if (oldId > 0L) noteGroupIdMap[oldId] = newId
                }

                val quickItemIdMap = mutableMapOf<Long, Long>()
                for (i in 0 until quickItemsArr.length()) {
                    val obj = quickItemsArr.optJSONObject(i) ?: continue
                    val oldId = obj.optLong("id", 0L)
                    val oldSubjectId = obj.optNullableLong("subjectId")
                    val mappedSubjectId = oldSubjectId?.let { subjectIdMap[it] }
                    val oldGroupId = obj.optNullableLong("groupId")
                    val mappedGroupId = oldGroupId?.let { noteGroupIdMap[it] }
                    val type = enumValueOrDefault(obj.optString("type", ""), QuickItemType.NOTE)
                    val tag = enumValueOrDefault(obj.optString("actionTag", ""), ActionTag.REVIEW)
                    val entity = QuickItemEntity(
                        id = 0L,
                        subjectId = mappedSubjectId,
                        groupId = mappedGroupId,
                        type = type,
                        title = obj.optString("title", "Apunte").ifBlank { "Apunte" },
                        actionTag = tag,
                        localFilePath = obj.optNullableString("localFilePath"),
                        fileName = obj.optNullableString("fileName"),
                        mimeType = obj.optNullableString("mimeType"),
                        notes = obj.optString("notes", ""),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        dueDateIso = obj.optNullableString("dueDateIso"),
                        createdAtMillis = obj.optLong("createdAtMillis", now)
                    )
                    val newId = database.quickItemDao().insert(entity)
                    if (oldId > 0L) quickItemIdMap[oldId] = newId
                    insertedQuickItems++
                }

                for (i in 0 until remindersArr.length()) {
                    val obj = remindersArr.optJSONObject(i) ?: continue
                    val oldBlockId = obj.optNullableLong("linkedBlockId")
                    val oldQuickId = obj.optNullableLong("linkedQuickItemId")
                    val mappedBlockId = oldBlockId?.let { blockIdMap[it] }
                    val mappedQuickId = oldQuickId?.let { quickItemIdMap[it] }
                    val channel = enumValueOrDefault(
                        obj.optString("channel", ""),
                        ReminderChannel.URGENT_PREP
                    )
                    val isRecurringWeekly = obj.optBoolean("isRecurringWeekly", false)
                    val dayOfWeek = obj.optNullableInt("dayOfWeek")?.coerceIn(1, 7)
                    val minutesOfDay = obj.optNullableInt("minutesOfDay")?.coerceIn(0, 23 * 60 + 59)
                    var triggerAt = obj.optLong("triggerAtMillis", now)
                    val isEnabled = obj.optBoolean("isEnabled", true)

                    if (isEnabled && isRecurringWeekly && dayOfWeek != null && minutesOfDay != null && triggerAt <= now) {
                        triggerAt = ReminderTimeHelper.nextWeeklyOccurrenceMillis(
                            isoDayOfWeek = dayOfWeek,
                            minutesOfDay = minutesOfDay,
                            afterMillis = now
                        )
                    }

                    val notifId = obj.optInt("nativeNotificationId", 0).let { raw ->
                        if (raw <= 0 || raw == 900_001) ReminderTimeHelper.generateNotificationId() else raw
                    }

                    val entity = ReminderEntity(
                        id = 0L,
                        title = obj.optString("title", "Recordatorio").ifBlank { "Recordatorio" },
                        body = obj.optString("body", ""),
                        channel = channel,
                        triggerAtMillis = triggerAt,
                        linkedBlockId = mappedBlockId,
                        linkedQuickItemId = mappedQuickId,
                        nativeNotificationId = notifId,
                        isEnabled = isEnabled,
                        isRecurringWeekly = isRecurringWeekly,
                        dayOfWeek = dayOfWeek,
                        minutesOfDay = minutesOfDay
                    )
                    val newId = database.reminderDao().insert(entity)
                    val persisted = entity.copy(id = newId).toModel()
                    if (persisted.isEnabled && persisted.triggerAtMillis > now) {
                        remindersToSchedule += persisted
                    }
                    insertedReminders++
                }

                for (i in 0 until customBackpackArr.length()) {
                    val obj = customBackpackArr.optJSONObject(i) ?: continue
                    val label = obj.optString("label", "").trim()
                    val dateIso = obj.optString("dateIso", "").trim()
                    if (label.isEmpty() || dateIso.isEmpty()) continue
                    val oldBlockId = obj.optNullableLong("linkedBlockId")
                    val mappedBlockId = oldBlockId?.let { blockIdMap[it] }
                    val tag = enumValueOrDefault(obj.optString("actionTag", ""), ActionTag.BRING)
                    val entity = CustomBackpackItemEntity(
                        id = 0L,
                        label = label,
                        dateIso = dateIso,
                        linkedBlockId = mappedBlockId,
                        linkedSubjectName = obj.optNullableString("linkedSubjectName"),
                        actionTag = tag,
                        isChecked = obj.optBoolean("isChecked", false),
                        createdAtMillis = obj.optLong("createdAtMillis", now)
                    )
                    database.customBackpackItemDao().insert(entity)
                }
            }

            // Cancel previous alarms ONLY after DB transaction succeeded, then schedule new ones
            oldNotificationIds.forEach { oldId ->
                reminderScheduler.cancel(oldId)
            }
            remindersToSchedule.forEach { reminder ->
                reminderScheduler.schedule(reminder)
            }

            BackupSummary(
                subjectsCount = insertedSubjects,
                blocksCount = insertedBlocks,
                quickItemsCount = insertedQuickItems,
                remindersCount = insertedReminders
            )
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").takeIf { it.isNotBlank() }
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key, -1L).takeIf { it > 0L }
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key)
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    companion object {
        private const val BACKUP_SCHEMA_VERSION = 3
    }
}
