package com.example.climacastai.ai

import com.example.climacastai.data.WeatherData
import java.util.Locale

object AiInsightGenerator {

    private fun formatTemp(temp: Double, isCelsius: Boolean): String {
        return if (isCelsius) {
            String.format(Locale.getDefault(), "%.0f°C", temp)
        } else {
            String.format(Locale.getDefault(), "%.0f°F", temp * 9.0 / 5.0 + 32.0)
        }
    }

    private fun getWeatherDesc(code: Int): String = when (code) {
        0 -> "clear"
        1, 2 -> "partly cloudy"
        3 -> "overcast"
        45, 48 -> "foggy"
        51, 53, 55 -> "drizzly"
        61, 63, 65 -> "rainy"
        71, 73, 75, 85, 86 -> "snowy"
        80, 81, 82 -> "showery"
        95, 96, 99 -> "stormy"
        else -> "changeable"
    }

    fun generateQuickSummary(weather: WeatherData, persona: String, isCelsius: Boolean): String {
        val current = weather.currentWeather
        val temp = current.temperature
        val feels = current.apparentTemperature
        val tempText = formatTemp(temp, isCelsius)
        val feelsText = formatTemp(feels, isCelsius)
        val condition = getWeatherDesc(current.weatherCode)
        val advice = buildAdvice(weather)

        val base = when {
            current.weatherCode in listOf(95, 96, 99) ->
                "Storms are possible around ${weather.locationName}. Keep plans flexible and check local alerts before heading out."
            current.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) ->
                "It is $condition in ${weather.locationName}, with temperatures near $tempText. Bring rain gear and expect slick spots."
            current.weatherCode in listOf(71, 73, 75, 85, 86) ->
                "Snowy conditions in ${weather.locationName} make traction the main issue. Dress warm and give yourself extra travel time."
            temp >= 30.0 ->
                "It is warm in ${weather.locationName}, around $tempText and feeling like $feelsText. Plan shade, water, and lighter clothing."
            temp <= 4.0 ->
                "It is cold in ${weather.locationName}, around $tempText and feeling like $feelsText. A proper coat and gloves are worth it."
            current.humidity >= 80 ->
                "Mild temperatures and light winds may feel a little muggy today. Breathable layers will be more comfortable than heavy ones."
            else ->
                "Conditions look $condition and fairly comfortable in ${weather.locationName}, around $tempText. It is a workable day for normal outdoor plans."
        }

        return when (persona) {
            "Sarcastic & Witty" -> "$base ${advice.ifBlank { "Nature is being unusually cooperative; enjoy it before it changes its mind." }}"
            "Outdoor Adventurer" -> "$base ${advice.ifBlank { "Good window for a walk, ride, or easy trail session." }}"
            else -> "$base $advice"
        }.trim()
    }

    fun generateResponse(weather: WeatherData, question: String, persona: String, isCelsius: Boolean): String {
        val current = weather.currentWeather
        val temp = current.temperature
        val isRaining = current.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)
        val isSnowing = current.weatherCode in listOf(71, 73, 75, 85, 86)
        val practicalAdvice = buildAdvice(weather)

        return when {
            question.contains("wear", ignoreCase = true) || question.contains("outfit", ignoreCase = true) -> {
                when {
                    isRaining -> "Wear a waterproof outer layer and shoes that can handle wet pavement. $practicalAdvice"
                    isSnowing -> "Use warm layers, gloves, and footwear with traction. $practicalAdvice"
                    temp > 28 -> "Go light and breathable, and add sun protection if you will be outside for long. $practicalAdvice"
                    temp < 8 -> "Layer up with a warm outer layer so you can adjust if the wind picks up. $practicalAdvice"
                    else -> "Comfortable everyday clothes should work. A light layer is useful if you will be out later."
                }
            }
            question.contains("run", ignoreCase = true) -> {
                when {
                    isRaining -> "Running is possible, but visibility and slick surfaces are the tradeoff. Keep it short, wear visible gear, and choose a familiar route."
                    isSnowing -> "I would be cautious. Traction and cold exposure matter more than pace today."
                    temp > 30 -> "Run early or indoors if possible. Heat stress becomes the main risk, so keep the effort easy and hydrate."
                    temp < 0 -> "Possible with the right layers, but warm up indoors and cover your face if cold air irritates your breathing."
                    else -> "Yes. Conditions look reasonable for an outdoor run, assuming roads or trails are clear."
                }
            }
            question.contains("health", ignoreCase = true) || question.contains("allergy", ignoreCase = true) -> {
                val air = weather.airQuality
                val pollen = air?.highestPollen?.let { "Pollen is reported at ${String.format(Locale.getDefault(), "%.1f", it)} grains/m3." }
                    ?: "Pollen data is unavailable for this location."
                val pm25 = air?.pm25?.let { "PM2.5 is ${String.format(Locale.getDefault(), "%.1f", it)} ug/m3." }
                    ?: "PM2.5 data is unavailable."
                "$pm25 $pollen Use this as weather guidance, not medical advice."
            }
            question.contains("week", ignoreCase = true) || question.contains("forecast", ignoreCase = true) -> {
                val forecast = weather.dailyForecast
                if (forecast.isEmpty()) return "No forecast data is available yet."
                val avgMax = formatTemp(forecast.map { it.tempMax }.average(), isCelsius)
                val avgMin = formatTemp(forecast.map { it.tempMin }.average(), isCelsius)
                val wetDays = forecast.count { it.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99) }
                "This week looks like average highs near $avgMax and lows near $avgMin, with $wetDays wetter day(s) showing up. Plan flexible outdoor time around the drier windows."
            }
            else -> {
                "Based on the current weather, conditions are ${getWeatherDesc(current.weatherCode)} and around ${formatTemp(temp, isCelsius)}. $practicalAdvice"
            }
        }.trim()
    }

    private fun buildAdvice(weather: WeatherData): String {
        val current = weather.currentWeather
        val air = weather.airQuality
        val notes = mutableListOf<String>()

        if (current.windSpeed >= 25.0) notes += "Wind may make it feel less comfortable, so secure loose items."
        if (current.precipitation > 0.0 || current.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82)) notes += "An umbrella or hooded jacket is a good call."
        air?.uvIndex?.let {
            if (it >= 6.0) notes += "UV is high enough that sunscreen and sunglasses are worth using."
        }
        air?.pm25?.let {
            if (it >= 35.0) notes += "Air quality may bother sensitive people; consider lighter outdoor activity."
        }
        air?.highestPollen?.let {
            if (it >= 2.5) notes += "Pollen is elevated enough that allergy-sensitive users may want to plan ahead."
        }

        return notes.joinToString(" ")
    }
}
