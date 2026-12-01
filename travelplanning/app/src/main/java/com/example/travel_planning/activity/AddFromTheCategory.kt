package com.example.travel_planning.activity

import AddToRouteScreen
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.utils.Place
import com.example.travel_planning.utils.loadJsonListFromInternal
import com.example.travel_planning.viewmodel.AddPlaceViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AddFromTheCategory : ComponentActivity() {


    private val viewModel: AddPlaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialCategory = intent.getStringExtra("CATEGORY") ?: "Все"

        val allPlaces: List<Place> =
            loadJsonListFromInternal(this, "places.json")

        if (savedInstanceState == null) {
            viewModel.initPlaces(allPlaces)
            viewModel.setInitialCategory(initialCategory)
            viewModel.checkConnection()
        }

        setTravelContent(TravelDestination.CategoryPlaces) { navigation ->
            TravelPlanningTheme {
                Surface {
                    val selectedPlaceIds by viewModel.selectedPlaceIds.collectAsStateWithLifecycle()
                    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
                    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                    val filteredPlaces by viewModel.filteredPlaces.collectAsStateWithLifecycle()
                    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

                    val placeDetailLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        if (result.resultCode == RESULT_OK) {
                            val placeId = result.data?.getStringExtra("PLACE_ID") ?: return@rememberLauncherForActivityResult
                            val isSelected = result.data?.getBooleanExtra("IS_SELECTED", true) ?: true
                            viewModel.togglePlace(placeId, isSelected)
                        }
                    }

                    AddToRouteScreen(
                        selectedPlacesIds = selectedPlaceIds,
                        places = allPlaces,
                        filteredPlaces = filteredPlaces,
                        searchQuery = searchQuery,
                        onSearchQueryChanged = { viewModel.changeSearchQuery(it) },
                        isOnline = isOnline,
                        onBackClick = { finish() },
                        onPlaceClick = { place, _ ->
                            val intent = navigation.intentForResult(TravelDestination.PlaceDetail).apply {
                                putExtra("PLACE_ID", place.id)
                                putExtra("IS_SELECTED", selectedPlaceIds.contains(place.id))
                                putExtra("MODE", "SELECTION")
                            }
                            placeDetailLauncher.launch(intent)
                        },
                        onTogglePlace = { placeId, toggled ->
                            viewModel.togglePlace(placeId, toggled)
                        },
                        onSaveTrip = { selectedPlaces ->
                            if (selectedPlaces.isEmpty()) {
                                finish()
                            } else {
                                navigation.open(
                                    TravelDestination.CategoryTrip,
                                    Bundle().apply {
                                        putStringArrayList(
                                            "SELECTED_PLACE_IDS",
                                            ArrayList(selectedPlaces.map { it.id })
                                        )
                                    }
                                )
                                finish()
                            }
                        },
                        onAIClick = {
                            if (isOnline) {
                                navigation.open(TravelDestination.AiTrip)
                            } else {
                                Toast.makeText(this@AddFromTheCategory, "Сервер недоступен", Toast.LENGTH_SHORT).show()
                            }
                        },
                        selectedCategory = selectedCategory,
                        onCategorySelected = { category -> viewModel.selectCategory(category) }
                    )
                }
            }
        }
    }
}
