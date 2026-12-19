package com.srmlmobile.saveeditor

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/**
 * Reads the Slime Rancher Mobile build version from gamesave-sav.
 *
 * The summary block stores field 0x30 as a length-prefixed UTF-8 string.
 * The length byte is used instead of scanning arbitrary bytes for a delimiter,
 * so binary data after the version cannot be mistaken for part of the tag.
 */
internal object SaveVersionReader {
    private val gameSignature = byteArrayOf(0x06, 0x53, 0x52, 0x47, 0x41, 0x4d, 0x45)
    private val summaryMarker = "SRGSUMM".toByteArray(Charsets.US_ASCII)
    private val versionPattern = Regex("""\\d+\\.\\d+\\.\\d+""")
    private const val MAX_ARCHIVE_BYTES = 10 * 1024 * 1024
    private const val MAX_GAME_ENTRY_BYTES = 10 * 1024 * 1024

    fun readFromArchive(raw: ByteArray): String {
        require(raw.isNotEmpty()) { "Файл сохранения пуст" }
        require(raw.size <= MAX_ARCHIVE_BYTES) { "Файл превышает лимит 10 МБ" }
        val gamePayload = if (startsWith(raw, gameSignature)) {
            raw
        } else {
            var found: ByteArray? = null
            ZipInputStream(ByteArrayInputStream(raw)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.name == "gamesave-sav") {
                        require(found == null) { "В архиве несколько gamesave-sav" }
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= MAX_GAME_ENTRY_BYTES) { "gamesave-sav превышает лимит 10 МБ" }
                            output.write(buffer, 0, count)
                        }
                        found = output.toByteArray()
                    }
                    zip.closeEntry()
                }
            }
            found ?: error("В архиве не найден gamesave-sav")
        }
        require(startsWith(gamePayload, gameSignature)) { "Неверная сигнатура SRGAME" }
        return readVersionFromGamePayload(gamePayload)
    }

    internal fun readVersionFromGamePayload(data: ByteArray): String {
        val marker = indexOf(data, summaryMarker)
        require(marker >= 0) { "В сохранении отсутствует блок SRGSUMM" }

        // SRGSUMM is followed by a little-endian block length and field id 0x30.
        val fieldId = indexOfByte(data, 0x30, marker + summaryMarker.size, minOf(data.size, marker + 24))
        require(fieldId >= 0) { "В SRGSUMM не найдено поле версии (0x30)" }
        val lengthOffset = fieldId + 1
        require(lengthOffset < data.size) { "Повреждена длина поля версии" }
        val length = data[lengthOffset].toInt() and 0xff
        require(length in 1..32 && lengthOffset + 1 + length <= data.size) {
            "Некорректная длина версии игры"
        }
        val version = data.copyOfRange(lengthOffset + 1, lengthOffset + 1 + length)
            .toString(Charsets.UTF_8)
        require(versionPattern.matches(version)) { "Не удалось распознать версию игры в SRGSUMM" }
        return version
    }

    private fun startsWith(bytes: ByteArray, prefix: ByteArray): Boolean =
        bytes.size >= prefix.size && prefix.indices.all { bytes[it] == prefix[it] }

    private fun indexOf(data: ByteArray, pattern: ByteArray): Int {
        if (pattern.isEmpty() || data.size < pattern.size) return -1
        for (i in 0..data.size - pattern.size) {
            if (pattern.indices.all { data[i + it] == pattern[it] }) return i
        }
        return -1
    }

    private fun indexOfByte(data: ByteArray, value: Int, start: Int, end: Int): Int {
        for (i in start until end) if ((data[i].toInt() and 0xff) == value) return i
        return -1
    }
}
