package com.qirshak.app.domain.update

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdateTest {
    private val release = """
        {"tag_name":"v1.0.1","draft":false,"prerelease":false,"assets":[{
          "name":"Qirshak.apk","label":"versionCode=34","state":"uploaded",
          "size":1000,"digest":"sha256:${"a".repeat(64)}",
          "browser_download_url":"https://github.com/HamzaHossam01/qirshak/releases/download/v1.0.1/Qirshak.apk"
        }]}
    """.trimIndent()

    @Test fun metadataComparisonUsesCodeEvenWithSameTag() {
        val found = AppUpdate.select(JSONObject(release), 33) as UpdateCheck.Available
        assertEquals(34L, found.asset.code)
        assertEquals("a".repeat(64), found.asset.sha256)
        assertEquals(UpdateCheck.Current, AppUpdate.select(JSONObject(release), 34))
        assertEquals(UpdateCheck.Current, AppUpdate.select(JSONObject(release), 35))
    }

    @Test fun missingCodeOrDigestDoesNotStartDownload() {
        assertEquals(UpdateCheck.NoMetadata, AppUpdate.select(JSONObject(release.replace("versionCode=34", "")), 33))
        assertEquals(UpdateCheck.NoMetadata, AppUpdate.select(JSONObject(release.replace("sha256:", "invalid:")), 33))
    }

    @Test fun rejectsOffRepositoryAsset() {
        assertThrows(IllegalArgumentException::class.java) {
            AppUpdate.select(JSONObject(release.replace("https://github.com/", "https://example.com/")), 33)
        }
    }
}
