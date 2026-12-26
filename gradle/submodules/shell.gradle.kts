/*
 * shell 子模块（android-kotlin-ui/shell 的 lib 模块）在宿主工程中的构建脚本。
 * 含 Shizuku 状态页（Compose + theme 组件），故需要 compose 与 theme。
 */
plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "net.ankio.shell"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // theme（状态页组件）要求 minSdk 29
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        aidl = true
    }
}

dependencies {
    implementation(libs.core.ktx)
    api(libs.kotlinx.coroutines.android)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    api(platform(libs.androidx.compose.bom))
    api("androidx.compose.ui:ui")
    api(libs.androidx.compose.material3)
    api("androidx.compose.material:material-icons-extended")
    // 状态页依赖主题库
    api(project(":theme"))
    testImplementation(libs.junit)
}
