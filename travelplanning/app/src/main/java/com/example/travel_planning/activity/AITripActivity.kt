package com.example.travel_planning.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.bundleOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.ui.AITripScreen
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.AITripViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AITripActivity : ComponentActivity() {
    private val viewModel: AITripViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setTravelContent(TravelDestination.AiTrip) { navigation ->

            LaunchedEffect(Unit) {
                viewModel.pendingDraft.collect { draftId ->
                    if (draftId != null) {
                        navigation.open(
                            TravelDestination.EditTrip,
                            bundleOf("MODE" to "AI", "TRIP_ID" to 0L, "DRAFT_ID" to draftId)
                        )
                        viewModel.navigationHandled()
                    }
                }
            }
            TravelPlanningTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
                val generationError by viewModel.generationError.collectAsStateWithLifecycle()

                AITripScreen(
                    uiState = uiState,
                    isGenerating = isGenerating,
                    generationError = generationError,
                    onRetry = viewModel::loadClusters,
                    onBack = { finish() },
                    onGenerate = { selectedTags, selectedMetro, topK ->
                        viewModel.generateRoute(selectedTags, selectedMetro, topK)
                    }
                )
            }
        }
    }
}