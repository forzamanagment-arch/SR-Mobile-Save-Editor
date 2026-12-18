package com.srmlmobile.saveeditor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioStepper
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.GlasmioTextField

class GlasmioShowcaseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.decorView.systemUiVisibility = 0
        setContent { GlasmioTheme { GlasmioShowcaseScreen() } }
    }
}

@Composable
private fun GlasmioShowcaseScreen() {
    val background = Brush.linearGradient(
        listOf(Color(0xFF080B12), Color(0xFF17263D), Color(0xFF100D1C), Color(0xFF080B12))
    )
    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            Box(Modifier.fillMaxSize().background(background)) {
                Box(
                    Modifier.padding(start = 190.dp, top = 70.dp).size(230.dp)
                        .alpha(0.7f).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF5B91D0), Color.Transparent)))
                )
                Box(
                    Modifier.padding(start = 8.dp, top = 390.dp).size(240.dp)
                        .alpha(0.55f).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF9865A9), Color.Transparent)))
                )
            }
        },
        overlayContent = { backdrop ->
            var switchOn by remember { mutableStateOf(true) }
            var sliderValue by remember { mutableFloatStateOf(0.62f) }
            var stepperValue by remember { mutableIntStateOf(3) }
            var fieldValue by remember { mutableStateOf("SRML Game Tools") }
            var query by remember { mutableStateOf(TextFieldValue()) }
            var searching by remember { mutableStateOf(false) }
            var selectedMode by remember { mutableIntStateOf(1) }
            var menuExpanded by remember { mutableStateOf(false) }
            var favorite by remember { mutableStateOf(false) }
            var showAlert by remember { mutableStateOf(false) }
            var showSheet by remember { mutableStateOf(false) }

            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp).padding(top = 18.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("GLASMIO / LAB", color = Color(0xFF9FB8DA), fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, letterSpacing = 2.4.sp)
                Text("Showcase", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Интерактивная витрина эффектов и компонентов Glasmio. Все элементы ниже используют реальные API библиотеки.",
                    color = Color(0xFFB8C4D5), fontSize = 13.sp, lineHeight = 19.sp,
                )

                ShowcaseSection("01 / LIQUID GLASS MATERIALS", "Backdrop sampling · blur · refraction · tint · highlights · shadows")
                GlassSurface(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Regular glass", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text("Стандартный материал с выборкой фона, размытием, оптической обработкой, бликами и тенями.", color = Color(0xFFD4DCE8), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
                GlassSurface(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = GlassEmphasis.Prominent,
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Prominent glass", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text("Акцентный стеклянный материал с выраженным семантическим оттенком.", color = Color(0xFFD4DCE8), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }

                ShowcaseSection("02 / CONTROLS", "Состояния управляются Compose, отрисовка принадлежит Glasmio")
                GlassSurface(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Glasmio Switch", color = Color.White, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            GlasmioSwitch(checked = switchOn, onCheckedChange = { switchOn = it })
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Glasmio Slider · ${(sliderValue * 100).toInt()}%", color = Color.White, fontSize = 13.sp)
                            GlasmioSlider(value = sliderValue, onValueChange = { sliderValue = it }, enabled = switchOn)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Glasmio Stepper", color = Color.White, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            GlasmioStepper(value = stepperValue, onValueChange = { stepperValue = it }, range = 0..10)
                        }
                        GlasmioSegmentedControl(
                            items = listOf(0 to "Glass", 1 to "Liquid", 2 to "Clear"),
                            selected = selectedMode,
                            onSelected = { selectedMode = it },
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp,
                        )
                        GlasmioButton(onClick = { sliderValue = 0.5f; stepperValue = 1 }, size = GlasmioButtonSize.Medium) {
                            Text("Reset controls")
                        }
                    }
                }

                ShowcaseSection("03 / MOTION & OVERLAYS", "Морфинг меню, нативный alert и интерактивный sheet")
                GlassSurface(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlasmioMenu(
                            expanded = menuExpanded,
                            onExpandedChange = { menuExpanded = it },
                            itemCount = 2,
                            anchor = { open ->
                                GlasmioIconButton(onClick = open) {
                                    SfIcon("ellipsis", "Actions")
                                }
                            },
                        ) { menuBackdrop, close ->
                            GlasmioMenuItem(
                                "Favorite",
                                { favorite = !favorite; close() },
                                systemName = "heart",
                                backdrop = menuBackdrop,
                            )
                            GlasmioMenuItem(
                                "Close menu",
                                { close() },
                                systemName = "xmark",
                                backdrop = menuBackdrop,
                            )
                        }
                        Text(
                            if (favorite) "Элемент добавлен в избранное" else "Меню Glasmio с morph-анимацией",
                            color = Color(0xFFD4DCE8), fontSize = 12.sp,
                        )
                        GlasmioButton(onClick = { showAlert = true }) {
                            Text("Показать Glasmio Alert")
                        }
                        GlasmioButton(onClick = { showSheet = true }) {
                            Text("Открыть Liquid Sheet")
                        }
                    }
                }
                GlasmioAlertDialog(
                    visible = showAlert,
                    title = "Демонстрация Glasmio",
                    onDismissRequest = { showAlert = false },
                    buttons = listOf(
                        GlasmioAlertButtonSpec(
                            "Отмена",
                            { showAlert = false },
                            role = GlasmioAlertButtonRole.Cancel,
                        ),
                        GlasmioAlertButtonSpec("Понятно", { showAlert = false }),
                    ),
                )
                GlasmioBottomSheet(
                    visible = showSheet,
                    skipPartiallyExpanded = false,
                    onDismissRequest = { showSheet = false },
                    topBar = { GlasmioSheetTopToolbar(title = "Liquid Sheet") },
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Native sheet presentation", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Здесь демонстрируются стеклянная подложка, detents, сопротивление перетаскиванию и передача жеста прокрутке.",
                            color = Color(0xFFD4DCE8), fontSize = 13.sp, lineHeight = 19.sp,
                        )
                        GlasmioButton(onClick = { showSheet = false }) { Text("Закрыть") }
                    }
                }

                ShowcaseSection("04 / INPUT & SEARCH", "Поля, поиск и интерактивное редактирование")
                GlassSurface(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlasmioTextField(value = fieldValue, onValueChange = { fieldValue = it }, placeholder = "Название")
                        GlasmioSearchBar(
                            query = query,
                            onQueryChange = { query = it },
                            active = searching,
                            onActiveChange = { searching = it },
                            onClose = { searching = false },
                            placeholder = "Поиск компонентов",
                            closeContentDescription = "Закрыть поиск",
                        )
                    }
                }

                ShowcaseSection("05 / LIBRARY COVERAGE", "Компоненты, которые будут задействованы в экранах приложения")
                GlassSurface(backdrop = backdrop, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        CatalogLine("Glass renderer", "Regular / Clear materials, backdrop, refraction, blur, shadows, highlights")
                        CatalogLine("Motion", "Spring transitions, morphing menus, gestures, sheet detents, swipe-back")
                        CatalogLine("Controls", "Buttons, icon buttons, switches, sliders, steppers, segmented controls, color picker")
                        CatalogLine("Inputs", "Text fields, search, editable text, selection loupe and magnifier")
                        CatalogLine("Collections", "Cards, grouped lists, swipe actions, reorderable rows, scroll indicators")
                        CatalogLine("Navigation", "Navigation scaffold, bars, tabs, floating search, collapsing headers")
                        CatalogLine("Overlays", "Menus, cascading menus, tooltips, popovers, alerts, sheets and action sheets")
                        CatalogLine("Data presentation", "Pickers, calendar, progress, page control, badges, unavailable states")
                        CatalogLine("Preferences & icons", "Preference rows, choices, validation, SF Symbols and icon resolver")
                    }
                }
                Text(
                    "Примечание: некоторые эффекты требуют Android 13+ (API 33) для AGSL-преломления. На Android 12 библиотека использует совместимые упрощённые материалы.",
                    color = Color(0xFF9CAABD), fontSize = 11.sp, lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        },
    )
}

@Composable
private fun ShowcaseSection(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Color(0xFFB8CBE7), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Text(subtitle, color = Color(0xFF8F9DB1), fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun CatalogLine(title: String, details: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(details, color = Color(0xFFB9C4D3), fontSize = 11.sp, lineHeight = 15.sp)
    }
}
