package com.abuhaiba.widgets.ui.components

import android.app.WallpaperManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.abuhaiba.widgets.data.DayCalligraphyStyle
import com.abuhaiba.widgets.engine.DepthWallpaperEngine
import com.abuhaiba.widgets.engine.DepthWallpaperState
import com.abuhaiba.widgets.renderer.WidgetDrawHelper
import kotlinx.coroutines.launch

private val depthColors = listOf(
    0xFFFFFFFFL, 0xFFEDE9FEL, 0xFFFDBA74L, 0xFF93C5FDL,
    0xFF2DD4BFL, 0xFFFBBF24L, 0xFFEF4444L, 0xFF000000L
)

@Composable
fun DepthWallpaperDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var state by remember { mutableStateOf(DepthWallpaperState()) }
    var isProcessing by remember { mutableStateOf(false) }
    var isApplying by remember { mutableStateOf(false) }
    var previewSize by remember { mutableStateOf(IntSize(1, 1)) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                val portrait = DepthWallpaperEngine.loadScaledPortrait(context, uri, 720, 1600)
                if (portrait == null) {
                    isProcessing = false
                    Toast.makeText(context, "تعذر قراءة الصورة المختارة", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val cutout = DepthWallpaperEngine.extractPersonCutout(portrait)
                state = state.copy(
                    sourceBitmap = portrait,
                    foregroundCutout = cutout,
                    clockBehindSubject = cutout != null
                )
                isProcessing = false
                if (cutout == null) {
                    Toast.makeText(context, "لم يتم اكتشاف شخص واضح؛ ستظهر الساعة أمام الصورة", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "تم عزل الشخص بنجاح! اسحب الساعة خلفه ✨", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val previewBitmap = remember(state) {
        if (state.sourceBitmap != null) {
            DepthWallpaperEngine.composeDepthBitmap(context, state, targetW = 540, targetH = 1200)
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 18.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF141221),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "صانع خلفيات العمق ✨",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "عزل تلقائي للشخص على جهازك (ML Kit)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB4AECB)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Preview Box (9:20 phone screen aspect ratio)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color(0xFF8B5CF6))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("جاري عزل الشخص بالذكاء الاصطناعي...", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (previewBitmap != null) {
                        Box(
                            modifier = Modifier
                                .aspectRatio(9f / 20f)
                                .clip(RoundedCornerShape(24.dp))
                                .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "معاينة خلفية العمق",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { previewSize = it }
                                    .pointerInput(previewSize) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val pw = previewSize.width.coerceAtLeast(1).toFloat()
                                            val ph = previewSize.height.coerceAtLeast(1).toFloat()
                                            state = state.copy(
                                                clockX = (state.clockX + dragAmount.x / pw).coerceIn(0.10f, 0.90f),
                                                clockY = (state.clockY + dragAmount.y / ph).coerceIn(0.08f, 0.88f)
                                            )
                                        }
                                    },
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "اسحب الساعة بإصبعك لتحديد مكانها",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختر صورة شخصية (Portrait)", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Controls section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.sourceBitmap != null) {
                        OutlinedButton(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تغيير الصورة", fontSize = 13.sp)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الساعة خلف الشخص (Depth Effect)", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.clockBehindSubject,
                                enabled = state.foregroundCutout != null,
                                onCheckedChange = { state = state.copy(clockBehindSubject = it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إظهار التاريخ واليوم مع الساعة", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.showDate,
                                onCheckedChange = { state = state.copy(showDate = it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حدود خارجية للساعة (Stroke)", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.strokeEnabled,
                                onCheckedChange = { state = state.copy(strokeEnabled = it) }
                            )
                        }

                        Text("حجم الساعة: ${(state.clockScale * 100).toInt()}%", color = Color(0xFFDDD6FE), style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = state.clockScale,
                            onValueChange = { state = state.copy(clockScale = it) },
                            valueRange = 0.5f..2.2f
                        )

                        // Color beads
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            depthColors.forEach { hex ->
                                val isSel = state.clockColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.3f), CircleShape)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .clickable { state = state.copy(clockColorHex = hex) }
                                )
                            }
                        }

                        // Fonts strip
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DayCalligraphyStyle.entries.forEach { st ->
                                val isSel = state.fontStyle == st
                                val fam = remember(st) {
                                    runCatching { FontFamily(Font(WidgetDrawHelper.resolveFontResId(st))) }.getOrDefault(FontFamily.Default)
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) Color(0xFF6D28D9).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (isSel) Color(0xFFA78BFA) else Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.clickable { state = state.copy(fontStyle = st) }
                                ) {
                                    Text(
                                        text = st.labelAr,
                                        fontFamily = fam,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Apply buttons: Lock | Home | Both
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            fun applyTo(which: Int, label: String) {
                                scope.launch {
                                    isApplying = true
                                    val full = DepthWallpaperEngine.composeDepthBitmap(context, state, targetW = 1080, targetH = 2400)
                                    val ok = DepthWallpaperEngine.applyWallpaper(context, full, which)
                                    full.recycle()
                                    isApplying = false
                                    Toast.makeText(
                                        context,
                                        if (ok) "تم تعيين خلفية العمق ($label) ✓" else "تعذر تعيين الخلفية",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            Button(
                                onClick = { applyTo(WallpaperManager.FLAG_LOCK, "شاشة القفل") },
                                enabled = !isApplying,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) { Text("شاشة القفل", fontSize = 11.sp, maxLines = 1) }
                            Button(
                                onClick = { applyTo(WallpaperManager.FLAG_SYSTEM, "الرئيسية") },
                                enabled = !isApplying,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) { Text("الرئيسية", fontSize = 11.sp, maxLines = 1) }
                            OutlinedButton(
                                onClick = { applyTo(WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM, "الاثنين") },
                                enabled = !isApplying,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) { Text("الاثنين", fontSize = 11.sp, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}
