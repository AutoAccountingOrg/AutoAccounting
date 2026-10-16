package org.ezbook.server.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsonExtractTest {
    @Test fun plain() = assertEquals("""{"a":1}""", extractJsonObject("""{"a":1}"""))
    @Test fun codeFence() = assertEquals("""{"a":1}""", extractJsonObject("```json\n{\"a\":1}\n```"))
    @Test fun thinkAndProse() = assertEquals("""{"a":"}"}""", extractJsonObject("<think>let me {think}</think>Here you go: {\"a\":\"}\"} thanks"))
    @Test fun danglingThinkClose() = assertEquals("""{"b":2}""", extractJsonObject("reasoning...</think>\n{\"b\":2}"))
    @Test fun nested() = assertEquals("""{"a":{"b":[1,{"c":2}]}}""", extractJsonObject("x {\"a\":{\"b\":[1,{\"c\":2}]}} y {\"z\":1}"))
    @Test fun unbalancedIsNull() = assertNull(extractJsonObject("{\"a\":{\"b\":1}"))
    @Test fun emptyIsNull() = assertNull(extractJsonObject("no json here"))
}
