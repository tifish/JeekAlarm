import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.plugin.serialization)
}

kotlin {
    jvmToolchain(21)
}

val gitCommitCount: Int = (findProperty("versionCodeOverride") as String?)?.toIntOrNull()
    ?: runCatching {
        providers.exec {
            workingDir = rootProject.projectDir
            commandLine("git", "rev-list", "--count", "HEAD")
            isIgnoreExitValue = true
        }.standardOutput.asText.map { it.trim().toIntOrNull() ?: 1 }.get()
    }.getOrDefault(1).coerceAtLeast(1)

android {
    namespace = "com.tinyfish.jeekalarm"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tinyfish.jeekalarm"
        minSdk = 26
        targetSdk = 35
        versionCode = gitCommitCount
        versionName = "v$gitCommitCount"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing comes from CI environment variables (JEEK_STOREFILE / JEEK_STOREPASSWORD /
    // JEEK_KEYALIAS / JEEK_KEYPASSWORD) or the shared ../signing.properties next to the repositories.
    val envStoreFile = System.getenv("JEEK_STOREFILE")?.takeIf { it.isNotBlank() }
    val signingFile = rootProject.file("../signing.properties")
    if (envStoreFile != null) {
        signingConfigs {
            create("release") {
                storeFile = file(envStoreFile)
                storePassword = System.getenv("JEEK_STOREPASSWORD")
                keyAlias = System.getenv("JEEK_KEYALIAS")
                keyPassword = System.getenv("JEEK_KEYPASSWORD")
            }
        }
    } else if (signingFile.exists()) {
        val signing = Properties().apply { signingFile.inputStream().use { load(it) } }
        signingConfigs {
            create("release") {
                storeFile = signingFile.parentFile.resolve(signing.getProperty("STORE_FILE"))
                storePassword = signing.getProperty("STORE_PASSWORD")
                keyAlias = signing.getProperty("KEY_ALIAS")
                keyPassword = signing.getProperty("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":jeektools-update"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.documentfile)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.appcompat)
    implementation(libs.kotlinx.serialization.json)

    // OpenAI
    implementation(platform(libs.openai.client.bom))
    implementation(libs.openai.client)
    runtimeOnly(libs.ktor.client.okhttp)

    // iFlytek
    implementation(files("libs/Msc.jar"))
}
