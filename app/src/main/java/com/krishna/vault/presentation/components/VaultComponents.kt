package com.krishna.vault.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.krishna.vault.core.security.PasswordStrength
import com.krishna.vault.core.theme.DangerRed
import com.krishna.vault.core.theme.SuccessGreen
import com.krishna.vault.core.theme.WarningAmber

/** Password strength meter: a thin grey track with a single coloured fill. */
@Composable
fun StrengthMeter(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val color = when (strength) {
        PasswordStrength.VERY_WEAK, PasswordStrength.WEAK -> DangerRed
        PasswordStrength.FAIR -> WarningAmber
        PasswordStrength.GOOD -> Color(0xFF1A73E8)
        PasswordStrength.STRONG -> SuccessGreen
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LinearProgressIndicator(
            progress = { (strength.score + 1) / 5f },
            modifier = Modifier.weight(1f).height(4.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
        )
        Text(strength.label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}
