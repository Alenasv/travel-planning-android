package com.example.travel_planning.activity

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.ui.TripEditorRoute
import com.example.travel_planning.view_model.TripEditViewModel

@Composable
internal fun CreateTripRoute(
    viewModel: TripEditViewModel,
    mode: TripEditorMode,
    onClose: () -> Unit,
    onPickPlaces: (List<String>) -> Unit,
    onOpenPlace: (String, Boolean) -> Unit
) {
    TripEditorRoute(
        viewModel = viewModel,
        mode = mode,
        scope = rememberCoroutineScope(),
        onBack = onClose,
        onClose = onClose,
        saveTrip = {
            if (mode == TripEditorMode.Category || viewModel.hasChanges()) viewModel.saveCreate()
        },
        onPickPlaces = onPickPlaces,
        onOpenPlace = onOpenPlace
    )
}
