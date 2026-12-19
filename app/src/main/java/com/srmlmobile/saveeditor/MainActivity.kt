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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioListPage
import io.github.neoruaa.glasmio.scaffold.GlasmioScaffold
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.GlasmioTabItem

private val SfProDisplay = FontFamily(
    Font(R.font.sfpro_regular, FontWeight.Normal),
    Font(R.font.sfpro_medium, FontWeight.Medium),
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val prefs = getSharedPreferences("srml_settings", MODE_PRIVATE)
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark_appearance", true)) }
            val background = if (dark) BackgroundDark else BackgroundLight
            val surface = if (dark) SurfaceDark else SurfaceLight
            val colors = defaultGlassColors(dark, Color(0xFF0A84FF)).copy(
                groupedBackground = background,
                elevatedBackground = surface,
                container = surface,
                prominentContainer = Color(0xFF0A84FF),
                separator = if (dark) Color(0xFF38383A) else Color(0xFFE5E5EA),
            )
            GlasmioTheme(
                isDark = dark,
                colors = colors,
                typography = glasmioTypography(SfProDisplay),
            ) {
                MainShell(
                    dark = dark,
                    onDarkChange = {
                        dark = it
                        prefs.edit().putBoolean("dark_appearance", it).apply()
                    },
                )
            }
        }
    }
}

@Composable
private fun MainShell(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    var selectedTab by remember { mutableStateOf(HOME) }
    val tabs = remember {
        listOf(
            GlasmioTabItem(HOME, "Home", SfSymbol.House),
            GlasmioTabItem(EDITOR, "Editor", SfSymbol.SquareStack),
            GlasmioTabItem(BACKUPS, "Backups", SfSymbol.Download),
            GlasmioTabItem(SETTINGS, "Settings", SfSymbol.Gearshape),
        )
    }
    val pageTitle = when (selectedTab) {
        EDITOR -> "Save Editor"
        BACKUPS -> "Backups"
        SETTINGS -> "Settings"
        else -> "SRML Game Tools"
    }
    GlasmioScaffold(
        modifier = Modifier.fillMaxSize(),
        edgeBlur = true,
        containerColor = if (dark) BackgroundDark else BackgroundLight,
        topBar = {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    pageTitle,
                    modifier = Modifier.weight(1f),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dark) Color.White else Color.Black,
                )
                GlasmioIconButton(onClick = { onDarkChange(!dark) }) {
                    SfIcon(if (dark) "sun.max" else "moon", "Переключить тему")
                }
            }
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlasmioNavigationBar(
                    items = tabs,
                    selectedKey = selectedTab,
                    onSelected = { selectedTab = it },
                    onReselect = { selectedTab = it },
                    onExpand = {},
                    compactProgress = remember { mutableFloatStateOf(0f) },
                    compactSize = 44.dp,
                    style = GlasmioNavigationBarStyle.Portrait,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { scaffoldPadding ->
        when (selectedTab) {
            EDITOR -> EditorPage(scaffoldPadding)
            BACKUPS -> BackupsPage(scaffoldPadding)
            SETTINGS -> SettingsPage(dark, onDarkChange, scaffoldPadding)
            else -> HomePage(scaffoldPadding, onNavigate = { selectedTab = it })
        }
    }
}

@Composable
private fun HomePage(padding: PaddingValues, onNavigate: (String) -> Unit) {
    GlasmioListPage(contentPadding = pagePadding(padding)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Slime Rancher Mobile", fontSize = 16.sp, color = Color(0xFF8E8E93))
                Text("Save tools", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text("Управление мирами и резервными копиями.", fontSize = 16.sp, color = Color(0xFF8E8E93))
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Редактор сохранений",
                    subtitle = "Параметры игрока, клуб 7Zee и инвентарь",
                    onClick = { onNavigate(EDITOR) },
                    showTopSeparator = false,
                    leading = { SfIcon("square.and.pencil", null) },
                    trailing = { SfIcon("chevron.right", null) },
                )
                GlasmioListRow(
                    title = "Резервные копии",
                    subtitle = "Просмотр и восстановление копий миров",
                    onClick = { onNavigate(BACKUPS) },
                    leading = { SfIcon("archivebox", null) },
                    trailing = { SfIcon("chevron.right", null) },
                )
            }
        }
        item {
            GlasmioButton(
                onClick = { onNavigate(EDITOR) },
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
                emphasis = GlassEmphasis.Prominent,
            ) {
                SfIcon("square.and.pencil", null)
                Spacer(Modifier.width(8.dp))
                Text("Открыть редактор")
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Shizuku",
                    subtitle = "Подключение для доступа к папке сохранений",
                    showTopSeparator = false,
                    leading = { SfIcon("lock.shield", null) },
                    trailing = { Text("Не подключён", color = Color(0xFF8E8E93), fontSize = 13.sp) },
                )
            }
        }
    }
}

@Composable
private fun EditorPage(padding: PaddingValues) {
    GlasmioListPage(contentPadding = pagePadding(padding)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Управление миром", fontSize = 15.sp, color = Color(0xFF8E8E93))
                Text("Редактор сохранения", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Выбери мир, чтобы просмотреть доступные параметры.", fontSize = 15.sp, color = Color(0xFF8E8E93))
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Выбрать сохранение",
                    subtitle = "Список миров из pt_saves",
                    onClick = {},
                    enabled = false,
                    showTopSeparator = false,
                    leading = { SfIcon("folder", null) },
                    trailing = { SfIcon("chevron.right", null) },
                )
                GlasmioListRow(
                    title = "Создать резервную копию перед изменением",
                    subtitle = "Исходный файл останется в папке игры",
                    onClick = {},
                    leading = { SfIcon("lock.shield", null) },
                    trailing = { GlasmioSwitch(checked = true, onCheckedChange = {}, enabled = false) },
                )
            }
        }
        item {
            Text("ПАРАМЕТРЫ ИГРОКА", fontSize = 13.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(start = 4.dp))
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow("Newbucks", detail = "—", showTopSeparator = false, leading = { SfIcon("dollarsign.circle", null) })
                GlasmioListRow("Здоровье", detail = "—", leading = { SfIcon("heart", null) })
                GlasmioListRow("Энергия", detail = "—", leading = { SfIcon("bolt", null) })
                GlasmioListRow("Ключи", detail = "—", leading = { SfIcon("key", null) })
            }
        }
        item {
            Text("КЛУБ 7ZEE", fontSize = 13.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(start = 4.dp))
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow("Уровень клуба", detail = "— / 28", showTopSeparator = false, leading = { SfIcon("crown", null) })
            }
        }
        item {
            Text("ИНВЕНТАРЬ", fontSize = 13.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(start = 4.dp))
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow("Слот 1", detail = "Пусто", showTopSeparator = false, leading = { SfIcon("shippingbox", null) }, trailing = { SfIcon("plus.circle", null) })
                GlasmioListRow("Слот 2", detail = "Пусто", leading = { SfIcon("shippingbox", null) }, trailing = { SfIcon("plus.circle", null) })
                GlasmioListRow("Слот 3", detail = "Пусто", leading = { SfIcon("shippingbox", null) }, trailing = { SfIcon("plus.circle", null) })
                GlasmioListRow("Слот 4", detail = "Пусто", leading = { SfIcon("shippingbox", null) }, trailing = { SfIcon("plus.circle", null) })
                GlasmioListRow("Вода", detail = "—", leading = { SfIcon("drop", null) }, trailing = { SfIcon("plus.circle", null) })
            }
        }
        item {
            GlasmioButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
                emphasis = GlassEmphasis.Prominent,
            ) {
                SfIcon("checkmark", null)
                Spacer(Modifier.width(8.dp))
                Text("Сохранить изменения")
            }
        }
        item {
            Text("Пока это макет интерфейса. Чтение и запись сохранений будут подключены отдельно.", fontSize = 13.sp, color = Color(0xFF8E8E93))
        }
    }
}

@Composable
private fun BackupsPage(padding: PaddingValues) {
    GlasmioListPage(contentPadding = pagePadding(padding)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Защита данных", fontSize = 15.sp, color = Color(0xFF8E8E93))
                Text("Резервные копии", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Копии сохранений Slime Rancher Mobile.", fontSize = 15.sp, color = Color(0xFF8E8E93))
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow("Расположение", detail = "Android/data/com.playdigious.slimerancher/files/Backup", showTopSeparator = false, leading = { SfIcon("folder", null) })
                GlasmioListRow("Всего копий", detail = "—", leading = { SfIcon("archivebox", null) })
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Резервная копия pt_saves",
                    subtitle = "Полная копия папки со всеми мирами",
                    showTopSeparator = false,
                    leading = { SfIcon("externaldrive", null) },
                    trailing = { SfIcon("chevron.right", null) },
                    onClick = {},
                )
            }
        }
        item {
            Text("СПИСОК КОПИЙ", fontSize = 13.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(start = 4.dp))
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Резервные копии не загружены",
                    subtitle = "Подключение Shizuku и просмотр файлов будут подключены на следующем этапе.",
                    showTopSeparator = false,
                    leading = { SfIcon("archivebox", null) },
                )
            }
        }
        item {
            GlasmioButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
            ) {
                SfIcon("arrow.clockwise", null)
                Spacer(Modifier.width(8.dp))
                Text("Обновить список")
            }
        }
        item {
            GlasmioButton(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                size = GlasmioButtonSize.Large,
            ) {
                SfIcon("trash", null)
                Spacer(Modifier.width(8.dp))
                Text("Очистить папку Backup")
            }
        }
    }
}

@Composable
private fun SettingsPage(dark: Boolean, onDarkChange: (Boolean) -> Unit, padding: PaddingValues) {
    GlasmioListPage(contentPadding = pagePadding(padding)) {
        item {
            Text("Appearance", fontSize = 14.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(start = 4.dp))
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Dark Appearance",
                    showTopSeparator = false,
                    trailing = { GlasmioSwitch(dark, onDarkChange) },
                )
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow("Интерфейс", detail = "Glasmio 0.1.7", showTopSeparator = false)
                GlasmioListRow("Шрифт", detail = "SF Pro Display")
                GlasmioListRow("Иконки", detail = "SF Symbols")
                GlasmioListRow("Редактор", detail = "В разработке")
                GlasmioListRow("Резервные копии", detail = "В разработке")
            }
        }
    }
}

private fun pagePadding(padding: PaddingValues) = PaddingValues(
    start = 20.dp,
    top = padding.calculateTopPadding() + 16.dp,
    end = 20.dp,
    bottom = padding.calculateBottomPadding() + 20.dp,
)
