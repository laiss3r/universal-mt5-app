package com.universalm5.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

/**
 * Production-grade iOS 27 Liquid Glass rendering primitives.
 * Pure Jetpack Compose Foundation/UI — zero Google Material dependencies.
 */

@Composable
fun Modifier.iosPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iosPressScale"
    )
    return this.scale(scale)
}

@Composable
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false
): Modifier {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            if (elevated) c.glassElevated else c.glassSurface,
            c.glassSurface.copy(alpha = 0.88f)
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            c.glassBorder.copy(alpha = c.glassBorder.alpha * 1.4f),
            c.glassInnerHighlight,
            c.glassBorder.copy(alpha = c.glassBorder.alpha * 0.6f)
        ),
        start = Offset.Zero,
        end = Offset(0f, 600f)
    )
    return this
        .clip(shape)
        .background(bgBrush)
        .border(BorderStroke(0.85.dp, rimBrush), shape)
        .drawWithContent {
            drawContent()
            // Subtle top-edge specular refraction sheen
            drawLine(
                color = c.glassInnerHighlight,
                start = Offset(cornerRadius.toPx() * 0.6f, 1f),
                end = Offset(size.width - cornerRadius.toPx() * 0.6f, 1f),
                strokeWidth = 1.2f
            )
        }
}

@Composable
fun IosLargeHeader(
    eyebrow: String? = null,
    title: String,
    subtitle: String? = null
) {
    val c = UniversalTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        if (eyebrow != null) {
            BasicText(
                text = eyebrow.uppercase(),
                style = UniversalTypography.caption.copy(
                    color = c.textTertiary,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        BasicText(
            text = title,
            style = UniversalTypography.largeTitle.copy(color = c.textPrimary)
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = subtitle,
                style = UniversalTypography.subheadline.copy(color = c.textSecondary)
            )
        }
    }
}

@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = UniversalTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 14.dp)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) c.actionBg else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "segBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) c.actionFg else c.textSecondary,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "segFg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label,
                    style = UniversalTypography.subheadline.copy(
                        color = fg,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
fun IosGroupedSection(
    header: String? = null,
    content: @Composable () -> Unit
) {
    val c = UniversalTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (header != null) {
            BasicText(
                text = header.uppercase(),
                style = UniversalTypography.caption.copy(
                    color = c.textTertiary,
                    letterSpacing = 0.6.sp
                ),
                modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(cornerRadius = 22.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            content()
        }
    }
}

@Composable
fun IosDivider(insetStart: Dp = 0.dp) {
    val c = UniversalTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = insetStart)
            .height(0.6.dp)
            .background(c.separator)
    )
}

@Composable
fun IosAnimatedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = UniversalTheme.colors
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iosSwitchThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.actionBg else c.glassElevated,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "iosSwitchTrack"
    )
    Box(
        modifier = Modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(BorderStroke(0.8.dp, c.glassBorder), CircleShape)
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(25.dp)
                .clip(CircleShape)
                .background(if (checked) c.actionFg else c.textPrimary)
        )
    }
}

@Composable
fun IosPressCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressMod = if (onClick != null) {
        Modifier
            .iosPressScale(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(pressMod)
            .liquidGlassSurface(cornerRadius = 22.dp, elevated = selected)
            .padding(16.dp)
    ) {
        content()
    }
}
