package io.github.redelpedron.bettergovlite

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.redelpedron.bettergovlite.ui.BetterGovLiteAppUi
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The header is always navy, so status bar icons stay light.
        // Light bars with dark icons, matching the white header and bottom bar.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val api = (application as BetterGovLiteApp).api
        setContent {
            BetterGovLiteTheme {
                BetterGovLiteAppUi(api)
            }
        }
    }
}
