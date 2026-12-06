package com.syvra.music.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass
import com.syvra.music.ui.theme.LocalSyvraStrings

enum class SyvraTab(val icon: ImageVector) {
    HOME(Icons.Rounded.Home),
    MY_MUSIC(Icons.Rounded.LibraryMusic),
    PLAYLISTS(Icons.Rounded.QueueMusic),
    SETTINGS(Icons.Rounded.Settings)
}

@Composable
fun GlassNavBar(
    selectedTab: SyvraTab,
    onSelectTab: (SyvraTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalSyvraGlass.current
    val strings = LocalSyvraStrings.current

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        cornerRadius = 28.dp,
        frostedBar = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyvraTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val tint = if (selected) glass.accent else glass.textSecondary
                val label = when (tab) {
                    SyvraTab.HOME -> strings.home
                    SyvraTab.MY_MUSIC -> strings.myMusic
                    SyvraTab.PLAYLISTS -> strings.playlists
                    SyvraTab.SETTINGS -> strings.settings
                }
                LiquidGlassPill(
                    selected = selected,
                    showBorderWhenUnselected = false,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
