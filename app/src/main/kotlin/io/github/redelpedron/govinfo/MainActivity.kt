package io.github.redelpedron.govinfo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.redelpedron.govinfo.ui.GovInfoAppUi
import io.github.redelpedron.govinfo.ui.theme.GovInfoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val api = (application as GovInfoApp).api
        setContent {
            GovInfoTheme {
                GovInfoAppUi(api)
            }
        }
    }
}
