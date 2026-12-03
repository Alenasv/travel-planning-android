package com.example.travel_planning.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.viewmodel.PlaceDetailViewModel

@Composable
internal fun PlaceDetailRoute(viewModel: PlaceDetailViewModel, onClose: (Boolean) -> Unit) {
    val place by viewModel.currentPlace.collectAsStateWithLifecycle()
    val isSelected by viewModel.isSelected.collectAsStateWithLifecycle()
    val imageFile by viewModel.imageFile.collectAsStateWithLifecycle()

    Surface {
        PlaceDetailScreen(
            place = place,
            isSelected = isSelected,
            imageFile = imageFile,
            onBackClick = { onClose(isSelected) },
            onAddToRouteClick = {
                viewModel.toggleRouteSelection()
                onClose(viewModel.isSelected.value)
            }
        )
    }
}
