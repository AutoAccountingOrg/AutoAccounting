package net.ankio.auto.http

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 验证 WebDAV PROPFIND 响应解析的各种 XML 格式。 */
class ParseResponseTest {

    private fun parse(xml: String) = RequestsUtils().parseResponse(xml)

    @Test fun extractsFilenamesFromDAVResponse() {
        val xml = """<?xml version="1.0" encoding="utf-8"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response>
                <d:href>/dav/ledger.db</d:href>
              </d:response>
              <d:response>
                <d:href>/dav/notes.txt</d:href>
              </d:response>
            </d:multistatus>"""
        // 结果按 reversed 顺序（最后一条最先），故 notes.txt 在前
        assertEquals(listOf("notes.txt", "ledger.db"), parse(xml))
    }

    @Test fun skipsEmptyDisplayNames() {
        val xml = """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:">
              <d:response><d:href>/dav/folder/</d:href></d:response>
              <d:response><d:href>/dav/file.txt</d:href></d:response>
            </d:multistatus>"""
        assertEquals(listOf("file.txt"), parse(xml))
    }

    @Test fun handlesDefaultNamespaceWithoutPrefix() {
        val xml = """<?xml version="1.0"?>
            <multistatus>
              <response><href>/dav/test.bin</href></response>
            </multistatus>"""
        assertEquals(listOf("test.bin"), parse(xml))
    }

    @Test fun handlesAltPrefixes() {
        val xml = """<?xml version="1.0"?>
            <D:multistatus xmlns:D="DAV:">
              <D:response><D:href>/dav/a.doc</D:href></D:response>
              <D:response><D:href>/dav/b.doc</D:href></D:response>
            </D:multistatus>"""
        assertEquals(listOf("b.doc", "a.doc"), parse(xml))
    }

    @Test fun decodesUrlEncodedFilenames() {
        val xml = """<?xml version="1.0"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response><d:href>/dav/hello%20world.txt</d:href></d:response>
              <d:response><d:href>/dav/plus%2Bsign.txt</d:href></d:response>
            </d:multistatus>"""
        assertEquals(listOf("plus+sign.txt", "hello world.txt"), parse(xml))
    }

    @Test fun emptyResponseReturnsEmptyList() {
        val xml = """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:"></d:multistatus>"""
        assertEquals(emptyList<String>(), parse(xml))
    }

    @Test fun ignoresMalformedResponseWithoutHref() {
        val xml = """<?xml version="1.0"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response></d:response>
              <d:response><d:href>/dav/ok.txt</d:href></d:response>
            </d:multistatus>"""
        assertEquals(listOf("ok.txt"), parse(xml))
    }
}
