package io.github.haykh.zham

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure geometric angle calculations for the Braun analog clock face (0° = 12 o'clock, clockwise).
 * Exposed internally so unit tests verify exact hand accuracy.
 */
internal object AnalogClockAngles {
    fun hourDegrees(
        hour24: Int,
        minute: Int,
        second: Int = 0,
    ): Float {
        val h12 = ((hour24 % 12) + 12) % 12
        return (h12 + minute / 60f + second / 3600f) * 30f
    }

    fun minuteDegrees(
        minute: Int,
        second: Int = 0,
    ): Float = (minute + second / 60f) * 6f

    fun secondDegrees(second: Int): Float = (second % 60) * 6f
}

/**
 * Tactile 2.5D sculpted matte instrument panel (Style C Braun horology aesthetic):
 * subtle elevation drop shadow, soft vertical bevel gradient, crisp top highlight rim.
 */
@Composable
fun BraunPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val braun = LocalBraunColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 650f),
        label = "braunPanelScale",
    )

    val panelModifier =
        modifier
            .scale(scale)
            .shadow(
                elevation = if (pressed && onClick != null) 1.dp else elevation,
                shape = shape,
                ambientColor = braun.shadowColor,
                spotColor = braun.shadowColor,
            ).clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(braun.panelTop, braun.panelBottom),
                ),
            ).border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(braun.bevelHighlight, braun.bevelShadow)),
                shape = shape,
            ).then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )

    Box(modifier = panelModifier, content = content)
}

/**
 * Recessed brushed-metal tray used for engraved tags, search boxes, and converter result bays.
 */
@Composable
fun BraunRecessedTray(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val braun = LocalBraunColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(braun.recessedSurface)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(braun.recessedBorderTop, braun.recessedBorderBottom)),
                    shape = shape,
                ),
        content = content,
    )
}

/**
 * Sculpted circular hardware button (used for +, Settings, Back, Close, Swap, Copy).
 */
@Composable
fun BraunCircleButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val braun = LocalBraunColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 680f),
        label = "braunCircleScale",
    )

    Box(
        modifier =
            modifier
                .size(size)
                .scale(scale)
                .shadow(
                    elevation = if (pressed) 1.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = braun.shadowColor,
                    spotColor = braun.shadowColor,
                ).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(braun.panelTop, braun.panelBottom)))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(braun.bevelHighlight, braun.bevelShadow)),
                    shape = CircleShape,
                ).clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Tactile sculpted pill button (used for Date chip, Set Time chip, "Now" pill).
 */
@Composable
fun BraunPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    emphasized: Boolean = false,
) {
    val braun = LocalBraunColors.current
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 650f),
        label = "braunPillScale",
    )
    val bgBrush =
        when {
            !enabled -> Brush.verticalGradient(listOf(braun.recessedSurface, braun.recessedSurface))
            emphasized ->
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                )
            else -> Brush.verticalGradient(listOf(braun.panelTop, braun.panelBottom))
        }
    val textColor =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            emphasized -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
        }

    Row(
        modifier =
            modifier
                .scale(scale)
                .shadow(
                    elevation = if (!enabled || pressed) 0.dp else 3.dp,
                    shape = shape,
                    ambientColor = braun.shadowColor,
                    spotColor = braun.shadowColor,
                ).clip(shape)
                .background(bgBrush)
                .border(
                    width = 1.dp,
                    brush =
                        if (emphasized) {
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.15f)))
                        } else {
                            Brush.verticalGradient(listOf(braun.bevelHighlight, braun.bevelShadow))
                        },
                    shape = shape,
                ).clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (emphasized) MaterialTheme.colorScheme.onPrimary else iconTint,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Signature Dieter Rams / Braun analog clock face rendered directly on Compose Canvas:
 * - Day face: matte white dial with charcoal precision hands
 * - Night face: matte charcoal dial (#1C1F24) with crisp white hands
 * - Optional Braun signal-orange second hand & center jewel cap on large dials
 */
@Composable
fun BraunAnalogDial(
    hour24: Int,
    minute: Int,
    second: Int,
    isDaytime: Boolean,
    showSecondHand: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val faceColor = if (isDaytime) Color(0xFFFFFFFF) else Color(0xFF1C1F24)
    val rimColor = if (isDaytime) Color(0xFFD2D6DE) else Color(0xFF333842)
    val majorTickColor = if (isDaytime) Color(0xFF1C1F24) else Color(0xFFE6E8EB)
    val minorTickColor = if (isDaytime) Color(0xFF9AA1AC) else Color(0xFF676F7D)
    val handColor = if (isDaytime) Color(0xFF16181D) else Color(0xFFF5F7FA)

    val hourDeg = AnalogClockAngles.hourDegrees(hour24, minute, if (showSecondHand) second else 0)
    val minuteDeg = AnalogClockAngles.minuteDegrees(minute, if (showSecondHand) second else 0)
    val secondDeg = AnalogClockAngles.secondDegrees(second)

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val isLarge = diameter >= 160f

        // Dial face & subtle precision rim
        drawCircle(color = faceColor, radius = radius, center = center)
        drawCircle(
            color = rimColor,
            radius = radius - 1f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = (diameter * 0.018f).coerceAtLeast(1.2f)),
        )

        // Precision tick marks: 60 ticks on large dials, 12 crisp ticks on mini dials
        val tickCount = if (isLarge) 60 else 12
        for (i in 0 until tickCount) {
            val isMajor = if (isLarge) i % 5 == 0 else true
            val isQuarter = if (isLarge) i % 15 == 0 else i % 3 == 0
            val angleRad = ((i * (360f / tickCount)) - 90f) * (PI / 180.0)
            val outerR = radius * 0.91f
            val innerR =
                when {
                    isLarge && isMajor -> radius * 0.78f
                    isLarge -> radius * 0.85f
                    isQuarter -> radius * 0.74f
                    else -> radius * 0.80f
                }
            val start = Offset(center.x + (cos(angleRad) * innerR).toFloat(), center.y + (sin(angleRad) * innerR).toFloat())
            val end = Offset(center.x + (cos(angleRad) * outerR).toFloat(), center.y + (sin(angleRad) * outerR).toFloat())
            drawLine(
                color = if (isMajor) majorTickColor else minorTickColor,
                start = start,
                end = end,
                strokeWidth =
                    when {
                        isLarge && isMajor -> (diameter * 0.018f).coerceAtLeast(2f)
                        isLarge -> (diameter * 0.009f).coerceAtLeast(1f)
                        isQuarter -> (diameter * 0.032f).coerceAtLeast(1.6f)
                        else -> (diameter * 0.022f).coerceAtLeast(1.1f)
                    },
                cap = StrokeCap.Round,
            )
        }

        // Helper for clock hand endpoints
        fun handPoint(
            degrees: Float,
            lengthFactor: Float,
        ): Offset {
            val rad = (degrees - 90f) * (PI / 180.0)
            val len = radius * lengthFactor
            return Offset(center.x + (cos(rad) * len).toFloat(), center.y + (sin(rad) * len).toFloat())
        }

        // Hour hand
        drawLine(
            color = handColor,
            start = center,
            end = handPoint(hourDeg, if (isLarge) 0.52f else 0.48f),
            strokeWidth = (diameter * if (isLarge) 0.044f else 0.068f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round,
        )

        // Minute hand
        drawLine(
            color = handColor,
            start = center,
            end = handPoint(minuteDeg, if (isLarge) 0.76f else 0.72f),
            strokeWidth = (diameter * if (isLarge) 0.032f else 0.052f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round,
        )

        // Signal-orange second hand (large dual-GMT dials)
        if (showSecondHand) {
            val tail = handPoint(secondDeg + 180f, 0.16f)
            val tip = handPoint(secondDeg, 0.82f)
            drawLine(
                color = accentColor,
                start = tail,
                end = tip,
                strokeWidth = (diameter * 0.017f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round,
            )
            drawCircle(color = accentColor, radius = (diameter * 0.048f).coerceAtLeast(4f), center = center)
        } else {
            drawCircle(color = handColor, radius = (diameter * 0.055f).coerceAtLeast(2.5f), center = center)
        }
    }
}

/**
 * Tactile 2-keycap Braun hardware bottom navigation bar (Style C signature).
 * Active keycap rises in sculpted ivory with a glowing signal-orange LED dot;
 * inactive keycap sits recessed in matte slate with high-contrast >= 5:1 text/icon.
 */
@Composable
fun BraunHardwareBottomBar(
    selectedRoute: String,
    clocksLabel: String,
    convertLabel: String,
    onSelectClocks: () -> Unit,
    onSelectConvert: () -> Unit,
) {
    val braun = LocalBraunColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(braun.bottomBarBg),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(braun.bevelShadow),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BraunHardwareNavKeycap(
                label = clocksLabel,
                icon = ZhamIcons.Clock,
                selected = selectedRoute == "clocks",
                onClick = onSelectClocks,
                modifier = Modifier.weight(1f),
            )
            BraunHardwareNavKeycap(
                label = convertLabel,
                icon = ZhamIcons.Convert,
                selected = selectedRoute == "convert",
                onClick = onSelectConvert,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BraunHardwareNavKeycap(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val braun = LocalBraunColors.current
    val shape = RoundedCornerShape(14.dp)
    val bgTop by animateColorAsState(
        targetValue = if (selected) braun.panelTop else braun.inactiveKeycap,
        animationSpec = tween(180),
        label = "keycapBgTop",
    )
    val bgBottom by animateColorAsState(
        targetValue = if (selected) braun.panelBottom else braun.inactiveKeycap,
        animationSpec = tween(180),
        label = "keycapBgBottom",
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else braun.inactiveKeycapText,
        animationSpec = tween(180),
        label = "keycapContentTint",
    )
    val elevation by animateDpAsState(
        targetValue = if (selected) 4.dp else 0.dp,
        animationSpec = tween(180),
        label = "keycapElevation",
    )
    val ledScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "keycapLedScale",
    )

    Box(
        modifier =
            modifier
                .height(48.dp)
                .shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = braun.shadowColor,
                    spotColor = braun.shadowColor,
                ).clip(shape)
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .border(
                    width = 1.dp,
                    brush =
                        if (selected) {
                            Brush.verticalGradient(listOf(braun.bevelHighlight, braun.bevelShadow))
                        } else {
                            Brush.verticalGradient(listOf(braun.recessedBorderTop, braun.recessedBorderBottom))
                        },
                    shape = shape,
                ).clickable(role = Role.Tab, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentTint,
                maxLines = 1,
            )
        }
        if (ledScale > 0.01f) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 9.dp)
                        .size(7.dp)
                        .scale(ledScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/**
 * Tactile recessed vernier slider with precision engraved tick marks behind a Braun orange thumb.
 */
@Composable
fun BraunVernierSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    tickCount: Int = 33,
) {
    val braun = LocalBraunColors.current
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.fillMaxWidth().height(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Recessed precision vernier scale bar
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(braun.recessedSurface)
                    .border(1.dp, braun.recessedBorderTop, RoundedCornerShape(7.dp)),
        ) {
            val w = size.width
            val h = size.height
            val padX = 8f
            val usableW = (w - padX * 2).coerceAtLeast(1f)
            for (i in 0 until tickCount) {
                val frac = i.toFloat() / (tickCount - 1).coerceAtLeast(1)
                val x = padX + frac * usableW
                val isCenter = i == tickCount / 2
                val isMajor = i % 4 == 0
                val tickH =
                    when {
                        isCenter -> h * 0.72f
                        isMajor -> h * 0.56f
                        else -> h * 0.36f
                    }
                drawLine(
                    color = if (isCenter) accent.copy(alpha = 0.75f) else braun.steelGray.copy(alpha = 0.45f),
                    start = Offset(x, (h - tickH) / 2f),
                    end = Offset(x, (h + tickH) / 2f),
                    strokeWidth = if (isCenter || isMajor) 2f else 1.2f,
                    cap = StrokeCap.Round,
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
            colors =
                SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Tactile multi-option hardware rocker bar (used in Settings for Theme Mode and Widget Text Color).
 */
@Composable
fun <T> BraunSegmentedRocker(
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val braun = LocalBraunColors.current
    BraunRecessedTray(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        cornerRadius = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(38.dp)
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .shadow(2.dp, shape, ambientColor = braun.shadowColor, spotColor = braun.shadowColor)
                                        .clip(shape)
                                        .background(Brush.verticalGradient(listOf(braun.panelTop, braun.panelBottom)))
                                        .border(1.dp, braun.bevelHighlight, shape)
                                } else {
                                    Modifier.clip(shape)
                                },
                            ).clickable(role = Role.RadioButton) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else braun.inactiveKeycapText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isSelected) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tactile sculpted hardware toggle switch (matching Braun Settings design).
 */
@Composable
fun BraunToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val braun = LocalBraunColors.current
    val trackColor by animateColorAsState(
        targetValue =
            when {
                !enabled -> braun.recessedSurface
                checked -> MaterialTheme.colorScheme.primary
                else -> braun.inactiveKeycap
            },
        animationSpec = tween(180),
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "switchThumb",
    )

    Box(
        modifier =
            modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, braun.recessedBorderTop, CircleShape)
                .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
                .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier =
                Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(2.dp, CircleShape, ambientColor = braun.shadowColor, spotColor = braun.shadowColor)
                    .clip(CircleShape)
                    .background(Color(0xFFFAFAFB))
                    .border(1.dp, Color.White, CircleShape),
        )
    }
}
