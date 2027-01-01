package com.qirshak.app.domain.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

internal data class UpdateAsset(
    /** Orders one release above another even when the release states no build number. */
    val order: Long,
    /** اسم النسخة زي ما الريليز بيقوله (1.0.6)، للعرض للمستخدم بالأرقام. */
    val versionName: String? = null,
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

internal enum class UpdateDownloadFailure { NETWORK, SERVER, STORAGE, TIMEOUT, INCOMPLETE, INTEGRITY }

internal class UpdateDownloadException(
    val reason: UpdateDownloadFailure,
    val statusCode: Int? = null,
    cause: Throwable? = null,
) : IOException("Update download failed: $reason${statusCode?.let { " ($it)" } ?: ""}", cause)

internal data class UpdateDownloadProgress(val receivedBytes: Long, val totalBytes: Long) {
    val percent: Int?
        get() = if (totalBytes <= 0L) null else ((receivedBytes.coerceAtLeast(0L) * 100L / totalBytes).coerceIn(0L, 100L)).toInt()
}

internal object AppUpdate {
    private const val repo = "HamzaHossam01/qirshak"
    private const val appName = "qirshak"
    private const val maxApkBytes = 100L * 1024 * 1024
    /**
     * رقم البيلد في لابل الأصل أو في نص الريليز. نص الريليز الحقيقي بيكتبه بمسافة
     * (`versionCode 74`) مش بـ `=`، والنسخة القديمة كانت بتقبل `=` و`:` بس فما كانتش
     * بتقرا رقم الريليز العام خالص.
     */
    private val buildLabel = Regex("versioncode\\s*[=:#]?\\s*([1-9][0-9]{0,18})", RegexOption.IGNORE_CASE)
    private val shaLabel = Regex("sha256:([0-9a-fA-F]{64})")
    private val versionTag = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)")
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(5, TimeUnit.MINUTES)
        .callTimeout(0, TimeUnit.MILLISECONDS).build()
    private const val maxDownloadAttempts = 4
    private const val maxDownloadBytes = 100L * 1024 * 1024
    private val contentRangePattern = Regex("^bytes (\\d+)-(\\d+)/(\\d+|\\*)$", RegexOption.IGNORE_CASE)

    /**
     * Reads one release. The build number the release states is what it trusts: the asset label
     * first, then the release body. The tag (v1.0.4) only picks the version when the release states
     * no build number at all, and the APK's file name is never trusted, because a release can carry
     * the same file under several names.
     *
     * لمّا الريليز يقول رقم البيلد، الرقم هو الحكم: اسم النسخة في التاج مش دليل، لأن خط
     * 1.0.5 بيتنشر بأرقام بيلد بتكبر (54، 70، 73) وبيفضل اسمه 1.0.5، وفي نفس الوقت
     * ريليز عام اسمه 1.0.6 ورقمه 74. المقارنة بالاسم لوحدها كانت بتقول «فيه تحديث»
     * لبناء أحدث فعلًا.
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
            ?: buildNumberOf(json.optString("body"))
        val sha = shaLabel.find(apk.optString("digest"))?.groupValues?.get(1)?.lowercase()
        // نفس الملف اللي متثبت: مفيش أي حاجة تتعرض، حتى لو الريليز نفسه اتعدل.
        if (sha != null && installedSha256 != null && sha == installedSha256) return UpdateCheck.Current
        val updatedAt = updatedAt(apk.optString("updated_at"))
        // رقم البيلد لو موجود هو الفيصل. الاسم بيبقى للمقارنة بس لما الريليز مايذكرش رقم.
        val newerByVersion = code == null &&
            versionOf(installedName)?.let { compare(tagVersion, it) > 0 } == true
        val newerByCode = code != null && code > installedCode
        // رفعة جديدة على نفس الريليز: الملف أحدث من النسخة المتثبتة، فنعرضها.
        val reUploaded = updatedAt > 0L && updatedAt > installedUpdatedAt
        if (!newerByVersion && !newerByCode && !reUploaded) return UpdateCheck.Current
        return UpdateCheck.Available(
            UpdateAsset(
                order = maxOf(code ?: 0L, ordinal(tagVersion), if (reUploaded) updatedAt else 0L),
                versionName = tag.trim().removePrefix("v").removePrefix("V"),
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

    /**
     * The build number the release states, as `versionCode=53` in the asset label or
     * `versionCode 74` in the release body.
     */
    private fun buildNumberOf(text: String): Long? =
        buildLabel.find(text)?.groupValues?.get(1)?.toLongOrNull()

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

    suspend fun download(
        context: Context,
        asset: UpdateAsset,
        installedCode: Long,
        onProgress: (receivedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ) = withContext(Dispatchers.IO) {
        val target = stagedFile(context)
        val parent = target.parentFile ?: throw UpdateDownloadException(UpdateDownloadFailure.STORAGE)
        if (!parent.exists() && !parent.mkdirs()) {
            throw UpdateDownloadException(UpdateDownloadFailure.STORAGE)
        }
        val identity = asset.sha256 ?: "${asset.updatedAt}-${asset.order}"
        val partial = File(parent, "Qirshak-update-$identity.part")
        if (partial.length() > asset.size || partial.length() > maxDownloadBytes) partial.delete()

        if (partial.isFile && partial.length() == asset.size && asset.size > 0L) {
            try {
                verifyDownloadedFile(context, partial, asset, installedCode)
                replaceStagedFile(partial, target)
                onProgress(asset.size, asset.size)
                return@withContext
            } catch (_: UpdateDownloadException) {
                partial.delete()
            }
        }

        var lastFailure: UpdateDownloadException? = null
        for (attempt in 0 until maxDownloadAttempts) {
            try {
                val offset = partial.length()
                val response = executeDownloadResponse(asset.url, offset)
                try {
                    if (response.code == 416) {
                        partial.delete()
                        if (attempt == maxDownloadAttempts - 1) {
                            throw UpdateDownloadException(UpdateDownloadFailure.SERVER, 416)
                        }
                        delay(1_000L shl attempt)
                        continue
                    }
                    if (response.code != 200 && response.code != 206) {
                        throw UpdateDownloadException(UpdateDownloadFailure.SERVER, response.code)
                    }
                    val body = response.body
                        ?: throw UpdateDownloadException(UpdateDownloadFailure.SERVER, response.code)
                    val resuming = response.code == 206
                    val total = if (resuming) {
                        parseContentRangeTotal(response.header("Content-Range"), offset)
                            ?: throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
                    } else {
                        body.contentLength()
                    }
                    val start = if (resuming) offset else 0L
                    if (resuming && offset <= 0L) {
                        throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
                    }
                    if (total > maxDownloadBytes || (total > 0L && total != asset.size)) {
                        throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
                    }
                    if (!resuming) partial.delete()
                    onProgress(start, total)

                    val input = body.byteStream()
                    val output = try {
                        FileOutputStream(partial, resuming && offset > 0L)
                    } catch (e: IOException) {
                        throw UpdateDownloadException(UpdateDownloadFailure.STORAGE, cause = e)
                    }
                    var received = start
                    var lastPublished = start
                    val chunk = ByteArray(64 * 1024)
                    try {
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = try {
                                input.read(chunk)
                            } catch (e: IOException) {
                                throw ioFailure(e)
                            }
                            if (n < 0) break
                            if (n == 0) continue
                            received += n
                            if (received > asset.size || received > maxDownloadBytes || (total > 0L && received > total)) {
                                throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
                            }
                            try {
                                output.write(chunk, 0, n)
                            } catch (e: IOException) {
                                throw UpdateDownloadException(UpdateDownloadFailure.STORAGE, cause = e)
                            }
                            if (received - lastPublished >= 256 * 1024L) {
                                onProgress(received, total)
                                lastPublished = received
                            }
                        }
                        try {
                            output.flush()
                            output.close()
                        } catch (e: IOException) {
                            throw UpdateDownloadException(UpdateDownloadFailure.STORAGE, cause = e)
                        }
                    } finally {
                        // إغلاق مكرر بعد الفلاش: لو فشل مفيش حاجة نعملها، والخطأ الحقيقي
                        // (لو موجود) بيتحول فوق لـUpdateDownloadException.
                        try { input.close() } catch (_: IOException) { }
                        try { output.close() } catch (_: IOException) { }
                    }

                    val actualBytes = partial.length()
                    if (actualBytes < asset.size || (total > 0L && actualBytes < total)) {
                        throw UpdateDownloadException(UpdateDownloadFailure.INCOMPLETE)
                    }
                    if (actualBytes != asset.size || (total > 0L && actualBytes != total)) {
                        throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
                    }
                    verifyDownloadedFile(context, partial, asset, installedCode)
                    replaceStagedFile(partial, target)
                    onProgress(actualBytes, total)
                    return@withContext
                } finally {
                    response.close()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateDownloadException) {
                if (e.reason == UpdateDownloadFailure.STORAGE) partial.delete()
                if (!isRetryable(e) || attempt == maxDownloadAttempts - 1) throw e
                lastFailure = e
                delay(1_000L shl attempt)
            } catch (e: IOException) {
                val failure = ioFailure(e)
                if (attempt == maxDownloadAttempts - 1) throw failure
                lastFailure = failure
                delay(1_000L shl attempt)
            }
        }
        throw lastFailure ?: UpdateDownloadException(UpdateDownloadFailure.NETWORK)
    }

    private fun executeDownloadResponse(url: String, offset: Long): okhttp3.Response {
        var current = url
        repeat(5) {
            val request = Request.Builder().url(current).header("User-Agent", "Qirshak")
                .apply { if (offset > 0L) header("Range", "bytes=$offset-") }
                .build()
            val response = http.newCall(request).execute()
            if (!response.isRedirect) return response
            val location = response.header("Location")
            val next = location?.let { response.request.url.resolve(it) }
            response.close()
            if (next == null || !next.isHttps || next.port != 443 || next.host !in setOf(
                    "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com",
                )) {
                throw UpdateDownloadException(UpdateDownloadFailure.SERVER)
            }
            current = next.toString()
        }
        throw UpdateDownloadException(UpdateDownloadFailure.SERVER)
    }

    internal fun parseContentRangeTotal(value: String?, requestedOffset: Long): Long? {
        val match = contentRangePattern.matchEntire(value?.trim() ?: return null) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        if (start != requestedOffset || end < start) return null
        val totalText = match.groupValues[3]
        if (totalText == "*") return -1L
        val total = totalText.toLongOrNull() ?: return null
        return total.takeIf { it > end }
    }

    internal fun shouldRetryHttpStatus(status: Int): Boolean =
        status == 408 || status == 429 || status in 500..599

    internal fun progressPercent(receivedBytes: Long, totalBytes: Long): Int? =
        UpdateDownloadProgress(receivedBytes, totalBytes).percent

    private fun isRetryable(failure: UpdateDownloadException): Boolean = when (failure.reason) {
        UpdateDownloadFailure.NETWORK, UpdateDownloadFailure.TIMEOUT, UpdateDownloadFailure.INCOMPLETE -> true
        UpdateDownloadFailure.SERVER -> failure.statusCode?.let(::shouldRetryHttpStatus) == true
        UpdateDownloadFailure.STORAGE, UpdateDownloadFailure.INTEGRITY -> false
    }

    private fun ioFailure(error: IOException): UpdateDownloadException =
        if (generateSequence(error as Throwable?) { it.cause }.any { it is SocketTimeoutException }) {
            UpdateDownloadException(UpdateDownloadFailure.TIMEOUT, cause = error)
        } else {
            UpdateDownloadException(UpdateDownloadFailure.NETWORK, cause = error)
        }

    private fun verifyDownloadedFile(
        context: Context,
        file: File,
        asset: UpdateAsset,
        installedCode: Long,
    ) {
        if (!file.isFile || file.length() != asset.size) {
            throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
        }
        val actualSha = try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: IOException) {
            throw UpdateDownloadException(UpdateDownloadFailure.STORAGE, cause = e)
        }
        if (asset.sha256 != null && actualSha != asset.sha256) {
            throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY)
        }
        try {
            verifyIdentity(context, file, asset.code, installedCode)
        } catch (e: Exception) {
            throw UpdateDownloadException(UpdateDownloadFailure.INTEGRITY, cause = e)
        }
    }

    private fun replaceStagedFile(partial: File, target: File) {
        if (target.exists() && !target.delete()) {
            throw UpdateDownloadException(UpdateDownloadFailure.STORAGE)
        }
        if (!partial.renameTo(target)) {
            throw UpdateDownloadException(UpdateDownloadFailure.STORAGE)
        }
    }

    /**
     * A downloaded file is installed only when it is the same build or newer — never older.
     * Same build counts only when the bytes are not the ones already installed, which is what a
     * fix re-uploaded under the same version looks like.
     */
    /**
     * هل نعرض «ثبت التحديث»؟
     *
     * لازم يكون أحدث من المثبّت، وميكونش المستخدم شافه وقفله قبل كده — غير كده الرسالة
     * بترجع كل ما التطبيق يفتح على نفس الملف.
     */
    internal fun shouldOfferStaged(stagedCode: Long, installedCode: Long, dismissedCode: Long): Boolean =
        stagedCode > installedCode && stagedCode > dismissedCode

    /** رقم نسخة الملف اللي مستني التثبيت، من غير ما نفتحه. */
    @Suppress("DEPRECATION")
    fun stagedVersionCode(context: Context): Long? = runCatching {
        val apk = stagedFile(context)
        if (!apk.isFile) return null
        val info = context.packageManager.getPackageArchiveInfo(apk.path, 0) ?: return null
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
    }.getOrNull()

    /**
     * بصمة الملف المستني على الجهاز: حجمه ووقت تعديله. بنستخدمها عشان «بعدين» تمنع
     * الرسالة تاني حتى لو رقم نسخة الملف مش معروف، من غير ما نمسح الملف نفسه.
     */
    fun stagedIdentity(context: Context): String? = runCatching {
        val apk = stagedFile(context)
        if (!apk.isFile) return null
        "${apk.length()}:${apk.lastModified()}"
    }.getOrNull()

    fun dismissedStagedIdentity(context: Context): String? =
        context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DISMISSED_STAGED, null)

    fun setDismissedStagedIdentity(context: Context, identity: String?) {
        if (identity.isNullOrBlank()) return
        context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_DISMISSED_STAGED, identity).apply()
    }

    fun dismissedUpdateCode(context: Context): Long =
        context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_DISMISSED_UPDATE, 0L)

    fun setDismissedUpdateCode(context: Context, code: Long) {
        if (code <= 0L) return
        context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_DISMISSED_UPDATE, code).apply()
    }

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

    private const val UPDATE_PREFS = "qirshak_update"
    private const val KEY_DISMISSED_UPDATE = "dismissed_update_code"
    private const val KEY_DISMISSED_STAGED = "dismissed_staged_identity"

    fun stagedFile(context: Context): File =
        File(File(context.filesDir, "updates").apply { mkdirs() }, "Qirshak.apk")

    suspend fun recheckStaged(context: Context, installedCode: Long): File = withContext(Dispatchers.IO) {
        val apk = stagedFile(context)
        require(apk.isFile && apk.length() in 1..maxApkBytes)
        verifyIdentity(context, apk, null, installedCode)
        apk
    }
}
