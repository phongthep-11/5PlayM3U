import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

val signingStorePath: String? =
    System.getenv("SIGNING_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
val signingStorePassword: String? =
    System.getenv("SIGNING_STORE_PASSWORD")?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("storePassword")?.takeIf { it.isNotBlank() }
val signingKeyAlias: String? =
    System.getenv("SIGNING_KEY_ALIAS")?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("keyAlias")?.takeIf { it.isNotBlank() }
val signingKeyPassword: String? =
    System.getenv("SIGNING_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty("keyPassword")?.takeIf { it.isNotBlank() }

val hasReleaseKeystore = !signingStorePath.isNullOrBlank() &&
    file(signingStorePath).exists() &&
    !signingStorePassword.isNullOrBlank() &&
    !signingKeyAlias.isNullOrBlank() &&
    !signingKeyPassword.isNullOrBlank()

val resolvedVersionName: String =
    (project.findProperty("appVersionName") as? String)?.takeIf { it.isNotBlank() } ?: "2.2.0"
val resolvedVersionCode: Int =
    (project.findProperty("appVersionCode") as? String)?.toIntOrNull() ?: 20200

android {
    namespace = "com.j5play.m3u"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.j5play.m3u"
        minSdk = 26
        targetSdk = 35
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(signingStorePath!!)
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    // Android Auto / Android for Cars App Library
    implementation(libs.androidx.car.app)
    implementation(libs.androidx.car.app.projected)

    // Media3 (ExoPlayer + MediaLibraryService) for M3U / HLS / DASH / RTSP / Android Auto Audio
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation(libs.androidx.media3.exoplayer.rtsp)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.datasource)

    implementation(libs.androidx.webkit)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)

    debugImplementation(libs.androidx.ui.tooling)
}
