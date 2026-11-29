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
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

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
        KidFortTopBar(title = stringResource(R.string.protected_on))
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.this_phone_is_protected_ask_a_parent_if_you_n), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(24.dp))
            ProgressRing(
                fraction = ScreenTime.progressFraction(limit, state.usedMinutesToday, child?.rewardMinutesToday ?: 0),
                centreText = ScreenTime.formatMinutes(state.remainingMinutes),
                label = stringResource(R.string.time_remaining)
            )
            Spacer(Modifier.height(24.dp))
            GlassCard {
                Text(stringResource(R.string.live_view), style = MaterialTheme.typography.titleMedium)
                Text(liveViewStatusText(state.liveViewStatus), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.if_your_parent_asks_to_see_your_screen_androi), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                if (state.liveViewStatus == LiveViewStatus.SHARING) {
                    OutlineButton(text = stringResource(R.string.stop_screen_sharing), onClick = {
                        ScreenMirrorService.stop(context)
                        viewModel.setLiveViewStatus(LiveViewStatus.NOT_REQUESTED)
                    })
                } else {
                    GradientButton(text = stringResource(R.string.start_screen_sharing), onClick = {
                        captureLauncher.launch(ScreenMirror.captureIntent(context))
                    })
                }
            }
            Spacer(Modifier.height(24.dp))
            GlassCard {
                Text(stringResource(R.string.blocked_apps), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.if_an_app_is_blocked_you_will_see_a_screen_th), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(text = stringResource(R.string.sos), onClick = { viewModel.addSosAlert() })
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = stringResource(R.string.parent_mode), onClick = onParentMode)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.parent_mode_opens_only_with_the_parent_pin_or), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.sos_alerts_the_parent_on_this_phone_with_a_no), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            if (state.isLocked) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.this_phone_is_locked_by_your_parent), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Block screen shown when a blocked app is opened (PRD FR-16). */
@Composable
fun BlockScreenContent(appName: String, reasonText: String? = null, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        KidFortTopBar(title = stringResource(R.string.blocked))
        Column(modifier = Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(48.dp))
            Text(stringResource(R.string.blocked_app), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.0_is_blocked_by_your_parent_please_ask_a_pare, appName), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            if (reasonText != null) {
                Spacer(Modifier.height(8.dp))
                Text(reasonText, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(text = stringResource(R.string.back), onClick = onBack)
        }
    }
}
