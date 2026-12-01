package com.krishna.vault

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Entry point for Hilt. See di/AppModule.kt for the dependency graph. */
@HiltAndroidApp
class VaultApplication : Application()
