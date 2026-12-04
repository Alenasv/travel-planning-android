package com.example.travel_planning.activity

import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.bundleOf
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.example.travel_planning.ui.PlaceDetailRoute
import com.example.travel_planning.ui.PlacePickerRoute
import com.example.travel_planning.ui.TripEditorMode
import com.example.travel_planning.utils.loadJsonListFromInternal
import com.example.travel_planning.view_model.TripEditViewModel
import com.example.travel_planning.viewmodel.AddPlaceViewModel
import com.example.travel_planning.viewmodel.PlaceDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext

private const val PICK_PLACES_SCREEN = "places/pick/screen"
private const val PLACE_DETAIL_SCREEN = "places/detail/screen"
private const val CATEGORY_TRIP_SCREEN = "trips/from-category/screen"
private const val CATEGORY = "category"
private const val INITIAL_IDS = "initialPlaceIds"
private const val PICKED_IDS = "pickedPlaceIds"
private const val PLACE_ID = "placeId"
private const val SELECTED = "selected"
private const val DRAFT_ID = "draftId"
private const val PLACE_SELECTION = "placeSelection"

internal fun NavHostController.openPlacePicker(
    initialIds: List<String> = emptyList(),
    category: String? = null
) {
    navigate(PICK_PLACES_SCREEN)
    requireNotNull(currentBackStackEntry).savedStateHandle.apply {
        set(INITIAL_IDS, ArrayList(initialIds))
        set(CATEGORY, category)
    }
}

private fun NavHostController.openPlaceDetail(placeId: String, isSelected: Boolean, draftId: String? = null) {
    navigate(PLACE_DETAIL_SCREEN)
    requireNotNull(currentBackStackEntry).savedStateHandle.apply {
        set(PLACE_ID, placeId)
        set(SELECTED, isSelected)
        set(DRAFT_ID, draftId)
    }
}

internal fun NavGraphBuilder.placeDestinations(
    controller: NavHostController,
    activityNavigation: TravelActivityNavigation
) {
    composable(PICK_PLACES_SCREEN) { entry ->
        val context = LocalContext.current.applicationContext
        val viewModel: AddPlaceViewModel = hiltViewModel(entry)
        val state = entry.savedStateHandle
        val category = state.get<String>(CATEGORY)
        val initialIds = state.get<ArrayList<String>>(INITIAL_IDS).orEmpty()

        val places by produceState(viewModel.navigationCatalog, entry) {
            if (value == null) {
                val catalog = withContext(Dispatchers.IO) { loadJsonListFromInternal(context, "places.json") }
                viewModel.initNavigationPicker(catalog, initialIds, category)
                value = viewModel.navigationCatalog
            }
        }

        val catalog = places
        if (catalog == null) {
            PlaceNavigationLoading()
        } else {
            ObservePlaceResult<Bundle>(entry, PLACE_SELECTION) { result ->
                result.getString(PLACE_ID)?.let { viewModel.togglePlace(it, result.getBoolean(SELECTED)) }
            }

            fun returnSelection(ids: List<String>) {
                controller.previousBackStackEntry?.savedStateHandle?.set(PICKED_IDS, ArrayList(ids))
                controller.popBackStack()
            }

            PlacePickerRoute(
                viewModel = viewModel,
                allPlaces = catalog,
                onBack = {
                    if (controller.isCurrent(entry)) {
                        if (category == null) returnSelection(initialIds) else controller.popBackStack()
                    }
                },
                onOpenPlace = { id, selected ->
                    if (controller.isCurrent(entry)) controller.openPlaceDetail(id, selected)
                },
                onSave = save@{ ids ->
                    if (!controller.isCurrent(entry)) return@save
                    if (category == null) {
                        returnSelection(ids)
                    } else if (ids.isEmpty()) {
                        controller.popBackStack()
                    } else {
                        controller.navigate(CATEGORY_TRIP_SCREEN) {
                            popUpTo(PICK_PLACES_SCREEN) { inclusive = true }
                        }
                        requireNotNull(controller.currentBackStackEntry).savedStateHandle[INITIAL_IDS] = ArrayList(ids)
                    }
                },
                onOpenAi = {
                    if (controller.isCurrent(entry)) activityNavigation.open(TravelDestination.AiTrip)
                }
            )
        }
    }

    composable(PLACE_DETAIL_SCREEN) { entry ->
        val context = LocalContext.current.applicationContext
        val viewModel: PlaceDetailViewModel = hiltViewModel(entry)
        val state = entry.savedStateHandle
        val placeId = requireNotNull(state.get<String>(PLACE_ID))

        LaunchedEffect(entry) {
            viewModel.initData(context, placeId, state.get<Boolean>(SELECTED) ?: false, state.get<String>(DRAFT_ID))
        }

        PlaceDetailRoute(viewModel) close@{ selected ->
            if (!controller.isCurrent(entry)) return@close
            if (viewModel.isSelectionChanged()) {
                controller.previousBackStackEntry?.savedStateHandle?.set(
                    PLACE_SELECTION,
                    bundleOf(PLACE_ID to placeId, SELECTED to selected)
                )
            }
            controller.popBackStack()
        }
    }

    composable(CATEGORY_TRIP_SCREEN) { entry ->
        val ids = entry.savedStateHandle.get<ArrayList<String>>(INITIAL_IDS).orEmpty()
        controller.TripCreationDestination(entry, TripEditorMode.Category, ids)
    }
}

@Composable
internal fun NavHostController.TripCreationDestination(
    entry: NavBackStackEntry,
    mode: TripEditorMode,
    initialIds: List<String> = emptyList()
) {
    val context = LocalContext.current.applicationContext
    val viewModel: TripEditViewModel = hiltViewModel(entry)
    val fromCategory = mode == TripEditorMode.Category

    val ready by produceState(false, entry) {
        if (fromCategory) {
            viewModel.initSelectedPlaces(context, initialIds)
            viewModel.prepareDefaultTitle()
        } else {
            viewModel.initCreateMode()
        }
        value = true
    }

    if (!ready) {
        PlaceNavigationLoading()
        return
    }

    val applyingPickerResult = ObservePlaceResult<ArrayList<String>>(entry, PICKED_IDS) { ids ->
        viewModel.handleSelectedPlaces(context, ids)
        if (!fromCategory) viewModel.onReturnedFromChild()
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

    CreateTripRoute(
        viewModel = viewModel,
        mode = mode,
        onClose = { if (isCurrent(entry)) popBackStack() },
        onPickPlaces = { ids -> if (isCurrent(entry)) openPlacePicker(ids) },
        onOpenPlace = { id, selected -> if (isCurrent(entry)) openPlaceDetail(id, selected, viewModel.draftId) }
    )
}

private fun NavHostController.isCurrent(entry: NavBackStackEntry): Boolean =
    currentBackStackEntry?.id == entry.id

@Composable
private fun PlaceNavigationLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun <T : Any> ObservePlaceResult(entry: NavBackStackEntry, key: String, onResult: (T) -> Unit): Boolean {
    val callback by rememberUpdatedState(onResult)
    val state = entry.savedStateHandle
    val results = state.getStateFlow<T?>(key, null)
    val pendingResult by results.collectAsStateWithLifecycle()
    LaunchedEffect(entry, key) {
        entry.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            results.filterNotNull().collect { result ->
                callback(result)
                state.set<T?>(key, null)
            }
        }
    }
    return pendingResult != null
}
