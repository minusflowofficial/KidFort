package kidfort.rarestudio.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.ui.components.KidFortWordmark

// Maintenance screen, layout cloned from RareVid's
// MaintenanceScreen.kt: black canvas with a top-to-bottom vignette,
// a full-width diagonal caution-tape barrier with two crossed bands
// and a locked padlock medallion, then a centred card with a title,
// a message, a white pill Retry button (or a checking state), and a
// muted "KidFort" footer. KidFort text only; no RareVid branding.
// Back is blocked on this screen, like RareVid.
private val MaintenanceYellowDim = Color(0xFFB89212)
private val MaintenanceYellow = Color(0xFFF5C518)
private val MaintenanceCard = Color(0xFF121215)
private val MaintenanceHairline = Color(0x14FFFFFF)
private val MaintenanceGrey = Color(0xFFA1A1AA)
private val MaintenanceMuted = Color(0xFF63636B)
private val MaintenanceVignetteTop = Color(0xFF141418)
private val MaintenanceCanvas = Color(0xFF09090B)

/** One caution-tape band: a yellow ribbon with 45 degree black diagonal stripes and black trim. */
@Composable
private fun CautionBand(
    color: Color,
    heightDp: Int,
    angleDegrees: Float,
    slideFromLeft: Boolean,
    visible: Boolean,
    delay: Int
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            animationSpec = tween(250, delayMillis = delay),
            initialOffsetX = { fullWidth -> if (slideFromLeft) -fullWidth else fullWidth }
        ) + fadeIn(animationSpec = tween(250, delayMillis = delay))
    ) {
        Box(
            modifier = Modifier
                .width(1200.dp)
                .height(heightDp.dp)
                .rotate(angleDegrees)
                .shadow(8.dp, RoundedCornerShape(0.dp))
                .background(color)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spacing = 28.dp.toPx()
                val stroke = 12.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        Color.Black,
                        Offset(x, -10f),
                        Offset(x + size.height, size.height + 10f),
                        strokeWidth = stroke
                    )
                    x += spacing
                }
                val trim = 3.dp.toPx()
                drawLine(Color.Black, Offset(0f, 2f), Offset(size.width, 2f), strokeWidth = trim)
                drawLine(
                    Color.Black,
                    Offset(0f, size.height - 2f),
                    Offset(size.width, size.height - 2f),
                    strokeWidth = trim
                )
            }
        }
    }
}

@Composable
fun MaintenanceScreen(
    message: String = stringResource(R.string.kidfort_is_under_maintenance_right_now_please),
    isChecking: Boolean = false,
    onRetry: () -> Unit = {}
) {
    // Back is blocked on this screen, like RareVid.
    BackHandler(enabled = true) { }
    var visible by remember { mutableStateOf(false) }
    val medallionScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.8f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "maintenance_medallion_scale"
    )
    LaunchedEffect(Unit) { visible = true }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaintenanceVignetteTop, MaintenanceCanvas)))
    ) {
        // Hero: 260.dp tall diagonal caution-tape barrier, two crossed
        // bands, locked padlock medallion centred on top of them.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            CautionBand(
                color = MaintenanceYellowDim,
                heightDp = 42,
                angleDegrees = 8f,
                slideFromLeft = true,
                visible = visible,
                delay = 0
            )
            CautionBand(
                color = MaintenanceYellow,
                heightDp = 48,
                angleDegrees = -9f,
                slideFromLeft = false,
                visible = visible,
                delay = 50
            )
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .scale(medallionScale)
                    .clip(CircleShape)
                    .border(2.dp, MaintenanceYellow, CircleShape)
                    .background(MaintenanceCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.locked),
                    tint = Color.White,
                    modifier = Modifier.size(52.dp)
                )
            }
        }
        // Bottom content card: centred title, message, Retry button.
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(250, delayMillis = 150)) +
                slideInVertically(
                    animationSpec = tween(250, delayMillis = 150),
                    initialOffsetY = { it / 4 }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaintenanceHairline, RoundedCornerShape(24.dp))
                    .background(MaintenanceCard)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.under_maintenance),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaintenanceGrey,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    if (isChecking) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.checking_status),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaintenanceGrey
                            )
                        }
                    } else {
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                stringResource(R.string.retry),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(250, delayMillis = 300))
        ) {
            // Item 38: wordmark footer, "Kid" muted and "Fort" red.
            Box(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                KidFortWordmark(
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                        fontSize = 12.sp
                    ),
                    kidColor = MaintenanceMuted
                )
            }
        }
    }
}
