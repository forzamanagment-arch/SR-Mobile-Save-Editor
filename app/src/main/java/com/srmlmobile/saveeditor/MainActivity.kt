package com.srmlmobile.saveeditor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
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
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.ui.GlasmioTopBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioSwitch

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
private const val SEARCH = "search"
private const val SEARCH_KEY = SEARCH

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
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark_appearance", true)) }
            val language = prefs.getString("language", "English") ?: "English"
            var selectedLanguage by remember { mutableStateOf(language) }
            val copy = when (selectedLanguage) { "Spanish" -> spanish; "Russian" -> russian; else -> english }
            val background = if (dark) BackgroundDark else BackgroundLight
            val surface = if (dark) SurfaceDark else SurfaceLight
            val colors = defaultGlassColors(dark, Color(0xFF0A84FF)).copy(
                groupedBackground = background, elevatedBackground = surface, container = surface,
                prominentContainer = Color(0xFF0A84FF),
                separator = if (dark) Color(0xFF38383A) else Color(0xFFE5E5EA),
            )
            GlasmioTheme(isDark = dark, colors = colors, typography = glasmioTypography(SfProDisplay)) {
                MainShell(
                    dark = dark, copy = copy, selectedLanguage = selectedLanguage,
                    onDarkChange = { dark = it; prefs.edit().putBoolean("dark_appearance", it).apply() },
                    onLanguageChange = { selectedLanguage = it; prefs.edit().putString("language", it).apply() },
                )
            }
        }
    }
}

@Composable
private fun MainShell(
    dark: Boolean, copy: Copy, selectedLanguage: String,
    onDarkChange: (Boolean) -> Unit, onLanguageChange: (String) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(HOME) }
    var openedSave by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var newbucks by remember { mutableStateOf("12500") }
    var health by remember { mutableStateOf("100") }
    var energy by remember { mutableStateOf("100") }
    var keys by remember { mutableStateOf("4") }
    var clubLevel by remember { mutableStateOf("12") }
    var slot1 by remember { mutableStateOf("Pink Slime Plort") }
    var slot2 by remember { mutableStateOf("Rock Slime Plort") }
    var slot3 by remember { mutableStateOf("Pogo Fruit") }
    var slot4 by remember { mutableStateOf("") }
    var water by remember { mutableStateOf("5") }

    val navigationBackdrop = rememberLayerBackdrop()
    val compactProgress = remember { mutableFloatStateOf(0f) }
    val scrollHintProgress = remember { mutableFloatStateOf(0f) }
    val tabs = remember(copy, selectedTab) {
        listOf(
            GlasmioTabItem(HOME, copy.home, if (selectedTab == HOME) SfSymbol.HouseFilled else SfSymbol.House),
            GlasmioTabItem(EDITOR, copy.editor, SfSymbol.SquareStack),
            GlasmioTabItem(BACKUPS, copy.backups, SfSymbol.Archivebox),
            GlasmioTabItem(SETTINGS, copy.settings, SfSymbol.Gearshape),
        )
    }
    val title = when (selectedTab) {
        EDITOR -> if (openedSave) "Demo Ranch · Slot 1" else copy.editor
        BACKUPS -> copy.backups
        SETTINGS -> copy.settings
        SEARCH -> copy.search
        else -> "SRML Game Tools"
    }

    GlasmioScaffold(
        modifier = Modifier.fillMaxSize(),
        edgeBlur = true,
        containerColor = if (dark) BackgroundDark else BackgroundLight,
        topBar = {
            GlasmioTopBar(
                title = title,
                style = GlasmioTopBarStyle.LargeTitle,
                navigation = if (selectedTab == EDITOR && openedSave) ({
                    GlasmioIconButton(onClick = { openedSave = false }) {
                        SfIcon("chevron.left", "Back")
                    }
                }) else null,
                actions = {
                    GlasmioIconButton(onClick = { onDarkChange(!dark) }) {
                        SfIcon(if (dark) "sun.max" else "moon", "Toggle appearance")
                    }
                },
            )
        },
        bottomBar = {
            if (selectedTab != SEARCH) {
                GlasmioBackdropProvider(navigationBackdrop) {
                    GlasmioNavigationBarWithTrailingItem(
                        items = tabs,
                        trailingItem = GlasmioTabItem(SEARCH_KEY, copy.search, SfSymbol.Search),
                        selectedKey = selectedTab,
                        onSelected = { selectedTab = it; openedSave = false },
                        onReselect = { selectedTab = it; openedSave = false },
                        onExpand = {},
                        compactProgress = compactProgress,
                        style = glasmioNavigationBarStyle(),
                        detachTrailingItem = true,
                        backdrop = navigationBackdrop,
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = GlasmioAdaptiveNavigationDefaults.PortraitLayoutSideMargin)
                            .glasmioNavigationScrollHint(scrollHintProgress)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    )
                }
            }
        },
    ) { scaffoldPadding ->
        when (selectedTab) {
            EDITOR -> if (openedSave) {
                SaveDetailPage(
                    padding = pagePadding(scaffoldPadding), copy = copy,
                    newbucks = newbucks, onNewbucks = { newbucks = it },
                    health = health, onHealth = { health = it },
                    energy = energy, onEnergy = { energy = it },
                    keys = keys, onKeys = { keys = it },
                    clubLevel = clubLevel, onClubLevel = { clubLevel = it },
                    slots = listOf(slot1, slot2, slot3, slot4, water),
                    onSlotChange = { index, value ->
                        when(index) { 0 -> slot1=value; 1 -> slot2=value; 2 -> slot3=value; 3 -> slot4=value; 4 -> water=value }
                    },
            ) } else SavesPage(pagePadding(scaffoldPadding), copy) { openedSave = true }
            BACKUPS -> BackupsPage(pagePadding(scaffoldPadding), copy)
            SETTINGS -> SettingsPage(pagePadding(scaffoldPadding), dark, copy, selectedLanguage, onDarkChange, onLanguageChange)
            SEARCH -> SearchPage(pagePadding(scaffoldPadding), copy, searchQuery, { searchQuery = it }) { selectedTab = it }
            else -> HomePage(pagePadding(scaffoldPadding), copy)
        }
    }
}

@Composable
private fun HomePage(padding: PaddingValues, copy: Copy) {
    GlasmioListPage(contentPadding = padding) {
        item { Spacer(Modifier.height(8.dp)) }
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
                    title = copy.notConnected,
                    subtitle = "com.playdigious.slimerancher",
                    showTopSeparator = false,
                    leading = { SfIcon("lock.shield", null) },
                    trailing = { SfIcon("exclamationmark.circle", null) },
                )
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            GlasmioButton(
                onClick = {}, modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large, emphasis = GlassEmphasis.Prominent,
            ) {
                SfIcon("link", null)
                Spacer(Modifier.width(10.dp))
                Text(copy.connect)
            }
        }
    }
}

@Composable
private fun SavesPage(padding: PaddingValues, copy: Copy, onOpen: () -> Unit) {
    GlasmioListPage(contentPadding = padding) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(copy.saves, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(copy.savesHint, fontSize = 16.sp, color = Color(0xFF8E8E93))
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Demo Ranch · Slot 1",
                    subtitle = copy.testSave,
                    detail = "Demo",
                    onClick = onOpen,
                    showTopSeparator = false,
                    leading = { SfIcon("gamecontroller", null) },
                    trailing = { SfIcon("chevron.right", null) },
                )
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Text(copy.testHint, fontSize = 13.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
private fun SaveDetailPage(
    padding: PaddingValues, copy: Copy,
    newbucks: String, onNewbucks: (String) -> Unit,
    health: String, onHealth: (String) -> Unit,
    energy: String, onEnergy: (String) -> Unit,
    keys: String, onKeys: (String) -> Unit,
    clubLevel: String, onClubLevel: (String) -> Unit,
    slots: List<String>, onSlotChange: (Int, String) -> Unit,
) {
    GlasmioListPage(contentPadding = padding) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(copy.testSave, fontSize = 14.sp, color = Color(0xFF8E8E93))
                Text(copy.player, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(title = copy.newbucks, showTopSeparator = false, systemName = "dollarsign.circle", adjustment = {
                    GlasmioTextField(value = newbucks, onValueChange = onNewbucks, placeholder = "0")
                })
                GlasmioListRow(title = copy.health, systemName = "heart", adjustment = {
                    GlasmioTextField(value = health, onValueChange = onHealth, placeholder = "100")
                })
                GlasmioListRow(title = copy.energy, systemName = "bolt", adjustment = {
                    GlasmioTextField(value = energy, onValueChange = onEnergy, placeholder = "100")
                })
                GlasmioListRow(title = copy.keys, systemName = "key", adjustment = {
                    GlasmioTextField(value = keys, onValueChange = onKeys, placeholder = "0")
                })
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
        item { Text(copy.club, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(title = copy.level, showTopSeparator = false, systemName = "crown", adjustment = {
                    GlasmioTextField(value = clubLevel, onValueChange = onClubLevel, placeholder = "0–28")
                })
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
        item { Text(copy.inventory, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioGroupedList {
                slots.forEachIndexed { index, value ->
                    GlasmioListRow(
                        title = when(index) { 0 -> "Slot 1"; 1 -> "Slot 2"; 2 -> "Slot 3"; 3 -> "Slot 4"; else -> "Water (L)" },
                        showTopSeparator = index == 0,
                        systemName = if (index == 4) "drop" else "shippingbox",
                        adjustment = { GlasmioTextField(value = value, onValueChange = { onSlotChange(index, it) }, placeholder = if(index == 4) "0" else "Empty") },
                    )
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
        item {
            GlasmioButton(
                onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large, emphasis = GlassEmphasis.Prominent,
            ) {
                SfIcon("checkmark", null)
                Spacer(Modifier.width(8.dp))
                Text(copy.saveChanges)
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item { Text(copy.testHint, fontSize = 13.sp, color = Color(0xFF8E8E93)) }
    }
}

@Composable
private fun BackupsPage(padding: PaddingValues, copy: Copy) {
    GlasmioListPage(contentPadding = padding) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(copy.backups, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(copy.backupsHint, fontSize = 16.sp, color = Color(0xFF8E8E93))
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(copy.backupPath, detail = "Android/data/com.playdigious.slimerancher/files/Backup", showTopSeparator = false, leading = { SfIcon("folder", null) })
                GlasmioListRow(copy.totalBackups, detail = "0", leading = { SfIcon("archivebox", null) })
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = copy.emptyBackups,
                    subtitle = "Connect Shizuku to load backup files.",
                    showTopSeparator = false,
                    leading = { SfIcon("archivebox", null) },
                )
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            GlasmioButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(), size = GlasmioButtonSize.Large) {
                SfIcon("arrow.clockwise", null); Spacer(Modifier.width(8.dp)); Text(copy.refresh)
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(), size = GlasmioButtonSize.Large) {
                SfIcon("trash", null); Spacer(Modifier.width(8.dp)); Text(copy.clear)
            }
        }
    }
}

@Composable
private fun SettingsPage(
    padding: PaddingValues, dark: Boolean, copy: Copy, selectedLanguage: String,
    onDarkChange: (Boolean) -> Unit, onLanguageChange: (String) -> Unit,
) {
    GlasmioListPage(contentPadding = padding) {
        item { Spacer(Modifier.height(8.dp)) }
        item { Text(copy.appearance, fontSize = 20.sp, fontWeight = FontWeight.SemiBold) }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow(title = copy.dark, showTopSeparator = false, trailing = { GlasmioSwitch(dark, onDarkChange) })
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
        item { Text(copy.language, fontSize = 20.sp, fontWeight = FontWeight.SemiBold) }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            GlasmioSegmentedControl(
                items = listOf("English" to "English", "Spanish" to "Spanish", "Russian" to "Russian"),
                selected = selectedLanguage,
                onSelected = onLanguageChange,
                modifier = Modifier.fillMaxWidth(),
                height = 50.dp,
            )
        }
        item { Spacer(Modifier.height(22.dp)) }
        item {
            GlasmioGroupedList {
                GlasmioListRow("Interface", detail = "Glasmio 0.1.7", showTopSeparator = false)
                GlasmioListRow("Font", detail = "SF Pro Display")
                GlasmioListRow("Icons", detail = "SF Symbols")
            }
        }
    }
}

@Composable
private fun SearchPage(
    padding: PaddingValues, copy: Copy, query: TextFieldValue,
    onQuery: (TextFieldValue) -> Unit, onNavigate: (String) -> Unit,
) {
    val entries = listOf(
        Triple(copy.home, "Shizuku connection", HOME),
        Triple(copy.editor, copy.savesHint, EDITOR),
        Triple(copy.backups, copy.backupsHint, BACKUPS),
        Triple(copy.settings, copy.language, SETTINGS),
    ).filter { query.text.isBlank() || (it.first + it.second).contains(query.text, ignoreCase = true) }

    GlasmioFloatingSearch(
        active = true,
        query = query,
        onQueryChange = onQuery,
        onSearch = { onQuery(TextFieldValue(it)) },
        onDismiss = { onNavigate(HOME) },
        placeholder = copy.searchHint,
        cancelLabel = "Cancel",
        modifier = Modifier.fillMaxSize(),
        autoFocus = true,
        handleBack = true,
        results = { resultPadding ->
            GlasmioListPage(contentPadding = resultPadding) {
                if (entries.isEmpty()) {
                    item {
                        Text(
                            copy.searchEmpty,
                            color = Color(0xFF8E8E93),
                            modifier = Modifier.padding(12.dp),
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
        },
        content = {
            GlasmioListPage(contentPadding = padding) {
                item { Spacer(Modifier.height(8.dp)) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(copy.search, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(copy.searchHint, fontSize = 16.sp, color = Color(0xFF8E8E93))
                    }
                }
                item { Spacer(Modifier.height(18.dp)) }
                item {
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = copy.editor,
                            subtitle = copy.savesHint,
                            showTopSeparator = false,
                            onClick = { onNavigate(EDITOR) },
                            leading = { SfIcon("square.stack", null) },
                            trailing = { SfIcon("chevron.right", null) },
                        )
                        GlasmioListRow(
                            title = copy.backups,
                            subtitle = copy.backupsHint,
                            onClick = { onNavigate(BACKUPS) },
                            leading = { SfIcon("archivebox", null) },
                            trailing = { SfIcon("chevron.right", null) },
                        )
                    }
                }
            }
        },
    )
}

private fun pagePadding(padding: PaddingValues) = PaddingValues(
    start = 22.dp, top = padding.calculateTopPadding() + 14.dp,
    end = 22.dp, bottom = padding.calculateBottomPadding() + 28.dp,
)
