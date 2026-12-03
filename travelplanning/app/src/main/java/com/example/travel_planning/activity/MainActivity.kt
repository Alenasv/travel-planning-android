package com.example.travel_planning.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.core.os.bundleOf
import androidx.lifecycle.lifecycleScope
import com.example.travel_planning.R
import com.example.travel_planning.ui.HomeRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setTravelContent(TravelDestination.Home) { navigation ->
            TravelPlanningTheme {
                HomeRoute(
                    viewModel = viewModel,
                    onAddTrip = {
                        navigation.open(TravelDestination.CreateTrip)
                        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    },
                    onOpenCategory = { category ->
                        navigation.open(TravelDestination.CategoryPlaces, bundleOf("CATEGORY" to category))
                        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    },
                    onEditTrip = { tripId ->
                        navigation.open(TravelDestination.EditTrip, bundleOf("TRIP_ID" to tripId))
                        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    },
                    onShareTrip = { tripId ->
                        lifecycleScope.launch {
                            val text = viewModel.buildShareText(tripId) ?: return@launch
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, text)
                                type = "text/plain"
                            }
                            startActivity(Intent.createChooser(intent, "Поделиться поездкой"))
                        }
                    }
                )
            }
        }
    }
}
