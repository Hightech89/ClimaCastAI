package com.example.climacastai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.climacastai.data.DailyForecastData
import com.example.climacastai.data.HourlyForecastData
import java.util.Locale

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0x1F2A3047) // Glassmorphic translucent dark background
        ),
        border = BorderStroke(1.2.dp, Color(0x2BFFFFFF)), // White edge reflection
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun CustomWeatherIcon(
    weatherCode: Int,
    modifier: Modifier = Modifier
) {
    val visualType = getWeatherVisualType(weatherCode)
    
    Canvas(modifier = modifier.size(48.dp)) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)

        when (visualType) {
            WeatherVisualType.SUNNY -> {
                // Sun body
                drawCircle(
                    color = Color(0xFFF59E0B),
                    radius = w * 0.28f,
                    center = center
                )
                // Rays
                val numRays = 8
                val innerRadius = w * 0.35f
                val outerRadius = w * 0.48f
                for (i in 0 until numRays) {
                    val angle = (i * 360f / numRays) * (Math.PI / 180f)
                    val start = Offset(
                        (center.x + Math.cos(angle) * innerRadius).toFloat(),
                        (center.y + Math.sin(angle) * innerRadius).toFloat()
                    )
                    val end = Offset(
                        (center.x + Math.cos(angle) * outerRadius).toFloat(),
                        (center.y + Math.sin(angle) * outerRadius).toFloat()
                    )
                    drawLine(
                        color = Color(0xFFFBBF24),
                        start = start,
                        end = end,
                        strokeWidth = 3f
                    )
                }
            }
            WeatherVisualType.CLOUDY, WeatherVisualType.FOGGY -> {
                // Cloud shape
                val path = Path().apply {
                    moveTo(w * 0.25f, h * 0.70f)
                    // Bottom line
                    lineTo(w * 0.75f, h * 0.70f)
                    // Right puff
                    cubicTo(w * 0.85f, h * 0.70f, w * 0.90f, h * 0.55f, w * 0.80f, h * 0.45f)
                    // Top puff
                    cubicTo(w * 0.80f, h * 0.25f, w * 0.50f, h * 0.20f, w * 0.45f, h * 0.35f)
                    // Left puff
                    cubicTo(w * 0.35f, h * 0.30f, w * 0.15f, h * 0.40f, w * 0.20f, h * 0.55f)
                    cubicTo(w * 0.15f, h * 0.60f, w * 0.15f, h * 0.70f, w * 0.25f, h * 0.70f)
                    close()
                }
                drawPath(path = path, color = Color(0xFFD1D5DB)) // Light Gray Cloud
                if (visualType == WeatherVisualType.FOGGY) {
                    drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.18f, h * 0.76f), Offset(w * 0.82f, h * 0.76f), strokeWidth = 2f)
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(w * 0.28f, h * 0.86f), Offset(w * 0.72f, h * 0.86f), strokeWidth = 2f)
                }
            }
            WeatherVisualType.RAINY -> {
                // Cloud
                val path = Path().apply {
                    moveTo(w * 0.25f, h * 0.60f)
                    lineTo(w * 0.75f, h * 0.60f)
                    cubicTo(w * 0.85f, h * 0.60f, w * 0.90f, h * 0.45f, w * 0.80f, h * 0.35f)
                    cubicTo(w * 0.80f, h * 0.15f, w * 0.50f, h * 0.10f, w * 0.45f, h * 0.25f)
                    cubicTo(w * 0.35f, h * 0.20f, w * 0.15f, h * 0.30f, w * 0.20f, h * 0.45f)
                    cubicTo(w * 0.15f, h * 0.50f, w * 0.15f, h * 0.60f, w * 0.25f, h * 0.60f)
                    close()
                }
                drawPath(path = path, color = Color(0xFF9CA3AF)) // Slate Gray Cloud
                
                // Rain drops
                val rainY = h * 0.70f
                val rainLen = h * 0.15f
                drawLine(Color(0xFF60A5FA), Offset(w * 0.35f, rainY), Offset(w * 0.32f, rainY + rainLen), strokeWidth = 2.5f)
                drawLine(Color(0xFF60A5FA), Offset(w * 0.50f, rainY), Offset(w * 0.47f, rainY + rainLen), strokeWidth = 2.5f)
                drawLine(Color(0xFF60A5FA), Offset(w * 0.65f, rainY), Offset(w * 0.62f, rainY + rainLen), strokeWidth = 2.5f)
            }
            WeatherVisualType.SNOWY -> {
                // Snowflake star representation
                val numSpokes = 6
                for (i in 0 until numSpokes) {
                    val angle = (i * 360f / numSpokes) * (Math.PI / 180f)
                    val end = Offset(
                        (center.x + Math.cos(angle) * (w * 0.40f)).toFloat(),
                        (center.y + Math.sin(angle) * (w * 0.40f)).toFloat()
                    )
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = center,
                        end = end,
                        strokeWidth = 3f
                    )
                    
                    // Cross branches
                    val midPoint = Offset(
                        (center.x + Math.cos(angle) * (w * 0.22f)).toFloat(),
                        (center.y + Math.sin(angle) * (w * 0.22f)).toFloat()
                    )
                    val branchAngle1 = angle + Math.PI / 4.0
                    val branchAngle2 = angle - Math.PI / 4.0
                    val branchLen = w * 0.10f
                    
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = midPoint,
                        end = Offset(
                            (midPoint.x + Math.cos(branchAngle1) * branchLen).toFloat(),
                            (midPoint.y + Math.sin(branchAngle1) * branchLen).toFloat()
                        ),
                        strokeWidth = 2.5f
                    )
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = midPoint,
                        end = Offset(
                            (midPoint.x + Math.cos(branchAngle2) * branchLen).toFloat(),
                            (midPoint.y + Math.sin(branchAngle2) * branchLen).toFloat()
                        ),
                        strokeWidth = 2.5f
                    )
                }
            }
            WeatherVisualType.STORMY -> {
                // Cloud
                val path = Path().apply {
                    moveTo(w * 0.25f, h * 0.60f)
                    lineTo(w * 0.75f, h * 0.60f)
                    cubicTo(w * 0.85f, h * 0.60f, w * 0.90f, h * 0.45f, w * 0.80f, h * 0.35f)
                    cubicTo(w * 0.80f, h * 0.15f, w * 0.50f, h * 0.10f, w * 0.45f, h * 0.25f)
                    cubicTo(w * 0.35f, h * 0.20f, w * 0.15f, h * 0.30f, w * 0.20f, h * 0.45f)
                    cubicTo(w * 0.15f, h * 0.50f, w * 0.15f, h * 0.60f, w * 0.25f, h * 0.60f)
                    close()
                }
                drawPath(path = path, color = Color(0xFF4B5563)) // Dark Cloud
                
                // Lightning Bolt
                val boltPath = Path().apply {
                    moveTo(w * 0.55f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.72f)
                    lineTo(w * 0.52f, h * 0.72f)
                    lineTo(w * 0.40f, h * 0.95f)
                    lineTo(w * 0.62f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.68f)
                    close()
                }
                drawPath(path = boltPath, color = Color(0xFFFDE047)) // Yellow Lightning
            }
        }
    }
}

@Composable
fun WeatherMetricCard(
    label: String,
    value: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = label,
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(modifier = Modifier.size(28.dp)) {
                icon()
            }
        }
    }
}

@Composable
fun HourlyForecastRow(
    hourly: List<HourlyForecastData>,
    isCelsius: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "Hourly Forecast",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        
        LazyRow(
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(hourly) { hour ->
                val formattedTemp = if (isCelsius) {
                    "${hour.temperature.toInt()}°"
                } else {
                    "${(hour.temperature * 9/5 + 32).toInt()}°"
                }
                
                GlassCard(
                    modifier = Modifier.width(75.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = hour.time,
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CustomWeatherIcon(
                            weatherCode = hour.weatherCode,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = formattedTemp,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyForecastColumn(
    daily: List<DailyForecastData>,
    isCelsius: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "7-Day Forecast",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        
        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                daily.forEachIndexed { index, day ->
                    val minTempStr = if (isCelsius) "${day.tempMin.toInt()}°" else "${(day.tempMin * 9/5 + 32).toInt()}°"
                    val maxTempStr = if (isCelsius) "${day.tempMax.toInt()}°" else "${(day.tempMax * 9/5 + 32).toInt()}°"
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Day Label
                        Text(
                            text = day.date,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(80.dp)
                        )
                        
                        // Precipitation Prob
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.width(50.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            if (day.precipitationProbability > 10) {
                                Text(
                                    text = "${day.precipitationProbability}%",
                                    color = Color(0xFF60A5FA),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "-",
                                    color = Color.DarkGray,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        
                        // Icon
                        CustomWeatherIcon(
                            weatherCode = day.weatherCode,
                            modifier = Modifier.size(24.dp)
                        )
                        
                        Spacer(modifier = Modifier.weight(1f))
                        
                        // Min Temp
                        Text(
                            text = minTempStr,
                            color = Color.LightGray,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.width(36.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                        
                        // Temp Bar representation (premium slide bar look)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .width(70.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .clickable(enabled = false) {}
                        ) {
                            // Draw simple canvas line for visual slider
                            Canvas(modifier = Modifier.fillMaxWidth()) {
                                drawLine(
                                    color = Color(0x33FFFFFF),
                                    start = Offset(0f, size.height/2),
                                    end = Offset(size.width, size.height/2),
                                    strokeWidth = size.height,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFF6366F1), // Indigo
                                    start = Offset(size.width * 0.25f, size.height/2),
                                    end = Offset(size.width * 0.85f, size.height/2),
                                    strokeWidth = size.height,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                            }
                        }
                        
                        // Max Temp
                        Text(
                            text = maxTempStr,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(36.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

// Custom simple drawings for metric icons to keep design cohesive
@Composable
fun WindIcon(color: Color = Color.White) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.35f)
            lineTo(size.width * 0.70f, size.height * 0.35f)
            cubicTo(size.width * 0.85f, size.height * 0.35f, size.width * 0.85f, size.height * 0.20f, size.width * 0.70f, size.height * 0.20f)
            
            moveTo(size.width * 0.10f, size.height * 0.50f)
            lineTo(size.width * 0.80f, size.height * 0.50f)
            cubicTo(size.width * 0.95f, size.height * 0.50f, size.width * 0.95f, size.height * 0.65f, size.width * 0.80f, size.height * 0.65f)
        }
        drawPath(path = path, color = color, style = Stroke(width = 2.5f))
    }
}

@Composable
fun HumidityIcon(color: Color = Color.White) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.15f)
            cubicTo(size.width * 0.8f, size.height * 0.5f, size.width * 0.8f, size.height * 0.85f, size.width * 0.5f, size.height * 0.85f)
            cubicTo(size.width * 0.2f, size.height * 0.85f, size.width * 0.2f, size.height * 0.5f, size.width * 0.5f, size.height * 0.15f)
        }
        drawPath(path = path, color = color)
    }
}

@Composable
fun PressureIcon(color: Color = Color.White) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width/2f, size.height/2f)
        val r = size.minDimension * 0.40f
        drawCircle(
            color = color,
            radius = r,
            center = center,
            style = Stroke(width = 2.5f)
        )
        // Dial hand
        drawLine(
            color = Color(0xFFEF4444), // Red dial hand
            start = center,
            end = Offset(center.x + r * 0.5f, center.y - r * 0.4f),
            strokeWidth = 3f
        )
    }
}

@Composable
fun UVIcon(color: Color = Color.White) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width/2f, size.height/2f)
        val r = size.minDimension * 0.25f
        drawCircle(
            color = color,
            radius = r,
            center = center
        )
        val numRays = 8
        for (i in 0 until numRays) {
            val angle = (i * 360f / numRays) * (Math.PI / 180f)
            drawLine(
                color = color,
                start = Offset((center.x + Math.cos(angle) * (r * 1.3f)).toFloat(), (center.y + Math.sin(angle) * (r * 1.3f)).toFloat()),
                end = Offset((center.x + Math.cos(angle) * (r * 1.8f)).toFloat(), (center.y + Math.sin(angle) * (r * 1.8f)).toFloat()),
                strokeWidth = 2.5f
            )
        }
    }
}
