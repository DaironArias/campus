package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY id ASC")
    suspend fun getAllOnce(): List<SubjectEntity>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity): Long

    @Update
    suspend fun update(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM subjects")
    suspend fun deleteAll()
}

@Dao
interface ScheduleBlockDao {
    @Query("SELECT * FROM schedule_blocks ORDER BY startMinutes ASC")
    fun observeAll(): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks ORDER BY id ASC")
    suspend fun getAllOnce(): List<ScheduleBlockEntity>

    @Query("SELECT * FROM schedule_blocks WHERE subjectId = :subjectId")
    suspend fun getBySubjectId(subjectId: Long): List<ScheduleBlockEntity>

    @Query("SELECT COUNT(*) FROM schedule_blocks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(block: ScheduleBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<ScheduleBlockEntity>)

    @Update
    suspend fun update(block: ScheduleBlockEntity)

    @Query("DELETE FROM schedule_blocks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM schedule_blocks")
    suspend fun deleteAll()
}

@Dao
interface QuickItemDao {
    @Query("SELECT * FROM quick_items ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<QuickItemEntity>>

    @Query("SELECT * FROM quick_items ORDER BY id ASC")
    suspend fun getAllOnce(): List<QuickItemEntity>

    @Query("SELECT localFilePath FROM quick_items WHERE localFilePath IS NOT NULL AND localFilePath != ''")
    suspend fun getAllAttachmentPaths(): List<String>

    @Query("SELECT * FROM quick_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): QuickItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QuickItemEntity): Long

    @Update
    suspend fun update(item: QuickItemEntity)

    @Query("UPDATE quick_items SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun setCompleted(id: Long, isCompleted: Boolean)

    @Query("DELETE FROM quick_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quick_items")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isEnabled DESC, triggerAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY id ASC")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE isEnabled = 1 ORDER BY triggerAtMillis ASC")
    suspend fun getEnabledOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE linkedQuickItemId = :quickItemId")
    suspend fun getByQuickItemId(quickItemId: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE linkedBlockId = :blockId")
    suspend fun getByBlockId(blockId: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE linkedBlockId IN (:blockIds)")
    suspend fun getByBlockIds(blockIds: List<Long>): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("UPDATE reminders SET triggerAtMillis = :triggerAtMillis WHERE id = :id")
    suspend fun updateTriggerAt(id: Long, triggerAtMillis: Long)

    @Query("UPDATE reminders SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setEnabled(id: Long, isEnabled: Boolean)

    @Query("UPDATE reminders SET body = :body WHERE id = :id")
    suspend fun updateBody(id: Long, body: String)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminders WHERE linkedQuickItemId = :quickItemId")
    suspend fun deleteByQuickItemId(quickItemId: Long)

    @Query("DELETE FROM reminders WHERE linkedBlockId = :blockId")
    suspend fun deleteByBlockId(blockId: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Dao
interface DailyKitCheckDao {
    @Query("SELECT * FROM daily_kit_checks WHERE dateIso = :dateIso")
    fun observeForDate(dateIso: String): Flow<List<DailyKitCheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(check: DailyKitCheckEntity)

    @Query("DELETE FROM daily_kit_checks")
    suspend fun deleteAll()
}
