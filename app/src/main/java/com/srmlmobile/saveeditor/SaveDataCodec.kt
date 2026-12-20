package com.srmlmobile.saveeditor

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.security.MessageDigest
import java.time.LocalTime
import kotlin.math.floor

private const val GAME_SECONDS_PER_DAY = 86_400.0

internal data class SaveArchiveEntry(
    val name: String,
    val bytes: ByteArray,
    val time: Long,
)

internal data class SaveDocument(
    val originalSha256: String,
    val entries: List<SaveArchiveEntry>,
    val gameEntryIndex: Int,
    val payload: ByteArray,
    val gameVersion: String?,
    val newbucksOffset: Int?,
    val keysOffset: Int?,
    val healthOffset: Int?,
    val energyOffset: Int?,
    val clubLevelOffset: Int?,
    val gameTimeOffset: Int?,
    val gameTimeMirrorOffset: Int?,
    val gameTimeSeconds: Double?,
    val regularSlots: List<SlotField>,
    val waterSlot: SlotField?,
) {
    fun initialDraft(): SaveDraft = SaveDraft(
        newbucks = newbucksOffset?.let { SaveDataCodec.readU32(payload, it)?.toString() } ?: "",
        health = healthOffset?.let { SaveDataCodec.readU32(payload, it)?.toString() } ?: "",
        energy = energyOffset?.let { SaveDataCodec.readU32(payload, it)?.toString() } ?: "",
        keys = keysOffset?.let { SaveDataCodec.readU32(payload, it)?.toString() } ?: "",
        clubLevel = clubLevelOffset?.let { SaveDataCodec.readU32(payload, it)?.toString() } ?: "",
        gameDay = gameTimeSeconds?.let {
            (floor(it / GAME_SECONDS_PER_DAY).toLong() + 1L).toString()
        } ?: "",
        gameTime = gameTimeSeconds?.let {
            val secondsOfDay = floor(it % GAME_SECONDS_PER_DAY).toLong().coerceIn(0L, 86_399L)
            LocalTime.ofSecondOfDay(secondsOfDay).withSecond(0).withNano(0)
        } ?: LocalTime.MIDNIGHT,
        slots = buildList {
            regularSlots.forEach { field ->
                add(InventorySlotDraft(field.id, field.count.toString()))
            }
            if (waterSlot != null) add(InventorySlotDraft(waterSlot.id, waterSlot.count.toString()))
            else add(InventorySlotDraft(0L, "0"))
        }.take(5).let { values ->
            if (values.size == 5) values else values + List(5 - values.size) { InventorySlotDraft(0L, "0") }
        },
    )
}

internal data class SlotField(
    val id: Long,
    val idOffset: Int,
    val countOffset: Int,
    val count: Long,
)

internal data class SaveDraft(
    val newbucks: String,
    val health: String,
    val energy: String,
    val keys: String,
    val clubLevel: String,
    val slots: List<InventorySlotDraft>,
    val gameDay: String = "",
    val gameTime: LocalTime = LocalTime.MIDNIGHT,
)

internal object SaveDataCodec {
    private const val EMPTY_ID = 0L
    private const val WATER_ID = 48L
    private const val ANCIENT_WATER_ID = 113L
    private const val GAME_TIME_PRIMARY_OFFSET = 0x68
    private const val GAME_TIME_MIRROR_OFFSET = 0x95
    private const val MAX_U32 = 4_294_967_295L
    private val inventoryMarker = byteArrayOf(
        0x04, 0x53, 0x52, 0x41, 0x44, 0x02, 0x00, 0x00, 0x00, 0x00, 0x30,
    )
    private val playerMarker = byteArrayOf(
        0x04, 0x53, 0x52, 0x50, 0x4c, 0x0e, 0x00, 0x00, 0x00, 0x00, 0x30,
    )
    private val gameSignature = byteArrayOf(0x06, 0x53, 0x52, 0x47, 0x41, 0x4d, 0x45)

    fun parse(raw: ByteArray): SaveDocument {
        require(raw.isNotEmpty()) { "Файл сохранения пуст" }
        val entries = mutableListOf<SaveArchiveEntry>()
        var gameIndex = -1
        var payload: ByteArray? = null

        if (startsWith(raw, gameSignature)) {
            payload = raw.copyOf()
        } else {
            ZipInputStream(ByteArrayInputStream(raw)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val bytes = zip.readBytes()
                    val index = entries.size
                    entries += SaveArchiveEntry(entry.name, bytes, entry.time)
                    val isGameEntry = entry.name == "gamesave-sav" ||
                        (entry.name.endsWith("-sav", ignoreCase = true) && startsWith(bytes, gameSignature))
                    if (isGameEntry) {
                        require(gameIndex < 0) { "В архиве найдено несколько файлов сохранения" }
                        gameIndex = index
                        payload = bytes
                    }
                    zip.closeEntry()
                }
            }
        }

        val gamePayload = payload ?: error("В архиве не найден gamesave-sav")
        require(gamePayload.size >= 100) { "Файл сохранения слишком маленький или повреждён" }

        val playerMarkers = findAll(gamePayload, playerMarker)
        require(playerMarkers.size == 1) { "Не удалось однозначно найти блок игрока SRPL" }
        val playerStart = playerMarkers.single() + 1
        val newbucksOffset = (playerStart + 0x16).takeIf { it + 4 <= gamePayload.size }
        val keysOffset = (playerStart + 0x1A).takeIf { it + 4 <= gamePayload.size }
        val healthOffset = (playerStart + 0x0A).takeIf { it + 4 <= gamePayload.size }
        val energyOffset = (playerStart + 0x0E).takeIf { it + 4 <= gamePayload.size }
        val clubOffset = findClubLevelOffset(gamePayload, playerMarkers.single())

        // Expose the clock only when both observed Float64 copies are present and identical.
        val primaryGameTime = readF64(gamePayload, GAME_TIME_PRIMARY_OFFSET)
        val mirroredGameTime = readF64(gamePayload, GAME_TIME_MIRROR_OFFSET)
        val gameTimeSeconds = primaryGameTime?.takeIf { value ->
            value.isFinite() && value >= 0.0 && mirroredGameTime?.toBits() == value.toBits()
        }

        val markers = findAllInRange(
            gamePayload,
            inventoryMarker,
            playerStart,
            minOf(gamePayload.size, playerStart + 6000),
        )
        val groups = mutableListOf<MutableList<Int>>()
        markers.forEach { marker ->
            val group = groups.lastOrNull()
            if (group == null || marker - group.last() > 128) groups += mutableListOf(marker)
            else group += marker
        }
        val selected = groups.maxByOrNull { it.size }.orEmpty()
        require(selected.size >= 4) { "Найдено меньше четырёх записей инвентаря. Слоты не будут угаданы." }
        val records = selected.mapNotNull { marker ->
            val idOffset = marker + inventoryMarker.size
            val countOffset = idOffset + 4
            val id = readU32(gamePayload, idOffset) ?: return@mapNotNull null
            val count = readU32(gamePayload, countOffset) ?: return@mapNotNull null
            SlotField(id, idOffset, countOffset, count)
        }
        require(records.size >= 4) { "Не удалось прочитать четыре основных слота" }
        val water = records.getOrNull(4)?.takeIf {
            it.id == EMPTY_ID || it.id == WATER_ID || it.id == ANCIENT_WATER_ID
        }

        return SaveDocument(
            originalSha256 = sha256(raw),
            entries = entries,
            gameEntryIndex = gameIndex,
            payload = gamePayload,
            gameVersion = runCatching { SaveVersionReader.readFromArchive(raw) }.getOrNull(),
            newbucksOffset = newbucksOffset,
            keysOffset = keysOffset,
            healthOffset = healthOffset,
            energyOffset = energyOffset,
            clubLevelOffset = clubOffset,
            gameTimeOffset = GAME_TIME_PRIMARY_OFFSET.takeIf { gameTimeSeconds != null },
            gameTimeMirrorOffset = GAME_TIME_MIRROR_OFFSET.takeIf { gameTimeSeconds != null },
            gameTimeSeconds = gameTimeSeconds,
            regularSlots = records.take(4),
            waterSlot = water,
        )
    }

    fun build(document: SaveDocument, draft: SaveDraft): ByteArray {
        val payload = document.payload.copyOf()
        writeField(payload, document.newbucksOffset, draft.newbucks, "Ньюбаксы")
        writeField(payload, document.healthOffset, draft.health, "Здоровье")
        writeField(payload, document.energyOffset, draft.energy, "Энергия")
        writeField(payload, document.keysOffset, draft.keys, "Ключи")

        val originalGameSeconds = document.gameTimeSeconds
        if (originalGameSeconds != null &&
            document.gameTimeOffset != null &&
            document.gameTimeMirrorOffset != null
        ) {
            val day = draft.gameDay.trim().toLongOrNull()
                ?: error("Игровой день: введи целое число")
            require(day in 1L..Int.MAX_VALUE.toLong()) {
                "Игровой день должен быть в диапазоне 1–2147483647"
            }

            val originalDay = floor(originalGameSeconds / GAME_SECONDS_PER_DAY).toLong() + 1L
            val originalSecondsOfDay = floor(originalGameSeconds % GAME_SECONDS_PER_DAY)
                .toLong().coerceIn(0L, 86_399L)
            val originalTime = LocalTime.ofSecondOfDay(originalSecondsOfDay)
            val unchanged = day == originalDay &&
                draft.gameTime.hour == originalTime.hour &&
                draft.gameTime.minute == originalTime.minute

            // Do not perturb the save's clock when the user only edits unrelated fields.
            // When the clock changes, retain the original sub-minute fraction.
            val updatedGameSeconds = if (unchanged) {
                originalGameSeconds
            } else {
                (day - 1L).toDouble() * GAME_SECONDS_PER_DAY +
                    draft.gameTime.hour * 3600.0 +
                    draft.gameTime.minute * 60.0 +
                    (originalGameSeconds % 60.0)
            }
            writeF64(payload, document.gameTimeOffset, updatedGameSeconds)
            writeF64(payload, document.gameTimeMirrorOffset, updatedGameSeconds)
        }

        if (document.clubLevelOffset != null) {
            val value = parseUnsigned(draft.clubLevel, "Уровень 7Zee")
            require(value in 0L..28L) { "Уровень 7Zee должен быть в диапазоне 0–28" }
            writeU32(payload, document.clubLevelOffset, value)
        }

        require(draft.slots.size >= 5) { "В сохранении должны быть представлены пять слотов" }
        document.regularSlots.forEachIndexed { index, field ->
            val slot = draft.slots[index]
            val id = slot.id ?: EMPTY_ID
            require(id == EMPTY_ID || id == field.id || ItemCatalog.isAllowedInRegularSlot(id)) {
                "Слот ${index + 1}: предмет ID $id запрещён или отсутствует в каталоге"
            }
            val count = parseUnsigned(slot.count, "Количество в слоте ${index + 1}")
            writeU32(payload, field.idOffset, id)
            writeU32(payload, field.countOffset, count)
        }

        document.waterSlot?.let { field ->
            val slot = draft.slots[4]
            val id = slot.id ?: EMPTY_ID
            require(id == EMPTY_ID || id == WATER_ID || id == ANCIENT_WATER_ID) {
                "В слот воды можно поместить только воду или древнюю воду"
            }
            val count = parseUnsigned(slot.count, "Количество воды")
            writeU32(payload, field.idOffset, id)
            writeU32(payload, field.countOffset, count)
        }

        if (document.gameEntryIndex < 0) return payload
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            document.entries.forEachIndexed { index, entry ->
                val outEntry = ZipEntry(entry.name)
                if (entry.time >= 0L) outEntry.time = entry.time
                zip.putNextEntry(outEntry)
                zip.write(if (index == document.gameEntryIndex) payload else entry.bytes)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun writeField(payload: ByteArray, offset: Int?, text: String, label: String) {
        if (offset == null) {
            require(text.isBlank()) { "Поле «$label» не распознано в этом сохранении" }
            return
        }
        writeU32(payload, offset, parseUnsigned(text, label))
    }

    private fun parseUnsigned(text: String, label: String): Long {
        val value = text.trim().toLongOrNull() ?: error("$label: введи целое число")
        require(value in 0L..MAX_U32) { "$label: допустимый диапазон 0–4294967295" }
        return value
    }

    private fun findClubLevelOffset(data: ByteArray, playerStart: Int): Int? {
        val ranchPrefix = byteArrayOf(0x07, 0x53, 0x52, 0x52, 0x41, 0x4e, 0x43, 0x48)
        val ranchStart = findAllInRange(data, ranchPrefix, playerStart + playerMarker.size, data.size)
            .firstOrNull() ?: return null
        val key = byteArrayOf(0xB8.toByte(), 0x0B, 0x00, 0x00)
        val candidates = findAllInRange(data, key, playerStart + playerMarker.size, ranchStart)
            .mapNotNull { offset ->
                val valueOffset = offset + 4
                val value = readU32(data, valueOffset) ?: return@mapNotNull null
                if (value in 0L..28L && valueOffset + 6 <= ranchStart &&
                    data[valueOffset + 4] == 0.toByte() && data[valueOffset + 5] == 0x20.toByte()
                ) valueOffset else null
            }
        return candidates.singleOrNull()
    }

    private fun findAll(data: ByteArray, pattern: ByteArray) =
        findAllInRange(data, pattern, 0, data.size)

    private fun findAllInRange(data: ByteArray, pattern: ByteArray, start: Int, end: Int): List<Int> {
        val found = mutableListOf<Int>()
        if (pattern.isEmpty() || end - start < pattern.size) return found
        for (index in start..(end - pattern.size)) {
            var match = true
            for (part in pattern.indices) {
                if (data[index + part] != pattern[part]) {
                    match = false
                    break
                }
            }
            if (match) found += index
        }
        return found
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            "%02x".format(it.toInt() and 0xff)
        }

    private fun startsWith(bytes: ByteArray, prefix: ByteArray): Boolean =
        bytes.size >= prefix.size && prefix.indices.all { bytes[it] == prefix[it] }

    private fun readF64(data: ByteArray, offset: Int): Double? {
        if (offset < 0 || offset + 8 > data.size) return null
        var bits = 0L
        for (index in 0 until 8) {
            bits = bits or ((data[offset + index].toLong() and 0xffL) shl (8 * index))
        }
        return Double.fromBits(bits)
    }

    private fun writeF64(data: ByteArray, offset: Int, value: Double) {
        require(offset >= 0 && offset + 8 <= data.size) { "Поле игрового времени выходит за границы сохранения" }
        require(value.isFinite() && value >= 0.0) { "Некорректное игровое время" }
        val bits = value.toBits()
        for (index in 0 until 8) {
            data[offset + index] = ((bits ushr (8 * index)) and 0xffL).toByte()
        }
        check(readF64(data, offset)?.toBits() == value.toBits()) {
            "Проверка записанного игрового времени не пройдена"
        }
    }

    internal fun readU32(data: ByteArray, offset: Int): Long? {
        if (offset < 0 || offset + 4 > data.size) return null
        return (data[offset].toLong() and 0xff) or
            ((data[offset + 1].toLong() and 0xff) shl 8) or
            ((data[offset + 2].toLong() and 0xff) shl 16) or
            ((data[offset + 3].toLong() and 0xff) shl 24)
    }

    private fun writeU32(data: ByteArray, offset: Int, value: Long) {
        require(offset >= 0 && offset + 4 <= data.size) { "Поле выходит за границы сохранения" }
        repeat(4) { index -> data[offset + index] = ((value ushr (8 * index)) and 0xff).toByte() }
        check(readU32(data, offset) == value) { "Проверка записанного значения не пройдена" }
    }
}
