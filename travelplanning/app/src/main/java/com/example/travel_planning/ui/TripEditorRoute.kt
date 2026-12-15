package com.example.travel_planning.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.utils.DeleteConfirmationDialog
import com.example.travel_planning.utils.UnsavedTripDialog
import com.example.travel_planning.view_model.TripEditViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal enum class TripEditorMode { Create, Edit, Ai, Category }

@Composable
internal fun TripEditorRoute(
    viewModel: TripEditViewModel,
    mode: TripEditorMode,
    scope: CoroutineScope,
    onBack: () -> Unit,
    onClose: () -> Unit,
    saveTrip: suspend () -> Unit,
    onPickPlaces: (List<String>) -> Unit,
    onOpenPlace: (String, Boolean) -> Unit,
    deleteSavedTrip: (suspend () -> Unit)? = null
) {
    val trip by viewModel.tripState.collectAsStateWithLifecycle()
    val defaultTitle by viewModel.defaultTitle.collectAsStateWithLifecycle()
    val hasReturnedFromChild by viewModel.hasReturnedFromChild.collectAsStateWithLifecycle()

    val manualCreate = mode == TripEditorMode.Create
    val fromCategory = mode == TripEditorMode.Category
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun saveAndClose() {
        scope.launch {
            saveTrip()
            onClose()
        }
    }

    Surface(
        modifier = if (mode == TripEditorMode.Edit || mode == TripEditorMode.Ai) {
            Modifier.fillMaxSize()
        } else {
            Modifier
        }
    ) {
        TripEditScreen(
            trip = trip,
            isCreateMode = mode != TripEditorMode.Edit,
            defaultTitle = defaultTitle,
            showGeneratedTitle = fromCategory || mode == TripEditorMode.Ai ||
                (manualCreate && hasReturnedFromChild),
            onTitleChange = { viewModel.updateTripTitle(it) },
            onDateChange = { viewModel.updateTripDate(it) },
            onNotesChange = { viewModel.updateTripNotes(it) },
            onBackClick = {
                if (viewModel.hasChanges()) showUnsavedDialog = true else onBack()
            },
            onSaveTrip = { saveAndClose() },
            onAddPlaceClick = {
                onPickPlaces(trip.places.map { it.id })
            },
            onRemovePlaceClick = { viewModel.removePlace(it) },
            onPlaceClick = { place ->
                onOpenPlace(place.id, !fromCategory || trip.places.any { it.id == place.id })
            },
            deleteTrip = {
                if (fromCategory) onClose()
                else if (deleteSavedTrip != null) showDeleteDialog = true
            }
        )

        if (showDeleteDialog && deleteSavedTrip != null) {
            DeleteConfirmationDialog(
                title = "Вы уверены, что хотите удалить?",
                onConfirm = {
                    scope.launch {
                        deleteSavedTrip()
                        showDeleteDialog = false
                        onClose()
                    }
                },
                onDismiss = { showDeleteDialog = false }
            )
        }

        if (showUnsavedDialog) {
            UnsavedTripDialog(
                onSave = {
                    showUnsavedDialog = false
                    saveAndClose()
                },
                onDelete = {
                    showUnsavedDialog = false
                    onClose()
                },
                onDismiss = { showUnsavedDialog = false }
            )
        }
    }
}
