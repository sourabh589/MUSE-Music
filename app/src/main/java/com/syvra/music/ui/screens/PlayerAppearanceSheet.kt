package com.syvra.music.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.syvra.music.data.local.PlayerAppearanceStyle
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun PlayerAppearanceSheetContent(
    selectedStyle: PlayerAppearanceStyle,
    onSelectStyle: (PlayerAppearanceStyle) -> Unit
) {
    val glass = LocalSyvraGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Player Appearance", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
        Text(
            text = "Each style transforms the full-screen player's layout, artwork frame, and controls.",
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary
        )

        PlayerAppearanceStyle.entries.forEach { style ->
            val isSelected = style == selectedStyle
            val (bg, accent, border) = when (style) {
                PlayerAppearanceStyle.AURORA_GLASS -> Triple(Color(0xFF0A1935), Color(0xFF38BDF8), Color(0x6638BDF8))
                PlayerAppearanceStyle.FROSTED_SILVER -> Triple(Color(0xFF232833), Color(0xFFF1F5F9), Color(0x66FFFFFF))
                PlayerAppearanceStyle.MIDNIGHT_GLOW -> Triple(Color(0xFF07070D), Color(0xFF22D3EE), Color(0x66A855F7))
            }
            val shape = RoundedCornerShape(20.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(bg)
                    .border(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else border.copy(alpha = 0.4f), shape)
                    .clickable { onSelectStyle(style) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Miniature layout preview distinct to each style
                val previewShape = when (style) {
                    PlayerAppearanceStyle.AURORA_GLASS -> RoundedCornerShape(14.dp)
                    PlayerAppearanceStyle.FROSTED_SILVER -> RoundedCornerShape(8.dp)
                    PlayerAppearanceStyle.MIDNIGHT_GLOW -> CircleShape
                }
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(previewShape)
                        .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.35f), border)))
                        .border(1.5.dp, accent, previewShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(24.dp))
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(style.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(style.subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFFB4BED0))
                }

                if (isSelected) {
                    Icon(Icons.Rounded.CheckCircle, "Selected", tint = accent, modifier = Modifier.size(24.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
