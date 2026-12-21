package com.krishna.vault.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Main shell after unlock. Floating pill bottom navigation, detached
 * from the screen edges: Passwords | Codes | Generator | Settings.
 * The selected tab gets a primaryContainer pill behind icon + label.
 * Scaffold reserves the bar's height, so tab content and FABs clear it.
 */
@Composable
fun MainScreen(
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onAddTotp: () -> Unit,
    onScanQr: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Box(
                Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FloatingNavItem(
                            selected = tab == 0, onClick = { tab = 0 },
                            icon = Icons.Default.Key, label = "Passwords",
                            modifier = Modifier.weight(1f),
                        )
                        FloatingNavItem(
                            selected = tab == 1, onClick = { tab = 1 },
                            icon = Icons.Default.Timer, label = "Codes",
                            modifier = Modifier.weight(1f),
                        )
                        FloatingNavItem(
                            selected = tab == 2, onClick = { tab = 2 },
                            icon = Icons.Default.VpnKey, label = "Generator",
                            modifier = Modifier.weight(1f),
                        )
                        FloatingNavItem(
                            selected = tab == 3, onClick = { tab = 3 },
                            icon = Icons.Default.Settings, label = "Settings",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
    ) { padding ->
        // Direction-aware fade + slide between tabs; tab state itself
        // is unchanged, this only animates the swap.
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 4 } + fadeOut())
                }
            },
            label = "tabSwitch",
        ) { currentTab ->
            when (currentTab) {
                0 -> VaultHomeScreen(onOpen = onOpen, onAdd = onAdd,
                    modifier = Modifier.padding(padding))
                1 -> AuthenticatorScreen(onScanQr = onScanQr, onAddManual = onAddTotp,
                    modifier = Modifier.padding(padding))
                2 -> GeneratorScreen(onBack = null, modifier = Modifier.padding(padding))
                else -> SettingsScreen(onBack = null, modifier = Modifier.padding(padding))
            }
        }
    }
}

/** One floating-nav tab: animated primaryContainer pill when selected. */
@Composable
private fun FloatingNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val pill by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
            else Color.Transparent,
        label = "navPill",
    )
    val content by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "navContent",
    )
    Box(
        modifier.clip(CircleShape).background(pill)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = content)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = content,
            )
        }
    }
}
