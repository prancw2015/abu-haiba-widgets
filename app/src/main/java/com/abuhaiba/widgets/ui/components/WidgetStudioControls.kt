package com.abuhaiba.widgets.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abuhaiba.widgets.data.CustomLayer
import com.abuhaiba.widgets.data.CustomLayerType
import com.abuhaiba.widgets.data.DayCalligraphyStyle
import com.abuhaiba.widgets.renderer.WidgetDrawHelper
import java.util.UUID

private val studioColors = listOf(
    0xFFFFFFFFL, 0xFFEDE9FEL, 0xFFFDBA74L, 0xFF93C5FDL,
    0xFF2DD4BFL, 0xFF10B981L, 0xFFF59E0BL, 0xFFEF4444L,
    0xFF8B5CF6L, 0xFF000000L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomStudioControls(
    layers: List<CustomLayer>,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onUpdateLayers: (List<CustomLayer>) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val selectedIdx = layers.indexOfFirst { it.id == selectedLayerId }.takeIf { it >= 0 } ?: layers.lastIndex
    val selectedLayer = layers.getOrNull(selectedIdx)

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة عنصر جديد للويدجت") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomLayerType.entries.forEach { t ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val newLayer = CustomLayer(
                                    id = UUID.randomUUID().toString(),
                                    type = t,
                                    x = 0.5f,
                                    y = 0.5f,
                                    scale = if (t == CustomLayerType.CLOCK_DIGITAL || t == CustomLayerType.DAY) 1.1f else 0.9f,
                                    fontStyle = if (t == CustomLayerType.DAY) DayCalligraphyStyle.RUQAA else DayCalligraphyStyle.CAIRO,
                                    colorHex = 0xFFFFFFFFL
                                )
                                onUpdateLayers(layers + newLayer)
                                onSelectLayer(newLayer.id)
                                showAddDialog = false
                            },
                            label = { Text(t.labelAr) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إغلاق") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("إضافة عنصر جديد (تاريخ / يوم / ساعة / نص / جهاز)")
        }

        // Layer stack (topmost shown first so Z-order is intuitive!)
        Text("ترتيب الطبقات (الأعلى يظهر فوق الأسفل):", style = MaterialTheme.typography.labelLarge, color = Color(0xFFDDD6FE))
        layers.asReversed().forEach { layer ->
            val realIdx = layers.indexOfFirst { it.id == layer.id }
            val isSel = selectedLayer?.id == layer.id
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSel) Color(0xFF6D28D9).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.05f),
                border = BorderStroke(
                    1.dp,
                    if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLayer(layer.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (layer.type == CustomLayerType.CUSTOM_TEXT) "نص: ${layer.text.take(14)}" else layer.type.labelAr,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (layer.visible) Color.White else Color.Gray,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Move Forward (towards end of list = drawn on top)
                        IconButton(
                            enabled = realIdx < layers.lastIndex,
                            onClick = {
                                val mut = layers.toMutableList()
                                val tmp = mut[realIdx + 1]
                                mut[realIdx + 1] = mut[realIdx]
                                mut[realIdx] = tmp
                                onUpdateLayers(mut)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "للأمام", modifier = Modifier.size(16.dp))
                        }
                        // Move Backward
                        IconButton(
                            enabled = realIdx > 0,
                            onClick = {
                                val mut = layers.toMutableList()
                                val tmp = mut[realIdx - 1]
                                mut[realIdx - 1] = mut[realIdx]
                                mut[realIdx] = tmp
                                onUpdateLayers(mut)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "للخلف", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                val mut = layers.toMutableList()
                                mut[realIdx] = layer.copy(visible = !layer.visible)
                                onUpdateLayers(mut)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "إخفاء/إظهار",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            enabled = layers.size > 1,
                            onClick = {
                                val mut = layers.toMutableList()
                                mut.removeAt(realIdx)
                                onUpdateLayers(mut)
                                mut.lastOrNull()?.let { onSelectLayer(it.id) }
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", modifier = Modifier.size(16.dp), tint = Color(0xFFF87171))
                        }
                    }
                }
            }
        }

        // Controls for the selected layer
        if (selectedLayer != null) {
            fun patch(transform: (CustomLayer) -> CustomLayer) {
                val mut = layers.toMutableList()
                val idx = mut.indexOfFirst { it.id == selectedLayer.id }
                if (idx >= 0) {
                    mut[idx] = transform(mut[idx])
                    onUpdateLayers(mut)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("تعديل الطبقة: ${selectedLayer.type.labelAr}", style = MaterialTheme.typography.titleSmall, color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold)

            if (selectedLayer.type == CustomLayerType.CUSTOM_TEXT) {
                OutlinedTextField(
                    value = selectedLayer.text,
                    onValueChange = { txt -> patch { it.copy(text = txt) } },
                    label = { Text("النص المخصص") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Orientation: Horizontal vs Vertical + free angle
            Text("الوضعية (أفقي / رأسي): ${selectedLayer.rotationDeg.toInt()}°", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0f to "أفقي 0°", 90f to "رأسي 90°", -90f to "رأسي -90°", 180f to "مقلوب 180°").forEach { (deg, label) ->
                    FilterChip(
                        selected = kotlin.math.abs(selectedLayer.rotationDeg - deg) < 1f,
                        onClick = { patch { it.copy(rotationDeg = deg) } },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
            Slider(
                value = selectedLayer.rotationDeg,
                onValueChange = { deg -> patch { it.copy(rotationDeg = deg) } },
                valueRange = -180f..180f
            )

            // Size
            Text("الحجم: ${(selectedLayer.scale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = selectedLayer.scale,
                onValueChange = { sc -> patch { it.copy(scale = sc) } },
                valueRange = 0.4f..2.5f
            )

            // Color
            Text("لون العنصر:", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                studioColors.forEach { hex ->
                    val isSel = selectedLayer.colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .border(if (isSel) 2.dp else 1.dp, if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.3f), CircleShape)
                            .padding(if (isSel) 2.dp else 0.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .clickable { patch { it.copy(colorHex = hex) } }
                    )
                }
            }

            // Font (all 24 bundled Arabic fonts!)
            if (selectedLayer.type != CustomLayerType.CLOCK_ANALOG) {
                Text("خط العنصر (${selectedLayer.fontStyle.labelAr}):", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayCalligraphyStyle.entries.forEach { st ->
                        val isSel = selectedLayer.fontStyle == st
                        val fam = remember(st) {
                            runCatching { FontFamily(Font(WidgetDrawHelper.resolveFontResId(st))) }.getOrDefault(FontFamily.Default)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) Color(0xFF6D28D9).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.clickable { patch { it.copy(fontStyle = st) } }
                        ) {
                            Text(
                                text = st.labelAr,
                                fontFamily = fam,
                                fontSize = 14.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Stroke per layer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حدود خارجية للخط (Stroke)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = selectedLayer.strokeEnabled, onCheckedChange = { c -> patch { it.copy(strokeEnabled = c) } })
                }
                if (selectedLayer.strokeEnabled) {
                    Text("سُمك الحدود: ${String.format("%.1f", selectedLayer.strokeWidth)}", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = selectedLayer.strokeWidth,
                        onValueChange = { sw -> patch { it.copy(strokeWidth = sw) } },
                        valueRange = 0.5f..10f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        studioColors.forEach { hex ->
                            val isSel = selectedLayer.strokeColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.3f), CircleShape)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { patch { it.copy(strokeColorHex = hex) } }
                            )
                        }
                    }
                }

                // Shadow per layer
                Text("حجم الظل: ${selectedLayer.shadowRadius.toInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = selectedLayer.shadowRadius,
                    onValueChange = { r -> patch { it.copy(shadowRadius = r) } },
                    valueRange = 0f..28f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إزاحة أفقية: ${selectedLayer.shadowOffsetX.toInt()}", style = MaterialTheme.typography.labelSmall)
                        Slider(value = selectedLayer.shadowOffsetX, onValueChange = { dx -> patch { it.copy(shadowOffsetX = dx) } }, valueRange = -20f..20f)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إزاحة عمودية: ${selectedLayer.shadowOffsetY.toInt()}", style = MaterialTheme.typography.labelSmall)
                        Slider(value = selectedLayer.shadowOffsetY, onValueChange = { dy -> patch { it.copy(shadowOffsetY = dy) } }, valueRange = -20f..20f)
                    }
                }
            }
        }
    }
}
