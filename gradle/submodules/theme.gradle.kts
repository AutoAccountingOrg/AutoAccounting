/*
 * theme 子模块（android-kotlin-ui/theme 的 lib 模块）在宿主工程中的构建脚本。
 * 子模块自身使用 AGP 9 / 独立 version catalog，宿主仍是 AGP 8，
 * 因此这里用宿主的 libs 重新声明构建配置，源码直接取自子模块 theme/lib。
 */
plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "net.ankio.theme"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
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
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    api("androidx.compose.material:material-icons-extended")
    api(libs.miuix)
    api("androidx.navigation:navigation-compose:2.9.0")
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.service)
    // HCT / TonalSpot 取色（纯 Kotlin，miuix 亦依赖），替代 com.google.android.material
    implementation(libs.materialkolor.utilities)
    implementation(libs.core.ktx)
    implementation(libs.androidx.appcompat)

    testImplementation(libs.junit)
    // Compose UI 测试：每个 UI 在 androidTest 中有渲染/交互验证
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
