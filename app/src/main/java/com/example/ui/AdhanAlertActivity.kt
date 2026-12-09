package com.example.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.domain.AdhanCatalog
import com.example.service.AdhanAudioService
import com.example.service.AdhanPlaybackBus
import com.example.service.AdhanPlaybackState
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.HidayatTheme

object AdhanAlertLauncher {
    fun buildIntent(
        context: Context,
        prayerName: String,
        prayerTime: String,
        muezzinName: String,
        isPreReminder: Boolean,
        preMinutes: Int = 0
    ): Intent {
        return Intent(context, AdhanAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(AdhanAlertActivity.EXTRA_MUEZZIN_NAME, muezzinName)
            putExtra(AdhanAlertActivity.EXTRA_IS_PRE_REMINDER, isPreReminder)
            putExtra(AdhanAlertActivity.EXTRA_PRE_MINUTES, preMinutes)
        }
    }

    fun launchIfOverlayAllowed(
        context: Context,
        prayerName: String,
        prayerTime: String,
        muezzinName: String,
        isPreReminder: Boolean,
        preMinutes: Int = 0,
        forceTry: Boolean = false
    ) {
        val canOverlay = Settings.canDrawOverlays(context)
        if (!canOverlay && !forceTry) return
        try {
            context.startActivity(
                buildIntent(context, prayerName, prayerTime, muezzinName, isPreReminder, preMinutes)
            )
        } catch (_: Exception) {
        }
    }
}

class AdhanAlertActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PRAYER_NAME = "alert_prayer_name"
        const val EXTRA_PRAYER_TIME = "alert_prayer_time"
        const val EXTRA_MUEZZIN_NAME = "alert_muezzin_name"
        const val EXTRA_IS_PRE_REMINDER = "alert_is_pre_reminder"
        const val EXTRA_PRE_MINUTES = "alert_pre_minutes"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenWindow()
        enableEdgeToEdge()

        val initialPrayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val initialPrayerTime = intent?.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
        val initialMuezzinName = intent?.getStringExtra(EXTRA_MUEZZIN_NAME) ?: "الأذان"
        val initialIsPreReminder = intent?.getBooleanExtra(EXTRA_IS_PRE_REMINDER, false) ?: false
        val initialPreMinutes = intent?.getIntExtra(EXTRA_PRE_MINUTES, 10) ?: 10

        setContent {
            val playback by AdhanPlaybackBus.state.collectAsStateWithLifecycle()
            HidayatTheme(themeMode = 2) {
                AdhanAlertOverlayScreen(
                    playback = playback,
                    fallbackPrayerName = initialPrayerName,
                    fallbackPrayerTime = initialPrayerTime,
                    fallbackMuezzinName = initialMuezzinName,
                    fallbackIsPreReminder = initialIsPreReminder,
                    fallbackPreMinutes = initialPreMinutes,
                    onStopAndClose = {
                        AdhanAudioService.stopAdhan(this)
                        finish()
                    },
                    onOpenMainAdhan = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra("open_adhan", true)
                            }
                        )
                        finish()
                    },
                    onDismiss = {
                        AdhanPlaybackBus.dismissAfterAdhanDuaCard()
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
internal fun AdhanAlertOverlayScreen(
    playback: AdhanPlaybackState,
    fallbackPrayerName: String,
    fallbackPrayerTime: String,
    fallbackMuezzinName: String,
    fallbackIsPreReminder: Boolean,
    fallbackPreMinutes: Int,
    onStopAndClose: () -> Unit,
    onOpenMainAdhan: () -> Unit,
    onDismiss: () -> Unit
) {
    var playbackDidStart by remember { mutableStateOf(playback.isPlaying || playback.isBuffering) }
    LaunchedEffect(playback.isPlaying, playback.isBuffering, playback.errorMessage) {
        if (playback.isPlaying || playback.isBuffering) {
            playbackDidStart = true
        } else if (playbackDidStart && playback.errorMessage == null) {
            onDismiss()
        }
    }

    val isPre = playback.isPreReminder || (fallbackIsPreReminder && !playback.isPlaying)
    val isDuaStage = playback.isPlayingDua
    val prayerName = playback.prayerName.ifBlank { fallbackPrayerName }
    val prayerTime = playback.prayerTime.ifBlank { fallbackPrayerTime }
    val muezzinName = playback.muezzinName.ifBlank { fallbackMuezzinName }

    val reducedMotion = rememberReducedMotionEnabled()
    val pulseScaleState: State<Float>? = if (playback.isPlaying && !reducedMotion) {
        val pulseTransition = rememberInfiniteTransition(label = "adhanOverlayPulse")
        pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "pulse"
        )
    } else {
        null
    }

    val obsidianBg = MaterialTheme.colorScheme.background
    val slateMid = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    val jadeColor = MaterialTheme.colorScheme.primary
    val brassColor = MaterialTheme.colorScheme.secondary
    val creamText = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(obsidianBg, slateMid, obsidianBg)
                )
            )
            .islamicGeometricWatermark(brassColor, lineAlpha = 0.06f)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(134.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(
                        color = brassColor.copy(alpha = 0.20f),
                        radius = r - 4.dp.toPx(),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawCircle(
                        color = jadeColor.copy(alpha = 0.25f),
                        radius = r - 12.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            val s = pulseScaleState?.value ?: 1f
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .luxurySpecularBorder(cornerRadius = 48.dp, emphasis = 1.5f)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        imageVector = when {
                            isPre -> Icons.Default.Upcoming
                            isDuaStage -> Icons.Default.AutoAwesome
                            else -> Icons.Default.Campaign
                        },
                        contentDescription = null,
                        tint = brassColor,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.luxurySpecularBorder(cornerRadius = 50.dp)
            ) {
                Text(
                    text = when {
                        isPre -> "تنبيه اقتراب الصلاة"
                        isDuaStage -> "دعاء ما بعد الأذان"
                        else -> "نداء الحق • الأذان"
                    },
                    color = brassColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            Text(
                text = when {
                    isPre -> if (prayerName.startsWith("اقتربت")) prayerName else "اقتربت صلاة $prayerName"
                    isDuaStage -> "الشيخ محمد متولي الشعراوي"
                    else -> "حان الآن وقت صلاة $prayerName"
                },
                fontFamily = AmiriFont,
                fontSize = 34.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Bold,
                color = creamText,
                textAlign = TextAlign.Center
            )

            if (prayerTime.isNotBlank()) {
                Text(
                    text = if (isPre) "الموعد: $prayerTime (متبقي $fallbackPreMinutes د)" else "الموعد: $prayerTime",
                    style = MaterialTheme.typography.titleMedium,
                    color = brassColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .luxurySpecularBorder(cornerRadius = 26.dp, emphasis = 1.3f)
            ) {
                Column(
                    modifier = Modifier
                        .islamicGeometricWatermark(jadeColor, lineAlpha = 0.05f)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isDuaStage) {
                        Text(
                            text = AdhanCatalog.AFTER_ADHAN_DUA,
                            fontFamily = AmiriFont,
                            fontSize = 22.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = creamText,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = AdhanCatalog.AFTER_ADHAN_VIRTUE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    } else if (isPre) {
                        Text(
                            text = "استعد للصلاة بالوضوء والسكينة والذكر",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = creamText,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "المؤذن: $muezzinName",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = creamText,
                            textAlign = TextAlign.Center
                        )
                    }

                    val statusText = playback.errorMessage ?: playback.sourceLabel
                    if (statusText.isNotBlank()) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (playback.errorMessage != null) MaterialTheme.colorScheme.error else brassColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (playback.isPlaying) {
                    Button(
                        onClick = onStopAndClose,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("overlay_stop_adhan_btn")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إيقاف الصوت وإغلاق", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenMainAdhan,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("فتح هداية", color = creamText, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("إغلاق النافذة", color = brassColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
