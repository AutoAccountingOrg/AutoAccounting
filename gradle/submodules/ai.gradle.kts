/*
 * ai 子模块（AnkioTomas/ai 的 lib 模块）在宿主工程中的构建脚本。
 * 在线 LLM（OpenAI 兼容 / Gemini / 智谱等）+ 本地 LLM（MediaPipe/LiteRT，.litertlm 模型）
 * 的统一 provider 注册表；配置经 AiConfigSource 由宿主注入。
 * 源码取自子模块 ai/lib。
 */
plugins {
    alias(libs.plugins.androidLibrary)
}

android {
    namespace = "net.ankio.ai"
    compileSdk = 37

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
    implementation(libs.core.ktx)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)
    // 本地 LLM 引擎：MediaPipe LLM Inference（LiteRT runtime，.litertlm 模型）
    implementation(libs.mediapipe.tasks.genai)

    testImplementation(libs.junit)
}
