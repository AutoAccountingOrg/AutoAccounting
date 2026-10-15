package net.ankio.auto

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 覆盖率配置：聚合任务存在，且包含 Robolectric 所需 includeNoLocationClasses */
class CoverageConfigTest {
    @Test fun aggregateCoverageIsConfigured() {
        val root = File("../build.gradle.kts").readText()
        assertTrue(root.contains("jacocoAggregateReport"))
        assertTrue(root.contains("isIncludeNoLocationClasses = true"))
        listOf(":app", ":hook", ":client", ":server", ":theme").forEach { assertTrue(it, root.contains("\"$it\"")) }
        assertTrue(File("../scripts/coverage_by_module.py").exists())
    }
}
