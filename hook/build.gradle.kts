plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
}

val appVersionCode: Int by rootProject.extra
val appVersionName: String by rootProject.extra
val appApplicationId: String by rootProject.extra

/**
 * Xposed 钩子：数据源（微信/支付宝/短信/通知/蓝牙）与记账 App 适配（钱迹等）。
 * 由 :app 依赖并打包进同一个 APK；模块声明（meta-data / xposed_init / 作用域）也在本模块。
 */
android {
    namespace = "net.ankio.auto.hook"
    compileSdk = 36
    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
        buildConfigField("String", "APPLICATION_ID", "\"$appApplicationId\"")
        buildConfigField("String", "VERSION_NAME", "\"$appVersionName\"")
        buildConfigField("int", "VERSION_CODE", "$appVersionCode")
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(project(":client"))
    implementation(project(":server"))
    implementation(project(":theme"))
    implementation(project(":xposedlib"))
    compileOnly(libs.xposed)
    implementation(libs.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.gson)
    implementation(libs.okhttp)
    implementation(libs.xmltojson)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
