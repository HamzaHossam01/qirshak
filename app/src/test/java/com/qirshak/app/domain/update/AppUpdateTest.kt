package com.qirshak.app.domain.update

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdateTest {
    /** The shape of the real v1.0.4 release: three assets, no asset labels at all. */
    private val live = """
        {"tag_name":"v1.0.4","draft":false,"prerelease":false,"assets":[
          {"name":"Qirshak-1.0.4.apk","label":"","state":"uploaded","size":25287388,
           "digest":"sha256:${"e".repeat(64)}",
           "browser_download_url":"https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.4/Qirshak-1.0.4.apk"},
          {"name":"Qirshak-1.0.4.apk.sha256","label":"","state":"uploaded","size":95,
           "digest":"sha256:${"f".repeat(64)}",
           "browser_download_url":"https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.4/Qirshak-1.0.4.apk.sha256"},
          {"name":"Qirshak.apk","label":"","state":"uploaded","size":25287388,
           "digest":"sha256:${"e".repeat(64)}",
           "browser_download_url":"https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.4/Qirshak.apk"}
        ]}
    """.trimIndent()

    /** The same release once its APK carries the build number in the asset label. */
    private val labelled = live.replace("\"label\":\"\"", "\"label\":\"versionCode=53\"")

    @Test fun aReleaseWithNoLabelsIsStillFoundByItsTag() {
        val found = AppUpdate.select(JSONObject(live), 52, "1.0.3") as UpdateCheck.Available
        assertTrue(found.asset.url.endsWith(".apk"))
        assertTrue(found.asset.url.startsWith("https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.4/"))
        assertEquals(25287388L, found.asset.size)
        assertEquals("e".repeat(64), found.asset.sha256)
        assertEquals(null, found.asset.code)
        assertEquals(1000004L, found.asset.order)
    }

    @Test fun theSameVersionIsNotAnUpdate() {
        assertEquals(UpdateCheck.Current, AppUpdate.select(JSONObject(live), 53, "1.0.4"))
        assertEquals(UpdateCheck.Current, AppUpdate.select(JSONObject(labelled), 53, "1.0.4"))
    }

    @Test fun aNewerBuildUnderTheSameNameIsAnUpdate() {
        val found = AppUpdate.select(JSONObject(labelled), 52, "1.0.4") as UpdateCheck.Available
        assertEquals(53L, found.asset.code)
        assertTrue("مفتاح الترتيب لازم يكبّر، مش رقم البيلد", found.asset.order > 53L)
    }

    /** The shape of the real v1.0.6 release: no asset label, the build number in the body. */
    private val bodyStated = live
        .replace("v1.0.4", "v1.0.6")
        .replace("Qirshak-1.0.4.apk", "Qirshak-1.0.6.apk")
        .replace("Qirshak.apk", "Qirshak.apk")
        .replaceFirst("{", "{\"body\":\"Release 1.0.6 — versionCode 74\",")

    @Test fun theBuildNumberIsReadFromTheBodyWhenTheAssetHasNoLabel() {
        val found = AppUpdate.select(JSONObject(bodyStated), 73, "1.0.5") as UpdateCheck.Available
        assertEquals(74L, found.asset.code)
        assertEquals("1.0.6", found.asset.versionName)
    }

    @Test fun aHigherNameWithAnOlderBuildIsNotAnUpdate() {
        // اللي عندنا 1.0.5 ببناء 75، والريليز العام 1.0.6 ببناء 74: الاسم أعلى والبناء أقل،
        // والبناء هو الفيصل، فمفيش تحديث.
        assertEquals(UpdateCheck.Current, AppUpdate.select(JSONObject(bodyStated), 75, "1.0.5"))
    }

    @Test fun anInstalledBuildAheadOfTheReleaseIsNotDowngraded() {
        assertEquals(UpdateCheck.Current, AppUpdate.select(JSONObject(live), 60, "1.0.6"))
    }

    @Test fun theAssetNameDoesNotHaveToMatch() {
        val renamed = live
            .replace("Qirshak-1.0.4.apk.sha256", "checksums.txt")
            .replace("Qirshak-1.0.4.apk", "app-release.apk")
            .replace("Qirshak.apk", "app-release-signed.apk")
        val found = AppUpdate.select(JSONObject(renamed), 52, "1.0.3") as UpdateCheck.Available
        assertEquals("https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.4/app-release.apk", found.asset.url)
    }

    @Test fun aReleaseWithoutAnApkSaysNothing() {
        val noApk = """{"tag_name":"v1.0.5","draft":false,"prerelease":false,"assets":[
            {"name":"notes.txt","label":"","state":"uploaded","size":12,"digest":"","browser_download_url":"https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.5/notes.txt"}]}"""
        assertEquals(UpdateCheck.NoMetadata, AppUpdate.select(JSONObject(noApk), 52, "1.0.4"))
    }

    @Test fun aDownloadFromSomewhereElseIsRefused() {
        assertEquals(
            UpdateCheck.NoMetadata,
            AppUpdate.select(JSONObject(live.replace("https://github.com/", "https://example.com/")), 52, "1.0.3"),
        )
        // ملف من إصدار تاني تحت نفس الريليز: مرفوض، حتى لو فيه ملف تاني باسم صحيح.
        val wrongTag = """{"tag_name":"v1.0.4","draft":false,"prerelease":false,"assets":[
            {"name":"Qirshak.apk","label":"","state":"uploaded","size":1000,
             "browser_download_url":"https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.9/Qirshak.apk"}]}"""
        assertEquals(UpdateCheck.NoMetadata, AppUpdate.select(JSONObject(wrongTag), 52, "1.0.3"))
    }

    @Test fun aPrereleaseIsIgnored() {
        assertEquals(UpdateCheck.NoMetadata, AppUpdate.select(JSONObject(live.replace("\"prerelease\":false", "\"prerelease\":true")), 52, "1.0.3"))
    }

    @Test fun aReUploadedReleaseUnderTheSameNameIsAnUpdate() {
        // نفس الاسم ونفس الرقم، لكن الملف اترفع تاني بعد ما النسخة دي اتثبتت.
        val reinstalled = live.replace("\"size\":25287388,", "\"size\":25287388,\"updated_at\":\"2026-12-16T20:29:00Z\",")
        val installedAt = java.time.Instant.parse("2026-12-10T09:00:00Z").toEpochMilli()
        val found = AppUpdate.select(JSONObject(reinstalled), 53, "1.0.4", installedAt) as UpdateCheck.Available
        assertTrue(found.asset.url.endsWith(".apk"))
        assertEquals(java.time.Instant.parse("2026-12-16T20:29:00Z").toEpochMilli(), found.asset.updatedAt)
    }

    @Test fun onceInstalledTheSameFileIsNotOfferedAgain() {
        val reinstalled = live.replace("\"size\":25287388,", "\"size\":25287388,\"updated_at\":\"2026-12-16T20:29:00Z\",")
        // اتثبتت بعد الرفعة: مفيش أي حاجة تتعرض تاني.
        val installedLater = java.time.Instant.parse("2026-12-16T20:31:00Z").toEpochMilli()
        assertEquals(
            UpdateCheck.Current,
            AppUpdate.select(JSONObject(reinstalled), 53, "1.0.4", installedLater),
        )
        // ونفس الملف بالظبط متثبت: برضه مفيش حاجة.
        assertEquals(
            UpdateCheck.Current,
            AppUpdate.select(JSONObject(reinstalled), 53, "1.0.4", 0L, "e".repeat(64)),
        )
    }

    @Test fun downloadProgressUsesTheActualByteCountsAndContentRangeTotal() {
        assertEquals(50, AppUpdate.progressPercent(500L, 1_000L) ?: -1)
        assertEquals(100, AppUpdate.progressPercent(1_500L, 1_000L) ?: -1)
        assertNull(AppUpdate.progressPercent(500L, -1L))
        assertEquals(1_000L, AppUpdate.parseContentRangeTotal("bytes 200-399/1000", 200L) ?: -1L)
        assertEquals(-1L, AppUpdate.parseContentRangeTotal("bytes 200-399/*", 200L) ?: 0L)
        assertNull(AppUpdate.parseContentRangeTotal("bytes 201-399/1000", 200L))
        assertTrue(AppUpdate.shouldRetryHttpStatus(408))
        assertTrue(AppUpdate.shouldRetryHttpStatus(429))
        assertTrue(AppUpdate.shouldRetryHttpStatus(503))
        assertFalse(AppUpdate.shouldRetryHttpStatus(404))
    }

    @Test fun aDowngradeIsNeverInstalled() {
        assertTrue(AppUpdate.acceptsDownload(53, 52, sameFile = false))
        assertFalse("أقدم من المتثبت", AppUpdate.acceptsDownload(51, 52, sameFile = false))
        assertFalse("نفس الملف", AppUpdate.acceptsDownload(52, 52, sameFile = true))
        assertTrue("نفس الرقم بملف مختلف", AppUpdate.acceptsDownload(52, 52, sameFile = false))
    }
}
