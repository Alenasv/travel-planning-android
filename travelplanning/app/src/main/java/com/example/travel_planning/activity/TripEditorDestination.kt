package com.example.travel_planning.activity

import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.travel_planning.ui.AiTripRoute
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.ui.TripEditorRoute
import com.example.travel_planning.view_model.TripEditViewModel

private const val EDIT_TRIP_SCREEN = "trips/edit/{tripId}"
private const val AI_TRIP_SCREEN = "trips/ai"
private const val AI_EDITOR_SCREEN = "trips/ai/edit/{DRAFT_ID}"

internal fun NavHostController.openSavedTrip(tripId: Long) {
    navigate("trips/edit/$tripId")
}

internal fun NavHostController.openAiTrip() {
    navigate(AI_TRIP_SCREEN)
}

internal fun NavGraphBuilder.tripDestinations(controller: NavHostController, homeScreen: String) {
    composable(EDIT_TRIP_SCREEN, arguments = listOf(navArgument("tripId") { type = NavType.LongType })) { entry ->
        controller.TripEditorDestination(
            entry = entry,
            mode = TripEditorMode.Edit,
            tripId = requireNotNull(entry.arguments).getLong("tripId")
        )
    }

    composable(AI_TRIP_SCREEN) { entry ->
        AiTripRoute(
            viewModel = hiltViewModel(entry),
            onBack = { if (controller.isCurrent(entry)) controller.popBackStack() },
            onDraftReady = { draftId ->
                if (controller.isCurrent(entry)) controller.navigate("trips/ai/edit/${Uri.encode(draftId)}")
            }
        )
    }

    composable(AI_EDITOR_SCREEN, arguments = listOf(navArgument("DRAFT_ID") { type = NavType.StringType })) { entry ->
        controller.TripEditorDestination(entry, TripEditorMode.Ai) {
            controller.navigate(homeScreen) {
                popUpTo(AI_EDITOR_SCREEN) { inclusive = true }
            }
        }
    }
}

@Composable
internal fun NavHostController.TripEditorDestination(
    entry: NavBackStackEntry,
    mode: TripEditorMode,
    initialIds: List<String> = emptyList(),
    tripId: Long? = null,
    closeEditor: () -> Unit = { popBackStack() }
) {
    val context = LocalContext.current.applicationContext
    val viewModel: TripEditViewModel = hiltViewModel(entry)
    val fromCategory = mode == TripEditorMode.Category
    val ready by produceState(false, entry) {
        when (mode) {
            TripEditorMode.Category -> {
                viewModel.initSelectedPlaces(context, initialIds)
                viewModel.prepareDefaultTitle()
            }
            TripEditorMode.Edit -> viewModel.initEditMode(requireNotNull(tripId))
            TripEditorMode.Create -> viewModel.initCreateMode()
            TripEditorMode.Ai -> {
                viewModel.initCreateMode()
                viewModel.prepareDefaultTitle()
            }
        }
        value = true
    }

    if (!ready) {
        PlaceNavigationLoading()
        return
    }

    val applyingPickerResult = ObservePlaceResult<ArrayList<String>>(entry, PICKED_IDS) { ids ->
        viewModel.handleSelectedPlaces(context, ids)
        if (mode == TripEditorMode.Create) viewModel.onReturnedFromChild()
    }
    val applyingDetailResult = ObservePlaceResult<Bundle>(entry, PLACE_SELECTION) { result ->
        val id = result.getString(PLACE_ID) ?: return@ObservePlaceResult
        val selected = result.getBoolean(SELECTED)
        if (fromCategory) viewModel.handlePlaceDetailResult(context, id, selected)
        else if (!selected) viewModel.removePlace(id)
    }

    if (applyingPickerResult || applyingDetailResult) {
        PlaceNavigationLoading()
        return
    }

    val onClose: () -> Unit = { if (isCurrent(entry)) closeEditor() }
    TripEditorRoute(
        viewModel = viewModel,
        mode = mode,
        scope = rememberCoroutineScope(),
        onBack = onClose,
        onClose = onClose,
        saveTrip = {
            if (mode == TripEditorMode.Edit) {
                viewModel.saveEdit()
            } else if (mode != TripEditorMode.Create || viewModel.hasChanges()) {
                viewModel.saveCreate()
            }
        },
        onPickPlaces = { ids ->
            if (isCurrent(entry)) openPlacePicker(initialIds = ids, draftId = viewModel.draftId)
        },
        onOpenPlace = { id, selected -> if (isCurrent(entry)) openPlaceDetail(id, selected, viewModel.draftId) },
        deleteSavedTrip = tripId?.let { id ->
            suspend {
                viewModel.deleteTrip(id)
                Unit
            }
        }
    )
}
