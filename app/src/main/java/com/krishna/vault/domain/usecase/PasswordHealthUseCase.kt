package com.krishna.vault.domain.usecase

import com.krishna.vault.core.security.PasswordStrength
import com.krishna.vault.data.model.HealthStatus
import com.krishna.vault.data.model.VaultItem

/**
 * Local, offline health check — no data leaves the device.
 * Flags weak passwords (strength meter) and reused passwords
 * (same password on 2+ entries). It does NOT check real breach
 * databases; that would need a k-anonymity HIBP lookup — see README.
 */
object PasswordHealthUseCase {
    fun check(items: List<VaultItem>): Map<Long, HealthStatus> {
        val counts = items.groupingBy { it.password }.eachCount()
        return items.associate { item ->
            val status = when {
                item.category != com.krishna.vault.data.model.Category.LOGIN -> HealthStatus.OK
                item.password.isBlank() -> HealthStatus.WEAK
                counts[item.password] ?: 0 > 1 -> HealthStatus.REUSED
                PasswordStrength.evaluate(item.password) <= PasswordStrength.WEAK -> HealthStatus.WEAK
                else -> HealthStatus.OK
            }
            item.id to status
        }
    }
}
