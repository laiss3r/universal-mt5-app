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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.ui.theme.UniversalTheme

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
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
            fontWeight = weight
        )
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) c.surfaceElevated else c.surface
    val borderColor = if (selected) c.textPrimary else c.border
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(bg)
        .border(BorderStroke(1.dp, borderColor), shape)
    val clickableMod = if (onClick != null) base.clickable { onClick() } else base
    Box(modifier = clickableMod.padding(14.dp)) {
        content()
    }
}

@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(c.actionBg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = c.actionFg,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
fun AppOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .border(BorderStroke(1.dp, c.border), shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AppText(text = text, size = 14.sp, weight = FontWeight.Medium)
    }
}

@Composable
fun AppChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = UniversalTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) c.actionBg else c.surface)
            .border(BorderStroke(1.dp, if (selected) c.actionBg else c.border), shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = if (selected) c.actionFg else c.textPrimary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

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
    val shape = RoundedCornerShape(12.dp)
    Column(modifier = modifier.fillMaxWidth()) {
        AppText(text = label, size = 12.sp, weight = FontWeight.Medium, secondary = true)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.surface)
                .border(BorderStroke(1.dp, c.border), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    AppText(text = placeholder, size = 14.sp, secondary = true)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = visualTransformation,
                    textStyle = TextStyle(color = c.textPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(c.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailingActionText != null && onTrailingAction != null) {
                Spacer(modifier = Modifier.width(10.dp))
                AppText(
                    text = trailingActionText,
                    size = 12.sp,
                    weight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onTrailingAction() }
                )
            }
        }
    }
}

@Composable
fun AppToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = UniversalTheme.colors
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(if (checked) c.actionBg else c.surfaceElevated)
            .border(BorderStroke(1.dp, c.border), CircleShape)
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) c.actionFg else c.textSecondary)
        )
    }
}

@Composable
fun ConnectionStatusCard(state: ConnectionState, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Column {
            AppText(text = "Connection Status", size = 15.sp, weight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            StatusRow("Android → Companion Agent", state.androidToCompanion)
            Spacer(modifier = Modifier.height(8.dp))
            StatusRow("Companion → MT5 Terminal", state.companionToTerminal)
            Spacer(modifier = Modifier.height(8.dp))
            StatusRow("MT5 Terminal → Broker", state.terminalToBroker)
            Spacer(modifier = Modifier.height(10.dp))
            AppText(
                text = "${state.statusCode}: ${state.detail}",
                size = 11.sp,
                secondary = true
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
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (connected) c.textPrimary else c.surfaceElevated)
                    .border(BorderStroke(1.dp, if (connected) c.textPrimary else c.textSecondary), CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            AppText(text = label, size = 13.sp)
        }
        AppText(
            text = if (connected) "Connected" else "Offline",
            size = 12.sp,
            weight = if (connected) FontWeight.SemiBold else FontWeight.Normal,
            secondary = !connected
        )
    }
}

@Composable
fun MetricTile(title: String, value: String, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Column {
            AppText(text = title, size = 11.sp, secondary = true)
            Spacer(modifier = Modifier.height(6.dp))
            AppText(text = value, size = 18.sp, weight = FontWeight.Bold)
        }
    }
}
