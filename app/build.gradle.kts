import java.util.Properties

// Signing secrets are never in this repo. Put them in local.properties (gitignored) or env vars.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(key: String, env: String): String =
    (localProps.getProperty(key) ?: System.getenv(env) ?: "")

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.zama.edit"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        targetSdk = 35
        versionCode = 21
        versionName = "0.3.3"
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }

    signingConfigs {
        create("zama") {
            storeFile = file(localProps.getProperty("zama.storeFile") ?: "../keystore/zama.jks")
            storePassword = secret("zama.storePassword", "ZAMA_EDIT_STORE_PASSWORD")
            keyAlias = localProps.getProperty("zama.keyAlias") ?: "zama"
            keyPassword = secret("zama.keyPassword", "ZAMA_EDIT_KEY_PASSWORD")
        }
    }

    flavorDimensions += "pack"
    productFlavors {
        create("full") {
            dimension = "pack"
            applicationId = "com.zama.edit"
            versionNameSuffix = "-full"
        }
        // No "lite" flavor: it carried no feature, size or RAM difference - only a second
        // package name and a hardcoded versionCode that its updater could never beat. A real
        // lite build waits for device-test data on the 2-3 GB phone.
    }

    buildTypes {
        release {
            // minify off: R8 alone exceeded the 120s build-call limit on this box;
            // the APK's size is dominated by native libs, so Java minify buys little.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("zama")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    // lint runs out of memory on the 1 CPU / 2 GB build box; it is not part of the deliverable
    lint { checkReleaseBuilds = false; abortOnError = false }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    packaging { resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}") }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-transformer:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-video:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    // org.json is part of Android, not the JVM: give the unit tests a real implementation
    testImplementation("org.json:json:20240303")
}
