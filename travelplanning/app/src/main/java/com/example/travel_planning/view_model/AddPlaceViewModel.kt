package com.example.travel_planning.viewmodel

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travel_planning.BuildConfig
import com.example.travel_planning.repository.InteractionQueue
import com.example.travel_planning.repository.PlaceCatalog
import com.example.travel_planning.utils.Place
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddPlaceViewModel @Inject constructor(
    private val interactions: InteractionQueue,
    private val catalog: PlaceCatalog,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val _selectedPlaceIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPlaceIds: StateFlow<Set<String>> = _selectedPlaceIds.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Все")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow(TextFieldValue(""))
    val searchQuery: StateFlow<TextFieldValue> = _searchQuery.asStateFlow()

    val isOnline: StateFlow<Boolean> = catalog.online

    private val draftPlaces = MutableStateFlow<List<Place>>(emptyList())
    internal var navigationInitialized = false
        private set
    val catalogState = catalog.state
    val allPlaces = combine(catalogState, draftPlaces) { state, draft ->
        (state.places + draft).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun refreshCatalog() = catalog.refresh()

    val filteredPlaces: StateFlow<List<Place>> = combine(
        allPlaces,
        _selectedCategory,
        _searchQuery
    ) { places, category, query ->
        var result = places
        if (query.text.isNotBlank()) {
            val lowercaseQuery = query.text.lowercase()
            result = result.filter { it.name.lowercase().contains(lowercaseQuery) }
        }
        if (category != "Все") {
            result = result.filter { it.category == category }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun initNavigationPicker(places: List<Place>, initialIds: List<String>, initialCategory: String?) {
        if (navigationInitialized) return
        draftPlaces.value = places

        val savedIds = savedState.get<ArrayList<String>>("pickerSelection")
        setInitialSelectedPlaces((savedIds ?: initialIds).toSet())
        setInitialCategory(savedState.get<String>("pickerCategory") ?: initialCategory ?: "Все")
        navigationInitialized = true
    }

    fun setInitialSelectedPlaces(ids: Set<String>) {
        _selectedPlaceIds.value = ids
    }

    fun setInitialCategory(category: String) {
        _selectedCategory.value = category
    }

    fun togglePlace(placeId: String, toggled: Boolean) {
        _selectedPlaceIds.value =
            if (toggled) _selectedPlaceIds.value + placeId
            else _selectedPlaceIds.value - placeId
        if (navigationInitialized) {
            savedState["pickerSelection"] = ArrayList(_selectedPlaceIds.value)
        }
    }

    fun selectCategory(category: String) {
        if (_selectedCategory.value == category) return
        _selectedCategory.value = category
        if (!navigationInitialized) return
        savedState["pickerCategory"] = category
        if (!BuildConfig.DEBUG || category == "Все" || category.isBlank()) return

        val recordedCategories = savedState.get<ArrayList<String>>("recordedPickerCategories").orEmpty()
        if (category in recordedCategories) return
        savedState["recordedPickerCategories"] = ArrayList(recordedCategories + category)
        viewModelScope.launch { interactions.recordCategoryFiltered(category) }
    }

    fun changeSearchQuery(query: TextFieldValue) {
        _searchQuery.value = query
    }

}
