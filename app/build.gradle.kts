plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val signingFile = System.getenv("STYLEVERSE_KEYSTORE_PATH")
val signingAlias = System.getenv("STYLEVERSE_KEY_ALIAS")
val signingStorePassword = System.getenv("STYLEVERSE_STORE_PASSWORD")
val signingKeyPassword = System.getenv("STYLEVERSE_KEY_PASSWORD")
val releaseSigningReady = listOf(signingFile, signingAlias, signingStorePassword, signingKeyPassword).all { !it.isNullOrBlank() }
val appVersionCode = System.getenv("STYLEVERSE_VERSION_CODE")?.toIntOrNull() ?: 1
val appVersionName = System.getenv("STYLEVERSE_VERSION_NAME") ?: "0.1.0"

android {
    namespace = "com.acnesia.styleverse"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.acnesia.styleverse"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }
    signingConfigs {
        if (releaseSigningReady) create("release") {
            storeFile = file(signingFile!!)
            keyAlias = signingAlias!!
            storePassword = signingStorePassword!!
            keyPassword = signingKeyPassword!!
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlin:kotlin-test:2.0.21")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
