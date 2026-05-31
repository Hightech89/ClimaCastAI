package com.example.climacastai.ai

import com.example.climacastai.data.AirQualityData
import com.example.climacastai.data.CurrentWeatherData
import com.example.climacastai.data.DailyForecastData
import com.example.climacastai.data.HourlyForecastData
import com.example.climacastai.data.LocationInfo
import com.example.climacastai.data.WeatherData
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAdviceClientTest {
    @Test
    fun buildRequestJson_clampsMessageAndIncludesWeatherSnapshot() {
        val jsonString = RemoteAiAdviceClient.buildRequestJson(
            message = "x".repeat(600),
            persona = "Outdoor Adventurer",
            isCelsius = false,
            isMetricWind = false,
            location = LocationInfo("Chicago", 41.8781, -87.6298, "United States", "Illinois"),
            weatherData = sampleWeather()
        )

        val root = Json.parseToJsonElement(jsonString).jsonObject
        assertEquals(500, root["message"].toString().trim('"').length)
        assertTrue(jsonString.contains("\"temperature\":\"F\""))
        assertTrue(jsonString.contains("\"wind\":\"mph\""))
        assertTrue(jsonString.contains("\"airQuality\""))
    }

    private fun sampleWeather(): WeatherData = WeatherData(
        locationName = "Chicago",
        latitude = 41.8781,
        longitude = -87.6298,
        currentWeather = CurrentWeatherData(
            temperature = 22.0,
            humidity = 55,
            apparentTemperature = 23.0,
            precipitation = 0.0,
            windSpeed = 12.0,
            weatherCode = 1,
            pressure = 1013.0
        ),
        hourlyForecast = listOf(HourlyForecastData("12:00", 22.0, 1)),
        dailyForecast = listOf(DailyForecastData("Today", 25.0, 18.0, 1, 10)),
        airQuality = AirQualityData(pm25 = 7.5, uvIndex = 5.2)
    )
}
