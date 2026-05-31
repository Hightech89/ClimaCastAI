package com.example.climacastai.recommendations

import com.example.climacastai.data.WeatherData

data class WeatherRecommendation(
    val title: String,
    val body: String,
    val priority: RecommendationPriority
)

enum class RecommendationPriority {
    NORMAL,
    CAUTION,
    ALERT
}

object WeatherRecommendationEngine {
    fun generate(weather: WeatherData, isCelsius: Boolean): List<WeatherRecommendation> {
        val current = weather.currentWeather
        val recommendations = mutableListOf<WeatherRecommendation>()
        val temp = current.temperature
        val feels = current.apparentTemperature
        val rainCode = current.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82)
        val stormCode = current.weatherCode in listOf(95, 96, 99)
        val snowCode = current.weatherCode in listOf(71, 73, 75, 85, 86)

        if (stormCode) {
            recommendations += WeatherRecommendation(
                title = "Check alerts before going out",
                body = "Storms can change plans quickly. Keep outdoor plans flexible and check official local alerts before you head out.",
                priority = RecommendationPriority.ALERT
            )
        }

        if (rainCode || current.precipitation > 0.0) {
            recommendations += WeatherRecommendation(
                title = "Keep rain gear handy",
                body = "A hooded jacket or compact umbrella is worth taking. Expect wet sidewalks and give yourself a little extra travel time.",
                priority = RecommendationPriority.CAUTION
            )
        }

        if (snowCode) {
            recommendations += WeatherRecommendation(
                title = "Plan for slower travel",
                body = "Snow can make walking and driving less predictable. Warm layers and shoes with good grip are the practical choice.",
                priority = RecommendationPriority.CAUTION
            )
        }

        if (temp >= 30.0 || feels >= 32.0) {
            recommendations += WeatherRecommendation(
                title = "Take the heat seriously",
                body = "Light clothing, water, and shade will make a noticeable difference. Earlier or later outdoor plans should feel better.",
                priority = RecommendationPriority.CAUTION
            )
        } else if (temp <= 4.0 || feels <= 0.0) {
            recommendations += WeatherRecommendation(
                title = "Add a real outer layer",
                body = "It is cold enough that a warm jacket matters. Gloves or a hat are useful if you will be outside more than a few minutes.",
                priority = RecommendationPriority.CAUTION
            )
        } else {
            recommendations += WeatherRecommendation(
                title = "Good window for getting outside",
                body = "Temperatures are in a comfortable range for errands, a walk, or normal outdoor plans.",
                priority = RecommendationPriority.NORMAL
            )
        }

        if (current.windSpeed >= 25.0) {
            recommendations += WeatherRecommendation(
                title = "Expect the wind to affect comfort",
                body = "Loose items may need securing, and it can feel cooler than the temperature suggests.",
                priority = RecommendationPriority.CAUTION
            )
        }

        weather.airQuality?.uvIndex?.let { uv ->
            if (uv >= 6.0) {
                recommendations += WeatherRecommendation(
                    title = "Use sun protection",
                    body = "UV is high enough that sunscreen, sunglasses, or a hat are worth using for longer time outside.",
                    priority = RecommendationPriority.CAUTION
                )
            }
        }

        weather.airQuality?.pm25?.let { pm25 ->
            if (pm25 >= 35.0) {
                recommendations += WeatherRecommendation(
                    title = "Consider lighter outdoor activity",
                    body = "PM2.5 is elevated. If smoke or pollution affects you, shorter or easier outdoor plans are the safer bet.",
                    priority = RecommendationPriority.CAUTION
                )
            }
        }

        weather.airQuality?.highestPollen?.let { pollen ->
            if (pollen >= 2.5) {
                recommendations += WeatherRecommendation(
                    title = "Allergy planning may help",
                    body = "Pollen looks elevated. If you are sensitive, plan around it before spending a long stretch outside.",
                    priority = RecommendationPriority.NORMAL
                )
            }
        }

        return recommendations.distinctBy { it.title }.take(4)
    }

    fun oneLineSummary(weather: WeatherData, isCelsius: Boolean): String {
        val current = weather.currentWeather
        val temp = formatTemp(current.temperature, isCelsius)
        val condition = conditionName(current.weatherCode).lowercase()
        val comfort = when {
            current.apparentTemperature >= 32.0 -> "It may feel hotter than the thermometer suggests"
            current.apparentTemperature <= 0.0 -> "The cold will be more noticeable if you are outside for long"
            current.humidity >= 80 -> "Higher humidity may make it feel a little muggy"
            current.windSpeed <= 12.0 -> "Light wind should keep conditions fairly comfortable"
            current.windSpeed >= 25.0 -> "The wind may make it feel cooler and less settled"
            else -> "Conditions look manageable for normal plans"
        }
        return "Currently $condition and about $temp. $comfort."
    }

    fun conditionName(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75, 85, 86 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorms"
        else -> "Changing"
    }

    private fun formatTemp(temp: Double, isCelsius: Boolean): String {
        return if (isCelsius) {
            "${temp.toInt()}\u00B0"
        } else {
            "${(temp * 9 / 5 + 32).toInt()}\u00B0"
        }
    }
}
