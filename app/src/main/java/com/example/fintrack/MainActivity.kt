package com.example.fintrack

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.fintrack.reminders.SubscriptionNotificationHelper
import com.example.fintrack.ui.navigation.FinTrackApp
import com.example.fintrack.ui.theme.FinTrackTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var openSubscriptionsRequest by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        handleIntent(intent)
        setContent {
            FinTrackTheme {
                FinTrackApp(
                    pendingOpenSubscriptionId = openSubscriptionsRequest,
                    onConsumeOpenSubscription = { openSubscriptionsRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(SubscriptionNotificationHelper.EXTRA_OPEN_SUBSCRIPTIONS, false) == true) {
            openSubscriptionsRequest =
                intent.getStringExtra(SubscriptionNotificationHelper.EXTRA_SUBSCRIPTION_ID) ?: ""
        }
    }
}
