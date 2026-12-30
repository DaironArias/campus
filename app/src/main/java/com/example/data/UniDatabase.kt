package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        SubjectEntity::class,
        ScheduleBlockEntity::class,
        QuickItemEntity::class,
        ReminderEntity::class,
        DailyKitCheckEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class UniDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun scheduleBlockDao(): ScheduleBlockDao
    abstract fun quickItemDao(): QuickItemDao
    abstract fun reminderDao(): ReminderDao
    abstract fun dailyKitCheckDao(): DailyKitCheckDao

    companion object {
        @Volatile
        private var INSTANCE: UniDatabase? = null

        fun getInstance(context: Context): UniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UniDatabase::class.java,
                    "uniflow_local.db"
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
