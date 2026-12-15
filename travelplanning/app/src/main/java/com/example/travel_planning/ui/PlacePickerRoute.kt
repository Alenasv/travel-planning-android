package com.example.travel_planning.ui

import AddToRouteScreen
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.viewmodel.AddPlaceViewModel

@Composable
internal fun PlacePickerRoute(
    viewModel: AddPlaceViewModel,
    onBack: () -> Unit,
    onOpenPlace: (String, Boolean) -> Unit,
    onSave: (List<String>) -> Unit,
    onOpenAi: () -> Unit
) {
    val selectedIds by viewModel.selectedPlaceIds.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filteredPlaces by viewModel.filteredPlaces.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val allPlaces by viewModel.allPlaces.collectAsStateWithLifecycle()
    val catalog by viewModel.catalogState.collectAsStateWithLifecycle()

    Surface {
        AddToRouteScreen(
            selectedPlacesIds = selectedIds,
            places = allPlaces,
            filteredPlaces = filteredPlaces,
            searchQuery = searchQuery,
            onSearchQueryChanged = viewModel::changeSearchQuery,
            isOnline = isOnline,
            isCatalogAvailable = catalog.places.isNotEmpty(),
            isCatalogLoading = catalog.isLoading,
            onRetryCatalog = viewModel::refreshCatalog,
            onBackClick = onBack,
            onPlaceClick = { place, isSelected -> onOpenPlace(place.id, isSelected) },
            onTogglePlace = viewModel::togglePlace,
            onAIClick = onOpenAi,
            selectedCategory = selectedCategory,
            onCategorySelected = viewModel::selectCategory,
            onSaveTrip = { places -> onSave(places.map { it.id }) }
        )
    }
}
