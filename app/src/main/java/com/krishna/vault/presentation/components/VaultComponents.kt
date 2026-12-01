package com.krishna.vault.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** Password strength meter: coloured bar + label. Used in Generator + Add/Edit. */
@Composable
fun StrengthMeter(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val color = when (strength) {
        PasswordStrength.VERY_WEAK, PasswordStrength.WEAK -> DangerRed
        PasswordStrength.FAIR -> WarningAmber
        PasswordStrength.GOOD -> Color(0xFF3A86FF)
        PasswordStrength.STRONG -> SuccessGreen
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LinearProgressIndicator(
            progress = { (strength.score + 1) / 5f },
            modifier = Modifier.weight(1f).height(8.dp),
            color = color,
        )
        Text(strength.label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
fun RoundedCardShape() = RoundedCornerShape(16.dp)
