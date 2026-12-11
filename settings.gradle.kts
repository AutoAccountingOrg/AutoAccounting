pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        exclusiveContent {
            forRepository {
                maven { url = uri("https://api.xposed.info/") }
            }
            filter {
                includeGroup("de.robv.android.xposed")
            }
        }
        maven {
            url = uri("https://jitpack.io")
            content {
                includeGroupByRegex("com\\.github\\..*")
            }
        }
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
include(":ai")
// ai 为 Git 子模块（AnkioTomas/ai），在线/本地 LLM provider 注册表，构建脚本由宿主提供
project(":ai").projectDir = file("ai/lib")
project(":ai").buildFileName = "../../gradle/submodules/ai.gradle.kts"
include(":test")
include(":theme")
// theme 为 Git 子模块（AnkioTomas/theme），库代码在 theme/lib，构建脚本由宿主提供
project(":theme").projectDir = file("theme/lib")
project(":theme").buildFileName = "../../gradle/submodules/theme.gradle.kts"
include(":theme-demo")
// theme demo app（theme/app），构建脚本由宿主提供，便于在宿主 Run 配置里直接运行
project(":theme-demo").projectDir = file("theme/app")
project(":theme-demo").buildFileName = "../../gradle/submodules/theme-demo.gradle.kts"
include(":hook:")
include(":tap:")
