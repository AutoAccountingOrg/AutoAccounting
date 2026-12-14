/* ---------- plugins ---------- */
plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.ksp)
}

/* ---------- Android config ---------- */
android {
    namespace = "org.ezbook.server"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    /* 单元测试中 android.* 桩方法返回默认值，避免日志等调用抛 "not mocked" */
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }

    /* AGP 8.x 新写法：packaging → resources.excludes / jniLibs.excludes */
    packaging {
        resources.excludes += setOf(
            "META-INF/*"
        )
    }
}

/* Room 导出 schema（用于迁移测试与审阅 DB 变更） */
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

/* ---------- dependencies ---------- */
dependencies {

    // AI provider 注册表（在线 + 本地 LLM）
    implementation(project(":ai"))

    // Gson & OkHttp
    implementation(libs.gson)
    implementation(libs.okhttp)

    // Room with KSP (instead of KAPT)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler) // Use KSP instead of KAPT
    implementation(libs.androidx.room.ktx)

    // QuickJS
    implementation(libs.quickjs.android)

    // Ktor
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.gson)

    // Kotlin反射 - Ktor的reified泛型需要
    implementation(kotlin("reflect"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.okhttp.mockwebserver)
}
