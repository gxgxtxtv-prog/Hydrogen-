package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.SanctuaryRadius
import com.example.ui.theme.SanctuarySpacing

/**
 * Checks whether system animations are reduced/disabled via ANIMATOR_DURATION_SCALE or TRANSITION_ANIMATION_SCALE.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val animatorScale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            val transitionScale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.TRANSITION_ANIMATION_SCALE,
                1f
            )
            animatorScale <= 0f || transitionScale <= 0f
        }.getOrDefault(false)
    }
}

@Composable
fun sanctuaryMotionMillis(durationMs: Int = 200): Int {
    return if (rememberReducedMotionEnabled()) 0 else durationMs.coerceIn(0, 260)
}

@Composable
fun sanctuaryEnterTransition(durationMs: Int = 180): EnterTransition {
    return if (rememberReducedMotionEnabled()) EnterTransition.None
    else fadeIn(tween(durationMs.coerceIn(0, 240))) + expandVertically(tween(durationMs.coerceIn(0, 240)))
}

@Composable
fun sanctuaryExitTransition(durationMs: Int = 160): ExitTransition {
    return if (rememberReducedMotionEnabled()) ExitTransition.None
    else fadeOut(tween(durationMs.coerceIn(0, 220))) + shrinkVertically(tween(durationMs.coerceIn(0, 220)))
}

/**
 * Editorial sanctuary top header matching Home & Library aesthetic:
 * Amiri serif display title + champagne brass subtitle + 48dp circular glass action orbs.
 */
@Composable
fun SanctuaryScreenHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    backTestTag: String? = null,
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SanctuarySpacing.sm),
            modifier = Modifier.weight(1f)
        ) {
            if (onBackClick != null) {
                SanctuaryOrbButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "العودة",
                    onClick = onBackClick,
                    testTag = backTestTag
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = AmiriFont,
                    fontSize = 26.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(SanctuarySpacing.xs))
        Row(
            horizontalArrangement = Arrangement.spacedBy(SanctuarySpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            content = trailingActions
        )
    }
}

/**
 * 48dp tactile circular glass action orb with hairline milled border.
 */
@Composable
fun SanctuaryOrbButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    testTag: String? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.48f)
            .luxurySpecularBorder(cornerRadius = SanctuaryRadius.xl)
            .clip(CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                enabled = enabled && !isLoading,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

data class SanctuarySegmentItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

/**
 * Milled capsule segmented switcher replacing stock FilterChips for primary sub-views.
 */
@Composable
fun <T> SanctuarySegmentedBar(
    items: List<SanctuarySegmentItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val animDuration = sanctuaryMotionMillis(200)
    Surface(
        shape = RoundedCornerShape(SanctuaryRadius.lg),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .luxurySpecularBorder(cornerRadius = SanctuaryRadius.lg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(SanctuarySpacing.xxs)
        ) {
            items.forEach { item ->
                val isSelected = item.value == selected
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(animDuration),
                    label = "segBg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(animDuration),
                    label = "segFg"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(bgColor)
                        .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier)
                        .clickable(role = Role.Tab) { onSelect(item.value) }
                        .padding(horizontal = SanctuarySpacing.xs, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified 22dp pill search bar matching LibraryScreen.
 */
@Composable
fun SanctuarySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "مسح البحث"
                    )
                }
            }
        },
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )
}

/**
 * Editorial section divider header with vertical champagne-brass rule.
 */
@Composable
fun SanctuarySectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(17.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.secondary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        trailing?.invoke()
    }
}

/**
 * Architectural sanctuary container surface with precision milled specular edge.
 */
@Composable
fun SanctuarySurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    emphasis: Float = 1f,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .luxurySpecularBorder(cornerRadius = cornerRadius, emphasis = emphasis)
    ) {
        Column(content = content)
    }
}

/**
 * Calm hairline-outlined group container for structured lists, settings, and forms.
 * Keeps visual weight quiet compared to featured focal cards.
 */
@Composable
fun SanctuaryOutlinedGroup(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = SanctuaryRadius.md,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

/**
 * Quiet hairline divider used between editorial index rows and preference items.
 */
@Composable
fun SanctuaryHairlineDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = 0.dp,
    insetEnd: Dp = 0.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart, end = insetEnd),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    )
}

/**
 * Tactile 48dp-minimum filter/selection chip with consistent sanctuary typography and border contrast.
 */
@Composable
fun SanctuaryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useSecondaryAccent: Boolean = false
) {
    val activeBg = if (useSecondaryAccent) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val activeFg = if (useSecondaryAccent) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val borderColor = when {
        selected && useSecondaryAccent -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeBg else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Subtle editorial canvas backdrop calibrated per theme (zero harsh saturation wash).
 */
@Composable
fun sanctuaryCanvasBackdrop(): androidx.compose.ui.graphics.Brush {
    val bg = MaterialTheme.colorScheme.background
    val tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.10f)
    return remember(bg, tint) {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(bg, tint, bg)
        )
    }
}

