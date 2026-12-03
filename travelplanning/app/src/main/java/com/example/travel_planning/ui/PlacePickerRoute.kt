package com.example.travel_planning.ui

import AddToRouteScreen
import android.widget.Toast
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.utils.Place
import com.example.travel_planning.viewmodel.AddPlaceViewModel

@Composable
internal fun PlacePickerRoute(
    viewModel: AddPlaceViewModel,
    allPlaces: List<Place>,
    onBack: () -> Unit,
    onOpenPlace: (String, Boolean) -> Unit,
    onSave: (List<String>) -> Unit,
    onOpenAi: () -> Unit
) {
    val context = LocalContext.current
    val selectedIds by viewModel.selectedPlaceIds.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filteredPlaces by viewModel.filteredPlaces.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    Surface {
        AddToRouteScreen(
            selectedPlacesIds = selectedIds,
            places = allPlaces,
            filteredPlaces = filteredPlaces,
            searchQuery = searchQuery,
            onSearchQueryChanged = viewModel::changeSearchQuery,
            isOnline = isOnline,
            onBackClick = onBack,
            onPlaceClick = { place, isSelected -> onOpenPlace(place.id, isSelected) },
            onTogglePlace = viewModel::togglePlace,
            onAIClick = {
                if (isOnline) onOpenAi()
                else Toast.makeText(context, "Сервер недоступен", Toast.LENGTH_SHORT).show()
            },
            selectedCategory = selectedCategory,
            onCategorySelected = viewModel::selectCategory,
            onSaveTrip = { places -> onSave(places.map { it.id }) }
        )
    }
}
