package com.srmlmobile.saveeditor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import kotlin.math.roundToInt

internal data class InventorySlotDraft(
    val id: Long? = null,
    val count: String = "",
)

@Composable
internal fun InventoryItemPickerDialog(
    currentId: Long,
    currentCount: Long,
    waterOnly: Boolean,
    russian: Boolean,
    spanish: Boolean = false,
    onDismiss: () -> Unit,
    onSelect: (Long, Long) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf(TextFieldValue("")) }
    var searchActive by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("All") }
    var selectedId by remember(currentId) { mutableLongStateOf(currentId) }
    var countValue by remember(currentCount) { mutableFloatStateOf(currentCount.coerceIn(0L, 999L).toFloat()) }
    val categories = if (waterOnly) listOf("All") else
        listOf("All", "Food", "Plorts", "Resources", "Fashion", "Ornaments", "Other")
    val filteredItems = remember(query.text, category, waterOnly, russian) {
        ItemCatalog.names.keys.sorted().filter { id ->
            val allowed = if (waterOnly) id == 0L || id == 48L || id == 113L
                else ItemCatalog.isAllowedInRegularSlot(id)
            val nameRu = ItemCatalog.displayName(id)
            val nameEn = ItemCatalog.localizedName(id, false)
            val normalizedQuery = query.text.trim().lowercase()
            val matchesQuery = normalizedQuery.isEmpty() ||
                id.toString().contains(normalizedQuery) ||
                nameRu.lowercase().contains(normalizedQuery) ||
                nameEn.lowercase().contains(normalizedQuery)
            val matchesCategory = when (category) {
                "Food" -> id in setOf(8L, 9L, 16L, 17L, 18L, 19L, 20L, 26L, 27L, 28L, 29L, 49L, 50L, 68L, 69L, 70L, 71L, 88L, 100L, 148L, 149L, 165L)
                "Plorts" -> nameRu.contains("плорт", true) || nameEn.contains("plort", true)
                "Resources" -> id in 11000L..11999L
                "Fashion" -> id in 12000L..12099L
                "Ornaments" -> id in 14000L..14999L
                "Other" -> id !in setOf(8L, 9L, 16L, 17L, 18L, 19L, 20L, 26L, 27L, 28L, 29L, 49L, 50L, 68L, 69L, 70L, 71L, 88L, 100L, 148L, 149L, 165L) &&
                    !(nameRu.contains("плорт", true) || nameEn.contains("plort", true)) &&
                    id !in 11000L..11999L && id !in 12000L..12099L && id !in 14000L..14999L
                else -> true
            }
            allowed && matchesQuery && matchesCategory
        }
    }

    GlasmioBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        fitContent = true,
        edgeAttachedInCompactHeight = true,
        title = if (waterOnly) "Choose water" else if (russian) "Выбор предмета" else if (spanish) "Elegir un artículo" else "Choose an item",
        topBar = {
            GlasmioSheetTopToolbar(
                title = if (waterOnly) when { russian -> "Выбор воды"; spanish -> "Elegir agua"; else -> "Choose water" } else when { russian -> "Выбор предмета"; spanish -> "Elegir un artículo"; else -> "Choose an item" },
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", null) }
                },
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (waterOnly) when { russian -> "Выбор воды"; spanish -> "Elegir agua"; else -> "Choose water" } else when { russian -> "Выбор предмета"; spanish -> "Elegir un artículo"; else -> "Choose an item" },
                        fontWeight = FontWeight.SemiBold,
                        color = GlasmioTheme.colors.content,
                    )
                    Text(
                        when { russian -> "ID выбранного предмета: $selectedId"; spanish -> "ID del artículo seleccionado: $selectedId"; else -> "Selected item ID: $selectedId" },
                        color = GlasmioTheme.colors.secondaryContent,
                    )
                }
                GlasmioIconButton(
                    onClick = onDismiss,
                    size = 38.dp,
                    emphasis = GlassEmphasis.Regular,
                ) {
                    SfIcon("chevron.left", null, size = 19.dp)
                }
            }

            GlasmioSearchBar(
                query = query,
                onQueryChange = { query = it },
                active = searchActive,
                onActiveChange = { searchActive = it },
                onClose = {
                    searchActive = false
                    query = TextFieldValue("")
                },
                onSearch = { searchActive = true },
                placeholder = when { russian -> "Поиск по названию или ID"; spanish -> "Buscar por nombre o ID"; else -> "Search by name or ID" },
                closeContentDescription = when { russian -> "Закрыть поиск"; spanish -> "Cerrar búsqueda"; else -> "Close search" },
                modifier = Modifier.fillMaxWidth(),
            )

            if (!waterOnly) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    categories.forEach { label ->
                        GlasmioButton(
                            onClick = { category = label },
                            size = GlasmioButtonSize.Small,
                            emphasis = if (category == label) GlassEmphasis.Prominent else GlassEmphasis.Regular,
                        ) {
                            Text(
                                when (label) {
                                    "All" -> when { russian -> "Все"; spanish -> "Todos"; else -> "All" }
                                    "Food" -> when { russian -> "Еда"; spanish -> "Comida"; else -> "Food" }
                                    "Plorts" -> "Plorts"
                                    "Resources" -> when { russian -> "Ресурсы"; spanish -> "Recursos"; else -> "Resources" }
                                    "Fashion" -> when { russian -> "Мода"; spanish -> "Moda"; else -> "Fashion" }
                                    "Ornaments" -> when { russian -> "Украшения"; spanish -> "Adornos"; else -> "Ornaments" }
                                    else -> when { russian -> "Другое"; spanish -> "Otros"; else -> "Other" }
                                },
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredItems, key = { it }) { id ->
                    val name = ItemCatalog.localizedName(id, russian)
                    val bitmap = remember(id) {
                        GameAssets.icon(context, *ItemCatalog.iconHints(id).toTypedArray())?.asImageBitmap()
                    }
                    val selected = selectedId == id
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) GlasmioTheme.colors.prominentContainer.copy(alpha = 0.20f) else GlasmioTheme.colors.container.copy(alpha = 0.48f))
                            .border(
                                1.dp,
                                if (selected) GlasmioTheme.colors.accent else GlasmioTheme.colors.separator,
                                RoundedCornerShape(16.dp),
                            )
                            .clickable { selectedId = id }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (bitmap != null) {
                            Image(bitmap, contentDescription = name, modifier = Modifier.size(52.dp))
                        } else {
                            Box(
                                Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                                    .background(GlasmioTheme.colors.elevatedBackground),
                                contentAlignment = Alignment.Center,
                            ) { SfIcon(if (id == 0L) "shippingbox" else "questionmark", null) }
                        }
                        Text(
                            if (id == 0L) when { russian -> "Пусто"; spanish -> "Vacío"; else -> "Empty" } else name,
                            color = GlasmioTheme.colors.content,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            minLines = 2,
                        )
                        Text("ID: $id", color = GlasmioTheme.colors.secondaryContent)
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                Text(
                    when { russian -> "Ничего не найдено"; spanish -> "No se encontraron artículos"; else -> "No items found" },
                    color = GlasmioTheme.colors.secondaryContent,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when { russian -> "Количество"; spanish -> "Cantidad"; else -> "Quantity" },
                        color = GlasmioTheme.colors.secondaryContent,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        countValue.roundToInt().toString(),
                        color = GlasmioTheme.colors.content,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                GlasmioSlider(
                    value = countValue,
                    onValueChange = { countValue = it.roundToInt().toFloat() },
                    valueRange = 0f..999f,
                    modifier = Modifier.fillMaxWidth(),
                    isContinuous = true,
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                GlasmioButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    size = GlasmioButtonSize.Large,
                ) { Text(when { russian -> "Отмена"; spanish -> "Cancelar"; else -> "Cancel" }) }
                GlasmioButton(
                    onClick = { onSelect(selectedId, countValue.roundToInt().toLong()) },
                    modifier = Modifier.weight(1f),
                    size = GlasmioButtonSize.Large,
                    emphasis = GlassEmphasis.Prominent,
                    enabled = if (waterOnly) selectedId == 0L || selectedId == 48L || selectedId == 113L
                    else selectedId == 0L || ItemCatalog.isAllowedInRegularSlot(selectedId),
                ) { Text(when { russian -> "Выбрать"; spanish -> "Seleccionar"; else -> "Select" }) }
            }
        }
    }
}
