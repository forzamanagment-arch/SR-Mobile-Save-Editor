package com.srmlmobile.saveeditor

import android.os.Bundle
import android.content.pm.PackageManager
import android.widget.Toast
import rikka.shizuku.Shizuku
import android.graphics.Typeface
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavHeaderMotion
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import java.time.LocalDateTime
import java.time.LocalTime
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.view.WindowCompat
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.segmentedControlBackground
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.scaffold.GlasmioFloatingSearch
import io.github.neoruaa.glasmio.scaffold.GlasmioScaffold
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioTabBar
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSliderTrackConfiguration
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.ui.GlasmioTopBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.GlasmioColorPicker
import io.github.neoruaa.glasmio.ui.GlasmioColorPickerLabels
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioEditableText
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost
import io.github.neoruaa.glasmio.core.IosTypography

private val SfProDisplay = FontFamily(
    Font(R.font.sfpro_regular, FontWeight.Normal),
    Font(R.font.sfpro_medium, FontWeight.Medium),
    Font(R.font.sfpro_medium, FontWeight.SemiBold),
    Font(R.font.sfpro_bold, FontWeight.Bold),
    Font(R.font.sfpro_ultralight_italic, FontWeight.ExtraLight, FontStyle.Italic),
    Font(R.font.sfpro_thin_italic, FontWeight.Thin, FontStyle.Italic),
    Font(R.font.sfpro_light_italic, FontWeight.Light, FontStyle.Italic),
    Font(R.font.sfpro_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.sfpro_heavy_italic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(R.font.sfpro_black_italic, FontWeight.Black, FontStyle.Italic),
)

private val BackgroundDark = Color(0xFF000000)
private val SurfaceDark = Color(0xFF1C1C1E)
private val BackgroundLight = Color(0xFFF2F1F6)
private val SurfaceLight = Color(0xFFFFFFFF)
private const val HOME = "home"
private const val EDITOR = "editor"
private const val BACKUPS = "backups"
private const val SETTINGS = "settings"
private const val CATALOG = "catalog"
private const val SEARCH = "search"
private const val SEARCH_KEY = SEARCH
private const val SHIZUKU_PERMISSION_REQUEST = 7301

private data class Copy(
    val home: String, val editor: String, val backups: String, val settings: String,
    val search: String, val shizuku: String, val connect: String, val notConnected: String,
    val saves: String, val savesHint: String, val noSaves: String, val testSave: String,
    val testHint: String, val saveTitle: String, val player: String, val inventory: String,
    val newbucks: String, val health: String, val energy: String, val keys: String,
    val club: String, val level: String, val saveChanges: String, val backupsHint: String,
    val backupPath: String, val totalBackups: String, val emptyBackups: String,
    val refresh: String, val clear: String, val appearance: String, val dark: String,
    val language: String, val interfaceLabel: String, val searchHint: String,
    val searchEmpty: String, val mock: String
)

private val english = Copy(
    "Home", "Save Editor", "Backups", "Settings", "Search", "Shizuku",
    "Connect Shizuku", "Not connected", "Your saves", "Select a save to edit",
    "No saves found", "Demo save · not a real file", "Preview only — no game file will be changed",
    "Save Editor", "Player", "Inventory", "Newbucks", "Health", "Energy", "Keys",
    "7Zee Club", "Club level", "Save changes", "Backup copies of your worlds",
    "Location", "Total backups", "No backups loaded", "Refresh list", "Clear Backup folder",
    "Appearance", "Dark Appearance", "Language", "Interface", "Search settings and sections",
    "No matching results", "Demo data"
)
private val spanish = english.copy(
    home="Inicio", editor="Editor de partidas", backups="Copias de seguridad", settings="Ajustes",
    search="Buscar", shizuku="Shizuku", connect="Conectar Shizuku", notConnected="No conectado",
    saves="Tus partidas", savesHint="Selecciona una partida para editar", noSaves="No se encontraron partidas",
    testSave="Partida de demostración · no es un archivo real", testHint="Solo vista previa — no se modificará ningún archivo",
    saveTitle="Editor de partidas", player="Jugador", inventory="Inventario", newbucks="Newbucks",
    health="Salud", energy="Energía", keys="Llaves", club="Club 7Zee", level="Nivel del club",
    saveChanges="Guardar cambios", backupsHint="Copias de seguridad de tus mundos", backupPath="Ubicación",
    totalBackups="Copias totales", emptyBackups="No hay copias cargadas", refresh="Actualizar lista",
    clear="Vaciar carpeta Backup", appearance="Apariencia", dark="Apariencia oscura", language="Idioma",
    interfaceLabel="Interfaz", searchHint="Buscar ajustes y secciones", searchEmpty="No hay resultados",
    mock="Datos de demostración"
)
private val russian = english.copy(
    home="Главная", editor="Редактор", backups="Резервные копии", settings="Настройки",
    search="Поиск", shizuku="Shizuku", connect="Подключить Shizuku", notConnected="Не подключён",
    saves="Ваши сохранения", savesHint="Выберите сохранение для редактирования",
    noSaves="Сохранения не найдены", testSave="Тестовое сохранение · не настоящий файл",
    testHint="Только предпросмотр — файлы игры не изменяются", saveTitle="Редактор сохранения",
    player="Игрок", inventory="Инвентарь", newbucks="Newbucks", health="Здоровье",
    energy="Энергия", keys="Ключи", club="Клуб 7Zee", level="Уровень клуба",
    saveChanges="Сохранить изменения", backupsHint="Резервные копии игровых миров",
    backupPath="Расположение", totalBackups="Всего копий", emptyBackups="Копии не загружены",
    refresh="Обновить список", clear="Очистить папку Backup", appearance="Внешний вид",
    dark="Тёмная тема", language="Язык", interfaceLabel="Интерфейс",
    searchHint="Поиск по настройкам и разделам", searchEmpty="Ничего не найдено", mock="Тестовые данные"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val prefs = getSharedPreferences("srml_settings", MODE_PRIVATE)
        val symbolTypeface = Typeface.createFromAsset(assets, "glasmio_symbols.ttf")
        setContent {
            GlasmioIconProvider(symbolTypeface = symbolTypeface) {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark_appearance", true)) }
            var liquidGlassEnabled by remember { mutableStateOf(prefs.getBoolean("liquid_glass_enabled", true)) }
            var accentColor by remember { mutableStateOf(Color(prefs.getInt("accent_color", 0xFF0A84FF.toInt()))) }
            val language = prefs.getString("language", "English") ?: "English"
            var selectedLanguage by remember { mutableStateOf(language) }
            val copy = when (selectedLanguage) { "Spanish" -> spanish; "Russian" -> russian; else -> english }
            val background = if (dark) BackgroundDark else BackgroundLight
            val surface = if (dark) SurfaceDark else SurfaceLight
            val colors = defaultGlassColors(dark, accentColor).copy(
                groupedBackground = background, elevatedBackground = surface, container = surface,
                prominentContainer = accentColor,
                separator = if (dark) Color(0xFF38383A) else Color(0xFFE5E5EA),
            )
            GlasmioTheme(isDark = dark, colors = colors, typography = glasmioTypography(SfProDisplay), appearance = GlassAppearance(liquidGlassEnabled = liquidGlassEnabled)) {
                // Page-level glass controls need a backdrop provider. Keep the scaffold and
                // its controls in the host overlay so they never sample themselves.
                GlasmioBackdropHost(
                    sampledColor = background,
                    modifier = Modifier.fillMaxSize(),
                    overlayContent = {
                        GlasmioTextSelectionHost(modifier = Modifier.fillMaxSize()) {
                            MainShell(
                                dark = dark, copy = copy, selectedLanguage = selectedLanguage,
                                liquidGlassEnabled = liquidGlassEnabled,
                                onLiquidGlassChange = { liquidGlassEnabled = it; prefs.edit().putBoolean("liquid_glass_enabled", it).apply() },
                                accentColor = accentColor,
                                onAccentColorChange = { accentColor = it; prefs.edit().putInt("accent_color", it.toArgb()).apply() },
                                onDarkChange = { dark = it; prefs.edit().putBoolean("dark_appearance", it).apply() },
                                onLanguageChange = { selectedLanguage = it; prefs.edit().putString("language", it).apply() },
                            )
                        }
                    },
                )
            }
            }
        }
    }
}

@Composable
private fun MainShell(
    dark: Boolean, copy: Copy, selectedLanguage: String,
    liquidGlassEnabled: Boolean, onLiquidGlassChange: (Boolean) -> Unit,
    accentColor: Color, onAccentColorChange: (Color) -> Unit,
    onDarkChange: (Boolean) -> Unit, onLanguageChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val activity = context as MainActivity
    var shizukuAvailable by remember { mutableStateOf(false) }
    var shizukuConnected by remember { mutableStateOf(false) }
    var saves by remember { mutableStateOf<List<SaveSlot>>(emptyList()) }
    var savesLoading by remember { mutableStateOf(false) }
    var saveRefresh by remember { mutableStateOf(0) }
    var savesError by remember { mutableStateOf<String?>(null) }
    var selectedSave by remember { mutableStateOf<SaveSlot?>(null) }
    var selectedTab by remember { mutableStateOf(HOME) }
    var searchReturnTab by remember { mutableStateOf(HOME) }
    var openedSave by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    var newbucks by remember { mutableStateOf("") }
    var health by remember { mutableStateOf("") }
    var energy by remember { mutableStateOf("") }
    var keys by remember { mutableStateOf("") }
    var clubLevel by remember { mutableStateOf("") }
    var gameDay by remember { mutableStateOf("") }
    var gameTime by remember { mutableStateOf(LocalTime.MIDNIGHT) }
    var slotDrafts by remember { mutableStateOf(List(5) { InventorySlotDraft(0L, "0") }) }
    var saveDocument by remember { mutableStateOf<SaveDocument?>(null) }
    var saveLoading by remember { mutableStateOf(false) }
    var saveBusy by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var backups by remember { mutableStateOf<List<ShizukuFileAccess.BackupItem>>(emptyList()) }
    var backupsLoading by remember { mutableStateOf(false) }
    var backupError by remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var catalogEntries by remember { mutableStateOf<List<CatalogEntry>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogPublishing by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var catalogStatus by remember { mutableStateOf<String?>(null) }
    var catalogRefresh by remember { mutableStateOf(0) }
    val saveScope = rememberCoroutineScope()

    val permissionListener = remember(activity) {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED &&
                    runCatching { Shizuku.pingBinder() }.getOrDefault(false)
                shizukuAvailable = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
                shizukuConnected = granted
                if (!granted) Toast.makeText(context, "Shizuku permission was not granted", Toast.LENGTH_SHORT).show()
            }
        }
    }
    DisposableEffect(activity, permissionListener) {
        Shizuku.addRequestPermissionResultListener(permissionListener)
        onDispose { Shizuku.removeRequestPermissionResultListener(permissionListener) }
    }
    LaunchedEffect(Unit) {
        shizukuAvailable = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        shizukuConnected = shizukuAvailable &&
            runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
    }
    LaunchedEffect(shizukuConnected, saveRefresh) {
        if (shizukuConnected) {
            savesLoading = true
            savesError = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ShizukuFileAccess.listSaves().mapNotNull { path ->
                        runCatching { SaveSlotReader.inspect(path, ShizukuFileAccess.read(path)) }.getOrNull()
                    }
                }
            }
            saves = result.getOrElse {
                savesError = it.message ?: "Unable to read save directory"
                emptyList()
            }
            savesLoading = false
        } else {
            saves = emptyList()
            selectedSave = null
            openedSave = false
            if (selectedTab != HOME) selectedTab = HOME
        }
    }
    LaunchedEffect(shizukuConnected, saveRefresh) {
        if (shizukuConnected) {
            backupsLoading = true
            val result = withContext(Dispatchers.IO) {
                runCatching { ShizukuFileAccess.listBackups() }
            }
            backups = result.getOrElse {
                backupError = it.message ?: "Не удалось загрузить резервные копии"
                emptyList()
            }
            if (result.isSuccess) backupError = null
            backupsLoading = false
        } else {
            backups = emptyList()
        }
    }

    LaunchedEffect(selectedTab, catalogRefresh, shizukuConnected) {
        if (selectedTab == CATALOG && shizukuConnected && SaveCatalogApi.isConfigured()) {
            catalogLoading = true
            catalogError = null
            val result = withContext(Dispatchers.IO) { runCatching { SaveCatalogApi.list() } }
            catalogEntries = result.getOrElse {
                catalogError = it.message ?: "Не удалось загрузить каталог"
                emptyList()
            }
            catalogLoading = false
        }
    }

    fun publishSaveToCatalog(
        save: SaveSlot, title: String, description: String, tags: List<String>,
        photoBytes: ByteArray?, photoMime: String?,
    ) {
        if (!shizukuConnected) {
            Toast.makeText(context, "Connect Shizuku on the Home tab first", Toast.LENGTH_SHORT).show()
            return
        }
        if (!SaveCatalogApi.isConfigured()) {
            catalogError = "Сервер каталога ещё не настроен."
            return
        }
        if (catalogPublishing) return
        catalogPublishing = true
        catalogError = null
        catalogStatus = null
        saveScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = ShizukuFileAccess.read(save.path)
                    SaveCatalogApi.publish(save.fileName, bytes, title, description, tags, photoBytes, photoMime)
                }
            }
            catalogPublishing = false
            result.onSuccess { publication ->
                context.getSharedPreferences("srml_catalog", android.content.Context.MODE_PRIVATE)
                    .edit().putString("delete_token_${publication.id}", publication.deleteToken).apply()
                catalogStatus = "Опубликовано · версия ${publication.version} · ${publication.tags.joinToString(" · ")}"
                catalogRefresh++
            }.onFailure { error ->
                catalogError = error.message ?: "Не удалось опубликовать сохранение"
            }
        }
    }

    fun clearBackupHistory() {
        if (!shizukuConnected) {
            Toast.makeText(context, "Connect Shizuku on the Home tab first", Toast.LENGTH_SHORT).show()
            return
        }
        if (backupBusy) return
        backupBusy = true
        saveScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { ShizukuFileAccess.clearBackups() } }
            backupBusy = false
            result.onSuccess {
                backups = emptyList()
                backupError = null
            }.onFailure { backupError = it.message ?: "Не удалось очистить резервные копии" }
        }
    }

    LaunchedEffect(selectedSave, openedSave, shizukuConnected) {
        val selected = selectedSave
        if (openedSave && selected != null && shizukuConnected) {
            saveLoading = true
            saveDocument = null
            saveMessage = null
            val loaded = withContext(Dispatchers.IO) {
                runCatching { SaveDataCodec.parse(ShizukuFileAccess.read(selected.path)) }
            }
            loaded.onSuccess { document ->
                saveDocument = document
                val draft = document.initialDraft()
                newbucks = draft.newbucks
                health = draft.health
                energy = draft.energy
                keys = draft.keys
                clubLevel = draft.clubLevel
                gameDay = draft.gameDay
                gameTime = draft.gameTime
                slotDrafts = draft.slots
            }.onFailure { error ->
                saveMessage = "Не удалось разобрать сохранение: ${error.message ?: "неизвестная ошибка"}"
            }
            saveLoading = false
        }
    }

    fun saveSelectedSave() {
        val selected = selectedSave ?: return
        val document = saveDocument ?: run {
            saveMessage = "Сохранение ещё не загружено или не распознано."
            return
        }
        if (!shizukuConnected) {
            Toast.makeText(context, "Connect Shizuku on the Home tab first", Toast.LENGTH_SHORT).show()
            return
        }
        if (saveBusy) return
        val draft = SaveDraft(newbucks, health, energy, keys, clubLevel, slotDrafts, gameDay, gameTime)
        saveBusy = true
        saveMessage = "Создаю резервную копию и записываю изменения…"
        saveScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val output = SaveDataCodec.build(document, draft)
                    val updatedDocument = SaveDataCodec.parse(output)
                    val backup = ShizukuFileAccess.writeWithBackup(selected.path, output, document.originalSha256)
                    backup to updatedDocument
                }
            }
            saveBusy = false
            result.onSuccess { (backup, updatedDocument) ->
                saveDocument = updatedDocument
                saveMessage = "Изменения записаны. Резервная копия: ${backup.substringAfterLast('/')}"
                saveRefresh++
            }.onFailure { error ->
                saveMessage = "Ошибка сохранения: ${error.message ?: "неизвестная ошибка"}. Исходная резервная копия сохранена, если она успела создаться."
            }
        }
    }

    fun requestShizuku() {
        val available = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        shizukuAvailable = available
        if (!available) {
            Toast.makeText(context, "Start the Shizuku service, then tap Connect again", Toast.LENGTH_LONG).show()
            return
        }
        val granted = runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        if (granted) shizukuConnected = true
        else runCatching { Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST) }
            .onFailure { Toast.makeText(context, it.message ?: "Unable to request Shizuku permission", Toast.LENGTH_LONG).show() }
    }
    fun requireShizuku(): Boolean {
        if (shizukuConnected) return true
        Toast.makeText(context, "Connect Shizuku on the Home tab first", Toast.LENGTH_SHORT).show()
        return false
    }

    val pageListState = rememberLazyListState()
    val collapseProgress = rememberGlasmioHeaderCollapseState(pageListState)
    val scrollEdgeProgress = rememberGlasmioHeaderScrollEdgeState(pageListState)
    val headerScrollState = remember(collapseProgress, scrollEdgeProgress) {
        GlasmioHeaderScrollState(
            collapseProgress = { collapseProgress.value },
            scrollEdgeProgress = { scrollEdgeProgress.value },
        )
    }
    val navigationScrollState = rememberGlasmioNavigationScrollState(
        scrollState = pageListState,
        enabled = selectedTab != SEARCH,
    )
    val navigationBackdrop = rememberLayerBackdrop()
    val headerMotion = remember { GlasmioNavHeaderMotion(HOME) }
    val searchTransition = rememberGlasmioSearchTransition(selectedTab == SEARCH)
    val searchMorph = searchTransition.progressState.value.coerceIn(0f, 1f)

    val bottomBarStyle = glasmioNavigationBarStyle()
    val bottomSafeInsets = WindowInsets.navigationBars.union(
        WindowInsets.displayCutout.only(WindowInsetsSides.Bottom),
    )
    val bottomBarInsets = if (bottomBarStyle == GlasmioNavigationBarStyle.Horizontal) {
        bottomSafeInsets.only(WindowInsetsSides.Bottom)
    } else bottomSafeInsets
    val bottomBarMargin = glasmioNavigationBarBottomMargin(bottomBarInsets)
    val bottomContentPadding = bottomBarInsets.asPaddingValues().calculateBottomPadding() +
        bottomBarStyle.surfaceHeight + bottomBarMargin

    val tabs = remember(copy, selectedTab) {
        listOf(
            GlasmioTabItem(HOME, copy.home, if (selectedTab == HOME) SfSymbol.HouseFilled else SfSymbol.House),
            GlasmioTabItem(EDITOR, copy.editor, SfSymbol.SquareStack),
            GlasmioTabItem(BACKUPS, copy.backups, SfSymbol.Download),
            GlasmioTabItem(SETTINGS, copy.settings, SfSymbol.Gearshape),
        )
    }
    val activeHeaderKey = when {
        selectedTab == SEARCH -> SEARCH
        openedSave -> "$EDITOR:detail"
        else -> selectedTab
    }
    LaunchedEffect(activeHeaderKey) {
        val from = headerMotion.interactionKey
        if (from != activeHeaderKey) {
            val operation = when {
                from == "$EDITOR:detail" && activeHeaderKey == EDITOR -> GlasmioNavigationOperation.Pop
                from == EDITOR && activeHeaderKey == "$EDITOR:detail" -> GlasmioNavigationOperation.Push
                else -> GlasmioNavigationOperation.Tab
            }
            headerMotion.begin(from, activeHeaderKey, operation, GlasmioNavigationPhase.Settling)
            delay(460)
            headerMotion.finish(activeHeaderKey)
        }
    }

    GlasmioFloatingSearch(
        active = selectedTab == SEARCH,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onSearch = { searchQuery = TextFieldValue(it) },
        onDismiss = {
            selectedTab = searchReturnTab
            searchQuery = TextFieldValue("")
        },
        placeholder = copy.searchHint,
        cancelLabel = if (selectedLanguage == "Russian") "Отмена" else "Cancel",
        modifier = Modifier.fillMaxSize(),
        autoFocus = true,
        backdrop = navigationBackdrop,
        handleBack = true,
        transition = searchTransition,
        sourceBoundsInWindow = searchSourceBounds,
        results = { resultPadding ->
            SearchResultsPage(resultPadding, copy, searchQuery.text) { destination ->
                if (destination == HOME || requireShizuku()) {
                    selectedTab = destination
                    openedSave = false
                    searchQuery = TextFieldValue("")
                }
            }
        },
    ) {
        GlasmioNavigationScaffold(
            modifier = Modifier.fillMaxSize(),
            motion = headerMotion,
            contentBackdrop = navigationBackdrop,
            header = { entryKey ->
                val route = entryKey.toString()
                val isDetail = route == "$EDITOR:detail"
                val routeTitle = when (route) {
                    "$EDITOR:detail" -> selectedSave?.displayName ?: copy.editor
                    EDITOR -> copy.editor
                    BACKUPS -> copy.backups
                    SETTINGS -> copy.settings
                    SEARCH -> copy.search
                    else -> "SRML Game Tools"
                }
                val appearanceAction = GlasmioHeaderAction(
                    key = "appearance.toggle",
                    visualKey = if (dark) "sun.max" else "moon",
                    contentDescription = if (dark) "Light appearance" else "Dark appearance",
                    onClick = { onDarkChange(!dark) },
                ) {
                    SfIcon(if (dark) "sun.max" else "moon", null)
                }
                val leading = if (isDetail) {
                    listOf(
                        GlasmioHeaderGroup(
                            key = "navigation",
                            actions = listOf(
                                GlasmioHeaderAction(
                                    key = "navigation.back",
                                    visualKey = "chevron.left",
                                    contentDescription = "Back",
                                    onClick = { openedSave = false },
                                ) { SfIcon("chevron.left", null) },
                            ),
                        ),
                    )
                } else emptyList()
                GlasmioHeaderSpec(
                    title = routeTitle,
                    leading = leading,
                    trailing = listOf(GlasmioHeaderGroup("primary", listOf(appearanceAction))),
                    scrollState = headerScrollState,
                )
            },
            bottomBar = {
                if (selectedTab != SEARCH || searchMorph > 0f) {
                    Box(
                        Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = 1f - searchMorph
                                val scale = 1f - 0.08f * searchMorph
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)
                            },
                    ) {
                        GlasmioBackdropProvider(navigationBackdrop) {
                            GlasmioNavigationBarWithTrailingItem(
                                items = tabs,
                                trailingItem = GlasmioTabItem(SEARCH, copy.search, SfSymbol.Search),
                                selectedKey = selectedTab,
                                onSelected = { key ->
                                    if (key == SEARCH) {
                                        if (requireShizuku()) {
                                            searchReturnTab = selectedTab
                                            selectedTab = SEARCH
                                        }
                                    } else if (key == HOME || requireShizuku()) {
                                        selectedTab = key
                                        openedSave = false
                                    }
                                },
                                onReselect = { key ->
                                    if (key == SEARCH) {
                                        if (requireShizuku()) {
                                            searchReturnTab = selectedTab
                                            selectedTab = SEARCH
                                        }
                                    } else if (key == HOME || requireShizuku()) {
                                        selectedTab = key
                                        openedSave = false
                                    }
                                },
                                onExpand = navigationScrollState::expand,
                                compactProgress = navigationScrollState.compactProgress,
                                style = bottomBarStyle,
                                detachTrailingItem = true,
                                backdrop = navigationBackdrop,
                                onItemBoundsChanged = { key, bounds ->
                                    if (key == SEARCH) searchSourceBounds = bounds
                                },
                                modifier = Modifier.fillMaxWidth()
                                    .padding(
                                        horizontal = if (bottomBarStyle == GlasmioNavigationBarStyle.Horizontal) {
                                            GlasmioAdaptiveNavigationDefaults.HorizontalLayoutSideMargin
                                        } else GlasmioAdaptiveNavigationDefaults.PortraitLayoutSideMargin,
                                    )
                                    .padding(bottom = bottomBarMargin)
                                    .glasmioNavigationScrollHint(navigationScrollState.scrollHintProgress)
                                    .windowInsetsPadding(bottomBarInsets),
                            )
                        }
                    }
                }
            },
        ) { scaffoldPadding ->
            GlasmioPageBody(
                contentPadding = pagePadding(scaffoldPadding, bottomContentPadding),
                topBarBlurProgress = { scrollEdgeProgress.value },
                modifier = Modifier.fillMaxSize(),
            ) { pageBodyPadding ->
                Box(
                    Modifier.fillMaxSize()
                        .nestedScroll(navigationScrollState.nestedScrollConnection),
                ) {
                val padding = pageBodyPadding
                AnimatedContent(
                    targetState = activeHeaderKey,
                    transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(420)) },
                    label = "Glasmio page transition",
                ) { route ->
                    when (route) {
                        "$EDITOR:detail" -> selectedSave?.let { save -> SaveDetailPage(
                            padding = padding, copy = copy, spanish = selectedLanguage == "Spanish", save = save,
                            gameVersion = saveDocument?.gameVersion,
                            newbucks = newbucks, onNewbucks = { newbucks = it },
                            health = health, onHealth = { health = it },
                            energy = energy, onEnergy = { energy = it },
                            keys = keys, onKeys = { keys = it },
                            clubLevel = clubLevel, onClubLevel = { clubLevel = it },
                            gameDay = gameDay, onGameDay = { gameDay = it },
                            gameTime = gameTime, onGameTime = { gameTime = it },
                            gameClockEnabled = saveDocument?.gameTimeSeconds != null,
                            slots = slotDrafts,
                            onSlotChange = { index, value ->
                                slotDrafts = slotDrafts.toMutableList().also { it[index] = value }
                            },
                            clubLevelEnabled = saveDocument?.clubLevelOffset != null,
                            saveReady = saveDocument != null,
                            saveLoading = saveLoading,
                            saveBusy = saveBusy,
                            saveMessage = saveMessage,
                            onClearSlots = {
                                slotDrafts = List(5) { InventorySlotDraft(0L, "0") }
                            },
                            onClearAll = {
                                newbucks = if (saveDocument?.newbucksOffset != null) "0" else ""
                                keys = if (saveDocument?.keysOffset != null) "0" else ""
                                health = if (saveDocument?.healthOffset != null) "100" else ""
                                energy = if (saveDocument?.energyOffset != null) "100" else ""
                                clubLevel = if (saveDocument?.clubLevelOffset != null) "0" else ""
                                slotDrafts = List(5) { InventorySlotDraft(0L, "0") }
                            },
                            onSave = ::saveSelectedSave,
                            state = pageListState,
                            modifier = Modifier.fillMaxSize(),
                        ) }
                        EDITOR -> SavesPage(
                            padding, copy, pageListState, Modifier.fillMaxSize(),
                            saves = saves, loading = savesLoading, error = savesError,
                            onRefresh = {
                                if (requireShizuku()) {
                                    savesLoading = true
                                    savesError = null
                                    saveRefresh++
                                }
                            },
                        ) { save ->
                            selectedSave = save
                            newbucks = ""; health = ""; energy = ""; keys = ""; clubLevel = ""
                            gameDay = ""; gameTime = LocalTime.MIDNIGHT
                            slotDrafts = List(5) { InventorySlotDraft(0L, "0") }
                            saveDocument = null
                            saveMessage = null
                            openedSave = true
                        }
                        BACKUPS -> BackupsPage(
                            padding, copy, pageListState, Modifier.fillMaxSize(),
                            backups = backups, loading = backupsLoading, error = backupError,
                            busy = backupBusy,
                            onRefresh = { if (requireShizuku()) saveRefresh++ },
                            onClear = ::clearBackupHistory,
                        )
                        SETTINGS -> SettingsPage(
                            padding, dark, copy, selectedLanguage, liquidGlassEnabled, onLiquidGlassChange,
                            accentColor, onAccentColorChange, onDarkChange, onLanguageChange,
                            pageListState, Modifier.fillMaxSize(),
                        )
                        SEARCH -> SearchLandingPage(padding, copy, pageListState, Modifier.fillMaxSize()) { destination ->
                            if (destination == HOME || requireShizuku()) selectedTab = destination
                        }
                        else -> HomePage(
                            padding, copy, pageListState, Modifier.fillMaxSize(),
                            shizukuAvailable = shizukuAvailable, shizukuConnected = shizukuConnected,
                            onConnect = ::requestShizuku,
                        )
                    }
                }
                }
                GlasmioPageTitle(activeHeaderKey)
            }
        }
    }
}

@Composable
private fun HomePage(
    padding: PaddingValues, copy: Copy, state: LazyListState, modifier: Modifier,
    shizukuAvailable: Boolean, shizukuConnected: Boolean, onConnect: () -> Unit,
) {
    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item { Text("SRML Game Tools", fontSize = 34.sp, fontWeight = FontWeight.Bold) }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(copy.shizuku, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Shizuku provides elevated access to the game's save directory. Connect the service to make save discovery and backup tools available.",
                    fontSize = 16.sp, color = Color(0xFF8E8E93), lineHeight = 23.sp,
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = when {
                        shizukuConnected -> "Connected"
                        shizukuAvailable -> "Permission required"
                        else -> "Shizuku service unavailable"
                    },
                    subtitle = "com.playdigious.slimerancher",
                    showTopSeparator = false,
                    leading = { SfIcon("lock.shield", null) },
                    trailing = { SfIcon(if (shizukuConnected) "checkmark.circle.fill" else "exclamationmark.circle", null) },
                )
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            GlasmioButton(
                onClick = onConnect, enabled = !shizukuConnected, modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large, emphasis = GlassEmphasis.Prominent,
            ) {
                SfIcon("link", null)
                Spacer(Modifier.width(10.dp))
                Text(if (shizukuConnected) "Shizuku connected" else copy.connect)
            }
        }
    }
}

@Composable
private fun SavesPage(
    padding: PaddingValues, copy: Copy, state: LazyListState, modifier: Modifier,
    saves: List<SaveSlot>, loading: Boolean, error: String?, onRefresh: () -> Unit,
    onOpen: (SaveSlot) -> Unit,
) {
    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(copy.saves, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(copy.savesHint, fontSize = 15.sp, color = Color(0xFF8E8E93))
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        if (loading) {
            item { Text("Loading save files…", color = Color(0xFF8E8E93)) }
        } else if (error != null) {
            item { GlasmioGroupedList { GlasmioListRow(title = "Unable to load saves", subtitle = error, showTopSeparator = false, leading = { SfIcon("exclamationmark.triangle", null) }) } }
        } else if (saves.isEmpty()) {
            item { GlasmioGroupedList { GlasmioListRow(title = copy.noSaves, subtitle = "No valid Slime Rancher save files were found in pt_saves.", showTopSeparator = false, leading = { SfIcon("tray", null) }) } }
        } else {
            items(saves, key = { it.fileName }) { save ->
                GlasmioGroupedList { GlasmioListRow(title = save.displayName, subtitle = save.fileName, detail = save.sizeText, onClick = { onOpen(save) }, showTopSeparator = false, leading = { SfIcon("gamecontroller", null) }, trailing = { SfIcon("chevron.right", null) }) }
                Spacer(Modifier.height(9.dp))
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item { GlasmioButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth(), size = GlasmioButtonSize.Large) { SfIcon("arrow.clockwise", null); Spacer(Modifier.width(8.dp)); Text(copy.refresh) } }
        item { Spacer(Modifier.height(8.dp)) }
        item { Text("Every save creates a verified backup before the original file is replaced.", fontSize = 13.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(horizontal = 4.dp)) }
    }
}

@Composable
private fun SaveDetailPage(
    padding: PaddingValues, copy: Copy, spanish: Boolean, save: SaveSlot, gameVersion: String?,
    newbucks: String, onNewbucks: (String) -> Unit,
    health: String, onHealth: (String) -> Unit,
    energy: String, onEnergy: (String) -> Unit,
    keys: String, onKeys: (String) -> Unit,
    clubLevel: String, onClubLevel: (String) -> Unit,
    gameDay: String, onGameDay: (String) -> Unit,
    gameTime: LocalTime, onGameTime: (LocalTime) -> Unit, gameClockEnabled: Boolean,
    slots: List<InventorySlotDraft>, onSlotChange: (Int, InventorySlotDraft) -> Unit,
    clubLevelEnabled: Boolean, saveReady: Boolean, saveLoading: Boolean, saveBusy: Boolean, saveMessage: String?,
    onClearSlots: () -> Unit, onClearAll: () -> Unit, onSave: () -> Unit,
    state: LazyListState, modifier: Modifier,
 ) {
    val context = LocalContext.current
    var pickerSlot by remember { mutableStateOf<Int?>(null) }
    var clubLevelFloat by remember(clubLevel) { mutableFloatStateOf(clubLevel.toFloatOrNull()?.coerceIn(0f, 28f) ?: 0f) }
    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("${save.fileName} · ${save.sizeText}", fontSize = 13.sp, color = Color(0xFF8E8E93))
                Text(if (copy === russian) "Редактирование сохранения" else if (spanish) "Edición de partida" else "Editing save", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (gameVersion != null) when { copy === russian -> "Версия игры: $gameVersion"; spanish -> "Versión del juego: $gameVersion"; else -> "Game version: $gameVersion" } else when { copy === russian -> "Версия игры: не определена"; spanish -> "Versión del juego: desconocida"; else -> "Game version: unknown" },
                    fontSize = 13.sp, color = Color(0xFF8E8E93),
                )
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        if (saveLoading) {
            item { Text(when { copy === russian -> "Читаю реальные поля сохранения…"; spanish -> "Leyendo los campos de la partida…"; else -> "Reading save fields…" }, color = Color(0xFF8E8E93)) }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatDraftCard(copy.newbucks, "dollarsign.circle", newbucks, onNewbucks, Modifier.weight(1f), if (copy === russian) "Введите значение" else if (spanish) "Introduce un valor" else "Enter a value")
                        StatDraftCard(copy.health, "heart", health, onHealth, Modifier.weight(1f), if (copy === russian) "Введите значение" else if (spanish) "Introduce un valor" else "Enter a value")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatDraftCard(copy.keys, "key", keys, onKeys, Modifier.weight(1f), if (copy === russian) "Введите значение" else if (spanish) "Introduce un valor" else "Enter a value")
                        StatDraftCard(copy.energy, "bolt", energy, onEnergy, Modifier.weight(1f), if (copy === russian) "Введите значение" else if (spanish) "Introduce un valor" else "Enter a value")
                    }
                    GameClockDraftCard(
                        dayLabel = when { copy === russian -> "День"; spanish -> "Día"; else -> "Day" },
                        timeLabel = when { copy === russian -> "Время"; spanish -> "Hora"; else -> "Time" },
                        day = gameDay,
                        onDayChange = onGameDay,
                        time = gameTime,
                        onTimeChange = onGameTime,
                        enabled = gameClockEnabled,
                    )
                    GlasmioGroupedList {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SfIcon("crown", null)
                                Spacer(Modifier.width(10.dp))
                                Text(copy.level, color = GlasmioTheme.colors.content, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.weight(1f))
                                Text(if (clubLevelEnabled) clubLevelFloat.roundToInt().toString() else "—", color = GlasmioTheme.colors.content, fontWeight = FontWeight.SemiBold)
                            }
                            GlasmioSlider(
                                value = clubLevelFloat,
                                onValueChange = { value ->
                                    clubLevelFloat = value.roundToInt().toFloat()
                                    onClubLevel(clubLevelFloat.roundToInt().toString())
                                },
                                valueRange = 0f..28f,
                                trackConfiguration = GlasmioSliderTrackConfiguration(numberOfTicks = 29, allowsTickValuesOnly = true),
                                enabled = clubLevelEnabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                if (clubLevelEnabled) "0–28" else when { copy === russian -> "Уровень клуба не найден в этом сохранении"; spanish -> "No se encontró el nivel del club en esta partida"; else -> "Club level was not found in this save" },
                                color = GlasmioTheme.colors.secondaryContent,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
        item { Text(copy.inventory, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioGroupedList {
                slots.forEachIndexed { index, slot ->
                    val itemId = slot.id
                    val itemName = if (itemId == null) {
                        when { copy === russian -> "Пусто"; spanish -> "Vacío"; else -> "Empty" }
                    } else ItemCatalog.localizedName(itemId, copy === russian)
                    val itemBitmap = remember(itemId) {
                        if (itemId == null || itemId == 0L) null
                        else GameAssets.icon(context, *ItemCatalog.iconHints(itemId).toTypedArray())?.asImageBitmap()
                    }
                    GlasmioListRow(
                        title = if (index == 4) when { copy === russian -> "Вода (л)"; spanish -> "Agua (L)"; else -> "Water (L)" } else (when { copy === russian -> "Слот "; spanish -> "Espacio "; else -> "Slot " }) + (index + 1),
                        subtitle = if (itemId == null || itemId == 0L) itemName else itemName + "  ·  ID " + itemId + "  ·  " + (if (index == 4) slot.count.ifBlank { "0" } + " L" else "×" + slot.count.ifBlank { "0" }),
                        showTopSeparator = index > 0,
                        leading = {
                            if (itemBitmap != null) Image(itemBitmap, contentDescription = itemName, modifier = Modifier.size(28.dp))
                            else SfIcon(if (index == 4) "drop" else "shippingbox", null)
                        },
                        onClick = { pickerSlot = index },
                        trailing = { SfIcon("chevron.right", null) },
                    )
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlasmioButton(
                    onClick = onClearSlots,
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Regular,
                    destructive = true,
                ) {
                    SfIcon("trash", null, tint = Color(0xFFFF453A))
                    Spacer(Modifier.width(8.dp))
                    Text(if (copy === russian) "Очистить все слоты" else if (spanish) "Vaciar todos los espacios" else "Clear all slots", color = Color(0xFFFF453A))
                }
                GlasmioButton(
                    onClick = onClearAll,
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                    destructive = true,
                ) {
                    SfIcon("trash.slash", null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(if (copy === russian) "Очистить все" else if (spanish) "Borrar todo" else "Clear all", color = Color.White)
                }
                GlasmioButton(
                    onClick = onSave,
                    enabled = saveReady && !saveBusy && !saveLoading,
                    modifier = Modifier.fillMaxWidth(),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    SfIcon(if (saveBusy) "clock" else "checkmark", null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (saveBusy) when { copy === russian -> "Сохранение…"; spanish -> "Guardando…"; else -> "Saving…" } else when { copy === russian -> "Сохранить все изменения"; spanish -> "Guardar todos los cambios"; else -> "Save all changes" })
                }
            }
        }
        saveMessage?.let { message ->
            item { Text(message, fontSize = 13.sp, color = if (message.startsWith("Ошибка") || message.startsWith("Не удалось")) Color(0xFFFF6B6B) else Color(0xFF8E8E93)) }
        }
    }
    pickerSlot?.let { index ->
        val slot = slots[index]
        InventoryItemPickerDialog(
            currentId = slot.id ?: 0L,
            currentCount = slot.count.toLongOrNull() ?: 0L,
            waterOnly = index == 4,
            russian = copy === russian,
            spanish = spanish,
            onDismiss = { pickerSlot = null },
            onSelect = { id, count ->
                onSlotChange(index, InventorySlotDraft(id, count.toString()))
                pickerSlot = null
            },
        )
    }
}

@Composable
private fun GameClockDraftCard(
    dayLabel: String,
    timeLabel: String,
    day: String,
    onDayChange: (String) -> Unit,
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    enabled: Boolean,
) {
    var dayField by remember { mutableStateOf(TextFieldValue(day)) }
    LaunchedEffect(day) {
        if (dayField.text != day) dayField = TextFieldValue(day)
    }

    GlasmioGroupedList {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon("calendar", null, size = 20.dp, tint = GlasmioTheme.colors.accent)
                Spacer(Modifier.width(10.dp))
                Text(dayLabel, color = GlasmioTheme.colors.content, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .height(34.dp)
                        .widthIn(min = 70.dp, max = 110.dp)
                        .clip(CircleShape)
                        .background(GlasmioTheme.colors.segmentedControlBackground)
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (enabled) {
                        GlasmioEditableText(
                            value = dayField,
                            onValueChange = { next ->
                                val digits = next.text.filter { it in '0'..'9' }.take(10)
                                dayField = if (digits == next.text) {
                                    next
                                } else {
                                    next.copy(
                                        text = digits,
                                        selection = TextRange(digits.length),
                                        composition = null,
                                    )
                                }
                                onDayChange(digits)
                            },
                            modifier = Modifier.widthIn(min = 24.dp, max = 76.dp),
                            textStyle = IosTypography.body.copy(color = GlasmioTheme.colors.content),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    } else {
                        Text(
                            day.ifBlank { "—" },
                            style = IosTypography.body,
                            color = GlasmioTheme.colors.secondaryContent,
                        )
                    }
                }
            }

            Box(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)
                    .background(GlasmioTheme.colors.separator),
            )

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon("clock", null, size = 20.dp, tint = GlasmioTheme.colors.accent)
                Spacer(Modifier.width(10.dp))
                Text(timeLabel, color = GlasmioTheme.colors.content, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                GlasmioDatePicker(
                    date = LocalDateTime.of(2000, 1, 1, time.hour, time.minute),
                    onDateChange = { onTimeChange(it.toLocalTime().withSecond(0).withNano(0)) },
                    mode = GlasmioDatePickerMode.Time,
                    style = GlasmioDatePickerStyle.Compact,
                    is24Hour = true,
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
private fun StatDraftCard(
    label: String,
    icon: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String,
) {
    GlasmioGroupedList(modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SfIcon(icon, null, size = 22.dp, tint = GlasmioTheme.colors.accent)
                Spacer(Modifier.width(9.dp))
                Text(label, color = GlasmioTheme.colors.content, fontWeight = FontWeight.Medium)
            }
            var fieldValue by remember { mutableStateOf(TextFieldValue(value)) }
            LaunchedEffect(value) {
                if (fieldValue.text != value) fieldValue = TextFieldValue(value)
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(GlasmioTheme.colors.elevatedBackground.copy(alpha = 0.72f))
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon("character.cursor.ibeam", null, size = 18.dp, tint = GlasmioTheme.colors.secondaryContent)
                Spacer(Modifier.width(9.dp))
                Box(Modifier.weight(1f)) {
                    if (fieldValue.text.isEmpty()) {
                        Text(placeholder, color = GlasmioTheme.colors.secondaryContent)
                    }
                    GlasmioEditableText(
                        value = fieldValue,
                        onValueChange = {
                            fieldValue = it
                            onValueChange(it.text)
                        },
                        textStyle = IosTypography.body.copy(color = GlasmioTheme.colors.content),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupsPage(
    padding: PaddingValues, copy: Copy, state: LazyListState, modifier: Modifier,
    backups: List<ShizukuFileAccess.BackupItem>, loading: Boolean, error: String?,
    busy: Boolean, onRefresh: () -> Unit, onClear: () -> Unit,
) {
    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(copy.backups, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text(copy.backupsHint, fontSize = 16.sp, color = Color(0xFF8E8E93))
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(copy.backupPath, detail = "Android/data/com.playdigious.slimerancher/files/Backup", showTopSeparator = false, leading = { SfIcon("folder", null) })
                GlasmioListRow(copy.totalBackups, detail = backups.size.toString(), leading = { SfIcon("archivebox", null) })
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        if (loading) {
            item { Text("Загружаю резервные копии…", color = Color(0xFF8E8E93)) }
        } else if (error != null) {
            item { GlasmioGroupedList { GlasmioListRow(title = "Ошибка", subtitle = error, showTopSeparator = false, leading = { SfIcon("exclamationmark.triangle", null) }) } }
        } else if (backups.isEmpty()) {
            item {
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = copy.emptyBackups,
                        subtitle = "Копии появятся здесь после сохранения изменений.",
                        showTopSeparator = false,
                        leading = { SfIcon("archivebox", null) },
                    )
                }
            }
        } else {
            items(backups, key = { it.path }) { backup ->
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = backup.originalName,
                        subtitle = backup.stamp,
                        detail = "Backup",
                        showTopSeparator = false,
                        leading = { SfIcon("archivebox", null) },
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            GlasmioButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth(), size = GlasmioButtonSize.Large) {
                SfIcon("arrow.clockwise", null); Spacer(Modifier.width(8.dp)); Text(copy.refresh)
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioButton(
                onClick = onClear, enabled = backups.isNotEmpty() && !busy,
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = if (backups.isNotEmpty() && !busy) 1f else 0.34f },
                size = GlasmioButtonSize.Large,
                emphasis = GlassEmphasis.Prominent, destructive = true,
            ) {
                val clearTint = if (GlasmioTheme.colors.isDark) Color.White else Color(0xFF1C1C1E)
                SfIcon("trash", null, tint = clearTint); Spacer(Modifier.width(8.dp))
                Text(if (busy) "Очистка…" else copy.clear, color = clearTint)
            }
        }
    }
}

@Composable
private fun SettingsPage(
    padding: PaddingValues, dark: Boolean, copy: Copy, selectedLanguage: String,
    liquidGlassEnabled: Boolean, onLiquidGlassChange: (Boolean) -> Unit,
    accentColor: Color, onAccentColorChange: (Color) -> Unit,
    onDarkChange: (Boolean) -> Unit, onLanguageChange: (String) -> Unit,
    state: LazyListState, modifier: Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var colorPickerVisible by remember { mutableStateOf(false) }
    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item { Text(copy.settings, fontSize = 34.sp, fontWeight = FontWeight.Bold) }
        item { Spacer(Modifier.height(20.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlasmioPreferenceGroupTitle(copy.language)
                    GlasmioSegmentedControl(
                        items = listOf("English" to "English", "Spanish" to "Spanish", "Russian" to "Russian"),
                        selected = selectedLanguage,
                        onSelected = onLanguageChange,
                        modifier = Modifier.fillMaxWidth(),
                        height = 50.dp,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlasmioPreferenceGroupTitle(copy.appearance)
                    GlasmioGroupedList {
                        GlasmioSwitchPreference(
                            title = { Text(copy.dark) },
                            switchContentDescription = copy.dark,
                            checked = dark,
                            onCheckedChange = onDarkChange,
                            showTopSeparator = false,
                        )
                        GlasmioSwitchPreference(
                            title = { Text(if (selectedLanguage == "Russian") "Liquid Glass" else if (selectedLanguage == "Spanish") "Cristal líquido" else "Liquid Glass") },
                            switchContentDescription = if (selectedLanguage == "Russian") "Liquid Glass" else if (selectedLanguage == "Spanish") "Cristal líquido" else "Liquid Glass",
                            checked = liquidGlassEnabled,
                            onCheckedChange = onLiquidGlassChange,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlasmioPreferenceGroupTitle(if (selectedLanguage == "Russian") "Цвет акцента" else if (selectedLanguage == "Spanish") "Color de acento" else "Accent color")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = if (selectedLanguage == "Russian") "Выбрать цвет" else if (selectedLanguage == "Spanish") "Elegir color" else "Choose color",
                            detail = "#%06X".format(accentColor.toArgb() and 0xFFFFFF),
                            showTopSeparator = false,
                            leading = { Box(Modifier.size(28.dp).clip(CircleShape).background(accentColor).border(1.dp, GlasmioTheme.colors.separator, CircleShape)) },
                            onClick = { colorPickerVisible = true },
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlasmioPreferenceGroupTitle(if (selectedLanguage == "Russian") "Приложение" else if (selectedLanguage == "Spanish") "Aplicación" else "App")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Version",
                            detail = "0.1 βeta",
                            showTopSeparator = false,
                            leading = { SfIcon("app", null) },
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlasmioPreferenceGroupTitle(copy.interfaceLabel)
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Glasmio",
                            subtitle = "GitHub · NEORUAA/Glasmio",
                            detail = "0.1.7",
                            showTopSeparator = false,
                            leading = { SfIcon("link", null) },
                            onClick = { uriHandler.openUri("https://github.com/NEORUAA/Glasmio") },
                        )
                        GlasmioListRow("Typography", detail = "SF Pro Display")
                        GlasmioListRow("Symbols", detail = "SF Symbols")
                    }
                }
            }
        }
        item {
        GlasmioColorPicker(
            visible = colorPickerVisible,
            selectedColor = accentColor,
            onColorSelected = onAccentColorChange,
            onDismiss = { colorPickerVisible = false },
            title = if (selectedLanguage == "Russian") "Цвет акцента" else if (selectedLanguage == "Spanish") "Color de acento" else "Accent Color",
            labels = when (selectedLanguage) {
                "Russian" -> GlasmioColorPickerLabels(grid = "Сетка", spectrum = "Спектр", sliders = "Ползунки", opacity = "Непрозрачность")
                "Spanish" -> GlasmioColorPickerLabels(grid = "Cuadrícula", spectrum = "Espectro", sliders = "Controles", opacity = "Opacidad")
                else -> GlasmioColorPickerLabels()
            },
        )
        }
    }
}

@Composable
private fun SearchLandingPage(
    padding: PaddingValues, copy: Copy, state: LazyListState, modifier: Modifier,
    onNavigate: (String) -> Unit,
) {
    GlasmioListPage(contentPadding = padding, state = state, modifier = modifier) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(copy.home, subtitle = copy.shizuku, systemName = "house", showTopSeparator = false, onClick = { onNavigate(HOME) })
                GlasmioListRow(copy.editor, subtitle = copy.savesHint, systemName = "square.stack", onClick = { onNavigate(EDITOR) })
                GlasmioListRow(copy.backups, subtitle = copy.backupsHint, systemName = "arrow.down.doc", onClick = { onNavigate(BACKUPS) })
                GlasmioListRow(copy.settings, subtitle = copy.language, systemName = "gearshape", onClick = { onNavigate(SETTINGS) })
            }
        }
    }
}

@Composable
private fun SearchResultsPage(
    padding: PaddingValues, copy: Copy, query: String, onNavigate: (String) -> Unit,
) {
    val entries = remember(query, copy) {
        listOf(
            Triple(copy.home, copy.shizuku, HOME),
            Triple(copy.editor, copy.savesHint, EDITOR),
            Triple(copy.backups, copy.backupsHint, BACKUPS),
            Triple(copy.settings, copy.language, SETTINGS),
        ).filter { query.isBlank() || (it.first + it.second).contains(query, ignoreCase = true) }
    }
    val basePadding = glasmioHorizontalContentPadding(padding)
    LazyColumn(
        flingBehavior = rememberGlasmioFlingBehavior(),
        modifier = Modifier.fillMaxSize()
            .glasmioHorizontalEdgeToEdge()
            .consumeWindowInsets(padding),
        contentPadding = PaddingValues(
            start = basePadding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
            top = basePadding.calculateTopPadding() + 72.dp,
            end = basePadding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
            bottom = basePadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (entries.isEmpty()) {
            item {
                GlasmioContentUnavailableView(
                    GlasmioContentUnavailableConfiguration.search(copy.searchEmpty, copy.searchHint),
                    Modifier.padding(vertical = 32.dp),
                )
            }
        } else {
            item {
                GlasmioGroupedList {
                    entries.forEachIndexed { index, entry ->
                        GlasmioListRow(
                            title = entry.first,
                            subtitle = entry.second,
                            showTopSeparator = index == 0,
                            onClick = { onNavigate(entry.third) },
                            leading = { SfIcon("magnifyingglass", null) },
                            trailing = { SfIcon("chevron.right", null) },
                        )
                    }
                }
            }
        }
    }
}

private fun pagePadding(padding: PaddingValues, bottomContentPadding: androidx.compose.ui.unit.Dp) = PaddingValues(
    start = 22.dp, top = padding.calculateTopPadding() + 14.dp,
    end = 22.dp, bottom = bottomContentPadding + 28.dp,
)
