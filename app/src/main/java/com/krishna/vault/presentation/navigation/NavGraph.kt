package com.krishna.vault.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.krishna.vault.presentation.screens.AddEditCredentialScreen
import com.krishna.vault.presentation.screens.CredentialDetailScreen
import com.krishna.vault.presentation.screens.GeneratorScreen
import com.krishna.vault.presentation.screens.SettingsScreen
import com.krishna.vault.presentation.screens.UnlockScreen
import com.krishna.vault.presentation.screens.VaultHomeScreen

object Routes {
    const val UNLOCK = "unlock"
    const val VAULT = "vault"
    const val DETAIL = "detail/{id}"
    const val ADD_EDIT = "add_edit?id={id}"
    const val GENERATOR = "generator"
    const val SETTINGS = "settings"
    fun detail(id: Long) = "detail/$id"
    fun addEdit(id: Long? = null) = if (id == null) "add_edit?id=0" else "add_edit?id=$id"
}

@Composable
fun VaultNavGraph() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.UNLOCK) {
        composable(Routes.UNLOCK) {
            UnlockScreen(onUnlocked = { nav.navigate(Routes.VAULT) { popUpTo(Routes.UNLOCK) { inclusive = true } } })
        }
        composable(Routes.VAULT) {
            VaultHomeScreen(
                onOpen = { id -> nav.navigate(Routes.detail(id)) },
                onAdd = { nav.navigate(Routes.addEdit()) },
                onGenerator = { nav.navigate(Routes.GENERATOR) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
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
        composable(Routes.GENERATOR) { GeneratorScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
    }
}
