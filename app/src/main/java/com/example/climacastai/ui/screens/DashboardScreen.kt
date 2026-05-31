package com.example.climacastai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.climacastai.data.HourlyForecastData
import com.example.climacastai.data.LocationInfo
import com.example.climacastai.data.WeatherData
import com.example.climacastai.recommendations.RecommendationPriority
import com.example.climacastai.recommendations.WeatherRecommendation
import com.example.climacastai.recommendations.WeatherRecommendationEngine
import com.example.climacastai.ui.components.CustomWeatherIcon
import com.example.climacastai.ui.components.GlassCard
import com.example.climacastai.ui.components.HumidityIcon
import com.example.climacastai.ui.components.PressureIcon
import com.example.climacastai.ui.components.UVIcon
import com.example.climacastai.ui.components.WeatherCanvasBackground
import com.example.climacastai.ui.components.WeatherMetricCard
import com.example.climacastai.ui.components.WindIcon
import com.example.climacastai.ui.main.MainScreenViewModel
import com.example.climacastai.ui.main.SearchUiState
import com.example.climacastai.ui.main.WeatherUiState
import java.util.Locale
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainScreenViewModel,
    onOpenRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val weatherState by viewModel.weatherState.collectAsState()
    val isCelsius by viewModel.isCelsius.collectAsState()
    val isMetricWind by viewModel.isMetricWind.collectAsState()
    val gpsLoading by viewModel.gpsLoading.collectAsState()
    val activeLocation by viewModel.activeLocation.collectAsState()
    val hasActiveLocation by viewModel.hasActiveLocation.collectAsState()

    var showLocationSheet by rememberSaveable { mutableStateOf(false) }
    var attemptedInitialLocation by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.gpsError.collectLatest { errorMsg ->
            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            viewModel.fetchGpsLocation(context)
        } else {
            Toast.makeText(context, "Location permission denied. Choose a city manually when ready.", Toast.LENGTH_LONG).show()
        }
    }

    fun requestCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.fetchGpsLocation(context)
        } else {
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    LaunchedEffect(hasActiveLocation) {
        if (!hasActiveLocation && !attemptedInitialLocation) {
            attemptedInitialLocation = true
            requestCurrentLocation()
        }
    }

    val activeWeatherCode = remember(weatherState) {
        when (val state = weatherState) {
            is WeatherUiState.Success -> state.data.currentWeather.weatherCode
            else -> 0
        }
    }

    if (showLocationSheet) {
        ModalBottomSheet(onDismissRequest = { showLocationSheet = false }) {
            LocationSelectorSheet(
                viewModel = viewModel,
                activeLocation = activeLocation,
                gpsLoading = gpsLoading,
                onUseCurrentLocation = {
                    requestCurrentLocation()
                    showLocationSheet = false
                },
                onLocationSelected = { showLocationSheet = false }
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        WeatherCanvasBackground(weatherCode = activeWeatherCode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            LocationHeader(
                activeLocation = activeLocation,
                hasActiveLocation = hasActiveLocation,
                gpsLoading = gpsLoading,
                onClick = { showLocationSheet = true }
            )

            Spacer(modifier = Modifier.height(18.dp))

            when (val state = weatherState) {
                is WeatherUiState.Loading -> LoadingWeather()
                is WeatherUiState.Error -> ErrorWeather(
                    message = state.throwable.localizedMessage ?: "Unknown network error",
                    onRetry = { viewModel.selectActiveLocation(activeLocation) }
                )
                is WeatherUiState.Success -> HomeWeatherContent(
                    weatherData = state.data,
                    isCelsius = isCelsius,
                    isMetricWind = isMetricWind,
                    onOpenRadar = onOpenRadar
                )
            }
        }
    }
}

@Composable
private fun HomeWeatherContent(
    weatherData: WeatherData,
    isCelsius: Boolean,
    isMetricWind: Boolean,
    onOpenRadar: () -> Unit
) {
    CurrentWeatherCard(weatherData = weatherData, isCelsius = isCelsius)

    Spacer(modifier = Modifier.height(16.dp))

    NextSixHoursRow(
        hourly = weatherData.hourlyForecast.take(6),
        isCelsius = isCelsius
    )

    Spacer(modifier = Modifier.height(16.dp))

    RadarPreviewCard(
        locationName = weatherData.locationName,
        onClick = onOpenRadar
    )

    Spacer(modifier = Modifier.height(20.dp))

    RecommendationSection(
        summary = WeatherRecommendationEngine.oneLineSummary(weatherData, isCelsius),
        recommendations = WeatherRecommendationEngine.generate(weatherData, isCelsius)
    )

    Spacer(modifier = Modifier.height(20.dp))

    DetailedMetricsSection(
        weatherData = weatherData,
        isMetricWind = isMetricWind
    )

    Spacer(modifier = Modifier.height(28.dp))
}

@Composable
private fun RadarPreviewCard(
    locationName: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, Color(0x3348CAE4), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Live radar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "RainViewer playback near $locationName",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            Text(text = "Open", color = Color(0xFFA5B4FC), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CurrentWeatherCard(
    weatherData: WeatherData,
    isCelsius: Boolean
) {
    val current = weatherData.currentWeather
    val temp = formatTemp(current.temperature, isCelsius)
    val feels = formatTemp(current.apparentTemperature, isCelsius)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            CustomWeatherIcon(weatherCode = current.weatherCode, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = temp, color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light)
                Text(
                    text = WeatherRecommendationEngine.conditionName(current.weatherCode),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(text = "Feels like $feels", color = Color.LightGray, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun DetailedMetricsSection(
    weatherData: WeatherData,
    isMetricWind: Boolean
) {
    val current = weatherData.currentWeather
    val airQuality = weatherData.airQuality
    val wind = if (isMetricWind) "${formatOne(current.windSpeed)} km/h" else "${formatOne(current.windSpeed * 0.621371)} mph"

    Text(
        text = "Details",
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            WeatherMetricCard("Humidity", "${current.humidity}%", { HumidityIcon() }, Modifier.weight(1f))
            Spacer(modifier = Modifier.width(10.dp))
            WeatherMetricCard("Wind", wind, { WindIcon() }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            WeatherMetricCard(
                label = "UV",
                value = airQuality?.uvIndex?.let { "${formatOne(it)} (${uvCategory(it)})" } ?: "Unavailable",
                icon = { UVIcon() },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            WeatherMetricCard("Pressure", "${current.pressure.toInt()} hPa", { PressureIcon() }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            WeatherMetricCard(
                label = "PM2.5",
                value = airQuality?.pm25?.let { "${formatOne(it)} ug/m3" } ?: "Unavailable",
                icon = { HumidityIcon() },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            WeatherMetricCard(
                label = "Pollen",
                value = airQuality?.highestPollen?.let { "${formatOne(it)} grains/m3" } ?: "Unavailable",
                icon = { UVIcon() },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RecommendationSection(
    summary: String,
    recommendations: List<WeatherRecommendation>
) {
    Text(
        text = "What to do today",
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(text = summary, color = Color.White, fontSize = 14.sp, lineHeight = 19.sp)
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            recommendations.forEach { recommendation ->
                RecommendationRow(recommendation)
            }
        }
    }
}

@Composable
private fun RecommendationRow(recommendation: WeatherRecommendation) {
    val accent = when (recommendation.priority) {
        RecommendationPriority.NORMAL -> Color(0xFF93C5FD)
        RecommendationPriority.CAUTION -> Color(0xFFFBBF24)
        RecommendationPriority.ALERT -> Color(0xFFF87171)
    }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x10FFFFFF))
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(accent)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = recommendation.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = recommendation.body, color = Color.LightGray, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun NextSixHoursRow(
    hourly: List<HourlyForecastData>,
    isCelsius: Boolean
) {
    Text(
        text = "Next 6 hours",
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(hourly) { hour ->
            GlassCard(modifier = Modifier.width(92.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(text = hour.time, color = Color.LightGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomWeatherIcon(weatherCode = hour.weatherCode, modifier = Modifier.size(30.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = formatTemp(hour.temperature, isCelsius), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = WeatherRecommendationEngine.conditionName(hour.weatherCode),
                        color = Color.Gray,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LocationHeader(
    activeLocation: LocationInfo,
    hasActiveLocation: Boolean,
    gpsLoading: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Place, contentDescription = "Active Location", tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (hasActiveLocation) activeLocation.shortDisplayName else "Choose location",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "v", color = Color.LightGray, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (!hasActiveLocation) {
                    Text(text = "Tap to search or use your current location", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
        if (gpsLoading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun LocationSelectorSheet(
    viewModel: MainScreenViewModel,
    activeLocation: LocationInfo,
    gpsLoading: Boolean,
    onUseCurrentLocation: () -> Unit,
    onLocationSelected: () -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val savedLocations by viewModel.savedLocations.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(text = "Choose location", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x1A6366F1))
                .border(1.dp, Color(0x336366F1), RoundedCornerShape(16.dp))
                .clickable(onClick = onUseCurrentLocation)
                .padding(14.dp)
        ) {
            if (gpsLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Place, contentDescription = "Use current location", tint = Color(0xFFA5B4FC))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = "Use Current Location", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search city", color = Color.Gray) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search city", tint = Color.LightGray) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = Color.LightGray)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF6366F1),
                unfocusedBorderColor = Color(0x33FFFFFF),
                focusedContainerColor = Color(0x1F1E293B),
                unfocusedContainerColor = Color(0x0DFFFFFF)
            ),
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (searchQuery.isNotBlank()) {
            SearchResults(
                searchState = searchState,
                savedLocations = savedLocations,
                activeLocation = activeLocation,
                viewModel = viewModel,
                onLocationSelected = onLocationSelected
            )
        } else {
            SavedLocations(
                savedLocations = savedLocations,
                activeLocation = activeLocation,
                viewModel = viewModel,
                onLocationSelected = onLocationSelected
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SearchResults(
    searchState: SearchUiState,
    savedLocations: List<LocationInfo>,
    activeLocation: LocationInfo,
    viewModel: MainScreenViewModel,
    onLocationSelected: () -> Unit
) {
    when (searchState) {
        SearchUiState.Idle -> Unit
        SearchUiState.Loading -> {
            Box(modifier = Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF6366F1))
            }
        }
        is SearchUiState.Error -> {
            Text(text = "City search failed: ${searchState.throwable.localizedMessage}", color = Color(0xFFFCA5A5), fontSize = 13.sp)
        }
        is SearchUiState.Success -> {
            if (searchState.list.isEmpty()) {
                Text(text = "No matching cities found.", color = Color.LightGray, fontSize = 13.sp)
            } else {
                searchState.list.forEach { location ->
                    val isSaved = savedLocations.any { isSameLocation(it, location) }
                    LocationRow(
                        location = location,
                        isActive = isSameLocation(activeLocation, location),
                        isSaved = isSaved,
                        onSelect = {
                            viewModel.selectActiveLocation(location)
                            viewModel.addSavedCity(location)
                            viewModel.updateSearchQuery("")
                            onLocationSelected()
                        },
                        onToggleSaved = {
                            if (isSaved) viewModel.removeSavedCity(location) else viewModel.addSavedCity(location)
                        },
                        canDelete = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedLocations(
    savedLocations: List<LocationInfo>,
    activeLocation: LocationInfo,
    viewModel: MainScreenViewModel,
    onLocationSelected: () -> Unit
) {
    Text(text = "Saved locations", color = Color(0xFFA5B4FC), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    Spacer(modifier = Modifier.height(8.dp))
    if (savedLocations.isEmpty()) {
        Text(text = "No saved cities yet.", color = Color.LightGray, fontSize = 13.sp)
    } else {
        savedLocations.forEach { location ->
            LocationRow(
                location = location,
                isActive = isSameLocation(activeLocation, location),
                isSaved = true,
                onSelect = {
                    viewModel.selectActiveLocation(location)
                    onLocationSelected()
                },
                onToggleSaved = { viewModel.removeSavedCity(location) },
                canDelete = savedLocations.size > 1
            )
        }
    }
}

@Composable
private fun LocationRow(
    location: LocationInfo,
    isActive: Boolean,
    isSaved: Boolean,
    onSelect: () -> Unit,
    onToggleSaved: () -> Unit,
    canDelete: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) Color(0x1A6366F1) else Color(0x0DFFFFFF))
            .border(1.dp, if (isActive) Color(0x666366F1) else Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Place, contentDescription = "Location", tint = if (isActive) Color(0xFFA5B4FC) else Color.LightGray)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = location.shortDisplayName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (isActive) Text(text = "Active", color = Color(0xFFA5B4FC), fontSize = 11.sp)
            }
        }
        IconButton(onClick = onToggleSaved) {
            Icon(
                imageVector = when {
                    canDelete -> Icons.Default.Delete
                    isSaved -> Icons.Default.Check
                    else -> Icons.Default.Add
                },
                contentDescription = "Save location",
                tint = when {
                    canDelete -> Color(0xFFFCA5A5)
                    isSaved -> Color(0xFF10B981)
                    else -> Color.White
                }
            )
        }
    }
}

@Composable
private fun LoadingWeather() {
    Box(modifier = Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Loading weather...", color = Color.White)
        }
    }
}

@Composable
private fun ErrorWeather(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
        GlassCard(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Info, contentDescription = "Error", tint = Color.Red, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Error Loading Weather Data", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = message, color = Color.LightGray, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF6366F1))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Retry", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun isSameLocation(first: LocationInfo, second: LocationInfo): Boolean =
    first.latitude == second.latitude && first.longitude == second.longitude

private fun uvCategory(value: Double): String = when {
    value < 3.0 -> "Low"
    value < 6.0 -> "Moderate"
    value < 8.0 -> "High"
    value < 11.0 -> "Very High"
    else -> "Extreme"
}

private fun formatTemp(temp: Double, isCelsius: Boolean): String =
    if (isCelsius) "${temp.toInt()}\u00B0" else "${(temp * 9 / 5 + 32).toInt()}\u00B0"

private fun formatOne(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)
