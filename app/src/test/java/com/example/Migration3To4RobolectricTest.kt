package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CustomBackpackItemEntity
import com.example.data.UniDatabase
import com.example.models.ActionTag
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Migration3To4RobolectricTest {

    @Test
    fun migration3To4_preservesV3DataAndValidatesRoomSchema() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_3_4.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v3 SQLite schema matching Campus v1.0
        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL(
            """
            CREATE TABLE `subjects` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `colorHex` INTEGER NOT NULL,
                `room` TEXT NOT NULL,
                `kitItems` TEXT NOT NULL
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

        // Seed existing v3 rows
        rawDb.execSQL(
            "INSERT INTO `subjects` (`id`, `name`, `colorHex`, `room`, `kitItems`) VALUES (1, 'Química', 4284704497, 'B-204', '[\"Bata\"]')"
        )
        rawDb.execSQL(
            "INSERT INTO `schedule_blocks` (`id`, `title`, `category`, `subjectId`, `isRecurring`, `dayOfWeek`, `specificDateIso`, `startMinutes`, `endMinutes`, `location`) VALUES (10, 'Lab. Química', 'CLASS', 1, 1, 3, NULL, 480, 600, 'Lab. 3')"
        )
        rawDb.version = 3
        rawDb.close()

        // Open with Room v5 + MIGRATION_3_4 -> MIGRATION_4_5 chain (no fallbackToDestructiveMigration!)
        val migratedDb = Room.databaseBuilder(context, UniDatabase::class.java, dbName)
            .addMigrations(UniDatabase.MIGRATION_3_4, UniDatabase.MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        try {
            val subjects = migratedDb.subjectDao().getAllOnce()
            assertEquals(1, subjects.size)
            assertEquals("Química", subjects[0].name)
            assertEquals("B-204", subjects[0].room)
            assertEquals("", subjects[0].courseCode)
            assertEquals("", subjects[0].groupLabel)
            assertEquals("", subjects[0].professorName)
            assertEquals("", subjects[0].professorContact)
            assertEquals("", subjects[0].credits)

            val customId = migratedDb.customBackpackItemDao().insert(
                CustomBackpackItemEntity(
                    label = "Cargador portátil",
                    dateIso = "2026-10-14",
                    linkedBlockId = 10L,
                    linkedSubjectName = "Química",
                    actionTag = ActionTag.BRING,
                    isChecked = false,
                    createdAtMillis = 123456L
                )
            )
            val savedCustom = migratedDb.customBackpackItemDao().getAllOnce()
            assertEquals(1, savedCustom.size)
            assertEquals(customId, savedCustom[0].id)
            assertEquals(10L, savedCustom[0].linkedBlockId)

            // Deleting the linked schedule block should SET NULL on custom_backpack_items.linkedBlockId
            migratedDb.scheduleBlockDao().deleteById(10L)
            val afterDelete = migratedDb.customBackpackItemDao().getAllOnce()
            assertEquals(1, afterDelete.size)
            assertNull(afterDelete[0].linkedBlockId)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
