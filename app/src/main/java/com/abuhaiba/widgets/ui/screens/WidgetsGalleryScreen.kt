package com.abuhaiba.widgets.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.abuhaiba.widgets.data.ThemeMode
import com.abuhaiba.widgets.data.WidgetCategory
import com.abuhaiba.widgets.data.WidgetInstanceConfig
import com.abuhaiba.widgets.data.WidgetSlotSize
import com.abuhaiba.widgets.data.WidgetTemplateId
import com.abuhaiba.widgets.renderer.WidgetRenderer

@Composable
fun WidgetsGalleryScreen(
    settings: AppGlobalSettings,
    templateConfigs: Map<WidgetTemplateId, WidgetInstanceConfig>,
    getDefaultConfig: (WidgetTemplateId) -> WidgetInstanceConfig,
    onToggleFavorite: (WidgetTemplateId) -> Unit,
    onToggleTheme: () -> Unit,
    onSelectTemplate: (WidgetTemplateId) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(WidgetCategory.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showWeatherMap by remember { mutableStateOf(false) }

    val filtered = remember(selectedCategory, favoritesOnly, settings.favorites) {
        WidgetTemplateId.entries.filter { id ->
            val catOk = selectedCategory == WidgetCategory.ALL || id.category == selectedCategory
            val favOk = !favoritesOnly || settings.favorites.contains(id.name)
            catOk && favOk
        }
    }

    // Group into rows: wide slots (4x1/4x2/4x3) get full row, 2x2 squares pair 2 per row
    val rows = remember(filtered) {
        val out = mutableListOf<List<WidgetTemplateId>>()
        var pendingSquare: WidgetTemplateId? = null
        for (item in filtered) {
            if (item.recommendedSlot == WidgetSlotSize.SIZE_2X2) {
                if (pendingSquare == null) {
                    pendingSquare = item
                } else {
                    out.add(listOf(pendingSquare, item))
                    pendingSquare = null
                }
            } else {
                if (pendingSquare != null) {
                    out.add(listOf(pendingSquare))
                    pendingSquare = null
                }
                out.add(listOf(item))
            }
        }
        if (pendingSquare != null) out.add(listOf(pendingSquare))
        out
    }

    if (showWeatherMap) {
        com.abuhaiba.widgets.ui.components.WeatherMapDialog(
            cityNameAr = settings.cityNameAr,
            latitude = settings.latitude,
            longitude = settings.longitude,
            onDismiss = { showWeatherMap = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Centered Header matching glassmorphic gallery aesthetic
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            IconButton(
                onClick = { showWeatherMap = true },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = "خريطة الطقس",
                    tint = Color(0xFF93C5FD)
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "\u200EAbu Haiba",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "${settings.cityNameAr} • ${WidgetTemplateId.entries.size} ويدجت",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB4AECB)
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
            ) {
                Icon(
                    imageVector = when (settings.themeMode) {
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ThemeMode.SCHEDULED -> Icons.Rounded.Schedule
                        ThemeMode.SYSTEM -> Icons.Rounded.AutoAwesome
                    },
                    contentDescription = "تبديل المظهر",
                    tint = Color.White
                )
            }
        }

        // Sleek frosted glass category pill strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = true,
                onClick = { onSelectTemplate(WidgetTemplateId.CUSTOM_STUDIO) },
                shape = RoundedCornerShape(24.dp),
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF9333EA),
                    selectedLabelColor = Color.White
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.40f)),
                label = { Text("+ ستوديو حر", fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = favoritesOnly,
                onClick = { favoritesOnly = !favoritesOnly },
                shape = RoundedCornerShape(24.dp),
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.08f),
                    labelColor = Color(0xFFE2E0EC),
                    selectedContainerColor = Color(0xFF7C3AED),
                    selectedLabelColor = Color.White
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = if (favoritesOnly) 0.35f else 0.14f)),
                leadingIcon = {
                    Icon(
                        if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (favoritesOnly) Color.White else Color(0xFFE2E0EC)
                    )
                },
                label = { Text("المفضلة", fontWeight = FontWeight.SemiBold) }
            )
            WidgetCategory.entries.forEach { cat ->
                val isSel = selectedCategory == cat && !favoritesOnly
                FilterChip(
                    selected = isSel,
                    onClick = {
                        favoritesOnly = false
                        selectedCategory = cat
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color(0xFFE2E0EC),
                        selectedContainerColor = Color(0xFF7C3AED),
                        selectedLabelColor = Color.White
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (isSel) 0.35f else 0.14f)),
                    label = { Text(cat.labelAr, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(rows.size, key = { idx -> rows[idx].joinToString { it.name } }) { idx ->
                val rowItems = rows[idx]
                if (rowItems.size == 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { id ->
                            WidgetGalleryCard(
                                modifier = Modifier.weight(1f),
                                templateId = id,
                                config = templateConfigs[id] ?: getDefaultConfig(id),
                                settings = settings,
                                isFavorite = settings.favorites.contains(id.name),
                                onToggleFavorite = { onToggleFavorite(id) },
                                onClick = { onSelectTemplate(id) }
                            )
                        }
                    }
                } else {
                    val id = rowItems.first()
                    WidgetGalleryCard(
                        modifier = Modifier.fillMaxWidth(),
                        templateId = id,
                        config = templateConfigs[id] ?: getDefaultConfig(id),
                        settings = settings,
                        isFavorite = settings.favorites.contains(id.name),
                        onToggleFavorite = { onToggleFavorite(id) },
                        onClick = { onSelectTemplate(id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetGalleryCard(
    modifier: Modifier,
    templateId: WidgetTemplateId,
    config: WidgetInstanceConfig,
    settings: AppGlobalSettings,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val w = (templateId.recommendedSlot.defaultW * 0.72f).toInt()
    val h = (templateId.recommendedSlot.defaultH * 0.72f).toInt()
    val bmp = remember(config, settings.cityNameAr, settings.tasbihCount, settings.zikrIndex) {
        WidgetRenderer.renderBitmap(context, config, settings, w, h)
    }

    Column(
        modifier = modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141221).copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = templateId.titleAr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(w.toFloat() / h.toFloat()),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "مفضلة",
                        tint = if (isFavorite) Color(0xFFEF4444) else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = templateId.titleAr,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFE6E4F0),
            textAlign = TextAlign.Center
        )
    }
}
