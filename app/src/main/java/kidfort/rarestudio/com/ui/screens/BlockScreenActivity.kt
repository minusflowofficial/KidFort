package kidfort.rarestudio.com.ui.screens

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import kidfort.rarestudio.com.ui.theme.KidFortTheme
import kidfort.rarestudio.com.R

/** Activity for the block screen. Launched when a blocked app is opened. */
class BlockScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A proper full-screen popup: show even over the lock
        // screen and wake the screen, so the person opening the
        // blocked app sees at once that it is blocked, instead of
        // a notification in the shade.
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        val appName = intent.getStringExtra("app_name") ?: getString(R.string.this_app)
        val headline = intent.getStringExtra("headline")
        val reasonText = intent.getStringExtra("reason_text")
        val detail = intent.getStringExtra("detail")
        // Back must never return to the blocked app: it sends the
        // child to the launcher home screen instead. The old
        // version only called finish, which revealed the blocked
        // app underneath until the watch service re-showed this
        // screen up to 3 seconds later.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })
        setContent {
            KidFortTheme {
                BlockScreenContent(appName = appName, headline = headline, reasonText = reasonText, detail = detail, onBack = { goHome() })
            }
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }
}
