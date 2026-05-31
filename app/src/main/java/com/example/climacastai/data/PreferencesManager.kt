package com.example.climacastai.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "climacast_preferences")

class PreferencesManager(private val context: Context) {

    companion object {
        val KEY_IS_CELSIUS = booleanPreferencesKey("is_celsius")
        val KEY_IS_METRIC_WIND = booleanPreferencesKey("is_metric_wind")
        val KEY_ACTIVE_LOCATION_NAME = stringPreferencesKey("active_location_name")
        val KEY_ACTIVE_LATITUDE = doublePreferencesKey("active_latitude")
        val KEY_ACTIVE_LONGITUDE = doublePreferencesKey("active_longitude")
        val KEY_ACTIVE_COUNTRY = stringPreferencesKey("active_country")
        val KEY_ACTIVE_ADMIN1 = stringPreferencesKey("active_admin1")
        val KEY_ACTIVE_COUNTRY_CODE = stringPreferencesKey("active_country_code")
        val KEY_HAS_ACTIVE_LOCATION = booleanPreferencesKey("has_active_location")
        val KEY_AI_PERSONA = stringPreferencesKey("ai_persona")
        val KEY_DATA_MODE = stringPreferencesKey("data_mode")
        val KEY_SAVED_LOCATIONS = stringPreferencesKey("saved_locations")
        val KEY_UNITS_INITIALIZED = booleanPreferencesKey("units_initialized")
        val KEY_TEMPERATURE_UNIT_OVERRIDDEN = booleanPreferencesKey("temperature_unit_overridden")
        val KEY_WIND_UNIT_OVERRIDDEN = booleanPreferencesKey("wind_unit_overridden")
    }

    val isCelsius: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_IS_CELSIUS] ?: true
    }

    val isMetricWind: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_IS_METRIC_WIND] ?: true
    }

    val activeLocation: Flow<LocationInfo> = context.dataStore.data.map { preferences ->
        LocationInfo(
            name = preferences[KEY_ACTIVE_LOCATION_NAME] ?: "Chicago",
            latitude = preferences[KEY_ACTIVE_LATITUDE] ?: 41.8781,
            longitude = preferences[KEY_ACTIVE_LONGITUDE] ?: -87.6298,
            country = preferences[KEY_ACTIVE_COUNTRY] ?: "United States",
            admin1 = preferences[KEY_ACTIVE_ADMIN1] ?: "Illinois",
            countryCode = preferences[KEY_ACTIVE_COUNTRY_CODE] ?: "US"
        )
    }

    val hasActiveLocation: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_HAS_ACTIVE_LOCATION] ?: false
    }

    val aiPersona: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_AI_PERSONA] ?: "Professional"
    }

    val dataMode: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_DATA_MODE] ?: "Live API"
    }

    val savedLocations: Flow<List<LocationInfo>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[KEY_SAVED_LOCATIONS]
        if (jsonString.isNullOrBlank()) {
            // Default saved locations
            listOf(
                LocationInfo("Chicago", 41.8781, -87.6298, "United States", "Illinois", "US"),
                LocationInfo("London", 51.5074, -0.1278, "United Kingdom", "England"),
                LocationInfo("Tokyo", 35.6762, 139.6503, "Japan", "Tokyo")
            )
        } else {
            try {
                Json.decodeFromString<List<LocationInfo>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun setCelsius(value: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_IS_CELSIUS] = value
            preferences[KEY_TEMPERATURE_UNIT_OVERRIDDEN] = true
        }
    }

    suspend fun setMetricWind(value: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_IS_METRIC_WIND] = value
            preferences[KEY_WIND_UNIT_OVERRIDDEN] = true
        }
    }

    suspend fun initializeUnitsIfNeeded(countryCode: String?) {
        context.dataStore.edit { preferences ->
            if (preferences[KEY_UNITS_INITIALIZED] == true) return@edit

            val useUsUnits = countryCode.equals("US", ignoreCase = true)
            if (preferences[KEY_TEMPERATURE_UNIT_OVERRIDDEN] != true) {
                preferences[KEY_IS_CELSIUS] = !useUsUnits
            }
            if (preferences[KEY_WIND_UNIT_OVERRIDDEN] != true) {
                preferences[KEY_IS_METRIC_WIND] = !useUsUnits
            }
            preferences[KEY_UNITS_INITIALIZED] = true
        }
    }

    suspend fun setActiveLocation(location: LocationInfo) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ACTIVE_LOCATION_NAME] = location.name
            preferences[KEY_ACTIVE_LATITUDE] = location.latitude
            preferences[KEY_ACTIVE_LONGITUDE] = location.longitude
            preferences[KEY_ACTIVE_COUNTRY] = location.country ?: ""
            preferences[KEY_ACTIVE_ADMIN1] = location.admin1 ?: ""
            preferences[KEY_ACTIVE_COUNTRY_CODE] = location.countryCode ?: ""
            preferences[KEY_HAS_ACTIVE_LOCATION] = true
        }
    }

    suspend fun setAiPersona(persona: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_AI_PERSONA] = persona
        }
    }

    suspend fun setDataMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_DATA_MODE] = mode
        }
    }

    suspend fun saveLocationsList(locations: List<LocationInfo>) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SAVED_LOCATIONS] = Json.encodeToString(locations)
        }
    }

    suspend fun addSavedLocation(location: LocationInfo) {
        context.dataStore.edit { preferences ->
            val jsonString = preferences[KEY_SAVED_LOCATIONS]
            val currentList = if (jsonString.isNullOrBlank()) {
                mutableListOf(
                    LocationInfo("Chicago", 41.8781, -87.6298, "United States", "Illinois", "US"),
                    LocationInfo("London", 51.5074, -0.1278, "United Kingdom", "England"),
                    LocationInfo("Tokyo", 35.6762, 139.6503, "Japan", "Tokyo")
                )
            } else {
                try {
                    Json.decodeFromString<List<LocationInfo>>(jsonString).toMutableList()
                } catch (e: Exception) {
                    mutableListOf()
                }
            }
            if (currentList.none { it.latitude == location.latitude && it.longitude == location.longitude }) {
                currentList.add(location)
            }
            preferences[KEY_SAVED_LOCATIONS] = Json.encodeToString(currentList)
        }
    }

    suspend fun removeSavedLocation(location: LocationInfo) {
        context.dataStore.edit { preferences ->
            val jsonString = preferences[KEY_SAVED_LOCATIONS]
            if (!jsonString.isNullOrBlank()) {
                try {
                    val currentList = Json.decodeFromString<List<LocationInfo>>(jsonString).toMutableList()
                    currentList.removeAll { it.latitude == location.latitude && it.longitude == location.longitude }
                    preferences[KEY_SAVED_LOCATIONS] = Json.encodeToString(currentList)
                } catch (e: Exception) {
                    // Ignore
                }
            }
        }
    }
}
