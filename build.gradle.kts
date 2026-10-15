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

// ===== 单元测试覆盖率（JaCoCo）=====
// 各 Android 模块 debug 单测开启覆盖率；`./gradlew jacocoAggregateReport` 汇总 HTML/XML/CSV 到 build/reports/jacoco/aggregate
val coverageModules = listOf(":app", ":hook", ":client", ":server", ":theme", ":ocr", ":shell", ":tap")
subprojects {
    if (path !in coverageModules) return@subprojects
    val enable: (com.android.build.api.dsl.CommonExtension<*, *, *, *, *, *>) -> Unit = { ext ->
        ext.buildTypes.getByName("debug").enableUnitTestCoverage = true
        // Robolectric 用自有 ClassLoader 加载被测类，需 includeNoLocationClasses 才能记录覆盖
        ext.testOptions.unitTests.all { t ->
            t.extensions.configure(JacocoTaskExtension::class.java) {
                isIncludeNoLocationClasses = true
                excludes = listOf("jdk.internal.*")
            }
        }
    }
    plugins.withId("com.android.application") { enable(extensions.getByType(com.android.build.api.dsl.ApplicationExtension::class.java)) }
    plugins.withId("com.android.library") { enable(extensions.getByType(com.android.build.api.dsl.LibraryExtension::class.java)) }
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
    dependsOn(projs.map { "${it.path}:testDebugUnitTest" })
    executionData.setFrom(projs.map { p -> p.fileTree(p.layout.buildDirectory) { include("outputs/unit_test_code_coverage/debugUnitTest/*.exec", "jacoco/testDebugUnitTest.exec") } })
    classDirectories.setFrom(projs.map { p ->
        p.fileTree(p.layout.buildDirectory) {
            include("tmp/kotlin-classes/debug/**", "intermediates/javac/debug/compileDebugJavaWithJavac/classes/**")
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
