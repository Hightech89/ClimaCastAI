package com.example.climacastai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder

class OpenMeteoService {

    private val client = OkHttpClient.Builder().build()
    private val jsonParser = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun fetchForecast(latitude: Double, longitude: Double): OpenMeteoResponse = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast?" +
                "latitude=$latitude" +
                "&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,pressure_msl,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=auto"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Unexpected HTTP code: ${response.code}")
            }
            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
            jsonParser.decodeFromString<OpenMeteoResponse>(bodyString)
        }
    }

    suspend fun fetchAirQuality(latitude: Double, longitude: Double): OpenMeteoAirQualityResponse = withContext(Dispatchers.IO) {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality?" +
                "latitude=$latitude" +
                "&longitude=$longitude" +
                "&hourly=pm10,pm2_5,ozone,uv_index,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen" +
                "&forecast_days=1" +
                "&timezone=auto"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Unexpected HTTP code: ${response.code}")
            }
            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
            jsonParser.decodeFromString<OpenMeteoAirQualityResponse>(bodyString)
        }
    }

    suspend fun searchGeocoding(query: String): OpenMeteoGeocodingResponse = withContext(Dispatchers.IO) {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?" +
                "name=$encodedQuery" +
                "&count=10" +
                "&language=en" +
                "&format=json"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Unexpected HTTP code: ${response.code}")
            }
            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
            jsonParser.decodeFromString<OpenMeteoGeocodingResponse>(bodyString)
        }
    }
}
