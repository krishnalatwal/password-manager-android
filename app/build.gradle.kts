plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.krishna.vault"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.krishna.vault"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.7.0" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.01.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.0")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")

    // Room (local vault) + SQLCipher (database encryption, see README > Security)
    // sqlcipher-android 4.21.0 is the supported replacement for the deprecated
    // android-database-sqlcipher 4.5.4: its native libs are built for 16 KB
    // pages (the old artifact is not, and Play will reject updates from it).
    // androidx.sqlite 2.7.0 is the sqlite version the sqlcipher-android
    // migration guide pairs with it.
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("net.zetetic:sqlcipher-android:4.21.0")
    implementation("androidx.sqlite:sqlite:2.7.0")

    // Hilt (DI)
    implementation("com.google.dagger:hilt-android:2.51.1")
    ksp("com.google.dagger:hilt-compiler:2.51.1")
    // hiltViewModel() lives in this artifact, not in hilt-android —
    // without it every screen fails with "Unresolved reference 'hilt'".
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // CameraX + ML Kit Barcode Scanning (QR codes for otpauth:// setup)
    // Unbundled (Play services) model: the bundled 17.3.0 artifact ships
    // libbarhopper_v3.so, which is not 16 KB aligned; the 18.3.1 Play
    // services version downloads the model instead (~200 KB in the APK).
    // The manifest declares com.google.mlkit.vision.DEPENDENCIES=barcode so
    // Play downloads the model at install time. API is unchanged
    // (com.google.mlkit.vision.barcode.BarcodeScanning).
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.android.gms:play-services-mlkit-barcode-scanning:18.3.1")

    // Biometrics + encrypted prefs (Keystore-backed)
    implementation("androidx.biometric:biometric:1.2.0-alpha05")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    // 1.1.7, not 1.2.0: DataStore 1.2.0 regressed 16 KB alignment of
    // libdatastore_shared_counter.so (fixed again in 1.2.1); 1.1.7 is the
    // latest 1.1.x and is 16 KB-ready.
    implementation("androidx.datastore:datastore-preferences:1.1.7")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
