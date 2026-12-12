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
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

internal data class UpdateAsset(val code: Long, val size: Long, val sha256: String, val url: String)
internal sealed interface UpdateCheck {
    data object Current : UpdateCheck
    data object NoMetadata : UpdateCheck
    data class Available(val asset: UpdateAsset) : UpdateCheck
}

internal object AppUpdate {
    private const val repo = "HamzaHossam01/qirshak"
    private const val maxApkBytes = 100L * 1024 * 1024
    private val codeLabel = Regex("versionCode=([1-9][0-9]{0,18})")
    private val shaLabel = Regex("sha256:([0-9a-f]{64})")
    private val tagPattern = Regex("v[0-9]+(?:\\.[0-9]+){2}")
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS).build()

    fun select(json: JSONObject, installedCode: Long): UpdateCheck {
        require(!json.optBoolean("draft") && !json.optBoolean("prerelease"))
        val tag = json.getString("tag_name")
        require(tagPattern.matches(tag))
        val arr = json.getJSONArray("assets")
        val assets = (0 until arr.length()).map { arr.getJSONObject(it) }
            .filter { it.optString("name") == "Qirshak.apk" && it.optString("state") == "uploaded" }
        val asset = assets.singleOrNull() ?: return UpdateCheck.NoMetadata
        val code = codeLabel.matchEntire(asset.optString("label"))?.groupValues?.get(1)?.toLongOrNull()
            ?: return UpdateCheck.NoMetadata
        if (code <= installedCode) return UpdateCheck.Current
        val sha = shaLabel.matchEntire(asset.optString("digest"))?.groupValues?.get(1)
            ?: return UpdateCheck.NoMetadata
        val size = asset.optLong("size")
        val url = "https://github.com/$repo/releases/download/$tag/Qirshak.apk"
        require(size in 1..maxApkBytes && asset.optString("browser_download_url") == url)
        return UpdateCheck.Available(UpdateAsset(code, size, sha, url))
    }

    suspend fun check(installedCode: Long): UpdateCheck = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("https://api.github.com/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json").build()
        http.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val stream = requireNotNull(response.body).byteStream()
            val buffer = stream.readNBytesCompat(1024 * 1024 + 1)
            check(buffer.size <= 1024 * 1024)
            select(JSONObject(buffer.toString(Charsets.UTF_8)), installedCode)
        }
    }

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
                check(bytes == asset.size && digest.digest().joinToString("") { "%02x".format(it) } == asset.sha256)
                verifyIdentity(context, tmp, asset.code, installedCode)
                check(tmp.renameTo(target))
            } finally {
                tmp.delete()
            }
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
        check(archive.packageName == installed.packageName && (expectedCode == null || actualCode == expectedCode) && actualCode > installedCode)
        check(trusted.isNotEmpty() && signatures(archive) == trusted)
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
