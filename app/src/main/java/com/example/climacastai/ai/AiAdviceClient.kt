package com.example.climacastai.ai

import com.example.climacastai.data.AirQualityData
import com.example.climacastai.data.CurrentWeatherData
import com.example.climacastai.data.DailyForecastData
import com.example.climacastai.data.HourlyForecastData
import com.example.climacastai.data.LocationInfo
import com.example.climacastai.data.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Locale

interface AiAdviceClient {
    suspend fun ask(
        message: String,
        persona: String,
        isCelsius: Boolean,
        isMetricWind: Boolean,
        location: LocationInfo,
        weatherData: WeatherData
    ): Result<AiAdviceResponse>
}

@Serializable
data class AiAdviceResponse(
    val answer: String,
    val model: String,
    val fallback: Boolean
)

@Serializable
data class AiAdviceRequest(
    val message: String,
    val persona: String,
    val units: AiUnits,
    val location: AiLocation,
    val weather: AiWeatherSnapshot
)

@Serializable
data class AiUnits(
    val temperature: String,
    val wind: String
)

@Serializable
data class AiLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class AiWeatherSnapshot(
    val current: CurrentWeatherData,
    val hourlyNext24: List<HourlyForecastData>,
    val dailyNext7: List<DailyForecastData>,
    val airQuality: AirQualityData?
)

class RemoteAiAdviceClient(
    private val baseUrl: String,
    private val clientToken: String,
    private val client: OkHttpClient = OkHttpClient.Builder().build(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
) : AiAdviceClient {

    override suspend fun ask(
        message: String,
        persona: String,
        isCelsius: Boolean,
        isMetricWind: Boolean,
        location: LocationInfo,
        weatherData: WeatherData
    ): Result<AiAdviceResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBaseUrl = baseUrl.trim().trimEnd('/')
            if (cleanBaseUrl.isBlank()) {
                throw IOException("AI backend URL is not configured")
            }

            val bodyJson = buildRequestJson(
                message = message,
                persona = persona,
                isCelsius = isCelsius,
                isMetricWind = isMetricWind,
                location = location,
                weatherData = weatherData,
                json = json
            )

            val request = Request.Builder()
                .url("$cleanBaseUrl/api/weather-advice")
                .header("Content-Type", "application/json")
                .header("X-ClimaCast-Token", clientToken)
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("AI backend error ${response.code}: ${responseBody.take(120)}")
                }
                json.decodeFromString<AiAdviceResponse>(responseBody)
            }
        }
    }

    companion object {
        fun buildRequestJson(
            message: String,
            persona: String,
            isCelsius: Boolean,
            isMetricWind: Boolean,
            location: LocationInfo,
            weatherData: WeatherData,
            json: Json = Json { encodeDefaults = true }
        ): String {
            val request = AiAdviceRequest(
                message = message.trim().take(500),
                persona = persona,
                units = AiUnits(
                    temperature = if (isCelsius) "C" else "F",
                    wind = if (isMetricWind) "km/h" else "mph"
                ),
                location = AiLocation(
                    name = location.displayName.ifBlank { weatherData.locationName },
                    latitude = location.latitude,
                    longitude = location.longitude
                ),
                weather = AiWeatherSnapshot(
                    current = weatherData.currentWeather,
                    hourlyNext24 = weatherData.hourlyForecast.take(24),
                    dailyNext7 = weatherData.dailyForecast.take(7),
                    airQuality = weatherData.airQuality
                )
            )
            return json.encodeToString(request)
        }
    }
}

class FallbackAiAdviceClient : AiAdviceClient {
    override suspend fun ask(
        message: String,
        persona: String,
        isCelsius: Boolean,
        isMetricWind: Boolean,
        location: LocationInfo,
        weatherData: WeatherData
    ): Result<AiAdviceResponse> {
        val answer = AiInsightGenerator.generateResponse(weatherData, message, persona, isCelsius)
        return Result.success(
            AiAdviceResponse(
                answer = "Offline fallback advice: $answer",
                model = "local-rules",
                fallback = true
            )
        )
    }
}

fun Double.formatOneDecimal(): String = String.format(Locale.getDefault(), "%.1f", this)
