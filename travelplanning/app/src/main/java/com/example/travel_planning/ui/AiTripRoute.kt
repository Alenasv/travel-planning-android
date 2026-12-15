package com.example.travel_planning.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travel_planning.view_model.AITripViewModel

@Composable
internal fun AiTripRoute(viewModel: AITripViewModel, onBack: () -> Unit, onDraftReady: (String) -> Unit) {
    LaunchedEffect(Unit) {
        viewModel.pendingDraft.collect { draftId ->
            if (draftId != null) {
                onDraftReady(draftId)
                viewModel.navigationHandled()
            }
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val generationError by viewModel.generationError.collectAsStateWithLifecycle()

    AITripScreen(
        uiState = uiState,
        isGenerating = isGenerating,
        generationError = generationError,
        initialInterests = viewModel.initialInterests,
        onRetry = viewModel::loadClusters,
        onBack = onBack,
        onGenerate = viewModel::generateRoute
    )
}
