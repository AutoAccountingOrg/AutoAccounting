// Top-level build file where you can add configuration options common to all sub-projects/modules.


plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.autoresconfig) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinSerialization) apply false
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

// 版本号：App 与 :hook（BuildConfig）共用
val appVersionName by extra("4.0.2")
val appVersionCode by extra(
    java.util.Calendar.getInstance().let {
        it.get(java.util.Calendar.YEAR) * 10000 + (it.get(java.util.Calendar.MONTH) + 1) * 100 + it.get(java.util.Calendar.DAY_OF_MONTH)
    }
)
val appApplicationId by extra("net.ankio.auto")

// ===== 构建变体裁剪与单元测试加速 =====
// 仅在显式请求覆盖率任务（如 `./gradlew jacocoAggregateReport`）或传入 `-Pcoverage` 时启用 JaCoCo，
// 避免日常开发构建与普通单测为 Robolectric 数万个框架类执行字节码插桩。
val enableCoverage = providers.gradleProperty("coverage").isPresent ||
    gradle.startParameter.taskNames.any {
        it.contains("jacoco", ignoreCase = true) || it.contains("Coverage", ignoreCase = true)
    }

val coverageModules = listOf(":app", ":hook", ":client", ":server", ":theme", ":ocr", ":shell", ":tap")
subprojects {
    tasks.withType<Test>().configureEach {
        maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
        jvmArgs(
            "-Xmx2g",
            "-XX:+UseParallelGC",
            "-XX:+TieredCompilation",
            "-XX:TieredStopAtLevel=1",
        )
    }

    val configureCoverage: (com.android.build.api.dsl.CommonExtension) -> Unit = { ext ->
        if (enableCoverage && path in coverageModules) {
            ext.buildTypes.getByName("debug").enableUnitTestCoverage = true
            // Robolectric 用自有 ClassLoader 加载被测类，需 includeNoLocationClasses 才能记录覆盖
            ext.testOptions.unitTests.all { t ->
                t.extensions.configure(JacocoTaskExtension::class.java) {
                    isIncludeNoLocationClasses = true
                    excludes = listOf("jdk.internal.*")
                }
            }
        }
    }

    plugins.withId("com.android.application") {
        configureCoverage(extensions.getByType(com.android.build.api.dsl.ApplicationExtension::class.java))
        extensions.configure(com.android.build.api.variant.ApplicationAndroidComponentsExtension::class.java) {
            beforeVariants(selector().withBuildType("release")) { variantBuilder ->
                variantBuilder.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
            }
        }
    }
    plugins.withId("com.android.library") {
        configureCoverage(extensions.getByType(com.android.build.api.dsl.LibraryExtension::class.java))
        val hasAndroidTest = layout.projectDirectory.dir("src/androidTest").asFile.exists()
        extensions.configure(com.android.build.api.variant.LibraryAndroidComponentsExtension::class.java) {
            beforeVariants { variantBuilder ->
                if (variantBuilder.buildType == "release") {
                    variantBuilder.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
                }
                if (!hasAndroidTest) {
                    variantBuilder.deviceTests[com.android.build.api.variant.DeviceTestBuilder.ANDROID_TEST_TYPE]?.enable = false
                }
            }
        }
    }
}

apply(plugin = "jacoco")
val coverageExcludes = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*", "**/*_Impl*.*", "**/*\$\$serializer.*",
    "**/ComposableSingletons*.*", "**/*Preview*.*", "**/databinding/**",
)
tasks.register<JacocoReport>("jacocoAggregateReport") {
    group = "verification"
    description = "Aggregated unit-test coverage for ${coverageModules.joinToString()}"
    val projs = coverageModules.mapNotNull { findProject(it) }
    // :app 和 :hook 按 Xposed API 分 legacy / modern，覆盖率取 legacy
    fun variant(p: Project) = if (p.path == ":app" || p.path == ":hook") "legacyDebug" else "debug"
    fun variantTask(p: Project) = variant(p).replaceFirstChar { it.uppercase() }
    dependsOn(projs.map { "${it.path}:test${variantTask(it)}UnitTest" })
    executionData.setFrom(projs.map { p -> p.fileTree(p.layout.buildDirectory) { include("outputs/unit_test_code_coverage/${variant(p)}UnitTest/*.exec", "jacoco/test${variantTask(p)}UnitTest.exec") } })
    classDirectories.setFrom(projs.map { p ->
        p.fileTree(p.layout.buildDirectory) {
            include("tmp/kotlin-classes/${variant(p)}/**", "intermediates/javac/${variant(p)}/compile${variantTask(p)}JavaWithJavac/classes/**")
            exclude(coverageExcludes)
        }
    })
    sourceDirectories.setFrom(projs.flatMap { p -> listOf(p.file("src/main/java"), p.file("src/main/kotlin")) })
    reports {
        xml.required.set(true); csv.required.set(true); html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/aggregate/html"))
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/aggregate/report.xml"))
        csv.outputLocation.set(layout.buildDirectory.file("reports/jacoco/aggregate/report.csv"))
    }
}
