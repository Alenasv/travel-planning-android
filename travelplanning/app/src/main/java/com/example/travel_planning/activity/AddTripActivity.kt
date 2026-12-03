package com.example.travel_planning.activity

import com.example.travel_planning.R
import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.ui.TripEditorRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.TripEditViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AddTripActivity : ComponentActivity() {
    private val viewModel: TripEditViewModel by viewModels()


    private lateinit var addPlaceLauncher: ActivityResultLauncher<Intent>
    private lateinit var placeDetailLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        setupLaunchers()

        lifecycleScope.launch {
            viewModel.initCreateMode()
        }

        setTravelContent(TravelDestination.CreateTrip) { navigation ->
            TravelPlanningTheme {
                TripEditorRoute(
                    viewModel = viewModel,
                    mode = TripEditorMode.Create,
                    scope = lifecycleScope,
                    onBack = {
                        finish()
                        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    },
                    onClose = { returnToHome(navigation) },
                    saveTrip = { viewModel.saveCreate() },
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

    private fun setupLaunchers() {
        addPlaceLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val updatedIds = result.data?.getStringArrayListExtra("SELECTED_PLACE_IDS")
                if (updatedIds != null) {
                    viewModel.handleSelectedPlaces(this, updatedIds)
                    viewModel.onReturnedFromChild()
                }
            }
        }

        placeDetailLauncher = registerForActivityResult(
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
    }

    private fun returnToHome(navigation: TravelActivityNavigation) {
        navigation.open(TravelDestination.Home)
        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
        finish()
    }
}