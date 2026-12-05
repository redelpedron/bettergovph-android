package io.github.redelpedron.bettergovlite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.redelpedron.bettergovlite.ui.BetterGovLiteAppUi
import io.github.redelpedron.bettergovlite.ui.theme.BetterGovLiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val api = (application as BetterGovLiteApp).api
        setContent {
            BetterGovLiteTheme {
                BetterGovLiteAppUi(api)
            }
        }
    }
}
