package com.example.climacastai.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.climacastai.data.LocationInfo
import com.example.climacastai.ui.components.GlassCard
import com.example.climacastai.ui.main.MainScreenViewModel
import org.json.JSONObject

@Composable
fun RadarScreen(
    viewModel: MainScreenViewModel,
    modifier: Modifier = Modifier
) {
    val activeLocation by viewModel.activeLocation.collectAsState()
    val hasActiveLocation by viewModel.hasActiveLocation.collectAsState()
    val radarLocation = if (hasActiveLocation) activeLocation else LocationInfo(
        name = "United States",
        latitude = 39.8283,
        longitude = -98.5795,
        country = "United States"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF111827))
                )
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(text = "Radar", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (hasActiveLocation) activeLocation.shortDisplayName else "Choose a location on Home to center radar",
                color = Color.LightGray,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                RainViewerRadarMap(
                    location = radarLocation,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFF38BDF8))
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(horizontal = 5.dp))
                    Text(
                        text = "Pan, pinch, or use the map controls. Radar frames come from RainViewer and update over the network.",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RainViewerRadarMap(
    location: LocationInfo,
    modifier: Modifier = Modifier
) {
    val locationLabel = location.shortDisplayName
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.rgb(2, 6, 23))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                loadDataWithBaseURL(
                    "https://climacast.local/",
                    radarHtml(location.latitude, location.longitude, locationLabel),
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { webView ->
            val script = "window.ClimaCastRadar && window.ClimaCastRadar.setLocation(" +
                "${location.latitude}, ${location.longitude}, ${JSONObject.quote(locationLabel)});"
            webView.evaluateJavascript(script, null)
        }
    )
}

private fun radarHtml(latitude: Double, longitude: Double, locationLabel: String): String {
    val safeLabel = JSONObject.quote(locationLabel)
    val displayLabel = locationLabel
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    return """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no"/>
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { width: 100%; height: 100%; margin: 0; background: #020617; }
            body { color: #fff; font-family: system-ui, -apple-system, Segoe UI, sans-serif; }
            .leaflet-control-attribution { background: rgba(2,6,23,.72); color: #cbd5e1; }
            .leaflet-control-attribution a { color: #93c5fd; }
            .panel {
              position: absolute; left: 12px; right: 12px; bottom: 12px; z-index: 500;
              display: flex; align-items: center; gap: 10px; padding: 10px 12px;
              border: 1px solid rgba(255,255,255,.14); border-radius: 16px;
              background: rgba(2,6,23,.82); backdrop-filter: blur(10px);
              box-shadow: 0 16px 40px rgba(0,0,0,.38);
            }
            button {
              color: white; background: #2563eb; border: 0; border-radius: 999px;
              font-weight: 700; padding: 8px 12px;
            }
            .meta { min-width: 0; flex: 1; }
            .title { font-size: 13px; font-weight: 800; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
            .sub { color: #cbd5e1; font-size: 11px; margin-top: 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
            .loading {
              position: absolute; inset: 0; z-index: 450; display: grid; place-items: center;
              color: #cbd5e1; background: linear-gradient(180deg, #020617, #0f172a);
              font-size: 13px;
            }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <div id="loading" class="loading">Loading radar...</div>
          <div class="panel">
            <button id="play">Pause</button>
            <div class="meta">
              <div id="title" class="title">Radar near $displayLabel</div>
              <div id="frame" class="sub">RainViewer animation</div>
            </div>
          </div>
          <script>
            const initialLat = $latitude;
            const initialLon = $longitude;
            const map = L.map('map', { zoomControl: true, attributionControl: true }).setView([initialLat, initialLon], 7);
            L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
              maxZoom: 19,
              attribution: '&copy; OpenStreetMap &copy; CARTO'
            }).addTo(map);

            const marker = L.circleMarker([initialLat, initialLon], {
              radius: 7, color: '#ffffff', weight: 3, fillColor: '#38bdf8', fillOpacity: 1
            }).addTo(map).bindPopup($safeLabel);

            let frames = [];
            let radarLayer = null;
            let frameIndex = 0;
            let playing = true;
            let timer = null;

            function setFrame(index) {
              if (!frames.length) return;
              frameIndex = (index + frames.length) % frames.length;
              const frame = frames[frameIndex];
              if (radarLayer) map.removeLayer(radarLayer);
              radarLayer = L.tileLayer('https://tilecache.rainviewer.com' + frame.path + '/256/{z}/{x}/{y}/2/1_1.png', {
                tileSize: 256,
                opacity: 0.72,
                zIndex: 10,
                attribution: 'Radar &copy; RainViewer'
              }).addTo(map);
              const time = new Date(frame.time * 1000);
              document.getElementById('frame').textContent = 'Frame ' + (frameIndex + 1) + ' of ' + frames.length + ' - ' + time.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
            }

            function startPlayback() {
              clearInterval(timer);
              timer = setInterval(() => {
                if (playing && frames.length) setFrame(frameIndex + 1);
              }, 850);
            }

            document.getElementById('play').addEventListener('click', () => {
              playing = !playing;
              document.getElementById('play').textContent = playing ? 'Pause' : 'Play';
            });

            fetch('https://api.rainviewer.com/public/weather-maps.json')
              .then(response => response.json())
              .then(data => {
                frames = [...(data.radar.past || []), ...(data.radar.nowcast || [])];
                document.getElementById('loading').style.display = 'none';
                setFrame(frames.length > 4 ? frames.length - 4 : 0);
                startPlayback();
              })
              .catch(() => {
                document.getElementById('loading').textContent = 'Radar is unavailable. Check your network connection.';
              });

            window.ClimaCastRadar = {
              setLocation: function(lat, lon, label) {
                marker.setLatLng([lat, lon]).bindPopup(label);
                document.getElementById('title').textContent = 'Radar near ' + label;
                map.setView([lat, lon], Math.max(map.getZoom(), 7), { animate: true });
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
