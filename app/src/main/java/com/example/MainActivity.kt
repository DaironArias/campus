package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.notifications.NotificationChannels
import com.example.state.UniViewModel
import com.example.ui.UniApp
import com.example.ui.theme.UniFlowTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationDeepLink(
    val quickItemId: Long? = null,
    val blockId: Long? = null,
    val eventId: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {

    private val _deepLink = MutableStateFlow<NotificationDeepLink?>(null)
    private val deepLink = _deepLink.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        handleNotificationIntent(intent)

        val app = application as CampusApplication
        val viewModel = ViewModelProvider(
            this,
            UniViewModel.Factory(app.repository, app.reminderScheduler, app.backupManager)
        )[UniViewModel::class.java]

        setContent {
            UniFlowTheme {
                UniApp(
                    viewModel = viewModel,
                    fileStorage = app.fileStorage,
                    deepLinkFlow = deepLink,
                    onConsumeDeepLink = { _deepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val quickId = intent.getLongExtra(NotificationChannels.EXTRA_QUICK_ITEM_ID, -1L)
            .takeIf { it > 0L }
        val blockId = intent.getLongExtra(NotificationChannels.EXTRA_BLOCK_ID, -1L)
            .takeIf { it > 0L }
        if (quickId != null || blockId != null) {
            _deepLink.value = NotificationDeepLink(
                quickItemId = quickId,
                blockId = blockId
            )
            intent.removeExtra(NotificationChannels.EXTRA_QUICK_ITEM_ID)
            intent.removeExtra(NotificationChannels.EXTRA_BLOCK_ID)
        }
    }
}
