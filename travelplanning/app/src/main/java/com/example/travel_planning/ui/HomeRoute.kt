package com.example.travel_planning.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.utils.DeleteConfirmationDialog
import com.example.travel_planning.view_model.MainViewModel

@Composable
internal fun HomeRoute(
    viewModel: MainViewModel,
    onAddTrip: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onEditTrip: (Long) -> Unit,
    onShareTrip: (Long) -> Unit
) {
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val allPlaces by viewModel.allPlaces.collectAsStateWithLifecycle()
    val isLoadingState by viewModel.isLoadingState.collectAsStateWithLifecycle()
    var resetSelection by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(Unit) { viewModel.loadInitialData() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (showDeleteDialog) {
            DeleteConfirmationDialog(
                title = "Удалить выбранные записи?",
                onConfirm = {
                    viewModel.confirmDelete()
                    resetSelection?.invoke()
                },
                onDismiss = {
                    viewModel.dismissDeleteDialog()
                    resetSelection?.invoke()
                }
            )
        }

        MainScreen(
            onAddTripClick = onAddTrip,
            onGalleryItemClick = onOpenCategory,
            onEditTripClick = onEditTrip,
            trips = trips,
            allPlaces = allPlaces,
            isLoadingState = isLoadingState,
            onDeleteTrips = viewModel::requestDeleteTrips,
            onSelectionResetCallback = { resetSelection = it },
            onShareTripClick = onShareTrip
        )
    }
}
