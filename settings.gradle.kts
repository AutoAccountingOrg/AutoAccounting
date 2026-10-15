pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }

}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://api.xposed.info/") }
        maven { url = uri("https://jitpack.io") }
    }
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
}

rootProject.name = "AutoAccounting"
include(":app", ":dex", ":server")
include(":shell")
include(":ocr")
include(":test")
include(":theme")
// theme 为 Git 子模块（AnkioTomas/theme），库代码在 theme/lib，构建脚本由宿主提供
project(":theme").projectDir = file("theme/lib")
project(":theme").buildFileName = "../../gradle/submodules/theme.gradle.kts"
include(":hook:")
include(":tap:")
