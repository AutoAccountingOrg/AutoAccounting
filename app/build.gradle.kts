
plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
    // alias(libs.plugins.autoresconfig) // AGP 9.x compat
}

// autoResConfig { // AGP 9.x compat
// 
//     generateClass.set(true)
//     generateRes.set(false)
//     generatedClassFullName.set("net.ankio.auto.util.LangList")
//     generatedArrayFirstItem.set("SYSTEM")
// }

val appVersionCode: Int by rootProject.extra
val appVersionName: String by rootProject.extra
val appApplicationId: String by rootProject.extra

base {
    archivesName.set("app-$appVersionName($appVersionCode)")
}

android {
    // 单元测试中 android.* 桩方法返回默认值
    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric + Compose UI 测试需要合并后的资源
        unitTests.isIncludeAndroidResources = true
    }
    namespace = "net.ankio.auto"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }


    defaultConfig {
        applicationId = appApplicationId
        minSdk = 29
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    // legacy：旧版 Xposed API 82；modern：新版 libxposed API 102。
    // applicationId 相同，用户按自己的框架装其中一个，互相覆盖安装时数据保留
    flavorDimensions += "xposed"
    productFlavors {
        create("legacy") {
            dimension = "xposed"
            isDefault = true
            // 旧版本 App 的更新链接固定指向 {版本}-release.apk，不能改
            buildConfigField("String", "APK_SUFFIX", "\"release\"")
        }
        create("modern") {
            dimension = "xposed"
            buildConfigField("String", "APK_SUFFIX", "\"modern\"")
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    buildTypes {
        getByName("debug") {
            ndk {
                abiFilters.clear()
                abiFilters.addAll(listOf("arm64-v8a", "x86_64"))
            }
            packaging {
                jniLibs {
                    keepDebugSymbols += "**/*.so"
                }
            }
        }
        getByName("release") {
            // 开启代码压缩以启用R8优化，但通过proguard规则禁用混淆（-dontobfuscate）
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging {
        // 普通资源（非 .so）放这里
        resources {
            excludes += listOf(
                "META-INF/*"
            )
        }

        jniLibs {
            useLegacyPackaging = true
        }
    }






    androidResources {
        additionalParameters.addAll(
            listOf("--allow-reserved-package-id", "--package-id", "0x65")
        )
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    lint {
        checkReleaseBuilds = true
        abortOnError = true
        warningsAsErrors = false
        fatal += setOf(
            "CheckResult",
            "InlinedApi",
            "NewApi",
            "Recycle",
            "MissingPermission",
            "WrongConstant",
            "LaunchActivityFromNotification",
        )
    }

}

dependencies {
    // Compose BOM 与依赖（版本由 BOM 统一管理）
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    // Activity 与 ViewModel 集成
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Miuix UI
    implementation(libs.miuix)



    // 打包依赖
    implementation(libs.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.work.runtime.ktx)


    // gson
    implementation(libs.gson)

    // toast
    implementation(libs.toaster)
    implementation(libs.androidx.lifecycle.service)




    // okhttp
    implementation(libs.okhttp)

    implementation(project(":server"))
    implementation(project(":client"))
    implementation(project(":hook"))
    implementation(project(":theme"))
    implementation(project(":shell"))
    implementation(project(":ocr"))
    implementation(project(":tap"))

    // debug依赖
    debugImplementation(libs.leakcanary.android)




    // Miuix 已通过 libs.miuix (0.8.7) 引入，勿重复声明
    implementation(libs.bugly)
    implementation(libs.mmkv)
    implementation(libs.zip4j)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.room.runtime)
    testImplementation(libs.ktor.server.netty)
    testImplementation(libs.ktor.server.core)
    testImplementation(libs.ktor.gson)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    implementation(kotlin("reflect"))
}
