package com.srmlmobile.saveeditor

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

private val AppBackgroundDark = Color(0xFF000000)
private val AppSurfaceDark = Color(0xFF1C1C1E)
private val AppBackgroundLight = Color(0xFFF2F1F6)
private val AppSurfaceLight = Color(0xFFFFFFFF)
private const val TAB_HOME = "home"
private const val TAB_SETTINGS = "settings"
private const val TAB_ABOUT = "about"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val prefs = getSharedPreferences("srml_settings", MODE_PRIVATE)
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark_appearance", true)) }
            val bg = if (dark) AppBackgroundDark else AppBackgroundLight
            val surface = if (dark) AppSurfaceDark else AppSurfaceLight
            val colors = defaultGlassColors(dark, Color(0xFF0A84FF)).copy(
                groupedBackground = bg,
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
                    onOpenEditor = { startActivity(Intent(this, SaveEditorActivity::class.java)) },
                    onOpenConverter = { startActivity(Intent(this, SaveConverterActivity::class.java)) },
                    onOpenAnalyzer = { startActivity(Intent(this, SaveAnalyzerActivity::class.java)) },
                    onOpenLegacyTools = { startActivity(Intent(this, LegacyMainActivity::class.java)) },
                )
            }
        }
    }
}

@Composable
private fun MainShell(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenLegacyTools: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(TAB_HOME) }
    var compactProgress by remember { mutableFloatStateOf(0f) }
    val tabs = remember {
        listOf(
            GlasmioTabItem(TAB_HOME, "Home", SfSymbol.House),
            GlasmioTabItem(TAB_SETTINGS, "Settings", SfSymbol.Gearshape),
            GlasmioTabItem(TAB_ABOUT, "About", SfSymbol.InfoCircle),
        )
    }
    GlasmioScaffold(
        modifier = Modifier.fillMaxSize(),
        edgeBlur = true,
        containerColor = if (dark) AppBackgroundDark else AppBackgroundLight,
        topBar = {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when (selectedTab) {
                            TAB_SETTINGS -> "Settings"
                            TAB_ABOUT -> "About"
                            else -> "SRML Game Tools"
                        },
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dark) Color.White else Color.Black,
                    )
                }
                GlasmioIconButton(onClick = { onDarkChange(!dark) }) {
                    SfIcon(if (dark) "sun.max" else "moon", null)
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
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                GlasmioIconButton(onClick = { selectedTab = TAB_HOME }) {
                    SfIcon("magnifyingglass", "Search")
                }
            }
        },
    ) { scaffoldPadding ->
        when (selectedTab) {
            TAB_SETTINGS -> SettingsPage(
                dark = dark,
                onDarkChange = onDarkChange,
                padding = scaffoldPadding,
            )
            TAB_ABOUT -> AboutPage(padding = scaffoldPadding)
            else -> HomePage(
                padding = scaffoldPadding,
                onOpenEditor = onOpenEditor,
                onOpenConverter = onOpenConverter,
                onOpenAnalyzer = onOpenAnalyzer,
                onOpenLegacyTools = onOpenLegacyTools,
            )
        }
    }
}

@Composable
private fun HomePage(
    padding: PaddingValues,
    onOpenEditor: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenLegacyTools: () -> Unit,
) {
    GlasmioListPage(contentPadding = PaddingValues(
        start = 20.dp,
        top = padding.calculateTopPadding() + 16.dp,
        end = 20.dp,
        bottom = padding.calculateBottomPadding() + 20.dp,
    )) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Slime Rancher Mobile", fontSize = 16.sp, color = Color(0xFF8E8E93))
                Text("Save tools", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text("Редактирование, анализ и перенос сохранений.", fontSize = 16.sp, color = Color(0xFF8E8E93))
            }
        }
        item {
            GlasmioGroupedList {
                GlasmioListRow(
                    title = "Редактор сохранений",
                    subtitle = "Newbucks, ключи, параметры и инвентарь",
                    onClick = onOpenEditor,
                    showTopSeparator = false,
                    trailing = { SfIcon("chevron.right", null) },
                )
                GlasmioListRow(
                    title = "PC → Mobile",
                    subtitle = "Перенос сохранения с ПК на Android",
                    onClick = onOpenConverter,
                    trailing = { SfIcon("chevron.right", null) },
                )
                GlasmioListRow(
                    title = "Анализатор",
                    subtitle = "Просмотр структуры сохранения без изменений",
                    onClick = onOpenAnalyzer,
                    trailing = { SfIcon("chevron.right", null) },
                )
                GlasmioListRow(
                    title = "Резервные копии и инструменты",
                    subtitle = "Shizuku, обнаружение сохранений и восстановление",
                    onClick = onOpenLegacyTools,
                    trailing = { SfIcon("chevron.right", null) },
                )
            }
        }
        item {
            GlasmioButton(
                onClick = onOpenEditor,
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
                    title = "Доступ к файлам игры",
                    subtitle = "Для операций с папкой игры требуется Shizuku.",
                    showTopSeparator = false,
                    leading = { SfIcon("lock.shield", null) },
                )
            }
        }
    }
}

@Composable
private fun SettingsPage(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    padding: PaddingValues,
) {
    GlasmioListPage(contentPadding = PaddingValues(
        start = 20.dp,
        top = padding.calculateTopPadding() + 16.dp,
        end = 20.dp,
        bottom = padding.calculateBottomPadding() + 20.dp,
    )) {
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
                GlasmioListRow("Интерфейс Glasmio", detail = "0.1.7", showTopSeparator = false)
                GlasmioListRow("Шрифт", detail = "SF Pro Display")
                GlasmioListRow("Иконки", detail = "SF Symbols")
            }
        }
    }
}

@Composable
private fun AboutPage(padding: PaddingValues) {
    GlasmioListPage(contentPadding = PaddingValues(
        start = 20.dp,
        top = padding.calculateTopPadding() + 16.dp,
        end = 20.dp,
        bottom = padding.calculateBottomPadding() + 20.dp,
    )) {
        item {
            GlasmioGroupedList {
                GlasmioListRow("SRML Game Tools", detail = "0.3 · Glasmio", showTopSeparator = false)
                GlasmioListRow("UI framework", detail = "Glasmio 0.1.7")
                GlasmioListRow("Typography", detail = "SF Pro Display")
                GlasmioListRow("Symbols", detail = "SF Symbols")
            }
        }
        item {
            GlasmioButton(onClick = { }, modifier = Modifier.fillMaxWidth(), size = GlasmioButtonSize.Large) {
                SfIcon("info.circle", null)
                Spacer(Modifier.width(8.dp))
                Text("SRML Game Tools")
            }
        }
    }
}
