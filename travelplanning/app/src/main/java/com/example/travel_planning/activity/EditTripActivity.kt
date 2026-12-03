package com.example.travel_planning.activity

import com.example.travel_planning.R
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.ui.TripEditorRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.TripEditViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class EditTripActivity : ComponentActivity() {
    private val viewModel: TripEditViewModel by viewModels()

    private var tripId: Long = -1

    private val addPlaceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val selectedIds = result.data?.getStringArrayListExtra("SELECTED_PLACE_IDS")
            if (selectedIds != null) {
                viewModel.handleSelectedPlaces(this, selectedIds)
            }
        }
    }

    private val placeDetailLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val placeId = result.data?.getStringExtra("PLACE_ID")
            val isSelected = result.data?.getBooleanExtra("IS_SELECTED", true) ?: true

            if (placeId != null && !isSelected) {
                viewModel.removePlace(placeId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val mode = intent.getStringExtra("MODE") ?: "EDIT"
        tripId = intent.getLongExtra("TRIP_ID", -1L)


        viewModel.loadData(mode, tripId)

        setTravelContent(TravelDestination.EditTrip) { navigation ->
            TravelPlanningTheme {
                TripEditorRoute(
                    viewModel = viewModel,
                    mode = if (mode == "AI") TripEditorMode.Ai else TripEditorMode.Edit,
                    scope = lifecycleScope,
                    onBack = { returnToHome(navigation) },
                    onClose = { returnToHome(navigation) },
                    saveTrip = { viewModel.saveTrip(mode) },
                    onPickPlaces = { ids ->
                        val intent = navigation.intentForResult(TravelDestination.PickPlaces).apply {
                            putExtra("TRIP_ID", tripId)
                            putStringArrayListExtra("SELECTED_PLACE_IDS", ArrayList(ids))
                        }
                        addPlaceLauncher.launch(intent)
                        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    },
                    onOpenPlace = { id, isSelected ->
                        val intent = navigation.intentForResult(TravelDestination.PlaceDetail).apply {
                            putExtra("PLACE_ID", id)
                            putExtra("DRAFT_ID", viewModel.draftId)
                            putExtra("IS_SELECTED", isSelected)
                            putExtra("MODE", "SELECTION")
                        }
                        placeDetailLauncher.launch(intent)
                    },
                    deleteSavedTrip = { viewModel.deleteTrip(tripId) }
                )
            }
        }
    }

    private fun returnToHome(navigation: TravelActivityNavigation) {
        navigation.open(TravelDestination.Home)
        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
        finish()
    }
}
