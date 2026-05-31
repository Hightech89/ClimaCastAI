package com.example.climacastai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.climacastai.ui.components.GlassCard
import com.example.climacastai.ui.main.MainScreenViewModel

@Composable
fun SettingsScreen(
    viewModel: MainScreenViewModel,
    modifier: Modifier = Modifier
) {
    val isCelsius by viewModel.isCelsius.collectAsState()
    val isMetricWind by viewModel.isMetricWind.collectAsState()
    val dataMode by viewModel.dataMode.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(text = "Settings", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(text = "Configure units and weather data source", color = Color.LightGray, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(24.dp))

        SectionLabel("WEATHER UNITS")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Temperature Scale", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = if (isCelsius) "Celsius (\u00B0C)" else "Fahrenheit (\u00B0F)", color = Color.LightGray, fontSize = 12.sp)
                }
                Switch(
                    checked = isCelsius,
                    onCheckedChange = { viewModel.toggleCelsius(it) },
                    colors = switchColors()
                )
            }

            DividerLine()

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Wind Speed Unit", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = if (isMetricWind) "Kilometers per hour (km/h)" else "Miles per hour (mph)", color = Color.LightGray, fontSize = 12.sp)
                }
                Switch(
                    checked = isMetricWind,
                    onCheckedChange = { viewModel.toggleMetricWind(it) },
                    colors = switchColors()
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        SectionLabel("DATA SOURCE")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            val modes = listOf("Live API", "Mock Simulator")
            modes.forEachIndexed { index, modeName ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.updateDataMode(modeName) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    RadioButton(
                        selected = dataMode == modeName,
                        onClick = { viewModel.updateDataMode(modeName) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Color(0xFF6366F1),
                            unselectedColor = Color.Gray
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = modeName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (modeName == "Live API") {
                                "Uses live Open-Meteo forecast and environmental data."
                            } else {
                                "Uses deterministic sample weather for offline UI testing."
                            },
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }

                if (index < modes.size - 1) DividerLine()
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color(0xFFA5B4FC),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun DividerLine() {
    Spacer(modifier = Modifier.height(12.dp))
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0x1AFFFFFF))
    )
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun switchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color(0xFF6366F1),
    checkedTrackColor = Color(0x666366F1),
    uncheckedThumbColor = Color.Gray,
    uncheckedTrackColor = Color.DarkGray
)
