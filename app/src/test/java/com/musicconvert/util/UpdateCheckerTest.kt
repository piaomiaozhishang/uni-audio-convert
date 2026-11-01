package com.musicconvert.util

import org.junit.Assert.*
import org.junit.Test

class UpdateCheckerTest {
    @Test fun remoteFieldsControlUpdateAndDownload() {
        val json = """{"versionCode":1003,"versionName":"0.1.2","minSdk":26,"url":"https://example.com/download","notes":"自定义公告","forceUpdate":true}"""
        val update = UpdateChecker.parseManifest(json, "0.1.1", 1002, 26) as UpdateChecker.Result.Newer
        assertEquals("https://example.com/download", update.url)
        assertEquals("自定义公告", update.announcement)
        assertTrue(update.forceUpdate)
        assertEquals(UpdateChecker.Result.Latest("https://example.com/download"),
            UpdateChecker.parseManifest(json, "0.1.1", 1003, 26))
        assertTrue(UpdateChecker.parseManifest(json, "0.1.1", 1002, 25) is UpdateChecker.Result.Failed)
    }

    @Test fun rejectsUnsafeLinksAndMalformedFlags() {
        for (extra in listOf(""""url":"javascript:alert(1)"""", """"forceUpdate":"false"""",
            """"versionCode":1.5""", """"minSdk":-1""")) {
            assertTrue(UpdateChecker.parseManifest("""{"versionName":"0.2.0",$extra}""", "0.1.0")
                is UpdateChecker.Result.Failed)
        }
    }

    @Test fun comparesNumericSegmentsAndIgnoresBuildSuffix() {
        assertTrue(UpdateChecker.compare("0.10.0", "0.9.9") > 0)
        assertTrue(UpdateChecker.compare("1.0.0", "0.99.99") > 0)
        assertEquals(0, UpdateChecker.compare("v0.1.0", "0.1.0-preview"))
        assertEquals(0, UpdateChecker.compare("1.2", "1.2.0"))
    }

    @Test fun parsesAnnouncementAndUsesDefaultsForVersionOnlyConfig() {
        val result = UpdateChecker.parseManifest(
            """{"version":"0.2.0","title":"更新公告","announcement":"第一行\n第二行"}""", "0.1.0"
        ) as UpdateChecker.Result.Newer
        assertEquals("更新公告", result.title)
        assertEquals("第一行\n第二行", result.announcement)
        val minimal = UpdateChecker.parseManifest("""{"version":"0.2.0"}""", "0.1.0")
            as UpdateChecker.Result.Newer
        assertTrue(minimal.announcement.isNotBlank())
    }

    @Test fun sameVersionAndOlderDoNotShowAnUpdate() {
        assertEquals(UpdateChecker.Result.Latest(),
            UpdateChecker.parseManifest("""{"version":"0.1.0"}""", "0.1.0-preview"))
        assertEquals(UpdateChecker.Result.Latest(),
            UpdateChecker.parseManifest("""{"version":"0.1.0"}""", "0.2.0"))
    }

    @Test fun rejectsEmptyMalformedHtmlOrInvalidVersions() {
        for (text in listOf("", "{}", "<html>登录</html>", """{"version":2}""",
            """{"version":"latest"}""", """{"version":"1..2"}""",
            """{"version":"999999999999999999999999999999.1"}""")) {
            assertTrue(text, UpdateChecker.parseManifest(text, "0.1.0") is UpdateChecker.Result.Failed)
        }
    }

    @Test fun handlesBomAndBlankOptionalText() {
        val result = UpdateChecker.parseManifest(
            "\uFEFF" + """{"version":"0.2.0","title":" ","announcement":""}""", "0.1.0"
        ) as UpdateChecker.Result.Newer
        assertEquals("发现新版本", result.title)
        assertTrue(result.announcement.isNotBlank())
    }
}
