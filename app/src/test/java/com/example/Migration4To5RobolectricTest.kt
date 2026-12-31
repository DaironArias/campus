package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NoteGroupEntity
import com.example.data.UniDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Migration4To5RobolectricTest {

    @Test
    fun migration4To5_preservesV4DataAndValidatesRoomSchema() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_4_5.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v4 SQLite schema matching Campus v1.1 Part 1
        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL(
            """
            CREATE TABLE `subjects` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `colorHex` INTEGER NOT NULL,
                `room` TEXT NOT NULL,
                `kitItems` TEXT NOT NULL,
                `courseCode` TEXT NOT NULL DEFAULT '',
                `groupLabel` TEXT NOT NULL DEFAULT '',
                `professorName` TEXT NOT NULL DEFAULT '',
                `professorContact` TEXT NOT NULL DEFAULT '',
                `credits` TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `schedule_blocks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `subjectId` INTEGER,
                `isRecurring` INTEGER NOT NULL,
                `dayOfWeek` INTEGER NOT NULL,
                `specificDateIso` TEXT,
                `startMinutes` INTEGER NOT NULL,
                `endMinutes` INTEGER NOT NULL,
                `location` TEXT NOT NULL,
                FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL("CREATE INDEX `index_schedule_blocks_subjectId` ON `schedule_blocks` (`subjectId`)")
        rawDb.execSQL(
            """
            CREATE TABLE `quick_items` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `subjectId` INTEGER,
                `type` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `actionTag` TEXT NOT NULL,
                `localFilePath` TEXT,
                `fileName` TEXT,
                `mimeType` TEXT,
                `notes` TEXT NOT NULL,
                `isCompleted` INTEGER NOT NULL,
                `dueDateIso` TEXT,
                `createdAtMillis` INTEGER NOT NULL,
                FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL("CREATE INDEX `index_quick_items_subjectId` ON `quick_items` (`subjectId`)")
        rawDb.execSQL(
            """
            CREATE TABLE `reminders` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `nativeNotificationId` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `body` TEXT NOT NULL,
                `channel` TEXT NOT NULL,
                `triggerAtMillis` INTEGER NOT NULL,
                `isRecurringWeekly` INTEGER NOT NULL,
                `dayOfWeek` INTEGER,
                `minutesOfDay` INTEGER,
                `linkedBlockId` INTEGER,
                `linkedQuickItemId` INTEGER,
                `isEnabled` INTEGER NOT NULL,
                FOREIGN KEY(`linkedBlockId`) REFERENCES `schedule_blocks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`linkedQuickItemId`) REFERENCES `quick_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        rawDb.execSQL("CREATE INDEX `index_reminders_linkedBlockId` ON `reminders` (`linkedBlockId`)")
        rawDb.execSQL("CREATE INDEX `index_reminders_linkedQuickItemId` ON `reminders` (`linkedQuickItemId`)")
        rawDb.execSQL(
            """
            CREATE TABLE `daily_kit_checks` (
                `checkKey` TEXT NOT NULL,
                `dateIso` TEXT NOT NULL,
                `isChecked` INTEGER NOT NULL,
                PRIMARY KEY(`checkKey`, `dateIso`)
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `custom_backpack_items` (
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
        rawDb.execSQL("CREATE INDEX `index_custom_backpack_items_dateIso` ON `custom_backpack_items` (`dateIso`)")
        rawDb.execSQL("CREATE INDEX `index_custom_backpack_items_linkedBlockId` ON `custom_backpack_items` (`linkedBlockId`)")

        // Seed v4 rows including a QuickItem linked to a Reminder (ensures reminders FK stays intact!)
        rawDb.execSQL(
            "INSERT INTO `subjects` (`id`, `name`, `colorHex`, `room`, `kitItems`, `courseCode`) VALUES (1, 'Genética', 4284704497, 'Lab 3', '[\"Bata\"]', 'BIO-201')"
        )
        rawDb.execSQL(
            "INSERT INTO `quick_items` (`id`, `subjectId`, `type`, `title`, `actionTag`, `localFilePath`, `fileName`, `mimeType`, `notes`, `isCompleted`, `dueDateIso`, `createdAtMillis`) VALUES (50, 1, 'PHOTO', 'Tablero meiosis', 'REVIEW', NULL, NULL, NULL, 'Revisar', 0, NULL, 1000)"
        )
        rawDb.execSQL(
            "INSERT INTO `reminders` (`id`, `nativeNotificationId`, `title`, `body`, `channel`, `triggerAtMillis`, `isRecurringWeekly`, `dayOfWeek`, `minutesOfDay`, `linkedBlockId`, `linkedQuickItemId`, `isEnabled`) VALUES (7, 1007, 'Repasar: Tablero meiosis', 'Genética', 'URGENT_PREP', 9999999999999, 0, NULL, NULL, NULL, 50, 1)"
        )
        rawDb.version = 4
        rawDb.close()

        // Open with Room v5 + real migrations (no fallbackToDestructiveMigration)
        val migratedDb = Room.databaseBuilder(context, UniDatabase::class.java, dbName)
            .addMigrations(UniDatabase.MIGRATION_3_4, UniDatabase.MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        try {
            val items = migratedDb.quickItemDao().getAllOnce()
            assertEquals(1, items.size)
            assertEquals("Tablero meiosis", items[0].title)
            assertNull(items[0].groupId)

            val reminders = migratedDb.reminderDao().getAllOnce()
            assertEquals(1, reminders.size)
            assertEquals(50L, reminders[0].linkedQuickItemId)

            // Create a NoteGroup and assign the existing QuickItem to it
            val groupId = migratedDb.noteGroupDao().insert(
                NoteGroupEntity(
                    title = "Clase 14 Oct",
                    subjectId = 1L,
                    sessionDateIso = "2026-10-14",
                    createdAtMillis = 2000L
                )
            )
            migratedDb.quickItemDao().update(items[0].copy(groupId = groupId))
            val grouped = migratedDb.quickItemDao().getByGroupId(groupId)
            assertEquals(1, grouped.size)
            assertEquals(groupId, grouped[0].groupId)

            // Deleting subject should SET NULL on note_groups.subjectId
            migratedDb.subjectDao().deleteById(1L)
            val groupAfterSubjectDelete = migratedDb.noteGroupDao().getById(groupId)
            assertNull(groupAfterSubjectDelete?.subjectId)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
