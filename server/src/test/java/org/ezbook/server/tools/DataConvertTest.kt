package org.ezbook.server.tools

import org.ezbook.server.tools.DataConvert.removeCodeBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 原始数据转为 AI 可读文本 */
class DataConvertTest {
    @Test fun plainTextUnchanged() {
        assertEquals("已支付¥23.40 微信支付", DataConvert.convert("  已支付¥23.40 微信支付 "))
    }

    @Test fun flatObject() {
        assertEquals("title:微信支付,text:已支付¥23.40,t:1792", DataConvert.convert("""{"title":"微信支付","text":"已支付¥23.40","t":1792}"""))
    }

    @Test fun nestedAndArrayAndNull() {
        assertEquals("a:【b:1】,c:【1,x】,d:【null】", DataConvert.convert("""{"a":{"b":1},"c":[1,"x"],"d":null}"""))
    }

    @Test fun jsonInsideStringIsExpandedAndNewlinesRemoved() {
        assertEquals("data:【m:9】,s:l1l2", DataConvert.convert("""{"data":"{\"m\":9}","s":"l1\nl2"}"""))
    }

    @Test fun invalidJsonStringKeptAsIs() {
        assertEquals("s:{oops", DataConvert.convert("""{"s":"{oops"}"""))
    }

    @Test fun codeBlocks() {
        assertEquals("{\"a\":1}", "说明\n```json\n{\"a\":1}\n```\n结束".removeCodeBlock())
        assertEquals("x\ny", "```\nx\n``` 和 ```js\ny```".removeMarkdown())
        assertEquals("no fence", " no fence ".removeCodeBlock())
    }

    @Test fun base64Helpers() {
        assertTrue("data:image/png;base64,AAA".isBase64Image())
        assertFalse("AAA".isBase64Image())
        assertEquals("AAA", "data:image/png;base64,AAA".removeBase64Prefix())
        assertEquals("AAA", "AAA".removeBase64Prefix())
    }
}
