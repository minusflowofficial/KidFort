package kidfort.rarestudio.com.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import kidfort.rarestudio.com.ui.theme.KidFortTheme

/** Activity for the block screen. Launched when a blocked app is opened. */
class BlockScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appName = intent.getStringExtra("app_name") ?: "This app"
        val reasonText = intent.getStringExtra("reason_text")
        setContent {
            KidFortTheme {
                BlockScreenContent(appName = appName, reasonText = reasonText, onBack = { finish() })
            }
        }
    }
}
