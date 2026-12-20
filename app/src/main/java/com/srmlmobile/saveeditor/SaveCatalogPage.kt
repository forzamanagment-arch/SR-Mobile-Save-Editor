package com.srmlmobile.saveeditor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun CatalogCover(id: String) {
    var bitmap by remember(id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(id) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = SaveCatalogApi.downloadPhoto(id)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }
    bitmap?.let { image ->
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = "Обложка сохранения",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(164.dp).clip(RoundedCornerShape(18.dp)),
        )
    }
}

@Composable
internal fun SaveCatalogPage(
    padding: PaddingValues,
    state: LazyListState,
    modifier: Modifier,
    isRussian: Boolean,
    configured: Boolean,
    saves: List<SaveSlot>,
    entries: List<CatalogEntry>,
    loading: Boolean,
    publishing: Boolean,
    status: String?,
    error: String?,
    onRefresh: () -> Unit,
    onPublish: (SaveSlot, String, String, List<String>, ByteArray?, String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSave by remember { mutableStateOf<SaveSlot?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var firstTag by remember { mutableStateOf("") }
    var secondTag by remember { mutableStateOf("") }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var photoMime by remember { mutableStateOf<String?>(null) }
    var photoLabel by remember { mutableStateOf<String?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var downloadMessage by remember { mutableStateOf<String?>(null) }
    var pendingDownload by remember { mutableStateOf<ByteArray?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > (4 * 1024 * 1024) + (512 * 1024)) {
                                    error("Фотография превышает общий лимит публикации 4,5 МБ")
                                }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("Не удалось прочитать фотографию")
                    }
                }
                result.onSuccess { bytes ->
                    if (bytes.isEmpty()) {
                        photoBytes = null
                        photoMime = null
                        photoLabel = null
                        photoError = "Фотография пуста"
                    } else {
                        photoBytes = bytes
                        photoMime = context.contentResolver.getType(uri)
                        photoLabel = uri.lastPathSegment ?: "Обложка выбрана"
                        photoError = null
                    }
                }.onFailure { photoError = it.message ?: "Ошибка чтения фотографии" }
            }
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val bytes = pendingDownload
        if (uri != null && bytes != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("Не удалось сохранить файл")
                    }
                }
                downloadMessage = result.fold(
                    { if (isRussian) "Сохранение загружено" else "Save downloaded" },
                    { it.message ?: "Download failed" },
                )
                pendingDownload = null
            }
        } else {
            pendingDownload = null
        }
    }

    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(if (isRussian) "Каталог сохранений" else "Save catalog", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (isRussian) "Публикуй миры и скачивай сохранения других игроков."
                    else "Publish your worlds and download saves from other players.",
                    fontSize = 15.sp, color = Color(0xFF8E8E93),
                )
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        if (!configured) {
            item {
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = if (isRussian) "Сервер не настроен" else "Server not configured",
                        subtitle = if (isRussian) "Сервер каталога Netlify ещё не подключён."
                            else "The Netlify catalog API is not connected yet.",
                        showTopSeparator = false,
                        leading = { SfIcon("exclamationmark.triangle", null) },
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Text(if (isRussian) "Опубликовать сохранение" else "Publish a save", fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        }
        item { Spacer(Modifier.height(8.dp)) }
        if (saves.isEmpty()) {
            item { Text(if (isRussian) "Сначала обнови список сохранений на главной вкладке." else "Refresh your saves on the Home tab first.", color = Color(0xFF8E8E93)) }
        } else {
            items(saves, key = { it.fileName }) { save ->
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = save.displayName,
                        subtitle = save.fileName,
                        detail = save.sizeText,
                        onClick = {
                            selectedSave = save
                            title = save.displayName
                        },
                        showTopSeparator = false,
                        leading = { SfIcon("folder", null) },
                        trailing = { SfIcon(if (selectedSave?.fileName == save.fileName) "checkmark.circle.fill" else "chevron.right", null) },
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlasmioTextField(value = title, onValueChange = { title = it.take(80) }, placeholder = if (isRussian) "Название публикации" else "Publication title", modifier = Modifier.fillMaxWidth())
                GlasmioTextField(value = description, onValueChange = { description = it.take(1000) }, placeholder = if (isRussian) "Описание" else "Description", modifier = Modifier.fillMaxWidth())
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            Text(if (isRussian) "Пользовательские теги · максимум 2" else "Custom tags · maximum 2", fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlasmioTextField(value = firstTag, onValueChange = { firstTag = it.take(24) }, placeholder = if (isRussian) "Первый тег" else "First tag", modifier = Modifier.fillMaxWidth())
                GlasmioTextField(value = secondTag, onValueChange = { secondTag = it.take(24) }, placeholder = if (isRussian) "Второй тег" else "Second tag", modifier = Modifier.fillMaxWidth())
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = if (isRussian) "Обложка" else "Cover image",
                    subtitle = photoLabel ?: if (isRussian) "JPEG, PNG или WebP · общий лимит с сохранением 4,5 МБ" else "JPEG, PNG or WebP · 4.5 MB combined with save",
                    onClick = { photoPicker.launch("image/*") },
                    showTopSeparator = false,
                    leading = { SfIcon("photo", null) },
                    trailing = { SfIcon("plus", null) },
                )
            }
        }
        if (photoError != null) item { Text(photoError!!, color = Color(0xFFFF453A), fontSize = 13.sp) }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = if (isRussian) "Системные теги" else "System tags",
                    subtitle = "Save · " + if (isRussian) "версия определяется из SRGSUMM" else "version read from SRGSUMM",
                    showTopSeparator = false,
                    leading = { SfIcon("tag", null) },
                    trailing = { SfIcon("lock.fill", null) },
                )
            }
        }
        item {
            GlasmioButton(
                onClick = {
                    val save = selectedSave ?: return@GlasmioButton
                    val tags = listOf(firstTag.trim(), secondTag.trim()).filter { it.isNotBlank() }.distinct().take(2)
                    onPublish(save, title.trim(), description.trim(), tags, photoBytes, photoMime)
                },
                enabled = configured && !publishing && selectedSave != null && title.isNotBlank() && description.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
            ) {
                SfIcon("arrow.up.circle", null)
                Spacer(Modifier.width(8.dp))
                Text(if (publishing) (if (isRussian) "Публикация…" else "Publishing…") else (if (isRussian) "Опубликовать" else "Publish"))
            }
        }
        if (status != null) item { Text(status, color = GlasmioTheme.colors.secondaryContent, fontSize = 13.sp) }
        if (error != null) item { Text(error, color = Color(0xFFFF453A), fontSize = 13.sp) }
        item { Spacer(Modifier.height(20.dp)) }
        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(if (isRussian) "Публичный каталог" else "Public catalog", fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                GlasmioButton(onClick = onRefresh, size = GlasmioButtonSize.Small) {
                    SfIcon("arrow.clockwise", null)
                }
            }
        }
        if (loading) {
            item { Text(if (isRussian) "Загрузка…" else "Loading…", color = Color(0xFF8E8E93)) }
        } else if (entries.isEmpty()) {
            item { Text(if (isRussian) "Пока нет опубликованных сохранений." else "No published saves yet.", color = Color(0xFF8E8E93)) }
        } else {
            items(entries, key = { it.id }) { entry ->
                if (entry.photoUrl != null) {
                    CatalogCover(entry.id)
                    Spacer(Modifier.height(7.dp))
                }
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = entry.title,
                        subtitle = entry.description.ifBlank { "Slime Rancher Mobile" },
                        detail = "v" + entry.version,
                        showTopSeparator = false,
                        leading = { SfIcon("gamecontroller", null) },
                    )
                    GlasmioListRow(
                        title = entry.tags.joinToString(" · "),
                        subtitle = if (isRussian) "Теги публикации" else "Publication tags",
                        leading = { SfIcon("tag", null) },
                    )
                    GlasmioListRow(
                        title = if (isRussian) "Скачать сохранение" else "Download save",
                        onClick = {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { runCatching { SaveCatalogApi.download(entry.id) } }
                                result.onSuccess { bytes ->
                                    pendingDownload = bytes
                                    documentPicker.launch("SRML_" + entry.version + "_" + entry.id.take(8) + ".zip")
                                }.onFailure { downloadMessage = it.message ?: "Download failed" }
                            }
                        },
                        leading = { SfIcon("arrow.down.circle", null) },
                        trailing = { SfIcon("chevron.right", null) },
                    )
                    val deleteToken = context.getSharedPreferences("srml_catalog", android.content.Context.MODE_PRIVATE)
                        .getString("delete_token_${entry.id}", null)
                    if (deleteToken != null) {
                        GlasmioListRow(
                            title = if (isRussian) "Удалить мою публикацию" else "Delete my publication",
                            onClick = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { SaveCatalogApi.delete(entry.id, deleteToken) }
                                    }
                                    result.onSuccess {
                                        context.getSharedPreferences("srml_catalog", android.content.Context.MODE_PRIVATE)
                                            .edit().remove("delete_token_${entry.id}").apply()
                                        downloadMessage = if (isRussian) "Публикация удалена" else "Publication deleted"
                                        onRefresh()
                                    }.onFailure { downloadMessage = it.message ?: "Delete failed" }
                                }
                            },
                            leading = { SfIcon("trash", null) },
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
            }
        }
        if (downloadMessage != null) item { Text(downloadMessage!!, fontSize = 13.sp, color = Color(0xFF8E8E93)) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
