package com.example.climacastai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class WeatherVisualType {
    SUNNY,
    CLOUDY,
    RAINY,
    SNOWY,
    STORMY,
    FOGGY
}

fun getWeatherVisualType(code: Int): WeatherVisualType = when (code) {
    0, 1 -> WeatherVisualType.SUNNY
    2, 3 -> WeatherVisualType.CLOUDY
    45, 48 -> WeatherVisualType.FOGGY
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> WeatherVisualType.RAINY
    71, 73, 75, 85, 86 -> WeatherVisualType.SNOWY
    95, 96, 99 -> WeatherVisualType.STORMY
    else -> WeatherVisualType.CLOUDY
}

@Composable
fun WeatherCanvasBackground(
    weatherCode: Int,
    modifier: Modifier = Modifier
) {
    val visualType = remember(weatherCode) { getWeatherVisualType(weatherCode) }
    val gradient = Brush.verticalGradient(
        colors = when (visualType) {
            WeatherVisualType.SUNNY -> listOf(Color(0xFF123A8C), Color(0xFF2563EB), Color(0xFF0F172A))
            WeatherVisualType.CLOUDY -> listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
            WeatherVisualType.RAINY -> listOf(Color(0xFF0B1120), Color(0xFF1E3A5F), Color(0xFF020617))
            WeatherVisualType.SNOWY -> listOf(Color(0xFF243B53), Color(0xFF64748B), Color(0xFF172554))
            WeatherVisualType.STORMY -> listOf(Color(0xFF020617), Color(0xFF312E81), Color(0xFF111827))
            WeatherVisualType.FOGGY -> listOf(Color(0xFF334155), Color(0xFF64748B), Color(0xFF1F2937))
        }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    )
}
