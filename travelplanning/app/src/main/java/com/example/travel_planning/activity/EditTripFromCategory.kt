package com.example.travel_planning.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.ui.TripEditorRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.TripEditViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.async

@AndroidEntryPoint
class EditTripFromCategory : ComponentActivity() {
    private val viewModel: TripEditViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val selectedPlaceIds = intent.getStringArrayListExtra("SELECTED_PLACE_IDS") ?: emptyList()
        viewModel.initSelectedPlaces(this, selectedPlaceIds)
        val defaultTitle = lifecycleScope.async { viewModel.prepareDefaultTitle() }

        setTravelContent(TravelDestination.CategoryTrip) { navigation ->
            TravelPlanningTheme {
                val addPlaceLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        result.data?.getStringArrayListExtra("SELECTED_PLACE_IDS")?.let { ids ->
                            viewModel.handleSelectedPlaces(this@EditTripFromCategory, ids)
                        }
                    }
                }

                val placeDetailLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val data = result.data ?: return@rememberLauncherForActivityResult
                        val placeId = data.getStringExtra("PLACE_ID") ?: return@rememberLauncherForActivityResult
                        viewModel.handlePlaceDetailResult(
                            this@EditTripFromCategory, placeId, data.getBooleanExtra("IS_SELECTED", true)
                        )
                    }
                }

                TripEditorRoute(
                    viewModel = viewModel,
                    mode = TripEditorMode.Category,
                    scope = lifecycleScope,
                    onBack = { returnToHome(navigation) },
                    onClose = { returnToHome(navigation) },
                    saveTrip = {
                        defaultTitle.await()
                        viewModel.saveCreate()
                    },
                    onPickPlaces = { ids ->
                        val intent = navigation.intentForResult(TravelDestination.PickPlaces)
                        intent.putStringArrayListExtra("SELECTED_PLACE_IDS", ArrayList(ids))
                        addPlaceLauncher.launch(intent)
                    },
                    onOpenPlace = { id, isSelected ->
                        val intent = navigation.intentForResult(TravelDestination.PlaceDetail).apply {
                            putExtra("PLACE_ID", id)
                            putExtra("DRAFT_ID", viewModel.draftId)
                            putExtra("IS_SELECTED", isSelected)
                            putExtra("MODE", "SELECTION")
                        }
                        placeDetailLauncher.launch(intent)
                    }
                )
            }
        }
    }

    private fun returnToHome(navigation: TravelActivityNavigation) {
        navigation.open(TravelDestination.Home)
        finish()
    }
}
