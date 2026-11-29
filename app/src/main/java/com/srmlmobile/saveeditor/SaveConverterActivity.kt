package com.srmlmobile.saveeditor

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * First conservative PC -> Mobile converter.
 *
 * It keeps the Mobile archive and every Mobile world field intact, replacing only
 * the verified SRPL v14 HP/energy and SRV3 position/facing records.
 * Unknown fields are deliberately not copied.
 */
class SaveConverterActivity : Activity() {
    companion object {
        private const val PICK_PC = 3101
        private const val PICK_MOBILE = 3102
        private const val CREATE_OUTPUT = 3103
        private const val MAX_BYTES = 64 * 1024 * 1024
        private val GAME_SIGNATURE = byteArrayOf(0x06, 0x53, 0x52, 0x47, 0x41, 0x4d, 0x45)
        private val PLAYER_MARKER = byteArrayOf(0x04, 0x53, 0x52, 0x50, 0x4c, 0x0e, 0, 0, 0, 0, 0x30)
        private val V3_MARKER = byteArrayOf(0x04, 0x53, 0x52, 0x56, 0x33, 0x02, 0, 0, 0, 0, 0x30)
    }

    private data class ArchiveEntryData(
        val name: String,
        val bytes: ByteArray,
        val time: Long,
        val comment: String?
    )

    private data class PlayerBlock(
        val start: Int,
        val hp: Int,
        val energy: Int,
        val positionOffset: Int,
        val facingOffset: Int,
        val position: FloatArray,
        val facing: FloatArray
    )

    private lateinit var page: LinearLayout
    private lateinit var status: TextView
    private lateinit var pcLabel: TextView
    private lateinit var mobileLabel: TextView
    private var pcBytes: ByteArray? = null
    private var mobileEntries: List<ArchiveEntryData>? = null
    private var mobilePayloadIndex = -1
    private var outputBytes: ByteArray? = null
    private var pcName = ""
    private var mobileName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render(message: String? = null) {
        val scroll = ScrollView(this)
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
            setBackgroundColor(Color.rgb(8, 9, 12))
        }
        scroll.addView(page)
        setContentView(scroll)

        page.addView(TextView(this).apply {
            text = "PC → Mobile"
            textSize = 26f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(8))
        })
        page.addView(TextView(this).apply {
            text = "Перенос проверенных данных игрока из PC-сохранения в мобильный шаблон. Оригинальные файлы не изменяются."
            textSize = 14f
            setTextColor(Color.LTGRAY)
        })
        status = TextView(this).apply {
            text = message ?: "Сначала выбери PC .sav, затем мобильное сохранение."
            textSize = 14f
            setTextColor(Color.rgb(190, 205, 220))
            setPadding(0, dp(16), 0, dp(12))
        }
        page.addView(status)

        pcLabel = fileLabel(if (pcBytes == null) "PC: файл не выбран" else "PC: " + pcName)
        page.addView(pcLabel)
        button("Выбрать PC-сохранение (.sav)") { pick(PICK_PC) }

        mobileLabel = fileLabel(if (mobileEntries == null) "Mobile: шаблон не выбран" else "Mobile: " + mobileName)
        val mlp = LinearLayout.LayoutParams(-1, -2)
        mlp.topMargin = dp(18)
        page.addView(mobileLabel, mlp)
        button("Выбрать мобильное сохранение") { pick(PICK_MOBILE) }

        val note = TextView(this).apply {
            text = "Первая версия переносит только здоровье, энергию, позицию и направление взгляда. Ранчо, существа, инвентарь, прогресс и прочие поля остаются из Mobile-шаблона."
            textSize = 12f
            setTextColor(Color.rgb(170, 180, 194))
            setPadding(dp(12), dp(14), dp(12), dp(14))
            setBackgroundColor(Color.rgb(28, 34, 43))
        }
        val np = LinearLayout.LayoutParams(-1, -2)
        np.topMargin = dp(18)
        page.addView(note, np)

        val convert = button("Собрать мобильное сохранение") { convert() }
        convert.isEnabled = pcBytes != null && mobileEntries != null
        convert.alpha = if (convert.isEnabled) 1f else 0.45f

        if (outputBytes != null) {
            button("Экспортировать результат") { createOutput() }
        }
        button("Сбросить выбранные файлы") {
            pcBytes = null
            mobileEntries = null
            mobilePayloadIndex = -1
            outputBytes = null
            pcName = ""
            mobileName = ""
            render("Выбор сброшен. Оригинальные файлы не затронуты.")
        }
    }

    private fun fileLabel(value: String): TextView = TextView(this).apply {
        text = value
        textSize = 13f
        setTextColor(Color.WHITE)
        setPadding(dp(4), dp(8), dp(4), dp(4))
    }

    private fun button(label: String, action: () -> Unit): Button {
        val b = Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(49, 73, 110))
            setOnClickListener { action() }
        }
        val p = LinearLayout.LayoutParams(-1, dp(48))
        p.topMargin = dp(8)
        page.addView(b, p)
        return b
    }

    private fun pick(request: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, request)
    }

    @Deprecated("Using document picker result for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        try {
            when (requestCode) {
                PICK_PC -> {
                    val raw = readUri(uri)
                    if (!startsWith(raw, GAME_SIGNATURE)) error("PC-файл не начинается с сигнатуры SRGAME. Нужен исходный .sav, не ZIP.")
                    val version = gameVersion(raw)
                    if (version != "1.4.4") error("Поддерживается проверенный формат PC 1.4.4. Обнаружена версия: " + (version ?: "не определена"))
                    parsePlayer(raw)
                    pcBytes = raw
                    pcName = queryName(uri) ?: "PC.sav"
                    outputBytes = null
                    render("PC-сохранение проверено: SRGAME, версия 1.4.4, SRPL v14.")
                }
                PICK_MOBILE -> {
                    val raw = readUri(uri)
                    val archive = readMobileArchive(raw)
                    val index = archive.indexOfFirst { it.name == "gamesave-sav" }
                    if (index < 0) error("В архиве отсутствует gamesave-sav.")
                    val payload = archive[index].bytes
                    if (!startsWith(payload, GAME_SIGNATURE)) error("Внутренний gamesave-sav не имеет сигнатуры SRGAME.")
                    val version = gameVersion(payload)
                    if (version != "1.1.1103") error("Поддерживается проверенный Mobile 1.1.1103. Обнаружена версия: " + (version ?: "не определена"))
                    parsePlayer(payload)
                    mobileEntries = archive
                    mobilePayloadIndex = index
                    mobileName = queryName(uri) ?: "Mobile save"
                    outputBytes = null
                    render("Мобильный шаблон проверен: SRGAME, версия 1.1.1103, SRPL v14. Все его записи будут сохранены.")
                }
                CREATE_OUTPUT -> {
                    val bytes = outputBytes ?: error("Нет подготовленного результата.")
                    contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                        ?: error("Не удалось сохранить результат.")
                    status.text = "Готово. Архив мобильного формата сохранён: " + (queryName(uri) ?: "Converted_PC_Save") +
                        "\\nИсходный PC-файл и мобильный шаблон не изменялись."
                }
            }
        } catch (e: Exception) {
            outputBytes = null
            render("Ошибка: " + (e.message ?: "не удалось прочитать файл"))
        }
    }

    private fun convert() {
        try {
            val source = pcBytes ?: error("Сначала выбери PC-сохранение.")
            val entries = mobileEntries ?: error("Сначала выбери мобильный шаблон.")
            if (mobilePayloadIndex !in entries.indices) error("Не найден индекс gamesave-sav.")
            val sourcePlayer = parsePlayer(source)
            val target = entries[mobilePayloadIndex].bytes.copyOf()
            val targetPlayer = parsePlayer(target)

            // Copy only fields whose serialized representation and ordering are verified.
            putInt(target, targetPlayer.start + 11, sourcePlayer.hp)
            putInt(target, targetPlayer.start + 15, sourcePlayer.energy)
            System.arraycopy(source, sourcePlayer.positionOffset, target, targetPlayer.positionOffset, 25)
            System.arraycopy(source, sourcePlayer.facingOffset, target, targetPlayer.facingOffset, 25)

            // Re-parse the modified target before creating an archive.
            val check = parsePlayer(target)
            if (!check.position.contentEquals(sourcePlayer.position) ||
                !check.facing.contentEquals(sourcePlayer.facing) ||
                check.hp != sourcePlayer.hp || check.energy != sourcePlayer.energy) {
                error("Контрольная проверка изменённого блока игрока не пройдена.")
            }

            val replaced = entries.toMutableList()
            replaced[mobilePayloadIndex] = replaced[mobilePayloadIndex].copy(bytes = target)
            outputBytes = writeZip(replaced)
            status.text = "Конвертация подготовлена.\nPC: HP " + sourcePlayer.hp +
                ", энергия " + sourcePlayer.energy +
                "\nПозиция: " + format(sourcePlayer.position) +
                "\nНаправление: " + format(sourcePlayer.facing) +
                "\nMobile-шаблон и все остальные его поля сохранены.\n\nРезультат пока экспериментальный. Перед установкой сделай резервную копию мобильного сохранения."
            if (page.childCount > 0) {
                button("Экспортировать результат") { createOutput() }
            }
        } catch (e: Exception) {
            status.text = "Конвертация остановлена: " + (e.message ?: "неизвестная ошибка")
        }
    }

    private fun createOutput() {
        val bytes = outputBytes ?: run {
            status.text = "Сначала выполни конвертацию."
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, "Converted_PC_Save")
        }
        startActivityForResult(intent, CREATE_OUTPUT)
    }

    private fun readUri(uri: Uri): ByteArray {
        val out = ByteArrayOutputStream()
        contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > MAX_BYTES) error("Файл больше 64 МБ.")
                out.write(buffer, 0, n)
            }
        } ?: error("Не удалось открыть выбранный файл.")
        return out.toByteArray()
    }

    private fun readMobileArchive(raw: ByteArray): List<ArchiveEntryData> {
        val entries = mutableListOf<ArchiveEntryData>()
        var payloadCount = 0
        ZipInputStream(ByteArrayInputStream(raw)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    val bytes = readBounded(zip, MAX_BYTES)
                    if (entry.name == "gamesave-sav") payloadCount++
                    entries.add(ArchiveEntryData(entry.name, bytes, entry.time, entry.comment))
                }
                zip.closeEntry()
            }
        }
        if (entries.isEmpty()) error("Выбранный мобильный файл не является ZIP-архивом.")
        if (payloadCount != 1) error("В архиве должен быть ровно один файл gamesave-sav.")
        return entries
    }

    private fun readBounded(input: java.io.InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > limit) error("Распакованный файл больше 64 МБ.")
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private fun writeZip(entries: List<ArchiveEntryData>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for (item in entries) {
                val entry = ZipEntry(item.name)
                if (item.time > 0L) entry.time = item.time
                if (!item.comment.isNullOrEmpty()) entry.comment = item.comment
                zip.putNextEntry(entry)
                zip.write(item.bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun parsePlayer(data: ByteArray): PlayerBlock {
        val hits = findAll(data, PLAYER_MARKER)
        if (hits.size != 1) error("Ожидался ровно один блок SRPL v14, найдено: " + hits.size)
        val start = hits.single()
        var cursor = start + PLAYER_MARKER.size
        if (cursor + 24 > data.size) error("Обрезан заголовок SRPL.")
        val hp = readInt(data, cursor)
        val energy = readInt(data, cursor + 4)
        cursor += 24 // six i32 fields
        if (cursor >= data.size) error("Отсутствует длина строки сборки.")
        val buildLength = data[cursor].toInt() and 0xff
        cursor += 1
        if (buildLength !in 1..32 || cursor + buildLength + 8 + 50 > data.size) {
            error("Некорректная строка сборки или обрезанный SRPL.")
        }
        cursor += buildLength
        cursor += 8 // two i32 fields after build
        val positionOffset = cursor
        validateV3(data, positionOffset)
        val facingOffset = positionOffset + 25
        validateV3(data, facingOffset)
        val position = readVector(data, positionOffset)
        val facing = readVector(data, facingOffset)
        if (position.any { it.isNaN() || it.isInfinite() || kotlin.math.abs(it) > 10000f }) {
            error("Координаты игрока выходят за допустимый диапазон.")
        }
        if (facing.any { it.isNaN() || it.isInfinite() || kotlin.math.abs(it) > 10000f }) {
            error("Некорректное направление взгляда.")
        }
        if (hp !in 0..1000000 || energy !in 0..1000000) error("Некорректные значения HP/энергии.")
        return PlayerBlock(start, hp, energy, positionOffset, facingOffset, position, facing)
    }

    private fun validateV3(data: ByteArray, offset: Int) {
        if (offset < 0 || offset + 25 > data.size) error("SRV3 выходит за границы файла.")
        for (i in V3_MARKER.indices) if (data[offset + i] != V3_MARKER[i]) {
            error("Ожидался SRV3 v2 в блоке игрока.")
        }
        if (data[offset + 23] != 0.toByte() || data[offset + 24] != 0x40.toByte()) {
            error("Некорректный завершающий маркер SRV3.")
        }
    }

    private fun readVector(data: ByteArray, offset: Int): FloatArray {
        val buffer = ByteBuffer.wrap(data, offset + V3_MARKER.size, 12).order(ByteOrder.LITTLE_ENDIAN)
        return floatArrayOf(buffer.float, buffer.float, buffer.float)
    }

    private fun gameVersion(data: ByteArray): String? {
        val head = String(data, 0, minOf(data.size, 512), Charsets.ISO_8859_1)
        return Regex("\\b\\d+\\.\\d+\\.\\d+\\b").find(head)?.value
    }

    private fun findAll(data: ByteArray, pattern: ByteArray): List<Int> {
        val found = mutableListOf<Int>()
        if (pattern.isEmpty() || data.size < pattern.size) return found
        for (i in 0..(data.size - pattern.size)) {
            var match = true
            for (j in pattern.indices) if (data[i + j] != pattern[j]) {
                match = false
                break
            }
            if (match) found.add(i)
        }
        return found
    }

    private fun startsWith(data: ByteArray, pattern: ByteArray): Boolean {
        if (data.size < pattern.size) return false
        for (i in pattern.indices) if (data[i] != pattern[i]) return false
        return true
    }

    private fun readInt(data: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(data, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun putInt(data: ByteArray, offset: Int, value: Int) {
        ByteBuffer.wrap(data, offset, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
    }

    private fun format(values: FloatArray): String =
        values.joinToString(", ") { String.format(java.util.Locale.US, "%.3f", it) }

    private fun queryName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}
