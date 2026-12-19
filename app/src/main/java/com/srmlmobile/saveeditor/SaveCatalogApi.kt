package com.srmlmobile.saveeditor

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

internal data class CatalogPublishResult(
    val id: String,
    val version: String,
    val tags: List<String>,
    val deleteToken: String,
)

internal data class CatalogEntry(
    val id: String,
    val title: String,
    val description: String,
    val version: String,
    val tags: List<String>,
    val photoUrl: String?,
    val createdAt: String,
)

internal object SaveCatalogApi {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val MAX_PUBLICATION_BYTES = (4 * 1024 * 1024) + (512 * 1024)

    fun isConfigured(): Boolean = BuildConfig.CATALOG_API_BASE_URL.startsWith("https://")

    fun publish(
        fileName: String,
        saveBytes: ByteArray,
        title: String,
        description: String,
        customTags: List<String>,
        photoBytes: ByteArray?,
        photoMime: String?,
    ): CatalogPublishResult {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        require(saveBytes.isNotEmpty()) { "Файл сохранения пуст" }
        require(saveBytes.size + (photoBytes?.size ?: 0) <= MAX_PUBLICATION_BYTES) {
            "Общий размер сохранения и фотографии не должен превышать 4,5 МБ"
        }
        require(!fileName.lowercase().endsWith(".sav")) { "Файлы .sav не принимаются" }
        require(customTags.size <= 2) { "Можно добавить не более двух тегов" }

        val boundary = "SRML-${UUID.randomUUID()}"
        val body = ByteArrayOutputStream()
        fun field(name: String, value: String) {
            body.write("--$boundary\r\n".toByteArray())
            body.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
            body.write(value.toByteArray(Charsets.UTF_8))
            body.write("\r\n".toByteArray())
        }
        field("title", title)
        field("description", description)
        customTags.take(2).forEach { field("tag", it) }
        body.write("--$boundary\r\n".toByteArray())
        body.write("Content-Disposition: form-data; name=\"file\"; filename=\"${
            fileName.replace("\"", "").replace("\r", "").replace("\n", "")
        }\"\r\n".toByteArray())
        body.write("Content-Type: application/octet-stream\r\n\r\n".toByteArray())
        body.write(saveBytes)
        body.write("\r\n".toByteArray())
        if (photoBytes != null) {
            val mime = photoMime ?: "application/octet-stream"
            val ext = when (mime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            body.write("--$boundary\r\n".toByteArray())
            body.write("Content-Disposition: form-data; name=\"photo\"; filename=\"cover.$ext\"\r\n".toByteArray())
            body.write("Content-Type: $mime\r\n\r\n".toByteArray())
            body.write(photoBytes)
            body.write("\r\n".toByteArray())
        }
        body.write("--$boundary--\r\n".toByteArray())

        val response = request("/api/publish", "POST", "multipart/form-data; boundary=$boundary", body.toByteArray())
        val json = JSONObject(response)
        return CatalogPublishResult(
            id = json.getString("id"),
            version = json.getString("version"),
            tags = json.getJSONArray("tags").let { array -> (0 until array.length()).map { array.getString(it) } },
            deleteToken = json.getString("deleteToken"),
        )
    }

    fun list(query: String = "", version: String = "", tag: String = "", page: Int = 1): List<CatalogEntry> {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        val params = listOf(
            "q" to query, "version" to version, "tag" to tag, "page" to page.toString(),
        ).joinToString("&") { "${it.first}=${java.net.URLEncoder.encode(it.second, "UTF-8")}" }
        val root = JSONObject(request("/api/saves?$params", "GET"))
        val array = root.getJSONArray("items")
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val tags = item.getJSONArray("tags")
            CatalogEntry(
                id = item.getString("id"),
                title = item.getString("title"),
                description = item.optString("description"),
                version = item.getString("version"),
                tags = (0 until tags.length()).map { tags.getString(it) },
                photoUrl = item.optString("photoUrl").takeIf { it.isNotBlank() && it != "null" },
                createdAt = item.optString("createdAt"),
            )
        }
    }

    fun download(id: String): ByteArray {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        val connection = (URL(BuildConfig.CATALOG_API_BASE_URL.trimEnd('/') + "/api/saves/$id/download")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                val message = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                error(runCatching { JSONObject(message).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "Ошибка скачивания ($status)")
            }
            val bytes = connection.inputStream.use { it.readBytes() }
            require(bytes.size <= MAX_PUBLICATION_BYTES) { "Скачанный файл превышает 4,5 МБ" }
            return bytes
        } finally {
            connection.disconnect()
        }
    }

    fun downloadPhoto(id: String): ByteArray {
        require(isConfigured()) { "Каталог ещё не подключён к серверу" }
        val connection = (URL(BuildConfig.CATALOG_API_BASE_URL.trimEnd('/') + "/api/photo/$id")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Не удалось загрузить обложку ($status)")
            val bytes = connection.inputStream.use { it.readBytes() }
            require(bytes.size <= MAX_PUBLICATION_BYTES) { "Обложка превышает допустимый размер" }
            return bytes
        } finally {
            connection.disconnect()
        }
    }

    fun delete(id: String, deleteToken: String) {
        val payload = JSONObject().put("deleteToken", deleteToken).toString().toByteArray()
        request("/api/saves/$id", "DELETE", "application/json", payload)
    }

    private fun request(path: String, method: String, contentType: String? = null, data: ByteArray? = null): String {
        val base = BuildConfig.CATALOG_API_BASE_URL.trimEnd('/')
        val connection = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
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
