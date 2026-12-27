package com.abuhaiba.widgets.ui.screens

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abuhaiba.widgets.data.AppGlobalSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CuratedWallpaper(
    val id: String,
    val titleAr: String,
    val colors: List<Color>
)

object WallpaperCatalog {
    val items = listOf(
        CuratedWallpaper("purple_floral", "أزرق بنفسجي ليلي", listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF4C1D95))),
        CuratedWallpaper("teal_abyss", "فيروزي أبو هيبة", listOf(Color(0xFF042F2E), Color(0xFF0F766E), Color(0xFF0284C7))),
        CuratedWallpaper("emerald_night", "زمردي عميق", listOf(Color(0xFF022C22), Color(0xFF065F46), Color(0xFF0D9488))),
        CuratedWallpaper("sunset_dusk", "غروب دافئ", listOf(Color(0xFF3B0764), Color(0xFF9D174D), Color(0xFFEA580C))),
        CuratedWallpaper("obsidian_slate", "أسود زجاجي", listOf(Color(0xFF090D16), Color(0xFF1E293B), Color(0xFF0F172A))),
        CuratedWallpaper("desert_gold", "ذهبي صحراوي", listOf(Color(0xFF1C1917), Color(0xFF78350F), Color(0xFFD97706)))
    )

    fun brushFor(id: String): Brush {
        val found = items.firstOrNull { it.id == id } ?: items.first()
        return Brush.linearGradient(found.colors)
    }
}

@Composable
fun WallpapersScreen(
    settings: AppGlobalSettings,
    onSelectPreviewWallpaper: (String) -> Unit,
    onPickCustomBackdrop: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDepthMaker by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    if (showDepthMaker) {
        com.abuhaiba.widgets.ui.components.DepthWallpaperDialog(
            onDismiss = { showDepthMaker = false }
        )
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onPickCustomBackdrop(uri.toString())
            Toast.makeText(context, "تم تعيين الصورة كخلفية معاينة في المحرر", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("الخلفيات والمظهر", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(
            "اختر خلفية للمعاينة الزجاجية أو اصنع خلفية عمق الساعة خلف الشخص",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB4AECB)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = { showDepthMaker = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("✨ صانع خلفيات العمق (الساعة خلف الشخص)", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { galleryPicker.launch(arrayOf("image/*")) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("اختيار صورة من المعرض للمعاينة", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            items(WallpaperCatalog.items, key = { it.id }) { wp ->
                val selected = settings.previewWallpaperId == wp.id && settings.customPreviewWallpaperPath == null
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.clickable { onSelectPreviewWallpaper(wp.id) }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .background(Brush.linearGradient(wp.colors))
                                .padding(10.dp)
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).size(22.dp)
                                )
                            }
                            Text(
                                wp.titleAr,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    val ok = applyGradientWallpaper(context, wp)
                                    Toast.makeText(
                                        context,
                                        if (ok) "تم تعيين الخلفية للشاشة الرئيسية" else "تعذر تعيين الخلفية",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                                .height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تعيين للهاتف", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private suspend fun applyGradientWallpaper(context: android.content.Context, wp: CuratedWallpaper): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 2400
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    wp.colors.map { it.toArgb() }.toIntArray(),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            WallpaperManager.getInstance(context).setBitmap(bmp)
            bmp.recycle()
            true
        }.getOrDefault(false)
    }
