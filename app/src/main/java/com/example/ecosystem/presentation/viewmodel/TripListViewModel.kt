package com.example.ecosystem.presentation.viewmodel

import android.location.Location
import android.util.Log
import android.content.SharedPreferences
import com.example.ecosystem.presentation.analytics.logTripCreated
import com.example.ecosystem.presentation.analytics.logTripCompletion
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecosystem.domain.repository.TripRepository
import com.example.ecosystem.domain.repository.CloudTripRepository
import com.example.ecosystem.domain.model.Trip
import com.example.ecosystem.domain.model.CloudTrip
import com.example.ecosystem.data.repository.WeatherRepository
import com.example.ecosystem.presentation.TripListUiState
import com.example.ecosystem.presentation.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import retrofit2.HttpException

data class TripDraft(
    val title: String = "",
    val saving: Boolean = false,
    val error: String? = null
)

class TripListViewModel(
    private val repository: TripRepository,
    private val weatherRepository: WeatherRepository,
    private val cloudTripRepository: CloudTripRepository,
    private val preferences: SharedPreferences,
    val email: String,
    private val analytics: FirebaseAnalytics
) : ViewModel() {
    private val _uiState = MutableStateFlow(TripListUiState(
        favoriteTripIds = readIds("favorites"),
        joinedTripIds = readIds("joined")
    ))
    val uiState: StateFlow<TripListUiState> = _uiState.asStateFlow()
    private var allTrips: List<Trip> = emptyList()
    private val _draft = MutableStateFlow(TripDraft())
    val draft = _draft.asStateFlow()
    private val pendingChanges = mutableSetOf<String>()
    private val cloudRefresh = MutableStateFlow(0)
    fun retryCloudTrips() { cloudRefresh.value++ }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val cloudTrips: StateFlow<UiState<List<CloudTrip>>> = cloudRefresh
        .flatMapLatest {
            cloudTripRepository.observeTrips()
                .map<List<CloudTrip>, UiState<List<CloudTrip>>> { UiState.Success(it) }
                .onStart { emit(UiState.Loading) }
                .catch { emit(UiState.Error("Couldn't load cloud trips. Check your connection.")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), UiState.Loading)

    init {
        Log.d(TAG, "init")
        refreshTrips()
        refreshWeather()
    }

    private fun readIds(key: String) = preferences.getStringSet(key, emptySet()).orEmpty()
        .mapNotNull { it.toIntOrNull() }.toSet()

    private fun toggle(key: String, ids: Set<Int>, id: Int): Set<Int> {
        val updated = if (id in ids) ids - id else ids + id
        preferences.edit().putStringSet(key, updated.map { it.toString() }.toSet()).apply()
        return updated
    }

    fun onSearchChange(query: String) = showTrips(uiState.value.copy(searchQuery = query))

    fun onCategorySelected(category: String) = showTrips(uiState.value.copy(selectedCategory = category))

    fun onFavouriteClick(tripId: Int) {
        val state = uiState.value
        showTrips(state.copy(favoriteTripIds = toggle("favorites", state.favoriteTripIds, tripId)))
    }

    fun setJoined(tripId: Int, joined: Boolean) {
        val state = uiState.value
        val trip = repository.findTripById(tripId) ?: return
        if (joined == (tripId in state.joinedTripIds) || (joined && trip.seats <= 0)) return
        showTrips(state.copy(joinedTripIds = toggle("joined", state.joinedTripIds, tripId)))
    }

    fun changeDraft(title: String) {
        if (!_draft.value.saving) _draft.value = TripDraft(title)
    }

    fun addCloudTrip() {
        val current = _draft.value
        val title = current.title.trim()
        if (title.isEmpty() || current.saving) return
        _draft.value = current.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                cloudTripRepository.addTrip(title)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _draft.value = current.copy(error = "Couldn't save this route. Check your connection and retry.")
                return@launch
            }
            _draft.value = TripDraft()
            analytics.logTripCreated(title.length)
        }
    }

    fun toggleCloudTrip(trip: CloudTrip) {
        if (trip.pending) return
        runCloudTripAction(trip.id) {
            cloudTripRepository.setDone(trip.id, !trip.done)
            analytics.logTripCompletion(!trip.done)
        }
    }

    fun deleteCloudTrip(id: String) {
        runCloudTripAction(id) { cloudTripRepository.deleteTrip(id) }
    }

    private fun runCloudTripAction(id: String, action: suspend () -> Unit) {
        if (!pendingChanges.add(id)) return
        _draft.update { it.copy(error = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _draft.update { it.copy(error = "Couldn't update that trip. Please retry.") }
            } finally {
                pendingChanges.remove(id)
            }
        }
    }

    fun onRetry() = refreshTrips()

    private fun onWeatherError(message: String) {
        _uiState.update { it.copy(weatherLoading = false, weatherError = message) }
    }

    fun refreshWeather(note: String? = null, locate: (suspend () -> Location?)? = null) {
        if (uiState.value.weatherLoading) return
        _uiState.update {
            it.copy(
                isAlmatyWeather = locate == null,
                weatherLoading = true, weatherText = null, weatherError = null, weatherNote = note
            )
        }
        viewModelScope.launch {
            try {
                val location = locate?.invoke()
                if (locate != null && location == null) {
                    _uiState.update {
                        it.copy(isAlmatyWeather = true, weatherNote = "Location unavailable. Using Almaty instead.")
                    }
                }
                val weather = weatherRepository.getWeather(
                    latitude = location?.latitude ?: 43.2389,
                    longitude = location?.longitude ?: 76.8897
                )
                _uiState.update {
                    it.copy(
                        weatherText = "${weather.temperature_2m} °C · ${weatherDescription(weather.weather_code)}",
                        weatherLoading = false,
                        weatherError = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IOException) {
                onWeatherError("Can't reach the weather service. Check your connection and retry.")
            } catch (exception: HttpException) {
                onWeatherError("Weather server error (${exception.code()}). Please retry.")
            } catch (exception: Exception) {
                onWeatherError("Unable to load weather. Please retry.")
            }
        }
    }

    fun tripById(tripId: Int): Trip? = repository.findTripById(tripId)?.withAvailableSeats(uiState.value)

    private fun Trip.withAvailableSeats(state: TripListUiState) =
        if (id in state.joinedTripIds) copy(seats = (seats - 1).coerceAtLeast(0)) else this

    override fun onCleared() {
        Log.d(TAG, "onCleared")
        super.onCleared()
    }

    private fun refreshTrips() {
        _uiState.update { it.copy(result = UiState.Loading) }
        viewModelScope.launch {
            try {
                allTrips = repository.getTrips()
                showTrips(uiState.value.copy(result = UiState.Success(allTrips)))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        trips = emptyList(),
                        result = UiState.Error(exception.message ?: "Unable to load trips.")
                    )
                }
            }
        }
    }

    private fun weatherDescription(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Foggy"
        in 51..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Showers"
        in 95..99 -> "Thunderstorm"
        else -> "Current local weather"
    }

    private fun showTrips(state: TripListUiState) {
        if (state.result !is UiState.Success) {
            _uiState.value = state
            return
        }
        val normalizedQuery = state.searchQuery.trim()
        val filtered = allTrips.filter { trip ->
            val matchesCategory = when (state.selectedCategory) {
                ALL_CATEGORY -> true
                "Favorites" -> trip.id in state.favoriteTripIds
                "Joined" -> trip.id in state.joinedTripIds
                else -> trip.category == state.selectedCategory
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                trip.title.contains(normalizedQuery, ignoreCase = true) ||
                trip.driver.contains(normalizedQuery, ignoreCase = true) ||
                trip.pickupPoint.contains(normalizedQuery, ignoreCase = true) ||
                trip.destination.contains(normalizedQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }.map { it.withAvailableSeats(state) }
        _uiState.value = state.copy(trips = filtered, result = UiState.Success(filtered))
    }

    private companion object {
        const val TAG = "SIS4ViewModel"
        const val ALL_CATEGORY = "All"
    }
}
