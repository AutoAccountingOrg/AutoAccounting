/*
 * xposed 子模块（android-kotlin-ui/xposed 的 lib 模块）在宿主工程中的构建脚本。
 * 子模块自身使用 AGP 9 / 独立 version catalog，宿主仍是 AGP 8，故用宿主 libs 重新声明。
 * 宿主 minSdk 为 29（子模块声明 30）。
 */
plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.kotlinSerialization)
}

android {
    namespace = "net.ankio.xposed.lib"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    flavorDimensions += "xposed"
    productFlavors {
        create("legacy") {
            dimension = "xposed"
            isDefault = true
        }
        create("modern") { dimension = "xposed" }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    "legacyCompileOnly"(libs.xposed)
    "modernCompileOnly"(libs.libxposed.api)
    implementation(libs.core.ktx)
    api(libs.dexlib2)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    "testModernImplementation"(libs.libxposed.api)
}
