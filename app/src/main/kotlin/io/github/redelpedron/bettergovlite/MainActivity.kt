package io.github.redelpedron.bettergovlite

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import io.github.redelpedron.bettergovlite.ui.BetterGovLiteAppUi
import io.github.redelpedron.bettergovlite.ui.common.LocalOfflineData
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light bars with dark icons, matching the white header and bottom bar.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val app = application as BetterGovLiteApp
        setContent {
            BetterGovLiteTheme {
                CompositionLocalProvider(LocalOfflineData provides app.offline) {
                    BetterGovLiteAppUi(app.api)
                }
            }
        }
    }
}
