package com.example.travel_planning.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.example.travel_planning.ui.PlacePickerRoute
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
                val placeDetailLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val placeId = result.data?.getStringExtra("PLACE_ID") ?: return@rememberLauncherForActivityResult
                        val isSelected = result.data?.getBooleanExtra("IS_SELECTED", true) ?: true
                        viewModel.togglePlace(placeId, isSelected)
                    }
                }

                PlacePickerRoute(
                    viewModel = viewModel,
                    allPlaces = allPlaces,
                    onBack = ::finish,
                    onSave = { ids ->
                        if (ids.isNotEmpty()) {
                            navigation.open(
                                TravelDestination.CategoryTrip,
                                Bundle().apply { putStringArrayList("SELECTED_PLACE_IDS", ArrayList(ids)) }
                            )
                        }
                        finish()
                    },
                    onOpenPlace = { id, isSelected ->
                        val intent = navigation.intentForResult(TravelDestination.PlaceDetail).apply {
                            putExtra("PLACE_ID", id)
                            putExtra("IS_SELECTED", isSelected)
                            putExtra("MODE", "SELECTION")
                        }
                        placeDetailLauncher.launch(intent)
                    },
                    onOpenAi = { navigation.open(TravelDestination.AiTrip) }
                )
            }
        }
    }
}
