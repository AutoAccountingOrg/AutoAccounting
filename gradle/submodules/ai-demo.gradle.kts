/*
 * ai demo app（android-kotlin-ui/ai 子模块的 app 模块）在宿主工程中的构建脚本。
 * 与 theme-demo 同理：子模块自身用独立 catalog（theme 走 JitPack 1.1.0），
 * 宿主直接用 project(":ai") / project(":theme") 重新声明构建配置，
 * 源码取自子模块 ai/app。目的是让 demo app 出现在宿主 Run 配置里，可直接运行/调试。
 */
plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "net.ankio.ai.demo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "net.ankio.ai.demo"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 只保留 arm64-v8a：demo 含 LiteRT native，全 ABI 会让 APK 大到装不下
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
    }
}

dependencies {
    // AI 库（含 AiSettingsScreen 设置界面）与主题库，直接走工程依赖
    implementation(project(":ai"))
    implementation(project(":theme"))

    implementation(platform(libs.androidx.compose.bom))
    implementation("androidx.compose.ui:ui")
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    // demo 的 Theme.Ai 基于 MaterialComponents 主题
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose")
    implementation(libs.core.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
