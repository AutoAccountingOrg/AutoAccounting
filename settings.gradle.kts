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
include(":app", ":server", ":client")
// XposedLib 为 Git 子模块（AnkioTomas/XposedLib），提供 Dex 类查找等能力，构建脚本由宿主提供
include(":xposedlib")
project(":xposedlib").projectDir = file("XposedLib/lib")
project(":xposedlib").buildFileName = "../../gradle/submodules/xposedlib.gradle.kts"
include(":shell")
// shell 为 Git 子模块（AnkioTomas/shell），库代码在 shell/lib，构建脚本由宿主提供
project(":shell").projectDir = file("shell/lib")
project(":shell").buildFileName = "../../gradle/submodules/shell.gradle.kts"
include(":ocr")
include(":test")
include(":theme")
// theme 为 Git 子模块（AnkioTomas/theme），库代码在 theme/lib，构建脚本由宿主提供
project(":theme").projectDir = file("theme/lib")
project(":theme").buildFileName = "../../gradle/submodules/theme.gradle.kts"
include(":hook:")
include(":tap:")
