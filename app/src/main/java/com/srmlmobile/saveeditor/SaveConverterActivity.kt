package com.srmlmobile.saveeditor

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import rikka.shizuku.Shizuku

class SaveConverterActivity : Activity() {
    companion object {
        private const val PICK_PC = 3101
        private const val MAX_BYTES = 64 * 1024 * 1024
        private val GAME_SIGNATURE = byteArrayOf(0x06, 0x53, 0x52, 0x47, 0x41, 0x4d, 0x45)
        private val PLAYER_MARKER = byteArrayOf(0x04, 0x53, 0x52, 0x50, 0x4c, 0x0e, 0, 0, 0, 0, 0x30)
        private val V3_MARKER = byteArrayOf(0x04, 0x53, 0x52, 0x56, 0x33, 0x02, 0, 0, 0, 0, 0x30)
        private const val ACCENT = 0xFF31496E.toInt()
        private const val PINK = 0xFFFF6B9D.toInt()
        private const val BG = 0xFF111419.toInt()
        private const val CARD = 0xFF22272E.toInt()
        private const val MUTED = 0xFFB1BBC6.toInt()
    }

    private data class ArchiveEntryData(val name: String, val bytes: ByteArray, val time: Long, val comment: String?)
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
    private lateinit var convertButton: Button
    private var pcBytes: ByteArray? = null
    private var pcName = ""
    private var templateEntries: List<ArchiveEntryData> = emptyList()
    private var templatePayloadIndex = -1
    private val russian: Boolean get() = getSharedPreferences("srml_settings", MODE_PRIVATE).getBoolean("russian", false)
    private fun tr(en: String, ru: String) = if (russian) ru else en
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val raw = assets.open("mobile-template").use { readBounded(it, MAX_BYTES) }
            templateEntries = readMobileArchive(raw)
            templatePayloadIndex = templateEntries.indexOfFirst { it.name == "gamesave-sav" }
            val payload = templateEntries.getOrNull(templatePayloadIndex)?.bytes ?: error("Встроенный шаблон не содержит gamesave-sav")
            if (gameVersion(payload) != "1.1.1103") error("Встроенный шаблон имеет неподдерживаемую версию Mobile")
            parsePlayer(payload)
            render()
        } catch (e: Exception) {
            render(tr("The built-in Mobile template could not be loaded: ", "Не удалось загрузить встроенный Mobile-шаблон: ") + (e.message ?: "ошибка"))
        }
    }

    private fun render(message: String? = null) {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(BG)
            clipToPadding = false
        }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(30))
            setBackgroundColor(BG)
        }
        scroll.addView(page)
        setContentView(scroll)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val back = Button(this).apply {
            text = tr("‹ Back", "‹ Назад")
            isAllCaps = false
            textSize = 13f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(Color.WHITE)
            background = rounded(0xFF303944.toInt(), 0xFF536171.toInt(), 22)
            setOnClickListener { finish() }
        }
        top.addView(back, LinearLayout.LayoutParams(dp(104), dp(44)))
        top.addView(TextView(this).apply {
            text = tr("SAVE CONVERTER", "КОНВЕРТЕР СОХРАНЕНИЙ")
            textSize = 11f
            letterSpacing = 0.09f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(MUTED)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        page.addView(top)

        page.addView(TextView(this).apply {
            text = "PC → Mobile"
            textSize = 29f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(Color.WHITE)
            setPadding(0, dp(18), 0, dp(4))
        })
        page.addView(TextView(this).apply {
            text = tr(
                "Transfer the verified player data into the built-in Mobile save.",
                "Перенос проверенных данных игрока во встроенный мобильный шаблон."
            )
            textSize = 14f
            typeface = GameAssets.typeface(this@SaveConverterActivity)
            setTextColor(MUTED)
            setPadding(0, 0, 0, dp(18))
        })

        val templateCard = card()
        templateCard.addView(TextView(this).apply {
            text = tr("MOBILE TEMPLATE", "МОБИЛЬНЫЙ ШАБЛОН")
            textSize = 10f
            letterSpacing = 0.08f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(PINK)
        })
        templateCard.addView(TextView(this).apply {
            text = if (templatePayloadIndex >= 0)
                tr("Ready · Slime Rancher Mobile 1.1.1103", "Готов · Slime Rancher Mobile 1.1.1103")
            else tr("Template unavailable", "Шаблон недоступен")
            textSize = 15f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(Color.WHITE)
            setPadding(0, dp(6), 0, 0)
        })
        addCard(templateCard)

        val pcCard = card()
        pcCard.addView(TextView(this).apply {
            text = tr("PC SAVE", "СОХРАНЕНИЕ PC")
            textSize = 10f
            letterSpacing = 0.08f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(PINK)
        })
        pcLabel = TextView(this).apply {
            text = if (pcBytes == null) tr("No file selected", "Файл не выбран") else pcName
            textSize = 14f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(Color.WHITE)
            setPadding(0, dp(7), 0, dp(10))
        }
        pcCard.addView(pcLabel)
        val choose = actionButton(tr("Choose PC save (.sav)", "Выбрать PC-сохранение (.sav)"), ACCENT) { pickPc() }
        pcCard.addView(choose, LinearLayout.LayoutParams(-1, dp(48)))
        addCard(pcCard)

        val info = card()
        info.addView(TextView(this).apply {
            text = tr("TRANSFERRED DATA", "ЧТО ПЕРЕНОСИТСЯ")
            textSize = 10f
            letterSpacing = 0.08f
            typeface = GameAssets.typeface(this@SaveConverterActivity, true)
            setTextColor(PINK)
        })
        info.addView(TextView(this).apply {
            text = tr(
                "Health · Energy · Player position · Facing direction\nOther world data remains from the built-in Mobile template.",
                "Здоровье · Энергия · Положение игрока · Направление взгляда\nОстальные данные мира берутся из встроенного Mobile-шаблона."
            )
            textSize = 13f
            typeface = GameAssets.typeface(this@SaveConverterActivity)
            setTextColor(MUTED)
            setPadding(0, dp(7), 0, 0)
        })
        addCard(info)

        status = TextView(this).apply {
            text = message ?: tr("Choose a PC save to begin.", "Выбери PC-сохранение, чтобы начать.")
            textSize = 13f
            typeface = GameAssets.typeface(this@SaveConverterActivity)
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = rounded(0xFF1F2937.toInt(), 0xFF35465A.toInt(), 18)
        }
        val sp = LinearLayout.LayoutParams(-1, -2)
        sp.topMargin = dp(4)
        page.addView(status, sp)

        convertButton = actionButton(tr("Convert and install save", "Конвертировать и установить"), PINK) { convert() }
        convertButton.isEnabled = pcBytes != null && templatePayloadIndex >= 0
        convertButton.alpha = if (convertButton.isEnabled) 1f else 0.42f
        val cp = LinearLayout.LayoutParams(-1, dp(52))
        cp.topMargin = dp(14)
        page.addView(convertButton, cp)

        val reset = actionButton(tr("Clear selection", "Сбросить выбор"), 0xFF303944.toInt()) {
            pcBytes = null
            pcName = ""
            render(tr("Selection cleared.", "Выбор сброшен."))
        }
        val rp = LinearLayout.LayoutParams(-1, dp(44))
        rp.topMargin = dp(8)
        page.addView(reset, rp)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(15), dp(14), dp(15), dp(14))
        background = rounded(CARD, 0xFF414953.toInt(), 20)
    }

    private fun addCard(view: View) {
        val p = LinearLayout.LayoutParams(-1, -2)
        p.bottomMargin = dp(11)
        page.addView(view, p)
    }

    private fun actionButton(label: String, color: Int, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        typeface = GameAssets.typeface(this@SaveConverterActivity, true)
        setTextColor(Color.WHITE)
        background = rounded(color, Color.TRANSPARENT, 25)
        setOnClickListener { action() }
    }

    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(fill, darken(fill, 0.08f))
    ).apply {
        cornerRadius = dp(radius).toFloat()
        if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
    }

    private fun darken(color: Int, amount: Float): Int = Color.rgb(
        (Color.red(color) * (1f - amount)).toInt().coerceAtLeast(0),
        (Color.green(color) * (1f - amount)).toInt().coerceAtLeast(0),
        (Color.blue(color) * (1f - amount)).toInt().coerceAtLeast(0)
    )

    private fun pickPc() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, PICK_PC)
    }

    @Deprecated("Using document picker result for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_PC || resultCode != RESULT_OK || data?.data == null) return
        try {
            val uri = data.data!!
            val raw = contentResolver.openInputStream(uri)?.use { readBounded(it, MAX_BYTES) }
                ?: error("Не удалось открыть выбранный файл")
            if (!startsWith(raw, GAME_SIGNATURE)) error("Нужен исходный PC .sav с сигнатурой SRGAME, не ZIP.")
            val version = gameVersion(raw)
            if (version != "1.4.4") error("Поддерживается PC 1.4.4. Обнаружена версия: " + (version ?: "не определена"))
            parsePlayer(raw)
            pcBytes = raw
            pcName = queryName(uri) ?: "PC.sav"
            render(tr("PC save verified · version 1.4.4 · SRPL v14", "PC-сохранение проверено · версия 1.4.4 · SRPL v14"))
        } catch (e: Exception) {
            pcBytes = null
            render(tr("Could not read the PC save: ", "Не удалось прочитать PC-сохранение: ") + (e.message ?: "ошибка"))
        }
    }

    private fun convert() {
        val source = pcBytes ?: run { status.text = tr("Choose a PC save first.", "Сначала выбери PC-сохранение."); return }
        if (templatePayloadIndex !in templateEntries.indices) {
            status.text = tr("Built-in Mobile template is unavailable.", "Встроенный Mobile-шаблон недоступен.")
            return
        }
        try {
            if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                status.text = tr("Shizuku permission is required.", "Требуется разрешение Shizuku.")
                return
            }
        } catch (_: Throwable) {
            status.text = tr("Shizuku is not connected.", "Shizuku не подключён.")
            return
        }

        convertButton.isEnabled = false
        convertButton.alpha = 0.55f
        status.text = tr("Converting and installing into pt_saves…", "Конвертирую и устанавливаю в pt_saves…")
        Thread {
            try {
                val sourcePlayer = parsePlayer(source)
                // PC .sav stores a timestamp followed by a length-prefixed world title,
                // not the Mobile-style timestamp_slot identifier.
                val sourceTimestamp = gameTimestamp(source)
                    ?: error("В заголовке PC .sav не найдена временная метка сохранения.")
                val slot = Regex("(?:^|[^0-9])\\d{14}_(\\d+)(?:\\D|$)")
                    .find(pcName)?.groupValues?.get(1) ?: "1"
                val outputName = "${sourceTimestamp}--${slot}"
                if (!outputName.matches(Regex("\\d{14}--\\d+"))) error("Не удалось сформировать имя сохранения для Mobile.")

                val entries = templateEntries.toMutableList()
                val target = entries[templatePayloadIndex].bytes.copyOf()
                val targetPlayer = parsePlayer(target)
                putInt(target, targetPlayer.start + 11, sourcePlayer.hp)
                putInt(target, targetPlayer.start + 15, sourcePlayer.energy)
                System.arraycopy(source, sourcePlayer.positionOffset, target, targetPlayer.positionOffset, 25)
                System.arraycopy(source, sourcePlayer.facingOffset, target, targetPlayer.facingOffset, 25)

                val templateTimestamp = gameTimestamp(target)
                    ?: error("Во встроенном шаблоне не найдена временная метка мира.")
                val renamed = replaceGameTimestamp(target, templateTimestamp, sourceTimestamp)
                val check = parsePlayer(renamed)
                if (check.hp != sourcePlayer.hp || check.energy != sourcePlayer.energy ||
                    !check.position.contentEquals(sourcePlayer.position) ||
                    !check.facing.contentEquals(sourcePlayer.facing)) {
                    error("Контрольная проверка перенесённых данных не пройдена.")
                }
                if (gameTimestamp(renamed) != sourceTimestamp) error("Временная метка сохранения не прошла проверку.")

                entries[templatePayloadIndex] = entries[templatePayloadIndex].copy(bytes = renamed)
                val archive = writeZip(entries)
                ShizukuFileAccess.writeNewConvertedSave(outputName, archive)
                runOnUiThread {
                    status.text = tr(
                        "Successfully converted and installed: $outputName\nLocation: pt_saves\nHP ${sourcePlayer.hp} · Energy ${sourcePlayer.energy}",
                        "Сохранение успешно конвертировано и установлено: $outputName\nПапка: pt_saves\nЗдоровье ${sourcePlayer.hp} · Энергия ${sourcePlayer.energy}"
                    )
                    Toast.makeText(this, tr("Save converted successfully", "Сохранение успешно конвертировано"), Toast.LENGTH_LONG).show()
                    convertButton.isEnabled = true
                    convertButton.alpha = 1f
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = tr("Conversion failed: ", "Ошибка конвертации: ") + (e.message ?: "неизвестная ошибка")
                    convertButton.isEnabled = true
                    convertButton.alpha = 1f
                }
            }
        }.start()
    }

    private fun gameTimestamp(data: ByteArray): String? {
        val signatureAt = findAll(data, GAME_SIGNATURE).firstOrNull() ?: return null
        val start = signatureAt + GAME_SIGNATURE.size
        val length = minOf(160, data.size - start)
        if (length <= 0) return null
        return Regex("\\d{14}").find(String(data, start, length, Charsets.ISO_8859_1))?.value
    }

    private fun replaceGameTimestamp(data: ByteArray, oldTimestamp: String, newTimestamp: String): ByteArray {
        if (oldTimestamp.length != 14 || newTimestamp.length != 14) error("Некорректная временная метка сохранения.")
        val result = data.copyOf()
        val signatureAt = findAll(result, GAME_SIGNATURE).firstOrNull()
            ?: error("В заголовке сохранения не найдена сигнатура SRGAME.")
        val start = signatureAt + GAME_SIGNATURE.size
        val length = minOf(160, result.size - start)
        val header = String(result, start, length, Charsets.ISO_8859_1)
        val relative = header.indexOf(oldTimestamp)
        if (relative < 0) error("Временная метка шаблона не найдена в заголовке SRGAME.")
        val offset = start + relative
        for (i in 0 until 14) result[offset + i] = newTimestamp[i].code.toByte()
        return result
    }

    private fun readMobileArchive(raw: ByteArray): List<ArchiveEntryData> {
        val entries = mutableListOf<ArchiveEntryData>()
        var payloadCount = 0
        ZipInputStream(ByteArrayInputStream(raw)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val bytes = readBounded(zip, MAX_BYTES)
                if (entry.name == "gamesave-sav") payloadCount++
                if (!entry.isDirectory) entries.add(ArchiveEntryData(entry.name, bytes, entry.time, entry.comment))
                zip.closeEntry()
            }
        }
        if (payloadCount != 1) error("В мобильном архиве должен быть ровно один gamesave-sav.")
        return entries
    }

    private fun writeZip(entries: List<ArchiveEntryData>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { item ->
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
        if (hits.size != 1) error("Ожидался ровно один блок SRPL v14, найдено: ${hits.size}")
        val start = hits.single()
        var cursor = start + PLAYER_MARKER.size
        if (cursor + 24 > data.size) error("Обрезан заголовок SRPL.")
        val hp = readInt(data, cursor)
        val energy = readInt(data, cursor + 4)
        cursor += 24
        if (cursor >= data.size) error("Отсутствует длина строки сборки.")
        val buildLength = data[cursor].toInt() and 0xff
        cursor += 1
        if (buildLength !in 1..32 || cursor + buildLength + 58 > data.size) error("Некорректная строка сборки SRPL.")
        cursor += buildLength + 8
        val positionOffset = cursor
        validateV3(data, positionOffset)
        val facingOffset = positionOffset + 25
        validateV3(data, facingOffset)
        val position = readVector(data, positionOffset)
        val facing = readVector(data, facingOffset)
        if (position.any { it.isNaN() || it.isInfinite() || kotlin.math.abs(it) > 10000f }) error("Некорректные координаты игрока.")
        if (facing.any { it.isNaN() || it.isInfinite() || kotlin.math.abs(it) > 10000f }) error("Некорректное направление взгляда.")
        if (hp !in 0..1000000 || energy !in 0..1000000) error("Некорректные HP/энергия.")
        return PlayerBlock(start, hp, energy, positionOffset, facingOffset, position, facing)
    }

    private fun validateV3(data: ByteArray, offset: Int) {
        if (offset < 0 || offset + 25 > data.size) error("SRV3 выходит за границы файла.")
        for (i in V3_MARKER.indices) if (data[offset + i] != V3_MARKER[i]) error("Ожидался SRV3 v2.")
        if (data[offset + 23] != 0.toByte() || data[offset + 24] != 0x40.toByte()) error("Некорректный конец SRV3.")
    }

    private fun readVector(data: ByteArray, offset: Int): FloatArray {
        val b = ByteBuffer.wrap(data, offset + V3_MARKER.size, 12).order(ByteOrder.LITTLE_ENDIAN)
        return floatArrayOf(b.float, b.float, b.float)
    }

    private fun readInt(data: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(data, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun putInt(data: ByteArray, offset: Int, value: Int) {
        ByteBuffer.wrap(data, offset, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
    }

    private fun gameVersion(data: ByteArray): String? =
        Regex("\\b\\d+\\.\\d+\\.\\d+\\b").find(String(data, 0, minOf(data.size, 512), Charsets.ISO_8859_1))?.value

    private fun startsWith(data: ByteArray, pattern: ByteArray): Boolean {
        if (data.size < pattern.size) return false
        return pattern.indices.all { data[it] == pattern[it] }
    }

    private fun findAll(data: ByteArray, pattern: ByteArray): List<Int> {
        val found = mutableListOf<Int>()
        if (pattern.isEmpty() || data.size < pattern.size) return found
        for (i in 0..data.size - pattern.size) {
            var match = true
            for (j in pattern.indices) if (data[i + j] != pattern[j]) { match = false; break }
            if (match) found.add(i)
        }
        return found
    }

    private fun readBounded(input: java.io.InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > limit) error("Файл больше 64 МБ.")
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private fun queryName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
    }
}
