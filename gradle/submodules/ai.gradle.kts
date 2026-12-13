/*
 * ai 子模块（android-kotlin-ui/ai 的 lib 模块）在宿主工程中的构建脚本。
 * 在线 LLM（OpenAI 兼容 / Gemini / 智谱等）+ 本地 LLM（MediaPipe/LiteRT，.litertlm 模型）
 * 的统一 provider 注册表；配置经 AiConfigSource 由宿主注入。
 * 源码取自子模块 ai/lib（含旧版 ai lib 的 UI/存储代码，需要 compose 与 theme）。
 */
plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "net.ankio.ai.lib"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        // 只保留 arm64-v8a 架构的 native library（LiteRT 引擎），减小体积
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api("androidx.compose.ui:ui")
    api(libs.androidx.compose.material3)
    api("androidx.compose.material:material-icons-extended")
    // 旧版 ai lib 的设置界面依赖主题库
    implementation(project(":theme"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.core.ktx)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
}
