package com.syvra.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Full-screen ambient canvas using lightweight multi-stop radial gradients
 * so scrolling stays locked at 60/120fps without GPU RenderEffect blur stalls.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalSyvraGlass.current
    val orbAlpha1 = when {
        glass.isMatte -> if (glass.isDark) 0.08f else 0.06f
        glass.isDark -> 0.22f
        else -> 0.18f
    }
    val orbAlpha2 = when {
        glass.isMatte -> if (glass.isDark) 0.05f else 0.04f
        glass.isDark -> 0.16f
        else -> 0.14f
    }

    val topBrush = remember(glass.ambientPrimary, orbAlpha1) {
        Brush.radialGradient(
            colors = listOf(glass.ambientPrimary.copy(alpha = orbAlpha1), Color.Transparent)
        )
    }
    val bottomBrush = remember(glass.ambientSecondary, orbAlpha2) {
        Brush.radialGradient(
            colors = listOf(glass.ambientSecondary.copy(alpha = orbAlpha2), Color.Transparent)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.canvas)
    ) {
        Box(
            modifier = Modifier
                .size(360.dp)
                .offset(x = (-100).dp, y = (-80).dp)
                .background(brush = topBrush, shape = CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(340.dp)
                .offset(x = 100.dp, y = 80.dp)
                .background(brush = bottomBrush, shape = CircleShape)
        )
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    frostedBar: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalSyvraGlass.current
    val shape: Shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val baseFill = when {
        frostedBar -> glass.barFrostedFill
        elevated -> glass.glassFillElevated
        else -> glass.glassFill
    }

    val surfaceBrush = remember(baseFill, frostedBar, glass.specularTop, glass.specularBottom) {
        Brush.verticalGradient(
            colors = listOf(
                if (frostedBar) glass.specularTop.copy(alpha = 0.10f) else glass.specularTop,
                baseFill,
                glass.specularBottom
            )
        )
    }
    val rimBrush = remember(glass.borderTopLeft, glass.borderBottomRight) {
        Brush.linearGradient(colors = listOf(glass.borderTopLeft, glass.borderBottomRight))
    }

    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseFill)
            .then(if (!glass.isMatte) Modifier.background(surfaceBrush) else Modifier)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .then(clickModifier),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showBorderWhenUnselected: Boolean = true,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalSyvraGlass.current
    val shape = CircleShape
    val fill = if (selected) {
        glass.accent.copy(alpha = if (glass.isDark) 0.24f else 0.18f)
    } else if (showBorderWhenUnselected) {
        glass.glassFill
    } else {
        Color.Transparent
    }
    val borderColor = when {
        selected -> glass.accent.copy(alpha = 0.72f)
        showBorderWhenUnselected -> glass.borderTopLeft.copy(alpha = 0.45f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .then(
                if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, shape) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}
