package com.universalm5.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Normal,
    secondary: Boolean = false
) {
    val c = UniversalTheme.colors
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = if (secondary) c.textSecondary else c.textPrimary,
            fontSize = size,
            fontWeight = weight,
            letterSpacing = if (size >= 20.sp) (-0.4).sp else (-0.1).sp
        )
    )
}

/** iOS 27 Liquid Glass surface card with specular edge border. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            if (selected) c.glassElevated else c.glassSurface,
            c.glassSurface
        )
    )
    val borderStroke = if (selected) {
        BorderStroke(1.2.dp, c.textPrimary)
    } else {
        BorderStroke(0.8.dp, c.glassBorder)
    }
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(bgBrush)
        .border(borderStroke, shape)
    val clickableMod = if (onClick != null) base.clickable { onClick() } else base
    Box(modifier = clickableMod.padding(16.dp)) {
        content()
    }
}

/** iOS capsule primary button. */
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(c.actionBg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = c.actionFg,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp
            )
        )
    }
}

/** iOS frosted glass secondary capsule button. */
@Composable
fun AppOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(c.glassSurface)
            .border(BorderStroke(0.8.dp, c.glassBorder), shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AppText(text = text, size = 15.sp, weight = FontWeight.Medium)
    }
}

/** iOS segmented/pill chip. */
@Composable
fun AppChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) c.actionBg else c.glassSurface)
            .border(BorderStroke(0.8.dp, if (selected) c.actionBg else c.glassBorder), shape)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = if (selected) c.actionFg else c.textPrimary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        )
    }
}

/** iOS grouped text field. */
@Composable
fun AppTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingActionText: String? = null,
    onTrailingAction: (() -> Unit)? = null
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = modifier.fillMaxWidth()) {
        BasicText(
            text = label,
            style = UniversalTypography.footnote.copy(
                color = c.textSecondary,
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.glassSurface)
                .border(BorderStroke(0.8.dp, c.glassBorder), shape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    BasicText(
                        text = placeholder,
                        style = UniversalTypography.body.copy(color = c.textTertiary)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = visualTransformation,
                    textStyle = UniversalTypography.body.copy(color = c.textPrimary),
                    cursorBrush = SolidColor(c.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailingActionText != null && onTrailingAction != null) {
                Spacer(modifier = Modifier.width(12.dp))
                AppText(
                    text = trailingActionText,
                    size = 13.sp,
                    weight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onTrailingAction() }
                )
            }
        }
    }
}

/** iOS capsule switch toggle. */
@Composable
fun AppToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = UniversalTheme.colors
    Box(
        modifier = Modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(if (checked) c.actionBg else c.glassElevated)
            .border(BorderStroke(0.8.dp, c.glassBorder), CircleShape)
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(27.dp)
                .clip(CircleShape)
                .background(if (checked) c.actionFg else c.textPrimary)
        )
    }
}

@Composable
fun ConnectionStatusCard(state: ConnectionState, modifier: Modifier = Modifier) {
    val c = UniversalTheme.colors
    AppCard(modifier = modifier) {
        Column {
            BasicText(
                text = "Connection Status",
                style = UniversalTypography.headline.copy(color = c.textPrimary)
            )
            Spacer(modifier = Modifier.height(12.dp))
            StatusRow("Android → Companion Agent", state.androidToCompanion)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .height(0.6.dp)
                    .background(c.separator)
            )
            StatusRow("Companion → MT5 Terminal", state.companionToTerminal)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .height(0.6.dp)
                    .background(c.separator)
            )
            StatusRow("MT5 Terminal → Broker", state.terminalToBroker)
            Spacer(modifier = Modifier.height(12.dp))
            BasicText(
                text = "${state.statusCode} · ${state.detail}",
                style = UniversalTypography.footnote.copy(color = c.textSecondary)
            )
        }
    }
}

@Composable
private fun StatusRow(label: String, connected: Boolean) {
    val c = UniversalTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (connected) c.textPrimary else c.glassElevated)
                    .border(BorderStroke(1.dp, if (connected) c.textPrimary else c.textSecondary), CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicText(
                text = label,
                style = UniversalTypography.body.copy(color = c.textPrimary)
            )
        }
        BasicText(
            text = if (connected) "Connected" else "Offline",
            style = UniversalTypography.subheadline.copy(
                color = if (connected) c.textPrimary else c.textSecondary,
                fontWeight = if (connected) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

@Composable
fun MetricTile(title: String, value: String, modifier: Modifier = Modifier) {
    val c = UniversalTheme.colors
    AppCard(modifier = modifier) {
        Column {
            BasicText(
                text = title,
                style = UniversalTypography.caption.copy(color = c.textSecondary)
            )
            Spacer(modifier = Modifier.height(6.dp))
            BasicText(
                text = value,
                style = UniversalTypography.title2.copy(color = c.textPrimary)
            )
        }
    }
}
