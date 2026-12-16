package com.qirshak.app.domain.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

internal data class UpdateAsset(
    /** Orders one release above another even when the release states no build number. */
    val order: Long,
    /** The exact build number the release states, when it states one. */
    val code: Long?,
    val size: Long,
    val sha256: String?,
    val url: String,
    /** When this file was put on the release. A re-upload under the same version moves it. */
    val updatedAt: Long,
)

internal sealed interface UpdateCheck {
    data object Current : UpdateCheck
    data object NoMetadata : UpdateCheck
    data class Available(val asset: UpdateAsset) : UpdateCheck
}

internal object AppUpdate {
    private const val repo = "HamzaHossam01/qirshak"
    private const val appName = "qirshak"
    private const val maxApkBytes = 100L * 1024 * 1024
    private val buildLabel = Regex("versioncode\\s*[=:]\\s*([1-9][0-9]{0,18})", RegexOption.IGNORE_CASE)
    private val shaLabel = Regex("sha256:([0-9a-fA-F]{64})")
    private val versionTag = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)")
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS).build()

    /**
     * Reads one release. The tag (v1.0.4) and the build number in the asset label are the only
     * things it trusts about which version a release is; the APK's file name is not one of them,
     * because a release can carry the same file under several names.
     */
    fun select(
        json: JSONObject,
        installedCode: Long,
        installedName: String,
        installedUpdatedAt: Long = 0L,
        installedSha256: String? = null,
    ): UpdateCheck {
        if (json.optBoolean("draft") || json.optBoolean("prerelease")) return UpdateCheck.NoMetadata
        val tag = json.optString("tag_name")
        val tagVersion = versionOf(tag) ?: return UpdateCheck.NoMetadata
        val apk = pickApk(json.optJSONArray("assets")) ?: return UpdateCheck.NoMetadata
        val url = apk.optString("browser_download_url")
        if (!isReleaseUrl(url, tag)) return UpdateCheck.NoMetadata
        val size = apk.optLong("size", 0L)
        if (size !in 1..maxApkBytes) return UpdateCheck.NoMetadata
        val code = buildNumberOf(apk.optString("label"))
        val sha = shaLabel.find(apk.optString("digest"))?.groupValues?.get(1)?.lowercase()
        // نفس الملف اللي متثبت: مفيش أي حاجة تتعرض، حتى لو الريليز نفسه اتعدل.
        if (sha != null && installedSha256 != null && sha == installedSha256) return UpdateCheck.Current
        val updatedAt = updatedAt(apk.optString("updated_at"))
        val newerByVersion = versionOf(installedName)?.let { compare(tagVersion, it) > 0 } == true
        val newerByCode = code != null && code > installedCode
        // رفعة جديدة على نفس الريليز: الملف أحدث من النسخة المتثبتة، فنعرضها.
        val reUploaded = updatedAt > 0L && updatedAt > installedUpdatedAt
        if (!newerByVersion && !newerByCode && !reUploaded) return UpdateCheck.Current
        return UpdateCheck.Available(
            UpdateAsset(
                order = maxOf(code ?: 0L, ordinal(tagVersion), if (reUploaded) updatedAt else 0L),
                code = code,
                size = size,
                sha256 = sha,
                url = url,
                updatedAt = updatedAt,
            ),
        )
    }

    suspend fun check(
        installedCode: Long,
        installedName: String,
        installedUpdatedAt: Long = 0L,
        installedSha256: String? = null,
    ): UpdateCheck = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("https://api.github.com/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json").build()
        http.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val stream = requireNotNull(response.body).byteStream()
            val buffer = stream.readNBytesCompat(1024 * 1024 + 1)
            check(buffer.size <= 1024 * 1024)
            select(
                JSONObject(buffer.toString(Charsets.UTF_8)),
                installedCode,
                installedName,
                installedUpdatedAt,
                installedSha256,
            )
        }
    }

    /** The APK in a release, whatever it is called: any `.apk` asset, preferring one named after the app. */
    private fun pickApk(assets: JSONArray?): JSONObject? {
        if (assets == null) return null
        var best: JSONObject? = null
        var bestNamed = false
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            if (asset.optString("state") != "uploaded") continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val named = name.startsWith(appName, ignoreCase = true)
            if (best == null || (named && !bestNamed)) {
                best = asset
                bestNamed = named
            }
        }
        return best
    }

    /** The download must be this repo's own release file, whatever the asset is called. */
    private fun isReleaseUrl(url: String, tag: String): Boolean {
        if (tag.isEmpty()) return false
        val parsed = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        if (parsed.scheme != "https" || parsed.host != "github.com") return false
        return parsed.path?.startsWith("/$repo/releases/download/$tag/") == true
    }

    /** `2026-12-16T20:29:00Z` -> epoch millis, or 0 when the release did not say. */
    private fun updatedAt(text: String): Long =
        runCatching { java.time.Instant.parse(text).toEpochMilli() }.getOrDefault(0L)

    /** The build number the release states for its APK, as `versionCode=53` in the asset label. */
    private fun buildNumberOf(label: String): Long? =
        buildLabel.find(label)?.groupValues?.get(1)?.toLongOrNull()

    /** The three numbers of a `vX.Y.Z` tag or a version name, or null when there are none. */
    private fun versionOf(text: String): List<Int>? {
        val match = versionTag.find(text.trim()) ?: return null
        if (match.range.first != 0) return null
        return match.groupValues.drop(1).map { it.toIntOrNull() ?: return null }
    }

    private fun compare(a: List<Int>, b: List<Int>): Int {
        for (i in a.indices) {
            if (a[i] != b[i]) return if (a[i] < b[i]) -1 else 1
        }
        return 0
    }

    private fun ordinal(version: List<Int>): Long =
        version[0] * 1_000_000L + version[1] * 1_000L + version[2]

    private fun InputStream.readNBytesCompat(limit: Int): ByteArray {
        val result = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (result.size() < limit) {
            val n = read(buffer, 0, minOf(buffer.size, limit - result.size()))
            if (n < 0) break
            result.write(buffer, 0, n)
        }
        return result.toByteArray()
    }

    suspend fun download(context: Context, asset: UpdateAsset, installedCode: Long) =
        withContext(Dispatchers.IO) {
            val target = stagedFile(context)
            val tmp = File.createTempFile("download-", ".tmp", target.parentFile)
            try {
                val request = Request.Builder().url(asset.url).build()
                val first = http.newCall(request).execute()
                val response = if (first.isRedirect) {
                    val next = first.use { it.request.url.resolve(it.header("Location").orEmpty()) }
                    require(next != null && next.isHttps && next.port == 443 && next.host in setOf(
                        "release-assets.githubusercontent.com", "objects.githubusercontent.com",
                    ))
                    http.newCall(Request.Builder().url(next).build()).execute()
                } else first
                val digest = MessageDigest.getInstance("SHA-256")
                var bytes = 0L
                response.use { r ->
                    check(r.isSuccessful)
                    val body = requireNotNull(r.body)
                    tmp.outputStream().use { output ->
                        val input = body.byteStream()
                        val chunk = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(chunk)
                            if (n < 0) break
                            bytes += n
                            check(bytes <= asset.size)
                            digest.update(chunk, 0, n)
                            output.write(chunk, 0, n)
                        }
                    }
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                check(bytes == asset.size && (asset.sha256 == null || actual == asset.sha256))
                verifyIdentity(context, tmp, asset.code, installedCode)
                check(tmp.renameTo(target))
            } finally {
                tmp.delete()
            }
        }

    /**
     * A downloaded file is installed only when it is the same build or newer — never older.
     * Same build counts only when the bytes are not the ones already installed, which is what a
     * fix re-uploaded under the same version looks like.
     */
    internal fun acceptsDownload(downloadedCode: Long, installedCode: Long, sameFile: Boolean): Boolean =
        when {
            downloadedCode < installedCode -> false
            downloadedCode == installedCode -> !sameFile
            else -> true
        }

    @Suppress("DEPRECATION")
    private fun verifyIdentity(context: Context, file: File, expectedCode: Long?, installedCode: Long) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = requireNotNull(pm.getPackageArchiveInfo(file.path, flags))
        val installed = pm.getPackageInfo(context.packageName, flags)
        val actualCode = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
        // Compare the exact current signing certificate(s), not names or historical keys.
        fun signatures(info: PackageInfo): Set<String> {
            val raw = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
            return raw.orEmpty().map { it.toCharsString() }.toSet()
        }
        val trusted = signatures(installed)
        check(archive.packageName == installed.packageName && (expectedCode == null || actualCode == expectedCode))
        // نفس الملف متثبت؟ مفيش تثبيت. وأقدم من المتثبت؟ مرفوض قبل ما المثبّت يتفتح.
        check(acceptsDownload(actualCode, installedCode, sameFile = false))
        check(trusted.isNotEmpty() && signatures(archive) == trusted)
    }

    /** When the copy on this phone was installed. */
    fun installedAt(context: Context): Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    }.getOrDefault(0L)

    /** The sha256 of the APK that is installed right now, so an identical release is never re-offered. */
    suspend fun installedSha256(context: Context): String? = withContext(Dispatchers.IO) {
        runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            File(context.applicationInfo.sourceDir).inputStream().use { input ->
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    digest.update(chunk, 0, n)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    fun stagedFile(context: Context): File =
        File(File(context.filesDir, "updates").apply { mkdirs() }, "Qirshak.apk")

    suspend fun recheckStaged(context: Context, installedCode: Long): File = withContext(Dispatchers.IO) {
        val apk = stagedFile(context)
        require(apk.isFile && apk.length() in 1..maxApkBytes)
        verifyIdentity(context, apk, null, installedCode)
        apk
    }
}
