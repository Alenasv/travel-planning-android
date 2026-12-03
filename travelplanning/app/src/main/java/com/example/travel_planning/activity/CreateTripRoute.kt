package com.example.travel_planning.activity

import android.app.Activity.RESULT_OK
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.ui.TripEditorRoute
import com.example.travel_planning.view_model.TripEditViewModel

@Composable
internal fun CreateTripRoute(
    viewModel: TripEditViewModel,
    navigation: TravelActivityNavigation,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ready by produceState(false, viewModel) {
        viewModel.initCreateMode()
        value = true
    }

    val addPlaceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringArrayListExtra("SELECTED_PLACE_IDS")?.let { ids ->
                viewModel.handleSelectedPlaces(context, ids)
                viewModel.onReturnedFromChild()
            }
        }
    }

    val placeDetailLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val placeId = result.data?.getStringExtra("PLACE_ID")
            val isSelected = result.data?.getBooleanExtra("IS_SELECTED", true) ?: true
            if (placeId != null && !isSelected) viewModel.removePlace(placeId)
        }
    }

    if (!ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    TripEditorRoute(
        viewModel = viewModel,
        mode = TripEditorMode.Create,
        scope = scope,
        onBack = onClose,
        onClose = onClose,
        saveTrip = {
            if (viewModel.hasChanges()) viewModel.saveCreate()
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
