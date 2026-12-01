package com.example.travel_planning.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.db.AppDatabase
import com.example.travel_planning.repository.TripRepository
import com.example.travel_planning.ui.TripEditScreen
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.utils.Place
import com.example.travel_planning.utils.UnsavedTripDialog
import com.example.travel_planning.utils.loadJsonListFromInternal
import com.example.travel_planning.view_model.TripEditViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EditTripFromCategory : ComponentActivity() {
    private val viewModel: TripEditViewModel by viewModels()


    private var selectedPlaceIds = listOf<String>()
    private val showUnsavedDialog = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        selectedPlaceIds = intent.getStringArrayListExtra("SELECTED_PLACE_IDS") ?: emptyList()



        viewModel.initSelectedPlaces(this, selectedPlaceIds)

        setContent {
            TravelPlanningTheme {
                Surface {
                    val trip by viewModel.tripState.collectAsStateWithLifecycle()
                    val defaultTitle by viewModel.defaultTitle.collectAsStateWithLifecycle()
                    val highlightTitleError by viewModel.highlightTitleError.collectAsStateWithLifecycle()

                    val addPlaceLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        if (result.resultCode == RESULT_OK) {
                            result.data?.getStringArrayListExtra("SELECTED_PLACE_IDS")?.let { ids ->
                                viewModel.handleSelectedPlaces(this@EditTripFromCategory, ids)
                            }
                        }
                    }

                    val placeDetailLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        if (result.resultCode == RESULT_OK && result.data != null) {
                            val placeId = result.data!!.getStringExtra("PLACE_ID") ?: return@rememberLauncherForActivityResult
                            val isSelected = result.data!!.getBooleanExtra("IS_SELECTED", true)

                            viewModel.handlePlaceDetailResult(this@EditTripFromCategory, placeId, isSelected)
                        }
                    }

                    TripEditScreen(
                        trip = trip,
                        isCreateMode = true,
                        defaultTitle = defaultTitle,
                        showGeneratedTitle = false,
                        highlightTitleError = highlightTitleError,
                        onTitleChange = { viewModel.updateTripTitle(it) },
                        onDateChange = { viewModel.updateTripDate(it) },
                        onNotesChange = { viewModel.updateTripNotes(it) },
                        onBackClick = {
                            if (!viewModel.isEmpty() && viewModel.hasChanges()) {
                                showUnsavedDialog.value = true
                            } else {
                                intentToMainActivity()
                            }
                        },
                        onSaveTrip = {
                            if (!viewModel.validateTitle()) {
                                return@TripEditScreen
                            }
                            saveTripAndGoToMain()
                        },
                        onAddPlaceClick = {
                            val intent = Intent(
                                this@EditTripFromCategory,
                                AddPlaceActivity::class.java
                            )
                            intent.putStringArrayListExtra(
                                "SELECTED_PLACE_IDS",
                                ArrayList(trip.places.map { it.id })
                            )
                            addPlaceLauncher.launch(intent)
                        },
                        onRemovePlaceClick = { placeId ->
                            viewModel.removePlace(placeId)
                        },
                        onPlaceClick = { place ->
                            val intent = Intent(
                                this@EditTripFromCategory,
                                PlaceDetailActivity::class.java
                            )
                            intent.putExtra("PLACE_ID", place.id)
                            intent.putExtra("DRAFT_ID", viewModel.draftId)
                            intent.putExtra(
                                "IS_SELECTED",
                                trip.places.any { it.id == place.id }
                            )
                            intent.putExtra("MODE", "SELECTION")
                            placeDetailLauncher.launch(intent)
                        },
                        deleteTrip = {
                            intentToMainActivity()
                        }
                    )

                    if (showUnsavedDialog.value) {
                        UnsavedTripDialog(
                            onSave = {
                                showUnsavedDialog.value = false
                                saveTripAndGoToMain()
                            },
                            onDelete = {
                                showUnsavedDialog.value = false
                                intentToMainActivity()
                            },
                            onDismiss = {
                                showUnsavedDialog.value = false
                            }
                        )
                    }
                }
            }
        }
    }

    private fun saveTripAndGoToMain() {
        lifecycleScope.launch {
            viewModel.saveCreate()
            intentToMainActivity()
        }
    }

    private fun intentToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
