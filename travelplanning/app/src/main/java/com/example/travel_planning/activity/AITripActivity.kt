package com.example.travel_planning.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.core.os.bundleOf
import com.example.travel_planning.ui.AiTripRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.AITripViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AITripActivity : ComponentActivity() {
    private val viewModel: AITripViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setTravelContent(TravelDestination.AiTrip) { navigation ->
            TravelPlanningTheme {
                AiTripRoute(viewModel, onBack = ::finish) { draftId ->
                    navigation.open(
                        TravelDestination.EditTrip,
                        bundleOf("MODE" to "AI", "TRIP_ID" to 0L, "DRAFT_ID" to draftId)
                    )
                }
            }
        }
    }
}