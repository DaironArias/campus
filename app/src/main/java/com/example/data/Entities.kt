package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.models.ActionTag
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.ReminderChannel
import com.example.models.ScheduleBlock
import com.example.models.ScheduleCategory
import com.example.models.Subject

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: Long,
    val room: String,
    val kitItems: List<String>
)

@Entity(
    tableName = "schedule_blocks",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("subjectId")]
)
data class ScheduleBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: ScheduleCategory,
    val subjectId: Long?,
    val isRecurring: Boolean,
    val dayOfWeek: Int,
    val specificDateIso: String?,
    val startMinutes: Int,
    val endMinutes: Int,
    val location: String
)

@Entity(
    tableName = "quick_items",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("subjectId")]
)
data class QuickItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectId: Long?,
    val type: QuickItemType,
    val title: String,
    val actionTag: ActionTag,
    /** Local file URI/path only — never store Base64 blobs in SQLite. */
    val localFilePath: String?,
    val fileName: String?,
    val mimeType: String?,
    val notes: String,
    val isCompleted: Boolean,
    val dueDateIso: String?,
    val createdAtMillis: Long
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleBlockEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedBlockId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = QuickItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedQuickItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("linkedBlockId"), Index("linkedQuickItemId")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val channel: ReminderChannel,
    val triggerAtMillis: Long,
    val linkedBlockId: Long?,
    val linkedQuickItemId: Long?,
    val nativeNotificationId: Int,
    val isEnabled: Boolean,
    val isRecurringWeekly: Boolean,
    val dayOfWeek: Int?,
    val minutesOfDay: Int?
)

@Entity(
    tableName = "daily_kit_checks",
    primaryKeys = ["checkKey", "dateIso"]
)
data class DailyKitCheckEntity(
    val checkKey: String,
    val dateIso: String,
    val isChecked: Boolean
)

fun SubjectEntity.toModel() = Subject(
    id = id,
    name = name,
    colorHex = colorHex,
    room = room,
    kitItems = kitItems
)

fun Subject.toEntity() = SubjectEntity(
    id = id,
    name = name,
    colorHex = colorHex,
    room = room,
    kitItems = kitItems
)

fun ScheduleBlockEntity.toModel() = ScheduleBlock(
    id = id,
    title = title,
    category = category,
    subjectId = subjectId,
    isRecurring = isRecurring,
    dayOfWeek = dayOfWeek,
    specificDateIso = specificDateIso,
    startMinutes = startMinutes,
    endMinutes = endMinutes,
    location = location
)

fun ScheduleBlock.toEntity() = ScheduleBlockEntity(
    id = id,
    title = title,
    category = category,
    subjectId = subjectId,
    isRecurring = isRecurring,
    dayOfWeek = dayOfWeek,
    specificDateIso = specificDateIso,
    startMinutes = startMinutes,
    endMinutes = endMinutes,
    location = location
)

fun QuickItemEntity.toModel() = QuickItem(
    id = id,
    subjectId = subjectId,
    type = type,
    title = title,
    actionTag = actionTag,
    localFilePath = localFilePath,
    fileName = fileName,
    mimeType = mimeType,
    notes = notes,
    isCompleted = isCompleted,
    dueDateIso = dueDateIso,
    createdAtMillis = createdAtMillis
)

fun QuickItem.toEntity() = QuickItemEntity(
    id = id,
    subjectId = subjectId,
    type = type,
    title = title,
    actionTag = actionTag,
    localFilePath = localFilePath,
    fileName = fileName,
    mimeType = mimeType,
    notes = notes,
    isCompleted = isCompleted,
    dueDateIso = dueDateIso,
    createdAtMillis = createdAtMillis
)

fun ReminderEntity.toModel() = Reminder(
    id = id,
    title = title,
    body = body,
    channel = channel,
    triggerAtMillis = triggerAtMillis,
    linkedBlockId = linkedBlockId,
    linkedQuickItemId = linkedQuickItemId,
    nativeNotificationId = nativeNotificationId,
    isEnabled = isEnabled,
    isRecurringWeekly = isRecurringWeekly,
    dayOfWeek = dayOfWeek,
    minutesOfDay = minutesOfDay
)

fun Reminder.toEntity() = ReminderEntity(
    id = id,
    title = title,
    body = body,
    channel = channel,
    triggerAtMillis = triggerAtMillis,
    linkedBlockId = linkedBlockId,
    linkedQuickItemId = linkedQuickItemId,
    nativeNotificationId = nativeNotificationId,
    isEnabled = isEnabled,
    isRecurringWeekly = isRecurringWeekly,
    dayOfWeek = dayOfWeek,
    minutesOfDay = minutesOfDay
)
