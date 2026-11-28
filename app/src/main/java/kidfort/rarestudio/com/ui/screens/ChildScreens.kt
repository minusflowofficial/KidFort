package kidfort.rarestudio.com.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.enforcement.LiveViewStatus
import kidfort.rarestudio.com.enforcement.ScreenMirror
import kidfort.rarestudio.com.enforcement.ScreenMirrorService
import kidfort.rarestudio.com.enforcement.liveViewStatusText
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.components.ProgressRing
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.ScreenTime

/** Child Mode protected screen (PRD FR-02). Visible and transparent. */
@Composable
fun ChildHomeScreen(viewModel: KidFortViewModel, onParentMode: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    val limit = child?.dailyLimitMinutes ?: 120
    val context = LocalContext.current
    val captureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            ScreenMirrorService.start(context)
            viewModel.setLiveViewStatus(LiveViewStatus.SHARING)
        } else {
            viewModel.setLiveViewStatus(LiveViewStatus.DECLINED)
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        KidFortTopBar(title = "KidFort is on")
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This phone is protected. Ask a parent if you need more time.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(24.dp))
            ProgressRing(
                fraction = ScreenTime.progressFraction(limit, state.usedMinutesToday, child?.rewardMinutesToday ?: 0),
                centreText = ScreenTime.formatMinutes(state.remainingMinutes),
                label = "time remaining"
            )
            Spacer(Modifier.height(24.dp))
            GlassCard {
                Text("Live View", style = MaterialTheme.typography.titleMedium)
                Text(liveViewStatusText(state.liveViewStatus), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text("If your parent asks to see your screen, Android shows a screen-share prompt on this phone. Nothing is shared until you accept it.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                if (state.liveViewStatus == LiveViewStatus.SHARING) {
                    OutlineButton(text = "Stop screen sharing", onClick = {
                        ScreenMirrorService.stop(context)
                        viewModel.setLiveViewStatus(LiveViewStatus.NOT_REQUESTED)
                    })
                } else {
                    GradientButton(text = "Start screen sharing", onClick = {
                        captureLauncher.launch(ScreenMirror.captureIntent(context))
                    })
                }
            }
            Spacer(Modifier.height(24.dp))
            GlassCard {
                Text("Blocked apps", style = MaterialTheme.typography.titleMedium)
                Text("If an app is blocked, you will see a screen that names the app and asks you to talk to a parent.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(text = "SOS: I need help", onClick = { viewModel.addSosAlert() })
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = "Parent Mode", onClick = onParentMode)
            Spacer(Modifier.height(12.dp))
            Text("Parent Mode opens only with the parent PIN or biometrics.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(12.dp))
            Text("SOS alerts the parent on this phone with a notification and an entry in Alerts, and is queued for sync to the parent phone. Remote delivery needs the backend.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            if (state.isLocked) {
                Spacer(Modifier.height(16.dp))
                Text("This phone is locked by your parent.", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Block screen shown when a blocked app is opened (PRD FR-16). */
@Composable
fun BlockScreenContent(appName: String, reasonText: String? = null, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        KidFortTopBar(title = "Blocked")
        Column(modifier = Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(48.dp))
            Text("This app is blocked", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text("$appName is blocked by your parent. Please ask a parent if you need it.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            if (reasonText != null) {
                Spacer(Modifier.height(8.dp))
                Text(reasonText, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(text = "Back", onClick = onBack)
        }
    }
}
