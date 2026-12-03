package com.example.travel_planning.activity

import com.example.travel_planning.R
import android.content.Intent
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
class AddPlaceActivity : ComponentActivity() {


    private val viewModel: AddPlaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initiallySelectedIds =
            intent.getStringArrayListExtra("SELECTED_PLACE_IDS") ?: arrayListOf()

        val allPlaces: List<Place> =
            loadJsonListFromInternal(this, "places.json")

        if (savedInstanceState == null) {
            viewModel.initPlaces(allPlaces)
            viewModel.setInitialSelectedPlaces(initiallySelectedIds.toSet())
            viewModel.checkConnection()
        }

        setTravelContent(TravelDestination.PickPlaces) { navigation ->
            TravelPlanningTheme {
                val placeDetailLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val placeId = result.data?.getStringExtra("PLACE_ID") ?: return@rememberLauncherForActivityResult
                        val isSelected = result.data?.getBooleanExtra("IS_SELECTED", false) ?: false
                        viewModel.togglePlace(placeId, isSelected)
                    }
                }

                PlacePickerRoute(
                    viewModel = viewModel,
                    allPlaces = allPlaces,
                    onBack = {
                        returnSelection(initiallySelectedIds)
                        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    },
                    onSave = { ids ->
                        returnSelection(ids)
                        overridePendingTransition(0, 0)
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

    private fun returnSelection(ids: List<String>) {
        val result = Intent().apply {
            putStringArrayListExtra("SELECTED_PLACE_IDS", ArrayList(ids))
        }
        setResult(RESULT_OK, result)
        finish()
    }
}
