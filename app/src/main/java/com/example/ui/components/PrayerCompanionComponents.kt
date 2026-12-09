package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CompanionEventType
import com.example.domain.CompanionPrayer
import com.example.domain.CompanionSurfaceEvent
import com.example.domain.DailyPrayerSummary
import com.example.domain.PrayerCheckInStatus
import com.example.domain.WeeklyPrayerSummary
import com.example.ui.theme.AmiriFont

@Composable
fun PrayerCompanionBanner(
    event: CompanionSurfaceEvent,
    onConfirm: () -> Unit,
    onSnooze: (Int) -> Unit,
    onSkip: () -> Unit,
    onOpenSchedule: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPrep = event.type == CompanionEventType.NEXT_PRAYER_PREP
    val accentColor = if (isPrep) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val containerColor = if (isPrep) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.86f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .luxurySpecularBorder(cornerRadius = 22.dp, emphasis = 1.2f)
            .testTag("prayer_companion_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            if (isPrep) Icons.Default.Schedule else Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            event.titleAr,
                            fontFamily = AmiriFont,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            event.messageAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("companion_banner_dismiss_btn")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "إغلاق التنبيه",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isPrep) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenSchedule,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("companion_prep_open_schedule_btn")
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مواقيت الصلاة", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("companion_prep_dismiss_btn")
                    ) {
                        Text("تجاهل")
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("companion_confirm_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نعم، صليت", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSkip,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.75f)
                                .heightIn(min = 48.dp)
                                .testTag("companion_skip_btn")
                        ) {
                            Text("تخطي", maxLines = 1)
                        }
                    }

                    if (event.canSnooze) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "سأصلي بعد قليل:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            FilledTonalButton(
                                onClick = { onSnooze(10) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("companion_snooze_10_btn")
                            ) {
                                Text("بعد ١٠ د", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = { onSnooze(15) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("companion_snooze_15_btn")
                            ) {
                                Text("بعد ١٥ د", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompanionFeedbackStrip(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = sanctuaryEnterTransition(),
        exit = sanctuaryExitTransition(),
        modifier = modifier
    ) {
        if (!message.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_feedback_strip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        message,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "إخفاء الرسالة",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyWeeklyPrayerSummaryCard(
    todaySummary: DailyPrayerSummary,
    weeklySummary: WeeklyPrayerSummary,
    onOpenReminderCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(com.example.ui.theme.SanctuarySpacing.md),
            verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.SanctuarySpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "رفيق الصلاة والتذكير اليومي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "سجل متابعة خاص (${todaySummary.confirmedCount}/٥ اليوم • ${weeklySummary.totalConfirmedInWeek}/٣٥ هذا الأسبوع)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(com.example.ui.theme.SanctuarySpacing.xs))
                Surface(
                    shape = RoundedCornerShape(com.example.ui.theme.SanctuaryRadius.sm),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(com.example.ui.theme.SanctuaryRadius.sm))
                        .clickable(onClick = onOpenReminderCenter)
                        .testTag("open_audio_reminder_center_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "فتح مركز التذكيرات الصوتية",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "مركز التذكيرات",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompanionPrayer.entries.forEach { prayer ->
                    val st = todaySummary.perPrayerStatus[prayer.key] ?: PrayerCheckInStatus.UNCONFIRMED
                    val pillColor = when (st) {
                        PrayerCheckInStatus.USER_CONFIRMED -> MaterialTheme.colorScheme.primaryContainer
                        PrayerCheckInStatus.DEFERRED -> MaterialTheme.colorScheme.secondaryContainer
                        PrayerCheckInStatus.SKIPPED -> MaterialTheme.colorScheme.surfaceVariant
                        PrayerCheckInStatus.UNCONFIRMED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    }
                    val iconTint = when (st) {
                        PrayerCheckInStatus.USER_CONFIRMED -> MaterialTheme.colorScheme.primary
                        PrayerCheckInStatus.DEFERRED -> MaterialTheme.colorScheme.secondary
                        PrayerCheckInStatus.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                        PrayerCheckInStatus.UNCONFIRMED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f)
                    }
                    val statusIcon = when (st) {
                        PrayerCheckInStatus.USER_CONFIRMED -> Icons.Default.CheckCircle
                        PrayerCheckInStatus.DEFERRED -> Icons.Default.Schedule
                        PrayerCheckInStatus.SKIPPED -> Icons.Default.RemoveCircleOutline
                        PrayerCheckInStatus.UNCONFIRMED -> Icons.Default.RadioButtonUnchecked
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(com.example.ui.theme.SanctuaryRadius.sm))
                            .background(pillColor)
                            .border(0.6.dp, iconTint.copy(alpha = 0.34f), RoundedCornerShape(com.example.ui.theme.SanctuaryRadius.sm))
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Icon(
                            statusIcon,
                            contentDescription = "${prayer.nameAr}: ${st.labelAr}",
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            prayer.nameAr,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val weekProgress = (weeklySummary.totalConfirmedInWeek.toFloat() / weeklySummary.totalPossibleInWeek.coerceAtLeast(1))
                .coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { weekProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}
