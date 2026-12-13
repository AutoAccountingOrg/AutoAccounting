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
// xposed 为 Git 子模块（android-kotlin-ui/xposed），提供 Dex 类查找等能力，构建脚本由宿主提供
include(":xposed")
project(":xposed").projectDir = file("xposed/lib")
project(":xposed").buildFileName = "../../gradle/submodules/xposed.gradle.kts"
include(":shell")
// shell 为 Git 子模块（android-kotlin-ui/shell），库代码在 shell/lib，构建脚本由宿主提供
project(":shell").projectDir = file("shell/lib")
project(":shell").buildFileName = "../../gradle/submodules/shell.gradle.kts"
include(":shell-demo")
// shell demo app（shell/app），Compose + theme 组件演示 Shell 公开 API，接入宿主 Run 配置
project(":shell-demo").projectDir = file("shell/app")
project(":shell-demo").buildFileName = "../../gradle/submodules/shell-demo.gradle.kts"
include(":ocr")
include(":ai")
// ai 为 Git 子模块（android-kotlin-ui/ai），在线/本地 LLM provider 注册表，构建脚本由宿主提供
project(":ai").projectDir = file("ai/lib")
project(":ai").buildFileName = "../../gradle/submodules/ai.gradle.kts"
include(":ai-demo")
// ai demo app（ai/app），与 theme-demo 同理接入宿主 Run 配置
project(":ai-demo").projectDir = file("ai/app")
project(":ai-demo").buildFileName = "../../gradle/submodules/ai-demo.gradle.kts"
include(":test")
include(":theme")
// theme 为 Git 子模块（android-kotlin-ui/theme），库代码在 theme/lib，构建脚本由宿主提供
project(":theme").projectDir = file("theme/lib")
project(":theme").buildFileName = "../../gradle/submodules/theme.gradle.kts"
include(":theme-demo")
// theme demo app（theme/app），构建脚本由宿主提供，便于在宿主 Run 配置里直接运行
project(":theme-demo").projectDir = file("theme/app")
project(":theme-demo").buildFileName = "../../gradle/submodules/theme-demo.gradle.kts"
include(":hook:")
include(":tap:")
