package com.example

import android.app.Application
import com.example.data.LocalBackupManager
import com.example.data.LocalFileStorage
import com.example.data.UniDatabase
import com.example.data.UniRepository
import com.example.notifications.AndroidLocalReminderScheduler
import com.example.notifications.LocalReminderScheduler
import com.example.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CampusApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: UniDatabase by lazy {
        UniDatabase.getInstance(this)
    }

    val fileStorage: LocalFileStorage by lazy {
        LocalFileStorage(this)
    }

    val reminderScheduler: LocalReminderScheduler by lazy {
        AndroidLocalReminderScheduler(this)
    }

    val backupManager: LocalBackupManager by lazy {
        LocalBackupManager(
            context = this,
            database = database,
            reminderScheduler = reminderScheduler
        )
    }

    val repository: UniRepository by lazy {
        UniRepository(
            context = this,
            database = database,
            fileStorage = fileStorage,
            reminderScheduler = reminderScheduler
        )
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createChannels(this)
        appScope.launch {
            fileStorage.cleanOldCameraCache()
            val referencedPaths = database.quickItemDao().getAllAttachmentPaths().toSet()
            fileStorage.cleanOrphanAttachments(referencedPaths)
        }
    }
}
