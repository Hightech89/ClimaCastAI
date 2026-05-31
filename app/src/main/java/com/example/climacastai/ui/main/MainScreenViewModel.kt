package com.example.climacastai.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.climacastai.BuildConfig
import com.example.climacastai.ai.AiAdviceClient
import com.example.climacastai.ai.AiInsightGenerator
import com.example.climacastai.ai.RemoteAiAdviceClient
import com.example.climacastai.data.LocationInfo
import com.example.climacastai.data.MockWeatherRepository
import com.example.climacastai.data.OpenMeteoService
import com.example.climacastai.data.OpenMeteoWeatherRepository
import com.example.climacastai.data.PreferencesManager
import com.example.climacastai.data.WeatherData
import com.example.climacastai.data.WeatherRepository
import com.example.climacastai.utils.LocationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Error(val throwable: Throwable) : WeatherUiState
    data class Success(val data: WeatherData) : WeatherUiState
}

sealed interface SearchUiState {
    object Idle : SearchUiState
    object Loading : SearchUiState
    data class Error(val throwable: Throwable) : SearchUiState
    data class Success(val list: List<LocationInfo>) : SearchUiState
}

data class ChatMessage(
    val sender: String,
    val text: String,
    val isUser: Boolean,
    val isTyping: Boolean = false,
    val isFallback: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainScreenViewModel(
    context: Context,
    private val preferencesManager: PreferencesManager = PreferencesManager(context.applicationContext),
    private val liveRepository: WeatherRepository = OpenMeteoWeatherRepository(OpenMeteoService()),
    private val mockRepository: WeatherRepository = MockWeatherRepository(),
    private val aiAdviceClient: AiAdviceClient = RemoteAiAdviceClient(
        baseUrl = BuildConfig.AI_BACKEND_BASE_URL,
        clientToken = BuildConfig.CLIMACAST_CLIENT_TOKEN
    ),
    private val locationProvider: suspend (Context) -> LocationInfo? = { LocationHelper.getCurrentLocation(it) }
) : ViewModel() {

    // Expose Preferences Flow
    val isCelsius: StateFlow<Boolean> = preferencesManager.isCelsius
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isMetricWind: StateFlow<Boolean> = preferencesManager.isMetricWind
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val activeLocation: StateFlow<LocationInfo> = preferencesManager.activeLocation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocationInfo("Chicago", 41.8781, -87.6298, "United States", "Illinois", "US"))

    val hasActiveLocation: StateFlow<Boolean> = preferencesManager.hasActiveLocation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val aiPersona: StateFlow<String> = preferencesManager.aiPersona
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Professional")

    val dataMode: StateFlow<String> = preferencesManager.dataMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Live API")

    val savedLocations: StateFlow<List<LocationInfo>> = preferencesManager.savedLocations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Weather Data Flow
    val weatherState: StateFlow<WeatherUiState> = combine(
        preferencesManager.activeLocation,
        preferencesManager.dataMode
    ) { location, mode ->
        Pair(location, mode)
    }.flatMapLatest { (location, mode) ->
        flow {
            emit(WeatherUiState.Loading)
            val repo = if (mode == "Live API") liveRepository else mockRepository
            repo.getWeather(location.latitude, location.longitude, location.name)
                .collect { result ->
                    result.onSuccess { data ->
                        emit(WeatherUiState.Success(data))
                    }.onFailure { error ->
                        emit(WeatherUiState.Error(error))
                    }
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeatherUiState.Loading)

    // GPS location loading and events
    private val _gpsLoading = MutableStateFlow(false)
    val gpsLoading = _gpsLoading.asStateFlow()

    private val _gpsError = MutableSharedFlow<String>()
    val gpsError = _gpsError.asSharedFlow()

    // Geocoding city search flow
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val searchState: StateFlow<SearchUiState> = _searchQuery
        .debounce(500)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf<SearchUiState>(SearchUiState.Idle)
            } else {
                flow<SearchUiState> {
                    emit(SearchUiState.Loading)
                    val mode = preferencesManager.dataMode.first()
                    val repo = if (mode == "Live API") liveRepository else mockRepository
                    repo.searchCity(query).collect { result ->
                        result.onSuccess { list ->
                            emit(SearchUiState.Success(list))
                        }.onFailure { error ->
                            emit(SearchUiState.Error(error))
                        }
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchUiState.Idle)

    // Chat states
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages = _chatMessages.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesManager.initializeUnitsIfNeeded(Locale.getDefault().country)
        }

        // Load initial welcome message from AI Analyst
        viewModelScope.launch {
            val welcomeText = "Welcome to ClimaCast AI! I am your personal weather assistant. Select one of the questions below or change my personality in Settings to get started."
            _chatMessages.value = listOf(
                ChatMessage(sender = "ClimaCast AI", text = welcomeText, isUser = false)
            )
        }
    }

    // Methods to modify preferences
    fun toggleCelsius(value: Boolean) {
        viewModelScope.launch {
            preferencesManager.setCelsius(value)
        }
    }

    fun toggleMetricWind(value: Boolean) {
        viewModelScope.launch {
            preferencesManager.setMetricWind(value)
        }
    }

    fun updateAiPersona(persona: String) {
        viewModelScope.launch {
            preferencesManager.setAiPersona(persona)
            // Reset chat history when persona changes with a custom hello
            val desc = when (persona) {
                "Sarcastic & Witty" -> "I'm your weather helper, but don't expect me to be happy about it. What do you want?"
                "Outdoor Adventurer" -> "Gear check! I'm ready to analyze trail and weather conditions. Where are we heading?"
                else -> "Greetings. I am here to provide professional meteorological analysis. How may I assist you today?"
            }
            _chatMessages.value = listOf(
                ChatMessage(sender = "ClimaCast AI", text = desc, isUser = false)
            )
        }
    }

    fun updateDataMode(mode: String) {
        viewModelScope.launch {
            preferencesManager.setDataMode(mode)
        }
    }

    fun selectActiveLocation(location: LocationInfo) {
        viewModelScope.launch {
            preferencesManager.setActiveLocation(location)
            preferencesManager.initializeUnitsIfNeeded(location.countryCode)
        }
    }

    fun addSavedCity(location: LocationInfo) {
        viewModelScope.launch {
            preferencesManager.addSavedLocation(location)
        }
    }

    fun removeSavedCity(location: LocationInfo) {
        viewModelScope.launch {
            preferencesManager.removeSavedLocation(location)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // GPS fetch trigger
    fun fetchGpsLocation(context: Context) {
        viewModelScope.launch {
            _gpsLoading.value = true
            val location = locationProvider(context)
            if (location != null) {
                preferencesManager.initializeUnitsIfNeeded(location.countryCode)
                preferencesManager.setActiveLocation(location)
                // Proactively add to saved locations so user can toggle back to it
                preferencesManager.addSavedLocation(location)
            } else {
                _gpsError.emit("Failed to retrieve location. Make sure GPS location services are enabled.")
            }
            _gpsLoading.value = false
        }
    }

    // AI Chat trigger
    fun askAiQuestion(question: String, weatherData: WeatherData) {
        viewModelScope.launch {
            // User message
            val userMsg = ChatMessage(sender = "You", text = question, isUser = true)
            _chatMessages.value = _chatMessages.value + userMsg

            // Typing indicator message
            val typingMsg = ChatMessage(sender = "ClimaCast AI", text = "Analyzing conditions...", isUser = false, isTyping = true)
            _chatMessages.value = _chatMessages.value + typingMsg

            // Fetch current settings
            val persona = aiPersona.value
            val isCel = isCelsius.value

            // Simulate AI thinking time
            delay(1200)

            val isMetric = isMetricWind.value
            val location = activeLocation.value
            val answer = aiAdviceClient.ask(
                message = question,
                persona = persona,
                isCelsius = isCel,
                isMetricWind = isMetric,
                location = location,
                weatherData = weatherData
            ).getOrElse {
                com.example.climacastai.ai.AiAdviceResponse(
                    answer = "Offline fallback advice: ${AiInsightGenerator.generateResponse(weatherData, question, persona, isCel)}",
                    model = "local-rules",
                    fallback = true
                )
            }

            // Remove typing indicator and add final response
            _chatMessages.value = _chatMessages.value.filter { !it.isTyping } + 
                    ChatMessage(
                        sender = if (answer.fallback) "ClimaCast AI (offline)" else "ClimaCast AI",
                        text = answer.answer,
                        isUser = false,
                        isFallback = answer.fallback
                    )
        }
    }
}
