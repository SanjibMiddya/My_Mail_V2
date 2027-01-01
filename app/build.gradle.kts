plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

android {
    namespace = "com.mail.my"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mail.my"
        minSdk = 26
        targetSdk = 37
        versionCode = 207
        versionName = "2.0.7-build3-sdf"
    }

    signingConfigs {
        create("v2preview") {
            storeFile = file("v2preview.keystore")
            storePassword = System.getenv("V2_PREVIEW_STORE_PASS") ?: "mymailv2preview"
            keyAlias = System.getenv("V2_PREVIEW_KEY_ALIAS") ?: "v2preview"
            keyPassword = System.getenv("V2_PREVIEW_KEY_PASS") ?: "mymailv2preview"
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".v2"
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("v2preview")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("v2preview")
        }
        create("v2preview") {
            initWith(getByName("release"))
            applicationIdSuffix = ".v2"
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.getByName("v2preview")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeCompiler {
        includeSourceInformation.set(false)
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/LICENSE*",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
                "META-INF/versions/**"
            )
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    // True 120Hz Optical Liquid Glass Engines
    implementation("io.github.kyant0:backdrop:2.0.1")
    implementation("dev.chrisbanes.haze:haze:2.1.0")
    implementation("dev.chrisbanes.haze:haze-glass:2.1.0")
    implementation("dev.chrisbanes.haze:haze-blur:2.1.0")
    implementation("dev.chrisbanes.haze:haze-blur-materials:2.1.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
