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
        setContent {
            KidFortTheme {
                BlockScreenContent(appName = appName, onBack = { finish() })
            }
        }
    }
}
