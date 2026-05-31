package com.example.climacastai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AirQualityMappingTest {
    @Test
    fun toCurrentAirQuality_mapsFirstAvailableHour() {
        val result = OpenMeteoAirQualityResponse(
            hourly = OpenMeteoAirQualityHourly(
                time = listOf("2026-05-28T10:00"),
                pm10 = listOf(18.0),
                pm25 = listOf(7.0),
                ozone = listOf(64.0),
                uvIndex = listOf(6.5),
                grassPollen = listOf(2.0)
            )
        ).toCurrentAirQuality()

        assertEquals(18.0, result?.pm10)
        assertEquals(7.0, result?.pm25)
        assertEquals(64.0, result?.ozone)
        assertEquals(6.5, result?.uvIndex)
        assertEquals(2.0, result?.highestPollen)
    }

    @Test
    fun toCurrentAirQuality_returnsNullWhenNoValuesExist() {
        val result = OpenMeteoAirQualityResponse(
            hourly = OpenMeteoAirQualityHourly(time = listOf("2026-05-28T10:00"))
        ).toCurrentAirQuality()

        assertNull(result)
    }
}
