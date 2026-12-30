package com.example.data

import androidx.room.TypeConverter
import com.example.models.ActionTag
import com.example.models.QuickItemType
import com.example.models.ReminderChannel
import com.example.models.ScheduleCategory

class Converters {
    private val separator = "\u001F"

    @TypeConverter
    fun fromStringList(list: List<String>): String {
        return list.joinToString(separator)
    }

    @TypeConverter
    fun toStringList(serialized: String): List<String> {
        if (serialized.isEmpty()) return emptyList()
        return serialized.split(separator).filter { it.isNotBlank() }
    }

    @TypeConverter
    fun fromScheduleCategory(value: ScheduleCategory): String = value.name

    @TypeConverter
    fun toScheduleCategory(value: String): ScheduleCategory =
        ScheduleCategory.entries.firstOrNull { it.name == value } ?: ScheduleCategory.CLASS

    @TypeConverter
    fun fromQuickItemType(value: QuickItemType): String = value.name

    @TypeConverter
    fun toQuickItemType(value: String): QuickItemType =
        QuickItemType.entries.firstOrNull { it.name == value } ?: QuickItemType.NOTE

    @TypeConverter
    fun fromActionTag(value: ActionTag): String = value.name

    @TypeConverter
    fun toActionTag(value: String): ActionTag =
        ActionTag.entries.firstOrNull { it.name == value } ?: ActionTag.REVIEW

    @TypeConverter
    fun fromReminderChannel(value: ReminderChannel): String = value.name

    @TypeConverter
    fun toReminderChannel(value: String): ReminderChannel =
        ReminderChannel.entries.firstOrNull { it.name == value } ?: ReminderChannel.URGENT_PREP
}
