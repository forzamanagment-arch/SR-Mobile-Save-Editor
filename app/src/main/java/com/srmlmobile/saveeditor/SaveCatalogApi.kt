package com.srmlmobile.saveeditor

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

internal data class CatalogPublishResult(val id: String, val version: String, val tags: List<String>, val deleteToken: String)
internal data class CatalogEntry(
    val id: String, val title: String, val description: String, val version: String,
    val tags: List<String>, val photoUrl: String?, val createdAt: String,
)

internal object SaveCatalogApi {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val MAX_PUBLICATION_BYTES = (4 * 1024 * 1024) + (512 * 1024)
    private const val UPLOAD_CHUNK_BYTES = 2 * 1024 * 1024

    fun isConfigured(): Boolean = BuildConfig.CATALOG_API_BASE_URL.startsWith("https://")

    fun publish(
        fileName: String, saveBytes: ByteArray, title: String, description: String,
        customTags: List<String>, photoBytes: ByteArray?, photoMime: String?,
    ): CatalogPublishResult {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        require(saveBytes.isNotEmpty()) { "Файл сохранения пуст" }
        require(saveBytes.size + (photoBytes?.size ?: 0) <= MAX_PUBLICATION_BYTES) {
            "Общий размер сохранения и фотографии не должен превышать 4,5 МБ"
        }
        require(!fileName.lowercase().endsWith(".sav")) { "Файлы .sav не принимаются" }
        require(title.isNotBlank()) { "Укажи название публикации" }
        require(description.isNotBlank()) { "Добавь описание публикации" }
        require(customTags.size <= 2) { "Можно добавить не более двух тегов" }

        val sessionId = UUID.randomUUID().toString()
        val saveChunks = chunkCount(saveBytes)
        val photoChunks = photoBytes?.let { chunkCount(it) } ?: 0
        try {
            uploadChunks(sessionId, "save", saveBytes, saveChunks)
            if (photoBytes != null) uploadChunks(sessionId, "photo", photoBytes, photoChunks)
            val payload = JSONObject()
                .put("sessionId", sessionId)
                .put("saveChunks", saveChunks)
                .put("photoChunks", photoChunks)
                .put("fileName", fileName)
                .put("title", title.trim())
                .put("description", description.trim())
                .put("customTags", JSONArray(customTags.take(2)))
                .toString().toByteArray(Charsets.UTF_8)
            val json = JSONObject(request("/api/publish", "POST", "application/json", payload))
            return CatalogPublishResult(
                id = json.getString("id"),
                version = json.getString("version"),
                tags = json.getJSONArray("tags").let { array -> (0 until array.length()).map { array.getString(it) } },
                deleteToken = json.getString("deleteToken"),
            )
        } catch (error: Exception) {
            val cleanup = JSONObject().put("sessionId", sessionId)
                .put("saveChunks", saveChunks).put("photoChunks", photoChunks)
                .toString().toByteArray(Charsets.UTF_8)
            runCatching { request("/api/stage", "DELETE", "application/json", cleanup) }
            throw error
        }
    }

    private fun chunkCount(bytes: ByteArray): Int =
        ((bytes.size + UPLOAD_CHUNK_BYTES - 1) / UPLOAD_CHUNK_BYTES).coerceAtLeast(1)

    private fun uploadChunks(sessionId: String, kind: String, bytes: ByteArray, count: Int) {
        repeat(count) { index ->
            val start = index * UPLOAD_CHUNK_BYTES
            val end = minOf(bytes.size, start + UPLOAD_CHUNK_BYTES)
            request(
                path = "/api/stage", method = "POST",
                contentType = "application/octet-stream",
                data = bytes.copyOfRange(start, end),
                extraHeaders = mapOf(
                    "X-Upload-Session" to sessionId,
                    "X-Upload-Kind" to kind,
                    "X-Upload-Index" to index.toString(),
                    "X-Upload-Count" to count.toString(),
                ),
            )
        }
    }

    fun list(query: String = "", version: String = "", tag: String = "", page: Int = 1): List<CatalogEntry> {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        val params = listOf("q" to query, "version" to version, "tag" to tag, "page" to page.toString())
            .joinToString("&") { "\${it.first}=\${java.net.URLEncoder.encode(it.second, "UTF-8")}" }
        val root = JSONObject(request("/api/saves?$params", "GET"))
        val array = root.getJSONArray("items")
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val tags = item.getJSONArray("tags")
            CatalogEntry(
                id = item.getString("id"), title = item.getString("title"),
                description = item.optString("description"), version = item.getString("version"),
                tags = (0 until tags.length()).map { tags.getString(it) },
                photoUrl = item.optString("photoUrl").takeIf { it.isNotBlank() && it != "null" },
                createdAt = item.optString("createdAt"),
            )
        }
    }

    fun download(id: String): ByteArray = downloadBytes("/api/saves/$id/download", "Ошибка скачивания")
    fun downloadPhoto(id: String): ByteArray = downloadBytes("/api/photo/$id", "Не удалось загрузить обложку")

    private fun downloadBytes(path: String, errorLabel: String): ByteArray {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        val connection = (URL(BuildConfig.CATALOG_API_BASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                val message = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                error(runCatching { JSONObject(message).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "$errorLabel ($status)")
            }
            val bytes = connection.inputStream.use { it.readBytes() }
            require(bytes.size <= MAX_PUBLICATION_BYTES) { "Файл превышает 4,5 МБ" }
            return bytes
        } finally {
            connection.disconnect()
        }
    }

    fun delete(id: String, deleteToken: String) {
        val payload = JSONObject().put("deleteToken", deleteToken).toString().toByteArray()
        request("/api/saves/$id", "DELETE", "application/json", payload)
    }

    private fun request(
        path: String, method: String, contentType: String? = null,
        data: ByteArray? = null, extraHeaders: Map<String, String> = emptyMap(),
    ): String {
        val connection = (URL(BuildConfig.CATALOG_API_BASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            extraHeaders.forEach { (name, value) -> setRequestProperty(name, value) }
            doInput = true
            if (data != null) {
                doOutput = true
                setFixedLengthStreamingMode(data.size)
            }
        }
        try {
            if (data != null) connection.outputStream.use { it.write(data) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(text).optString("error") }.getOrNull()
                error(message?.takeIf { it.isNotBlank() } ?: "Ошибка сервера ($status)")
            }
            return text
        } finally {
            connection.disconnect()
        }
    }
}