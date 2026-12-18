package com.srmlmobile.saveeditor

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.decorView.systemUiVisibility = 0

        setContent {
            GlasmioTheme {
                HomeScreen(
                    onOpenEditor = { openLegacy() },
                    onOpenConverter = { openLegacy() },
                    onOpenAnalyzer = {
                        startActivity(Intent(this, SaveAnalyzerActivity::class.java))
                    },
                    onOpenBackups = { openLegacy() },
                    onOpenShowcase = {
                        startActivity(Intent(this, GlasmioShowcaseActivity::class.java))
                    },
                )
            }
        }
    }

    private fun openLegacy() {
        // Compatibility bridge: the existing file and Shizuku workflows remain available
        // while their presentation is migrated to Compose one screen at a time.
        startActivity(Intent(this, LegacyMainActivity::class.java))
    }
}

@Composable
private fun HomeScreen(
    onOpenEditor: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenBackups: () -> Unit,
    onOpenShowcase: () -> Unit,
) {
    val background = Brush.linearGradient(
        listOf(Color(0xFF080B12), Color(0xFF111827), Color(0xFF090B11))
    )
    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            Box(Modifier.fillMaxSize().background(background)) {
                Box(
                    Modifier
                        .padding(start = 178.dp, top = 88.dp)
                        .size(220.dp)
                        .alpha(0.52f)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF385C91), Color.Transparent)))
                )
                Box(
                    Modifier
                        .padding(start = 4.dp, top = 370.dp)
                        .size(250.dp)
                        .alpha(0.35f)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF6D477E), Color.Transparent)))
                )
            }
        },
        overlayContent = { backdrop ->
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 22.dp, bottom = 26.dp),
            ) {
                Text(
                    "SRML",
                    color = Color(0xFF9FB8DA),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp,
                )
                Text(
                    "Game Tools",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Управление сохранениями Slime Rancher Mobile",
                    color = Color(0xFFADB8C9),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 5.dp, bottom = 22.dp),
                )

                GlassSurface(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = GlassEmphasis.Prominent,
                    onClick = onOpenEditor,
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("01  /  SAVE EDITOR", color = Color(0xFFB7CBE7), fontSize = 11.sp, letterSpacing = 1.5.sp)
                        Text("Редактор сохранений", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                        Text("Миры, параметры игрока и инвентарь", color = Color(0xFFCFD6E2), fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureCard(
                        backdrop = backdrop,
                        number = "02",
                        title = "PC → Mobile",
                        subtitle = "Конвертер",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenConverter,
                    )
                    FeatureCard(
                        backdrop = backdrop,
                        number = "03",
                        title = "Analyzer",
                        subtitle = "Анализ сохранения",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAnalyzer,
                    )
                }
                Spacer(Modifier.height(12.dp))
                GlassSurface(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenBackups,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("BACKUP CENTER", color = Color(0xFFB7CBE7), fontSize = 10.sp, letterSpacing = 1.4.sp)
                            Text("Резервные копии", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 5.dp))
                            Text("Создание, восстановление и управление", color = Color(0xFFCFD6E2), fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        Text("›", color = Color.White, fontSize = 28.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                GlassSurface(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenShowcase,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("GLASMIO / LAB", color = Color(0xFFB7CBE7), fontSize = 10.sp, letterSpacing = 1.4.sp)
                            Text("Showcase эффектов", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 5.dp))
                            Text("Материалы, эффекты и интерактивные компоненты", color = Color(0xFFCFD6E2), fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        Text("›", color = Color.White, fontSize = 28.sp)
                    }
                }

                Spacer(Modifier.height(22.dp))
                GlassSurface(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF82C7A4)))
                        Text(
                            "Shizuku используется для доступа к файлам игры",
                            color = Color(0xFFD0D7E2),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                }
                Text(
                    "Новая оболочка на Glasmio · функциональные модули переносятся поэтапно",
                    color = Color(0xFF8793A5),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 18.dp, start = 2.dp),
                )
            }
        },
    )
}

@Composable
private fun FeatureCard(
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    number: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GlassSurface(
        backdrop = backdrop,
        modifier = modifier.height(142.dp),
        onClick = onClick,
    ) {
        Column(
            Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(number, color = Color(0xFFB7CBE7), fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 9.dp))
            Text(subtitle, color = Color(0xFFCFD6E2), fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}
