package com.krishna.vault.presentation.navigation

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.krishna.vault.core.security.AutoLockPolicy
import com.krishna.vault.core.util.ClipboardHelper
import com.krishna.vault.presentation.screens.AddEditCredentialScreen
import com.krishna.vault.presentation.screens.AddTotpScreen
import com.krishna.vault.presentation.screens.CredentialDetailScreen
import com.krishna.vault.presentation.screens.MainScreen
import com.krishna.vault.presentation.screens.OnboardingScreen
import com.krishna.vault.presentation.screens.SplashScreen
import com.krishna.vault.presentation.screens.QrScannerScreen
import com.krishna.vault.presentation.screens.UnlockScreen

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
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
 *
 * Auto-lock: when the activity stops (app backgrounded) the time is
 * noted on a monotonic clock; on return, if [AutoLockPolicy] says the
 * background window has expired, the whole back stack is replaced by
 * the unlock screen. Popping every unlocked destination also clears
 * their ViewModels, so the credential/TOTP lists they held leave
 * composition with the lock. (The `String` copies inside them are
 * released to the GC, not overwritten — see SensitiveData.kt for the
 * honest scope.) Returning inside the window — file picker, QR
 * permission dialog — does not lock. If the process is killed while
 * backgrounded, the app restarts on the unlock screen anyway.
 */
@Composable
fun VaultNavGraph(
    autoLockTimeoutMs: Long = AutoLockPolicy.TIMEOUT_MS,
    // Null until DataStore emits; splash waits rather than guessing.
    onboardingSeen: Boolean? = null,
    onOnboardingFinished: () -> Unit = {},
) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var backgroundedAtMs by remember { mutableStateOf<Long?>(null) }
    DisposableEffect(lifecycleOwner, nav, context, autoLockTimeoutMs) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP ->
                    backgroundedAtMs = SystemClock.elapsedRealtime()
                Lifecycle.Event.ON_START -> {
                    val shouldLock = AutoLockPolicy.shouldLock(
                        backgroundedAtMs = backgroundedAtMs,
                        nowMs = SystemClock.elapsedRealtime(),
                        timeoutMs = autoLockTimeoutMs,
                    )
                    backgroundedAtMs = null
                    val route = nav.currentDestination?.route
                    if (shouldLock && route != Routes.UNLOCK &&
                        route != Routes.SPLASH && route != Routes.ONBOARDING
                    ) {
                        // A secret copied just before backgrounding
                        // should not outlive the lock; clearIfOurs
                        // leaves anything copied after us alone.
                        ClipboardHelper.clearIfOurs(context)
                        nav.navigate(Routes.UNLOCK) {
                            // popUpTo(0) clears the entire back stack,
                            // so no unlocked destination survives.
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            // Brief branded splash; route once onboarding state is
            // known. First launch goes through onboarding, every
            // later launch (and every auto-lock) goes to unlock.
            LaunchedEffect(onboardingSeen) {
                kotlinx.coroutines.delay(900)
                val seen = onboardingSeen ?: return@LaunchedEffect
                nav.navigate(if (seen) Routes.UNLOCK else Routes.ONBOARDING) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                    launchSingleTop = true
                }
            }
            SplashScreen()
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinished = {
                onOnboardingFinished()
                nav.navigate(Routes.UNLOCK) {
                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }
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
