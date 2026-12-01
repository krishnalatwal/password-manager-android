package com.krishna.vault.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.krishna.vault.presentation.screens.AddEditCredentialScreen
import com.krishna.vault.presentation.screens.AddTotpScreen
import com.krishna.vault.presentation.screens.CredentialDetailScreen
import com.krishna.vault.presentation.screens.MainScreen
import com.krishna.vault.presentation.screens.QrScannerScreen
import com.krishna.vault.presentation.screens.UnlockScreen

object Routes {
    const val UNLOCK = "unlock"
    const val MAIN = "main"
    const val DETAIL = "detail/{id}"
    const val ADD_EDIT = "add_edit?id={id}"
    const val ADD_TOTP = "add_totp"
    const val SCAN_QR = "scan_qr"
    fun detail(id: Long) = "detail/$id"
    fun addEdit(id: Long? = null) = if (id == null) "add_edit?id=0" else "add_edit?id=$id"
}

/**
 * Bottom navigation (after unlock): Passwords | Codes | Generator | Settings.
 * Detail / Add / Add-TOTP / QR scanner are pushed on top of the shell.
 */
@Composable
fun VaultNavGraph() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.UNLOCK) {
        composable(Routes.UNLOCK) {
            UnlockScreen(onUnlocked = { nav.navigate(Routes.MAIN) { popUpTo(Routes.UNLOCK) { inclusive = true } } })
        }
        composable(Routes.MAIN) {
            MainScreen(
                onOpen = { id -> nav.navigate(Routes.detail(id)) },
                onAdd = { nav.navigate(Routes.addEdit()) },
                onAddTotp = { nav.navigate(Routes.ADD_TOTP) },
                onScanQr = { nav.navigate(Routes.SCAN_QR) },
            )
        }
        composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { backStack ->
            CredentialDetailScreen(
                id = backStack.arguments?.getLong("id") ?: 0,
                onBack = { nav.popBackStack() },
                onEdit = { id -> nav.navigate(Routes.addEdit(id)) },
            )
        }
        composable(Routes.ADD_EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0 })) { backStack ->
            AddEditCredentialScreen(
                id = backStack.arguments?.getLong("id") ?: 0,
                onSaved = { nav.popBackStack() },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.ADD_TOTP) {
            AddTotpScreen(onBack = { nav.popBackStack() }, onScanQr = { nav.navigate(Routes.SCAN_QR) })
        }
        composable(Routes.SCAN_QR) {
            QrScannerScreen(onDone = { nav.popBackStack() }, onManualEntry = { nav.navigate(Routes.ADD_TOTP) })
        }
    }
}
