package kidfort.rarestudio.com.ui.screens

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.MainActivity
import kidfort.rarestudio.com.enforcement.BiometricUnlock
import kidfort.rarestudio.com.ui.theme.KidFortTheme
import kidfort.rarestudio.com.util.PinSecurity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Activity for the block screen. Launched when a blocked app is opened. */
class BlockScreenActivity : FragmentActivity() {
    private var storedPinHash: String? = null
    private var storedPinSalt: String? = null
    private var parentUnlock = false
    // State, so the PIN section appears once the stored hash has
    // loaded. A plain var would never recompose the content.
    private val pinSetState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Round 14 item 96: screenshots are allowed in KidFort,
        // so the parent can send a screenshot of any problem.
        // No FLAG_SECURE is set anywhere in the app; clear it
        // here as well, so it can never be on in this window.
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // A proper full-screen popup: show even over the lock
        // screen and wake the screen, so the person opening the
        // blocked app sees at once that it is blocked, instead of
        // a notification in the shade.
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        val appName = intent.getStringExtra("app_name") ?: getString(R.string.this_app)
        val appPackage = intent.getStringExtra("app_package")
        val headline = intent.getStringExtra("headline")
        val reasonText = intent.getStringExtra("reason_text")
        val detail = intent.getStringExtra("detail")
        parentUnlock = intent.getBooleanExtra("parent_unlock", false)
        // Round 9 item 57: a parent-only lock has no back or Home
        // escape. Back does nothing while the lock is latched, so
        // the child cannot walk around the lock with the back
        // button. Home is covered by the watch service, which
        // re-shows this screen the moment any app opens while the
        // latch is set. Only the parent PIN or fingerprint below
        // clears the latch.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!parentUnlock) goHome()
            }
        })
        lifecycleScope.launch {
            try {
                val prefs = KidFortPreferences(applicationContext)
                storedPinHash = prefs.pinHash.first()
                storedPinSalt = prefs.pinSalt.first()
                pinSetState.value = storedPinHash != null
            } catch (e: Exception) { /* No PIN stored: the screen says so. */ }
        }
        setContent {
            KidFortTheme {
                BlockScreenContent(
                    appName = appName,
                    headline = headline,
                    reasonText = reasonText,
                    detail = detail,
                    onBack = { goHome() },
                    appPackage = appPackage,
                    parentUnlock = parentUnlock,
                    pinSet = pinSetState.value,
                    onUnlockPin = { pin, onResult -> tryUnlockWithPin(pin, onResult) },
                    onUnlockBiometric = { tryUnlockWithBiometric() },
                    onOpenAlerts = { openAlerts() }
                )
            }
        }
    }

    /** Round 9 item 57: parent PIN unlock. Clears the Bedtime / Study lock latch on success. */
    private fun tryUnlockWithPin(pin: String, onResult: (Boolean, String?) -> Unit) {
        val hash = storedPinHash
        val salt = storedPinSalt
        if (hash == null || salt == null) {
            onResult(false, getString(R.string.lock_no_pin_set))
            return
        }
        if (!PinSecurity.isValidPin(pin)) {
            onResult(false, getString(R.string.enter_a_4_digit_pin))
            return
        }
        if (PinSecurity.verifyPin(pin, salt, hash)) {
            lifecycleScope.launch {
                try {
                    KidFortPreferences(applicationContext).clearLockLatch()
                } catch (e: Exception) { /* Latch already clear. */ }
                onResult(true, null)
                goHome()
            }
        } else {
            onResult(false, getString(R.string.lock_wrong_pin))
        }
    }

    /** Round 9 item 57: parent fingerprint or face unlock. Clears the latch on success. */
    private fun tryUnlockWithBiometric() {
        if (!BiometricUnlock.canUseBiometrics(this)) return
        BiometricUnlock.prompt(
            this,
            onSuccess = {
                lifecycleScope.launch {
                    try {
                        KidFortPreferences(applicationContext).clearLockLatch()
                    } catch (e: Exception) { /* Latch already clear. */ }
                    goHome()
                }
            },
            onError = { /* Wrong finger or cancelled: the lock stays on. */ }
        )
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }

    /**
     * Round 10 item 72: the bell on the block screen opens the
     * Alerts screen. MainActivity reads the "open_screen" extra
     * and navigates to Alerts after its start routing, so the
     * bell works even when the app has to pass the PIN screen
     * first.
     */
    private fun openAlerts() {
        val alerts = Intent(this, MainActivity::class.java).apply {
            putExtra("open_screen", "alerts")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(alerts)
        finish()
    }
}
