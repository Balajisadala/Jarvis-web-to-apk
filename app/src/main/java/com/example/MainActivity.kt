package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.example.data.configureAppCheck
import com.example.service.NotificationHelper
import com.example.ui.JarvisAppRoot
import com.example.ui.theme.JarvisTheme

class MainActivity : FragmentActivity() {

    private var sharedTextState by mutableStateOf<String?>(null)
    private var requestedModuleState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannels(this)
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            JarvisTheme {
                JarvisAppRoot(
                    sharedTextFromIntent = sharedTextState,
                    requestedModuleRoute = requestedModuleState,
                    onClearIntentExtras = {
                        sharedTextState = null
                        requestedModuleState = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                sharedTextState = shared
            }
        }
        val targetModule = intent.getStringExtra(NotificationHelper.EXTRA_NAVIGATE_MODULE)
        if (!targetModule.isNullOrBlank()) {
            requestedModuleState = targetModule
        }
    }
}
