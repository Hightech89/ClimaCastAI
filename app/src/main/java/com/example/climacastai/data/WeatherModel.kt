package com.example.climacastai.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Domain Models

@Serializable
data class LocationInfo(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
    val countryCode: String? = null
) {
    val displayName: String
        get() = buildString {
            append(name)
            if (!admin1.isNullOrBlank()) append(", $admin1")
            if (!country.isNullOrBlank()) append(", $country")
        }

    val shortDisplayName: String
        get() = buildString {
            append(name.ifBlank { "Choose location" })
            val region = admin1?.takeIf { it.isNotBlank() } ?: country?.takeIf { it.isNotBlank() }
            if (!region.isNullOrBlank()) append(", $region")
        }
}

@Serializable
data class WeatherData(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val currentWeather: CurrentWeatherData,
    val hourlyForecast: List<HourlyForecastData>,
    val dailyForecast: List<DailyForecastData>,
    val airQuality: AirQualityData? = null
)

@Serializable
data class CurrentWeatherData(
    val temperature: Double,
    val humidity: Int,
    val apparentTemperature: Double,
    val precipitation: Double,
    val windSpeed: Double,
    val weatherCode: Int,
    val pressure: Double
)

@Serializable
data class HourlyForecastData(
    val time: String, // format: "HH:mm"
    val temperature: Double,
    val weatherCode: Int
)

@Serializable
data class DailyForecastData(
    val date: String, // format: "yyyy-MM-dd" or "EEEE" (Day name)
    val tempMax: Double,
    val tempMin: Double,
    val weatherCode: Int,
    val precipitationProbability: Int
)

@Serializable
data class AirQualityData(
    val pm10: Double? = null,
    val pm25: Double? = null,
    val ozone: Double? = null,
    val uvIndex: Double? = null,
    val alderPollen: Double? = null,
    val birchPollen: Double? = null,
    val grassPollen: Double? = null,
    val mugwortPollen: Double? = null,
    val olivePollen: Double? = null,
    val ragweedPollen: Double? = null
) {
    val highestPollen: Double?
        get() = listOfNotNull(
            alderPollen,
            birchPollen,
            grassPollen,
            mugwortPollen,
            olivePollen,
            ragweedPollen
        ).maxOrNull()
}

// API DTO Models (Open-Meteo API response formats)

@Serializable
data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val current: OpenMeteoCurrent? = null,
    val hourly: OpenMeteoHourly? = null,
    val daily: OpenMeteoDaily? = null
)

@Serializable
data class OpenMeteoCurrent(
    val time: String,
    @SerialName("temperature_2m") val temperature2m: Double,
    @SerialName("relative_humidity_2m") val relativeHumidity2m: Int,
    @SerialName("apparent_temperature") val apparentTemperature: Double,
    val precipitation: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("pressure_msl") val pressureMsl: Double,
    @SerialName("wind_speed_10m") val windSpeed10m: Double
)

@Serializable
data class OpenMeteoHourly(
    val time: List<String>,
    @SerialName("temperature_2m") val temperature2m: List<Double>,
    @SerialName("weather_code") val weatherCode: List<Int>
)

@Serializable
data class OpenMeteoDaily(
    val time: List<String>,
    @SerialName("temperature_2m_max") val temperature2mMax: List<Double>,
    @SerialName("temperature_2m_min") val temperature2mMin: List<Double>,
    @SerialName("weather_code") val weatherCode: List<Int>,
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int>
)

@Serializable
data class OpenMeteoGeocodingResponse(
    val results: List<OpenMeteoGeocodingResult>? = null
)

@Serializable
data class OpenMeteoGeocodingResult(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null
)

@Serializable
data class OpenMeteoAirQualityResponse(
    val hourly: OpenMeteoAirQualityHourly? = null
)

@Serializable
data class OpenMeteoAirQualityHourly(
    val time: List<String> = emptyList(),
    @SerialName("pm10") val pm10: List<Double?> = emptyList(),
    @SerialName("pm2_5") val pm25: List<Double?> = emptyList(),
    @SerialName("ozone") val ozone: List<Double?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
    @SerialName("alder_pollen") val alderPollen: List<Double?> = emptyList(),
    @SerialName("birch_pollen") val birchPollen: List<Double?> = emptyList(),
    @SerialName("grass_pollen") val grassPollen: List<Double?> = emptyList(),
    @SerialName("mugwort_pollen") val mugwortPollen: List<Double?> = emptyList(),
    @SerialName("olive_pollen") val olivePollen: List<Double?> = emptyList(),
    @SerialName("ragweed_pollen") val ragweedPollen: List<Double?> = emptyList()
)
