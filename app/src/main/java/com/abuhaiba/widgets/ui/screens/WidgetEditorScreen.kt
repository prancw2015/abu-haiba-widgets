package com.abuhaiba.widgets.ui.screens

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.abuhaiba.widgets.data.DayCalligraphyStyle
import com.abuhaiba.widgets.data.GlassStyle
import com.abuhaiba.widgets.data.WidgetInstanceConfig
import com.abuhaiba.widgets.data.WidgetSlotSize
import com.abuhaiba.widgets.data.WidgetTemplateId
import com.abuhaiba.widgets.renderer.WidgetDrawHelper
import com.abuhaiba.widgets.renderer.WidgetRenderer
import com.abuhaiba.widgets.widget.Slot2x2WidgetProvider
import com.abuhaiba.widgets.widget.Slot4x1WidgetProvider
import com.abuhaiba.widgets.widget.Slot4x2WidgetProvider
import com.abuhaiba.widgets.widget.Slot4x3WidgetProvider
import kotlin.math.roundToInt

private val swatchColors = listOf(
    0xFF0D9488L, // Teal
    0xFF0284C7L, // Sky Blue
    0xFF10B981L, // Emerald
    0xFFF59E0BL, // Amber
    0xFFF87171L, // Coral
    0xFFEF4444L, // Red
    0xFF6366F1L, // Indigo
    0xFF131524L, // Deep Night
    0xFF0F172AL, // Slate
    0xFFFFFFFFL  // White
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetEditorScreen(
    initialConfig: WidgetInstanceConfig,
    settings: AppGlobalSettings,
    isConfiguringExistingSlot: Boolean,
    onBack: () -> Unit,
    onSaveTemplate: (WidgetInstanceConfig) -> Unit,
    onApplyToExistingSlot: ((WidgetInstanceConfig) -> Unit)? = null
) {
    val context = LocalContext.current
    var cfg by remember(initialConfig) { mutableStateOf(initialConfig) }
    var savedSnapshot by remember(initialConfig) { mutableStateOf(initialConfig) }
    var activeLayer by remember { mutableIntStateOf(0) } // 0 = Day, 1 = Clock, 2 = Date
    var selectedStudioLayerId by remember(initialConfig) {
        mutableStateOf(initialConfig.customLayers.lastOrNull()?.id)
    }
    var previewSize by remember { mutableStateOf(IntSize(1, 1)) }
    var fontGroupFilter by remember { mutableStateOf("الكل") }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val isStudio = cfg.templateId == WidgetTemplateId.CUSTOM_STUDIO
    val hasUnsavedChanges = cfg != savedSnapshot

    fun performSave(showToast: Boolean = true) {
        if (isConfiguringExistingSlot && onApplyToExistingSlot != null) {
            onApplyToExistingSlot(cfg)
        } else {
            onSaveTemplate(cfg)
        }
        savedSnapshot = cfg
        if (showToast) {
            Toast.makeText(context, "تم حفظ شكل الويدجت بنجاح ✓", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleBack() {
        if (hasUnsavedChanges) showUnsavedDialog = true else onBack()
    }

    androidx.activity.compose.BackHandler(enabled = hasUnsavedChanges) {
        showUnsavedDialog = true
    }

    if (showUnsavedDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("حفظ التعديلات؟") },
            text = { Text("لديك تعديلات غير محفوظة على هذا الويدجت. هل تريد حفظها قبل الخروج؟") },
            confirmButton = {
                Button(onClick = {
                    showUnsavedDialog = false
                    performSave(showToast = true)
                    onBack()
                }) { Text("حفظ والخروج") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showUnsavedDialog = false
                    onBack()
                }) { Text("تجاهل") }
            }
        )
    }

    if (showResetDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("الرجوع للشكل الافتراضي؟") },
            text = { Text("سيتم إعادة الألوان والخطوط والشفافية ومواقع العناصر إلى الشكل الأصلي لهذا الويدجت.") },
            confirmButton = {
                Button(onClick = {
                    showResetDialog = false
                    val def = com.abuhaiba.widgets.data.WidgetRepository.defaultConfigFor(cfg.templateId)
                    cfg = def
                    selectedStudioLayerId = def.customLayers.lastOrNull()?.id
                    performSave(showToast = false)
                    Toast.makeText(context, "تم الرجوع للشكل الافتراضي ✓", Toast.LENGTH_SHORT).show()
                }) { Text("إعادة ضبط") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showResetDialog = false }) { Text("إلغاء") }
            }
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            cfg = cfg.copy(customPhotoUri = uri.toString())
        }
    }

    val previewW = cfg.templateId.recommendedSlot.defaultW
    val previewH = cfg.templateId.recommendedSlot.defaultH
    val previewBmp: Bitmap = remember(cfg, settings) {
        WidgetRenderer.renderBitmap(context, cfg, settings, previewW, previewH)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Top Bar: Back | Title | Reset | Save | Add to Home
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { handleBack() },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cfg.templateId.titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = if (hasUnsavedChanges) "تعديلات غير محفوظة •" else cfg.templateId.recommendedSlot.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasUnsavedChanges) Color(0xFFFBBF24) else Color(0xFFB4AECB),
                    maxLines = 1
                )
            }
            IconButton(
                onClick = { showResetDialog = true },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "الرجوع للافتراضي", tint = Color(0xFFE2E0EC), modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { performSave(showToast = true) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("حفظ", fontSize = 12.sp)
            }
            if (!isConfiguringExistingSlot) {
                Button(
                    onClick = {
                        performSave(showToast = false)
                        requestPinWidget(context, cfg.templateId.recommendedSlot)
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة", fontSize = 12.sp)
                }
            }
        }

        // Live Preview Backdrop (drag with finger to reposition selected layer!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(26.dp))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                .background(WallpaperCatalog.brushFor(settings.previewWallpaperId))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!settings.customPreviewWallpaperPath.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(settings.customPreviewWallpaperPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            val aspect = previewW.toFloat() / previewH.toFloat()
            Image(
                bitmap = previewBmp.asImageBitmap(),
                contentDescription = cfg.templateId.titleAr,
                modifier = Modifier
                    .fillMaxWidth(if (aspect < 1.2f) 0.65f else 1f)
                    .aspectRatio(aspect)
                    .onSizeChanged { previewSize = it }
                    .pointerInput(isStudio, activeLayer, selectedStudioLayerId, previewSize, cfg.customLayers) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val pw = previewSize.width.coerceAtLeast(1).toFloat()
                            val ph = previewSize.height.coerceAtLeast(1).toFloat()
                            val dx = dragAmount.x / pw
                            val dy = dragAmount.y / ph
                            if (isStudio) {
                                val targetId = selectedStudioLayerId ?: cfg.customLayers.lastOrNull()?.id ?: return@detectDragGestures
                                val updated = cfg.customLayers.map { l ->
                                    if (l.id == targetId) {
                                        l.copy(
                                            x = (l.x + dx).coerceIn(0.05f, 0.95f),
                                            y = (l.y + dy).coerceIn(0.05f, 0.95f)
                                        )
                                    } else l
                                }
                                cfg = cfg.copy(customLayers = updated)
                            } else {
                                cfg = when (activeLayer) {
                                    0 -> cfg.copy(
                                        dayOffsetX = (cfg.dayOffsetX + dx).coerceIn(-0.45f, 0.45f),
                                        dayOffsetY = (cfg.dayOffsetY + dy).coerceIn(-0.45f, 0.45f)
                                    )
                                    1 -> cfg.copy(
                                        clockOffsetX = (cfg.clockOffsetX + dx).coerceIn(-0.45f, 0.45f),
                                        clockOffsetY = (cfg.clockOffsetY + dy).coerceIn(-0.45f, 0.45f)
                                    )
                                    else -> cfg.copy(
                                        dateOffsetX = (cfg.dateOffsetX + dx).coerceIn(-0.45f, 0.45f),
                                        dateOffsetY = (cfg.dateOffsetY + dy).coerceIn(-0.45f, 0.45f)
                                    )
                                }
                            }
                        }
                    },
                contentScale = ContentScale.Fit
            )
            // Tiny subtle hint badge
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter),
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.48f)
            ) {
                val activeName = if (isStudio) {
                    cfg.customLayers.firstOrNull { it.id == selectedStudioLayerId }?.type?.labelAr ?: "العنصر المحدد"
                } else when (activeLayer) {
                    0 -> "اليوم"
                    1 -> "الساعة"
                    else -> "التاريخ"
                }
                Text(
                    text = "اسحب بإصبعك لتحريك طبقة: $activeName",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        // Compact Layer Selection & Z-Order Bar (shown for standard templates)
        if (!isStudio) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(0 to "اليوم", 1 to "الساعة", 2 to "التاريخ").forEach { (idx, label) ->
                    FilterChip(
                        selected = activeLayer == idx,
                        onClick = { activeLayer = idx },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
                OutlinedButton(
                    onClick = { cfg = cfg.copy(dayInFrontOfClock = !cfg.dayInFrontOfClock) },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (cfg.dayInFrontOfClock) "اليوم أمام" else "الساعة أمام", fontSize = 12.sp)
                }
                IconButton(
                    onClick = {
                        cfg = cfg.copy(
                            dayOffsetX = 0f, dayOffsetY = 0f,
                            clockOffsetX = 0f, clockOffsetY = 0f,
                            dateOffsetX = 0f, dateOffsetY = 0f
                        )
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "إعادة ضبط المواقع", tint = Color.White)
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Unified frosted glass bottom-sheet editor panel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color(0xCC191529),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            if (isStudio) {
                item {
                    EditorSection("ستوديو بناء الويدجت بالطبقات") {
                        com.abuhaiba.widgets.ui.components.CustomStudioControls(
                            layers = cfg.customLayers.ifEmpty { com.abuhaiba.widgets.renderer.CustomStudioPainter.defaultLayers() },
                            selectedLayerId = selectedStudioLayerId,
                            onSelectLayer = { selectedStudioLayerId = it },
                            onUpdateLayers = { newLayers -> cfg = cfg.copy(customLayers = newLayers) }
                        )
                    }
                }
            }
            // 1. Glass & Gradient Transparency Controls
            item {
                EditorSection("الخلفية الزجاجية وتدرج الشفافية") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassStyle.entries.forEach { gs ->
                            FilterChip(
                                selected = cfg.glassStyle == gs,
                                onClick = { cfg = cfg.copy(glassStyle = gs) },
                                label = { Text(gs.labelAr) }
                            )
                        }
                    }
                    Text("الشفافية العامة: ${cfg.glassOpacityPercent}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = cfg.glassOpacityPercent.toFloat(),
                        onValueChange = { cfg = cfg.copy(glassOpacityPercent = it.roundToInt()) },
                        valueRange = 10f..100f
                    )
                    if (cfg.glassStyle == GlassStyle.GLASS_GRADIENT) {
                        Text("قوة تدرج الشفافية: ${cfg.glassGradientStrength}%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = cfg.glassGradientStrength.toFloat(),
                            onValueChange = { cfg = cfg.copy(glassGradientStrength = it.roundToInt()) },
                            valueRange = 0f..100f
                        )
                    }
                }
            }

            // 2. Full 24-Font Library & Controls (moved to top for quick access!)
            item {
                val fontGroups = listOf("الكل", "مخطوط", "كلاسيكي", "كوفي", "عريض", "حديث", "مرح", "إنجليزي")
                val visibleFonts = remember(fontGroupFilter) {
                    if (fontGroupFilter == "الكل") DayCalligraphyStyle.entries
                    else DayCalligraphyStyle.entries.filter { it.groupAr == fontGroupFilter }
                }
                EditorSection("الخطوط العربية المميزة (${DayCalligraphyStyle.entries.size} خط) والتحكم الكامل") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fontGroups.forEach { grp ->
                            FilterChip(
                                selected = fontGroupFilter == grp,
                                onClick = { fontGroupFilter = grp },
                                label = { Text(grp, fontSize = 12.sp) }
                            )
                        }
                    }

                    // Visual scrollable row of font preview cards rendered in their ACTUAL font!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleFonts.forEach { st ->
                            val isSel = cfg.dayStyle == st
                            val sampleFamily = remember(st) {
                                runCatching { FontFamily(Font(WidgetDrawHelper.resolveFontResId(st))) }.getOrDefault(FontFamily.Default)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSel) Color(0xFF6D28D9).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(
                                    width = if (isSel) 2.dp else 1.dp,
                                    color = if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier
                                    .width(110.dp)
                                    .clickable { cfg = cfg.copy(dayStyle = st) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when {
                                            st == DayCalligraphyStyle.ENGLISH_BADGE -> "SAT"
                                            cfg.showTashkeel -> "السَّبْت"
                                            else -> "السبت"
                                        },
                                        fontFamily = sampleFamily,
                                        fontSize = 24.sp,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = st.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) Color(0xFFEDE9FE) else Color(0xFFB4AECB),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Text("حجم خط اليوم / العنوان: ${cfg.dayFontScale}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = cfg.dayFontScale.toFloat(),
                        onValueChange = { cfg = cfg.copy(dayFontScale = it.roundToInt()) },
                        valueRange = 60f..160f
                    )

                    if (cfg.dayStyle != DayCalligraphyStyle.ENGLISH_BADGE) {
                        Text("طول الكشيدة في أسماء الأيام: ${cfg.kashidaLength}", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = cfg.kashidaLength.toFloat(),
                            onValueChange = { cfg = cfg.copy(kashidaLength = it.roundToInt()) },
                            valueRange = 0f..24f,
                            steps = 23
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تشكيل أسماء الأيام", style = MaterialTheme.typography.bodyMedium)
                                Text("إظهار الحركات (السَّبْت، الجُمُعَة...) كما في الخط العربي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = cfg.showTashkeel,
                                onCheckedChange = { cfg = cfg.copy(showTashkeel = it) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تطبيق نفس الخط على الساعة", style = MaterialTheme.typography.bodyMedium)
                            Text("استخدم الخط المختار لأرقام الساعة أيضاً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.useCustomFontForClock,
                            onCheckedChange = { cfg = cfg.copy(useCustomFontForClock = it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ظل ناعم خلف النص", style = MaterialTheme.typography.bodyMedium)
                            Text("يزيد وضوح الخطوط فوق الخلفيات المزخرفة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.fontShadowEnabled,
                            onCheckedChange = { cfg = cfg.copy(fontShadowEnabled = it) }
                        )
                    }

                    if (cfg.fontShadowEnabled) {
                        Text("حجم الظل: ${cfg.shadowRadius.toInt()}", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = cfg.shadowRadius,
                            onValueChange = { cfg = cfg.copy(shadowRadius = it) },
                            valueRange = 0f..28f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إزاحة أفقية: ${cfg.shadowOffsetX.toInt()}", style = MaterialTheme.typography.labelSmall)
                                Slider(value = cfg.shadowOffsetX, onValueChange = { cfg = cfg.copy(shadowOffsetX = it) }, valueRange = -20f..20f)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إزاحة عمودية: ${cfg.shadowOffsetY.toInt()}", style = MaterialTheme.typography.labelSmall)
                                Slider(value = cfg.shadowOffsetY, onValueChange = { cfg = cfg.copy(shadowOffsetY = it) }, valueRange = -20f..20f)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حدود خارجية للخط (Stroke)", style = MaterialTheme.typography.bodyMedium)
                            Text("يضيف إطاراً حول الحروف مع التحكم في السُمك واللون", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.fontStrokeEnabled,
                            onCheckedChange = { cfg = cfg.copy(fontStrokeEnabled = it) }
                        )
                    }

                    if (cfg.fontStrokeEnabled) {
                        Text("سُمك الحدود (Stroke): ${String.format("%.1f", cfg.fontStrokeWidth)}", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = cfg.fontStrokeWidth,
                            onValueChange = { cfg = cfg.copy(fontStrokeWidth = it) },
                            valueRange = 0.5f..10f
                        )
                        SwatchRow("لون حدود الخط (Stroke)", cfg.fontStrokeColorHex) {
                            cfg = cfg.copy(fontStrokeColorHex = it)
                        }
                    }
                }
            }

            // 3. Colors & Dynamic Wallpaper Colors
            item {
                EditorSection("الألوان") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ألوان الخلفية الديناميكية (Material You)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("يستمد الألوان من خلفية جهازك (أندرويد 12+)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = cfg.dynamicWallpaperColors,
                            onCheckedChange = { cfg = cfg.copy(dynamicWallpaperColors = it) }
                        )
                    }

                    if (!cfg.dynamicWallpaperColors) {
                        SwatchRow("لون الخلفية الأساسي", cfg.bgColorHex) { cfg = cfg.copy(bgColorHex = it) }
                        SwatchRow("لون الخلفية الثانوي", cfg.bgSecondaryHex) { cfg = cfg.copy(bgSecondaryHex = it) }
                        SwatchRow("لون النص", cfg.textColorHex) { cfg = cfg.copy(textColorHex = it) }
                        SwatchRow("لون الساعة", cfg.clockColorHex) { cfg = cfg.copy(clockColorHex = it) }
                        SwatchRow("لون الصلاة / التمييز", cfg.accentColorHex) { cfg = cfg.copy(accentColorHex = it) }
                    }
                }
            }

            // 4. Scale, Corner Radius & Advanced Options
            item {
                EditorSection("الحجم والحواف والخيارات") {
                    Text("حجم الويدجت داخل المربع: ${cfg.scalePercent}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = cfg.scalePercent.toFloat(),
                        onValueChange = { cfg = cfg.copy(scalePercent = it.roundToInt()) },
                        valueRange = 65f..100f
                    )
                    Text("استدارة الحواف: ${cfg.cornerRadiusDp} dp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = cfg.cornerRadiusDp.toFloat(),
                        onValueChange = { cfg = cfg.copy(cornerRadiusDp = it.roundToInt()) },
                        valueRange = 0f..48f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نظام 24 ساعة", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = cfg.use24Hour, onCheckedChange = { cfg = cfg.copy(use24Hour = it) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("أرقام عربية (٠١٢٣)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = cfg.arabicNumerals, onCheckedChange = { cfg = cfg.copy(arabicNumerals = it) })
                    }
                    if (cfg.templateId == WidgetTemplateId.PHOTO_FRAME) {
                        OutlinedButton(
                            onClick = { photoPicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اختيار صورة لإطار الويدجت")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
        }
    }
}

@Composable
private fun EditorSection(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFFDDD6FE), fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SwatchRow(label: String, selectedHex: Long, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            swatchColors.forEach { hex ->
                val isSelected = selectedHex == hex
                val beadColor = Color(hex)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .border(
                            width = if (isSelected) 2.5.dp else 0.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape
                        )
                        .padding(if (isSelected) 3.dp else 0.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(
                                        red = (beadColor.red + 0.28f).coerceAtMost(1f),
                                        green = (beadColor.green + 0.28f).coerceAtMost(1f),
                                        blue = (beadColor.blue + 0.28f).coerceAtMost(1f),
                                        alpha = 1f
                                    ),
                                    beadColor
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.28f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

private fun requestPinWidget(context: android.content.Context, slot: WidgetSlotSize) {
    val manager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        val providerCls = when (slot) {
            WidgetSlotSize.SIZE_2X2 -> Slot2x2WidgetProvider::class.java
            WidgetSlotSize.SIZE_4X1 -> Slot4x1WidgetProvider::class.java
            WidgetSlotSize.SIZE_4X2 -> Slot4x2WidgetProvider::class.java
            WidgetSlotSize.SIZE_4X3 -> Slot4x3WidgetProvider::class.java
        }
        val callback = PendingIntent.getBroadcast(
            context,
            slot.ordinal + 500,
            Intent(context, com.abuhaiba.widgets.widget.WidgetActionReceiver::class.java).apply {
                action = com.abuhaiba.widgets.widget.WidgetActionReceiver.ACTION_REFRESH_ALL
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val ok = manager.requestPinAppWidget(ComponentName(context, providerCls), null, callback)
        if (!ok) {
            Toast.makeText(
                context,
                "تم حفظ التصميم! أضف ويدجت (${slot.labelAr}) من الشاشة الرئيسية",
                Toast.LENGTH_LONG
            ).show()
        }
    } else {
        Toast.makeText(
            context,
            "تم حفظ التصميم! أضف ويدجت (${slot.labelAr}) من الشاشة الرئيسية",
            Toast.LENGTH_LONG
        ).show()
    }
}
