package io.appfactory.solararc

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.solararc.platform.AppLocaleManager
import io.appfactory.solararc.ui.AppRoot
import io.appfactory.solararc.ui.SolarArcTab

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableStateOf(SolarArcTab.TODAY)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedTab = resolveTabFromIntent(intent)
        setContent {
            AppRoot(initialTab = requestedTab)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestedTab = resolveTabFromIntent(intent)
    }

    private fun resolveTabFromIntent(intent: Intent?): SolarArcTab = when (intent?.action) {
        "io.appfactory.solararc.action.OPEN_COMPASS" -> SolarArcTab.COMPASS
        "io.appfactory.solararc.action.OPEN_TOOLS" -> SolarArcTab.TOOLS
        else -> SolarArcTab.TODAY
    }
}
