package com.syvra.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.syvra.music.data.local.SyvraAppTheme
import com.syvra.music.ui.theme.LocalSyvraGlass

private val CUSTOM_ACCENT_SWATCHES = listOf(
    0xFFA855F7L, // Electric Purple
    0xFF38BDF8L, // Cyan
    0xFFF43F5EL, // Rose
    0xFF10B981L, // Emerald
    0xFFF97316L, // Amber Orange
    0xFFE2E8F0L  // Silver White
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeStudioSheetContent(
    selectedTheme: SyvraAppTheme,
    customAccentArgb: Long?,
    onSelectTheme: (SyvraAppTheme) -> Unit,
    onSelectCustomAccent: (Long?) -> Unit
) {
    val glass = LocalSyvraGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Theme Studio", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
        Text(
            text = "Customize the entire SYVRA Music interface instantly.",
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary
        )

        SyvraAppTheme.entries.forEach { theme ->
            val bg = Color(theme.bgHex)
            val card = Color(theme.cardHex)
            val accent = Color(theme.accentHex)
            val secondary = Color(theme.secondaryHex)
            val isSelected = theme == selectedTheme
            val shape = RoundedCornerShape(18.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(bg, card)))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) accent else Color.White.copy(alpha = 0.18f),
                        shape = shape
                    )
                    .clickable { onSelectTheme(theme) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.38f), secondary.copy(alpha = 0.25f))))
                        .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(theme.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(theme.subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFFA8B0C2))
                }
                if (isSelected) {
                    Icon(Icons.Rounded.CheckCircle, "Selected", tint = accent, modifier = Modifier.size(24.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Custom Accent Override", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            if (customAccentArgb != null) {
                TextButton(onClick = { onSelectCustomAccent(null) }) {
                    Text("Reset", color = glass.accent)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CUSTOM_ACCENT_SWATCHES.forEach { argb ->
                val color = Color(argb)
                val selected = customAccentArgb == argb
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(if (selected) 3.dp else 1.dp, Color.White, CircleShape)
                        .clickable { onSelectCustomAccent(argb) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
