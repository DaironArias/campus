package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SubjectEntity::class,
        ScheduleBlockEntity::class,
        QuickItemEntity::class,
        ReminderEntity::class,
        DailyKitCheckEntity::class,
        CustomBackpackItemEntity::class,
        NoteGroupEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class UniDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun scheduleBlockDao(): ScheduleBlockDao
    abstract fun quickItemDao(): QuickItemDao
    abstract fun reminderDao(): ReminderDao
    abstract fun dailyKitCheckDao(): DailyKitCheckDao
    abstract fun customBackpackItemDao(): CustomBackpackItemDao
    abstract fun noteGroupDao(): NoteGroupDao

    companion object {
        @Volatile
        private var INSTANCE: UniDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subjects ADD COLUMN courseCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subjects ADD COLUMN groupLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subjects ADD COLUMN professorName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subjects ADD COLUMN professorContact TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subjects ADD COLUMN credits TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_backpack_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `linkedBlockId` INTEGER,
                        `linkedSubjectName` TEXT,
                        `actionTag` TEXT NOT NULL,
                        `isChecked` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`linkedBlockId`) REFERENCES `schedule_blocks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_custom_backpack_items_dateIso` ON `custom_backpack_items` (`dateIso`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_custom_backpack_items_linkedBlockId` ON `custom_backpack_items` (`linkedBlockId`)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subjectId` INTEGER,
                        `sessionDateIso` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_note_groups_subjectId` ON `note_groups` (`subjectId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_note_groups_sessionDateIso` ON `note_groups` (`sessionDateIso`)"
                )
                db.execSQL("ALTER TABLE `quick_items` ADD COLUMN `groupId` INTEGER")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_quick_items_groupId` ON `quick_items` (`groupId`)"
                )
            }
        }

        fun getInstance(context: Context): UniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UniDatabase::class.java,
                    "uniflow_local.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
