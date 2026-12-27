package com.abuhaiba.widgets.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private enum class WeatherLayer(val labelAr: String, val windyParam: String) {
    RAIN("مطر وسحب", "rain"),
    WIND("رياح", "wind"),
    TEMP("حرارة", "temp")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WeatherMapDialog(
    cityNameAr: String,
    latitude: Double,
    longitude: Double,
    onDismiss: () -> Unit
) {
    var layer by remember { mutableStateOf(WeatherLayer.RAIN) }
    val mapUrl = remember(latitude, longitude, layer) {
        "https://embed.windy.com/embed2.html" +
            "?lat=$latitude&lon=$longitude" +
            "&detailLat=$latitude&detailLon=$longitude" +
            "&width=650&height=450&zoom=7" +
            "&level=surface&overlay=${layer.windyParam}" +
            "&product=ecmwf&menu=&message=true&marker=true" +
            "&calendar=now&pressure=&type=map&location=coordinates" +
            "&detail=&metricWind=km%2Fh&metricTemp=%C2%B0C&radarRange=-1"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF141221),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "خريطة الطقس — $cityNameAr",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "مباشر عبر Windy • حرّك الخريطة أو بدّل الطبقة",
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherLayer.entries.forEach { wl ->
                        FilterChip(
                            selected = layer == wl,
                            onClick = { layer = wl },
                            label = { Text(wl.labelAr) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = WebViewClient()
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            loadUrl(mapUrl)
                        }
                    },
                    update = { webView ->
                        if (webView.url != mapUrl) {
                            webView.loadUrl(mapUrl)
                        }
                    }
                )
            }
        }
    }
}
