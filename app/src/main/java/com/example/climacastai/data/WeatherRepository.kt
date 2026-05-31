package com.example.climacastai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

interface WeatherRepository {
    fun getWeather(latitude: Double, longitude: Double, cityName: String): Flow<Result<WeatherData>>
    fun searchCity(query: String): Flow<Result<List<LocationInfo>>>
}

class OpenMeteoWeatherRepository(
    private val apiService: OpenMeteoService
) : WeatherRepository {

    override fun getWeather(
        latitude: Double,
        longitude: Double,
        cityName: String
    ): Flow<Result<WeatherData>> = flow {
        try {
            val response = apiService.fetchForecast(latitude, longitude)
            val current = response.current ?: throw Exception("Current weather not available")
            
            val currentWeather = CurrentWeatherData(
                temperature = current.temperature2m,
                humidity = current.relativeHumidity2m,
                apparentTemperature = current.apparentTemperature,
                precipitation = current.precipitation,
                windSpeed = current.windSpeed10m,
                weatherCode = current.weatherCode,
                pressure = current.pressureMsl
            )

            val hourlyForecast = mutableListOf<HourlyForecastData>()
            val times = response.hourly?.time ?: emptyList()
            val temps = response.hourly?.temperature2m ?: emptyList()
            val codes = response.hourly?.weatherCode ?: emptyList()
            
            // Limit hourly to next 24 entries
            val maxHourly = minOf(times.size, temps.size, codes.size, 24)
            for (i in 0 until maxHourly) {
                val fullTime = times[i]
                val formattedTime = try {
                    fullTime.substringAfter("T") // Extract "HH:mm" from "yyyy-MM-ddTHH:mm"
                } catch (e: Exception) {
                    fullTime
                }
                hourlyForecast.add(HourlyForecastData(formattedTime, temps[i], codes[i]))
            }

            val dailyForecast = mutableListOf<DailyForecastData>()
            val dailyTimes = response.daily?.time ?: emptyList()
            val dailyMaxs = response.daily?.temperature2mMax ?: emptyList()
            val dailyMins = response.daily?.temperature2mMin ?: emptyList()
            val dailyCodes = response.daily?.weatherCode ?: emptyList()
            val dailyPrecipProbs = response.daily?.precipitationProbabilityMax ?: emptyList()

            val maxDaily = minOf(dailyTimes.size, dailyMaxs.size, dailyMins.size, dailyCodes.size, dailyPrecipProbs.size)
            for (i in 0 until maxDaily) {
                dailyForecast.add(
                    DailyForecastData(
                        date = dailyTimes[i],
                        tempMax = dailyMaxs[i],
                        tempMin = dailyMins[i],
                        weatherCode = dailyCodes[i],
                        precipitationProbability = dailyPrecipProbs[i]
                    )
                )
            }

            val airQuality = runCatching {
                apiService.fetchAirQuality(latitude, longitude).toCurrentAirQuality()
            }.getOrNull()

            val weatherData = WeatherData(
                locationName = cityName,
                latitude = response.latitude,
                longitude = response.longitude,
                currentWeather = currentWeather,
                hourlyForecast = hourlyForecast,
                dailyForecast = dailyForecast,
                airQuality = airQuality
            )
            emit(Result.success(weatherData))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchCity(query: String): Flow<Result<List<LocationInfo>>> = flow {
        if (query.isBlank()) {
            emit(Result.success(emptyList()))
            return@flow
        }
        try {
            val response = apiService.searchGeocoding(query)
            val results = response.results ?: emptyList()
            val mapped = results.map {
                LocationInfo(
                    name = it.name,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    country = it.country,
                    admin1 = it.admin1
                )
            }
            emit(Result.success(mapped))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)
}

fun OpenMeteoAirQualityResponse.toCurrentAirQuality(): AirQualityData? {
    val hourly = hourly ?: return null
    val index = hourly.time.indices.firstOrNull() ?: 0

    fun List<Double?>.valueAt(i: Int): Double? = getOrNull(i)

    return AirQualityData(
        pm10 = hourly.pm10.valueAt(index),
        pm25 = hourly.pm25.valueAt(index),
        ozone = hourly.ozone.valueAt(index),
        uvIndex = hourly.uvIndex.valueAt(index),
        alderPollen = hourly.alderPollen.valueAt(index),
        birchPollen = hourly.birchPollen.valueAt(index),
        grassPollen = hourly.grassPollen.valueAt(index),
        mugwortPollen = hourly.mugwortPollen.valueAt(index),
        olivePollen = hourly.olivePollen.valueAt(index),
        ragweedPollen = hourly.ragweedPollen.valueAt(index)
    ).takeIf { air ->
        listOf(
            air.pm10,
            air.pm25,
            air.ozone,
            air.uvIndex,
            air.highestPollen
        ).any { it != null }
    }
}

class MockWeatherRepository : WeatherRepository {

    override fun getWeather(
        latitude: Double,
        longitude: Double,
        cityName: String
    ): Flow<Result<WeatherData>> = flow {
        try {
            // Generate deterministic mock weather based on latitude and longitude
            val seed = (latitude * 1000 + longitude * 1000).toLong()
            val random = Random(seed)

            // Base temperature determined roughly by distance from equator
            val baseTemp = 30.0 - abs(latitude) * 0.4 + random.nextDouble(-5.0, 5.0)

            // Determine primary weather code (0=Clear, 3=Overcast, 61=Rainy, 71=Snowy, 80=Showers)
            val isCold = baseTemp < 2.0
            val weatherCode = when {
                random.nextDouble() < 0.2 -> if (isCold) 71 else 61 // Rain/Snow
                random.nextDouble() < 0.4 -> 3  // Cloudy/Overcast
                random.nextDouble() < 0.6 -> 80 // Showers
                else -> 0  // Clear/Sunny
            }

            val currentTemp = baseTemp + random.nextDouble(-2.0, 2.0)
            val apparentTemp = currentTemp + if (weatherCode >= 61) -2.0 else 1.0
            val humidity = if (weatherCode >= 61) random.nextInt(85, 100) else random.nextInt(35, 75)
            val windSpeed = random.nextDouble(2.0, 25.0)
            val precipitation = if (weatherCode >= 61) random.nextDouble(0.5, 10.0) else 0.0
            val pressure = random.nextDouble(995.0, 1025.0)
            val airQuality = AirQualityData(
                pm10 = random.nextDouble(8.0, 35.0),
                pm25 = random.nextDouble(3.0, 18.0),
                ozone = random.nextDouble(35.0, 95.0),
                uvIndex = when {
                    weatherCode >= 60 -> random.nextDouble(0.5, 2.0)
                    baseTemp > 28 -> random.nextDouble(6.0, 9.5)
                    else -> random.nextDouble(2.0, 5.5)
                },
                grassPollen = random.nextDouble(0.0, 3.0),
                ragweedPollen = random.nextDouble(0.0, 2.0)
            )

            val currentWeather = CurrentWeatherData(
                temperature = currentTemp,
                humidity = humidity,
                apparentTemperature = apparentTemp,
                precipitation = precipitation,
                windSpeed = windSpeed,
                weatherCode = weatherCode,
                pressure = pressure
            )

            // Generate hourly forecast (24 hours)
            val hourlyForecast = mutableListOf<HourlyForecastData>()
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            for (h in 0 until 24) {
                val forecastHour = (currentHour + h) % 24
                // Simulate temperature wave (warmest at 15:00, coolest at 05:00)
                val hourFactor = Math.sin((forecastHour - 9) * Math.PI / 12) // range [-1, 1]
                val hourTemp = currentTemp + hourFactor * 4.0 + random.nextDouble(-1.0, 1.0)
                
                // Hour label format: "HH:00"
                val hourLabel = String.format(Locale.getDefault(), "%02d:00", forecastHour)
                
                // Weather codes can vary slightly
                val hourCode = if (random.nextDouble() < 0.1) 3 else weatherCode
                hourlyForecast.add(HourlyForecastData(hourLabel, hourTemp, hourCode))
            }

            // Generate daily forecast (7 days)
            val dailyForecast = mutableListOf<DailyForecastData>()
            val calendar = Calendar.getInstance()
            val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            for (d in 0 until 7) {
                if (d > 0) calendar.add(Calendar.DAY_OF_YEAR, 1)
                val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                val dayLabel = if (d == 0) "Today" else dayNames[dayOfWeek - 1]
                
                val maxTemp = baseTemp + random.nextDouble(1.0, 6.0)
                val minTemp = baseTemp - random.nextDouble(2.0, 7.0)
                val dailyCode = if (random.nextDouble() < 0.3) {
                    if (isCold) 71 else 61
                } else {
                    if (random.nextBoolean()) 3 else 0
                }
                val precipProb = if (dailyCode >= 61) random.nextInt(60, 100) else random.nextInt(0, 30)

                dailyForecast.add(
                    DailyForecastData(
                        date = dayLabel,
                        tempMax = maxTemp,
                        tempMin = minTemp,
                        weatherCode = dailyCode,
                        precipitationProbability = precipProb
                    )
                )
            }

            val weatherData = WeatherData(
                locationName = cityName,
                latitude = latitude,
                longitude = longitude,
                currentWeather = currentWeather,
                hourlyForecast = hourlyForecast,
                dailyForecast = dailyForecast,
                airQuality = airQuality
            )

            emit(Result.success(weatherData))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun searchCity(query: String): Flow<Result<List<LocationInfo>>> = flow {
        if (query.isBlank()) {
            emit(Result.success(emptyList()))
            return@flow
        }
        
        // Return a mock search list matching common city queries
        val allMockCities = listOf(
            LocationInfo("Chicago", 41.8781, -87.6298, "United States", "Illinois", "US"),
            LocationInfo("Los Angeles", 34.0522, -118.2437, "United States", "California"),
            LocationInfo("Chicago", 41.8781, -87.6298, "United States", "Illinois"),
            LocationInfo("London", 51.5074, -0.1278, "United Kingdom", "England"),
            LocationInfo("Paris", 48.8566, 2.3522, "France", "Île-de-France"),
            LocationInfo("Tokyo", 35.6762, 139.6503, "Japan", "Tokyo"),
            LocationInfo("Sydney", -33.8688, 151.2093, "Australia", "New South Wales"),
            LocationInfo("Cairo", 30.0444, 31.2357, "Egypt", "Cairo"),
            LocationInfo("Mumbai", 19.0760, 72.8777, "India", "Maharashtra"),
            LocationInfo("Rio de Janeiro", -22.9068, -43.1729, "Brazil", "Rio de Janeiro")
        )

        val filtered = allMockCities.filter { 
            it.name.contains(query, ignoreCase = true) || 
            (it.country?.contains(query, ignoreCase = true) ?: false)
        }
        emit(Result.success(filtered))
    }
}
