package com.qirshak.app.data.backup

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** ملف واحد على درايف. */
data class DriveFile(
    val id: String,
    val name: String,
    val createdAtMillis: Long,
    val modifiedAtMillis: Long = 0L,
    val sizeBytes: Long = 0L,
)

/** الواجهة اللي الباك أب بيكلمها؛ interface عشان تتست بالـfake. */
interface DriveApi {
    suspend fun findFolder(accessToken: String, name: String): String?
    suspend fun createFolder(accessToken: String, name: String): String
    suspend fun upload(
        accessToken: String,
        folderId: String,
        fileName: String,
        bytes: ByteArray,
    ): DriveFile
    suspend fun listFiles(accessToken: String, folderId: String): List<DriveFile>
    suspend fun delete(accessToken: String, fileId: String)

    // ---- مجلد التطبيق المخفي (App Data Folder) للمزامنة التلقائية ----

    /** يلاقي ملف التقدم في مجلد التطبيق المخفي. */
    suspend fun findInAppData(accessToken: String, name: String): DriveFile?

    /**
     * يرفع ملف التقدم في مجلد التطبيق المخفي: بينشئه أول مرة،
     * وبعد كده بيحدّث نفس الملف عشان مايبقاش فيه نسخ مكررة.
     */
    suspend fun uploadToAppData(
        accessToken: String,
        name: String,
        bytes: ByteArray,
        existingId: String?,
    ): DriveFile

    /** ينزّل بايتات ملف من درايف. */
    suspend fun download(accessToken: String, fileId: String): ByteArray
}

/**
 * تنفيذ على Drive REST v3 بـOkHttp.
 * بنستخدم scope drive.file، يعني التطبيق بيشوف بس الملفات اللي هو أنشأها.
 */
class OkHttpDriveApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(40, TimeUnit.SECONDS)
        .build(),
) : DriveApi {

    private val json = "application/json; charset=UTF-8".toMediaType()

    override suspend fun findFolder(accessToken: String, name: String): String? {
        val q = "name='${escape(name)}' and mimeType='$FOLDER_MIME' and trashed=false"
        val url = "$FILES_URL?q=${java.net.URLEncoder.encode(q, "UTF-8")}" +
            "&fields=files(id,name)&spaces=drive&pageSize=1"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            val files = JSONObject(body).optJSONArray("files") ?: JSONArray()
            if (files.length() == 0) return null
            return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        }
    }

    override suspend fun createFolder(accessToken: String, name: String): String {
        val metadata = JSONObject()
            .put("name", name)
            .put("mimeType", FOLDER_MIME)
            .toString()
        val request = Request.Builder()
            .url("$FILES_URL?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(metadata.toRequestBody(json))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("drive_folder_failed_${response.code}")
            return JSONObject(body).optString("id")
        }
    }

    override suspend fun upload(
        accessToken: String,
        folderId: String,
        fileName: String,
        bytes: ByteArray,
    ): DriveFile {
        val metadata = JSONObject()
            .put("name", fileName)
            .put("parents", JSONArray().put(folderId))
            .toString()
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toRequestBody(json))
            .addPart(bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()
        val request = Request.Builder()
            .url("$UPLOAD_URL?uploadType=multipart&fields=id,name,createdTime")
            .header("Authorization", "Bearer $accessToken")
            .post(body)
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("drive_upload_failed_${response.code}")
            val obj = JSONObject(text)
            return DriveFile(
                id = obj.optString("id"),
                name = obj.optString("name", fileName),
                createdAtMillis = parseRfc3339(obj.optString("createdTime")),
            )
        }
    }

    override suspend fun listFiles(accessToken: String, folderId: String): List<DriveFile> {
        val q = "'$folderId' in parents and trashed=false"
        val url = "$FILES_URL?q=${java.net.URLEncoder.encode(q, "UTF-8")}" +
            "&fields=files(id,name,createdTime,size)&orderBy=createdTime desc&pageSize=100"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) return emptyList()
            val files = JSONObject(text).optJSONArray("files") ?: JSONArray()
            return (0 until files.length()).map { index ->
                val obj = files.getJSONObject(index)
                DriveFile(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    createdAtMillis = parseRfc3339(obj.optString("createdTime")),
                    sizeBytes = obj.optString("size").toLongOrNull() ?: 0L,
                )
            }
        }
    }

    override suspend fun delete(accessToken: String, fileId: String) {
        val request = Request.Builder()
            .url("$FILES_URL/$fileId")
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        client.newCall(request).execute().close()
    }

    override suspend fun findInAppData(accessToken: String, name: String): DriveFile? {
        val q = "name='${escape(name)}' and trashed=false"
        val url = "$FILES_URL?q=${java.net.URLEncoder.encode(q, "UTF-8")}" +
            "&fields=files(id,name,createdTime,modifiedTime)&spaces=appDataFolder&pageSize=1"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val files = JSONObject(response.body?.string().orEmpty()).optJSONArray("files") ?: JSONArray()
            if (files.length() == 0) return null
            val obj = files.getJSONObject(0)
            return DriveFile(
                id = obj.optString("id"),
                name = obj.optString("name", name),
                createdAtMillis = parseRfc3339(obj.optString("createdTime")),
                modifiedAtMillis = parseRfc3339(obj.optString("modifiedTime")),
            )
        }
    }

    override suspend fun uploadToAppData(
        accessToken: String,
        name: String,
        bytes: ByteArray,
        existingId: String?,
    ): DriveFile {
        if (!existingId.isNullOrBlank()) {
            // تحديث محتوى نفس الملف: مايخلقش نسخة جديدة.
            val request = Request.Builder()
                .url("$UPLOAD_URL/$existingId?uploadType=media&fields=id,name,createdTime,modifiedTime")
                .header("Authorization", "Bearer $accessToken")
                .patch(bytes.toRequestBody("application/octet-stream".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("drive_sync_update_failed_${response.code}")
                val obj = JSONObject(text)
                return DriveFile(
                    id = obj.optString("id", existingId),
                    name = obj.optString("name", name),
                    createdAtMillis = parseRfc3339(obj.optString("createdTime")),
                    modifiedAtMillis = parseRfc3339(obj.optString("modifiedTime")),
                )
            }
        }

        val metadata = JSONObject()
            .put("name", name)
            .put("parents", JSONArray().put("appDataFolder"))
            .toString()
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toRequestBody(json))
            .addPart(bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()
        val request = Request.Builder()
            .url("$UPLOAD_URL?uploadType=multipart&fields=id,name,createdTime,modifiedTime")
            .header("Authorization", "Bearer $accessToken")
            .post(body)
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("drive_sync_upload_failed_${response.code}")
            val obj = JSONObject(text)
            return DriveFile(
                id = obj.optString("id"),
                name = obj.optString("name", name),
                createdAtMillis = parseRfc3339(obj.optString("createdTime")),
                modifiedAtMillis = parseRfc3339(obj.optString("modifiedTime")),
            )
        }
    }

    override suspend fun download(accessToken: String, fileId: String): ByteArray {
        val request = Request.Builder()
            .url("$FILES_URL/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("drive_download_failed_${response.code}")
            return response.body?.bytes() ?: ByteArray(0)
        }
    }

    private fun escape(value: String) = value.replace("\\", "\\\\").replace("'", "\\'")

    private fun parseRfc3339(raw: String): Long = runCatching {
        java.time.Instant.parse(raw).toEpochMilli()
    }.getOrDefault(0L)

    private companion object {
        const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        const val FOLDER_MIME = "application/vnd.google-apps.folder"
    }
}
