package com.example.travel_planning.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travel_planning.BuildConfig
import com.example.travel_planning.db.entities.TripEntity
import com.example.travel_planning.repository.TripRepository
import com.example.travel_planning.repository.InteractionQueue
import com.example.travel_planning.repository.InterestPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import java.net.URLEncoder
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.travel_planning.network.Api
import android.content.Context
import com.example.travel_planning.repository.PlaceCatalog
import com.example.travel_planning.network.downloadMetroStationsJson
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: TripRepository,
    private val interactions: InteractionQueue,
    private val interestPreferences: InterestPreferences,
    private val api: Api,
    private val catalog: PlaceCatalog,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _showInterestChoice = MutableStateFlow(!interestPreferences.isFirstChoiceComplete())
    val showInterestChoice: StateFlow<Boolean> = _showInterestChoice
    private val _availableInterests = MutableStateFlow<List<String>?>(null)
    val availableInterests: StateFlow<List<String>?> = _availableInterests

    fun loadInterestChoices() {
        viewModelScope.launch {
            _availableInterests.value = null
            _availableInterests.value = try {
                api.getClusters().clusters.map { it.name }.filter { it.isNotBlank() }.distinct()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    fun completeInterestChoice(interests: List<String>) {
        interestPreferences.completeFirstChoice(interests)
        _showInterestChoice.value = false
    }

    val trips: StateFlow<List<TripEntity>> =
        repository.getAllTrips()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    val catalogState = catalog.state

    fun refreshCatalog() = catalog.refresh()

    fun recordCategoryOpened(category: String) {
        if (BuildConfig.DEBUG && category.isNotBlank()) {
            viewModelScope.launch { interactions.recordCategoryOpened(category) }
        }
    }

    fun loadInitialData() {
        viewModelScope.launch {
            downloadMetroStationsJson(api, context)
        }
    }

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _pendingDeleteIds = MutableStateFlow<List<Long>>(emptyList())
    val pendingDeleteIds: StateFlow<List<Long>> = _pendingDeleteIds

    private val _showDeleteDialog = MutableStateFlow(false)
    val showDeleteDialog: StateFlow<Boolean> = _showDeleteDialog

    fun requestDeleteTrips(ids: List<Long>) {
        _pendingDeleteIds.value = ids
        _showDeleteDialog.value = true
    }

    fun confirmDelete() {
        viewModelScope.launch {
            _pendingDeleteIds.value.forEach { id ->
                repository.deleteTripById(id)
            }
            cancelDelete()
        }
    }

    fun cancelDelete() {
        _pendingDeleteIds.value = emptyList()
        _showDeleteDialog.value = false
    }

    fun dismissDeleteDialog() {
        _showDeleteDialog.value = false
    }

    suspend fun buildShareText(tripId: Long): String? {
        val trip = trips.value.find { it.id_ == tripId } ?: return null
        val tripUI = repository.getTripForUI(tripId) ?: return null

        return buildString {
            appendLine("Поездка: ${trip.name}")
            if (!trip.date.isNullOrBlank()) appendLine("Дата: ${trip.date}")
            appendLine()
            appendLine("Места:")
            appendLine()

            tripUI.places.forEachIndexed { index, place ->
                appendLine("${index + 1}. ${place.name}")
                appendLine("   Адрес: ${place.address}")
                appendLine()
                val encoded = URLEncoder.encode(place.address, "UTF-8")
                appendLine("   https://yandex.ru/maps/?text=$encoded")
                appendLine()
            }

            appendLine("Создано в приложении Travel Planning")
        }
    }

}
