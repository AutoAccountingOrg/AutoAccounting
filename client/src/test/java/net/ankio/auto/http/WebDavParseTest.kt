package net.ankio.auto.http

import org.junit.Assert.assertEquals
import org.junit.Test

/** PROPFIND 响应解析需兼容不同 WebDAV 服务端的命名空间前缀 */
class WebDavParseTest {
    private val r = RequestsUtils()

    private fun xml(prefix: String, decl: String) = """<?xml version="1.0" encoding="utf-8"?>
        <${prefix}multistatus $decl>
          <${prefix}response><${prefix}href>/dav/AutoAccounting/</${prefix}href></${prefix}response>
          <${prefix}response><${prefix}href>/dav/AutoAccounting/backup_2026-10-15.pk</${prefix}href></${prefix}response>
          <${prefix}response><${prefix}href>/dav/AutoAccounting/%E5%A4%87%E4%BB%BD%202026.pk</${prefix}href></${prefix}response>
        </${prefix}multistatus>"""

    private val expected = listOf("备份 2026.pk", "backup_2026-10-15.pk")

    @Test fun upperAndLowerDPrefix() {
        assertEquals(expected, r.parseResponse(xml("D:", """xmlns:D="DAV:"""")))
        assertEquals(expected, r.parseResponse(xml("d:", """xmlns:d="DAV:"""")))
    }

    @Test fun otherPrefixesAndDefaultNamespace() {
        assertEquals(expected, r.parseResponse(xml("ns0:", """xmlns:ns0="DAV:"""")))
        assertEquals(expected, r.parseResponse(xml("", """xmlns="DAV:"""")))
    }

    @Test fun plusSignKeptLiterally() {
        val x = """<d:multistatus xmlns:d="DAV:"><d:response><d:href>/a/b+c.pk</d:href></d:response></d:multistatus>"""
        assertEquals(listOf("b+c.pk"), r.parseResponse(x))
    }
}
