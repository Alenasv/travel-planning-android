package com.example.travel_planning.activity

import android.content.Intent
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.os.bundleOf
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.travel_planning.R
import com.example.travel_planning.ui.HomeRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.view_model.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

private const val HOME_SCREEN = "home/screen"
private const val CREATE_TRIP_SCREEN = "trips/create/screen"

private val screenFade = tween<Float>(
    durationMillis = 260,
    easing = Easing(AccelerateDecelerateInterpolator()::getInterpolation)
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TravelPlanningTheme {
                val controller = rememberNavController()
                val navigation = remember(controller) { TravelActivityNavigation(controller) }

                Surface(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = controller,
                        startDestination = HOME_SCREEN,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = { fadeIn(screenFade) },
                        exitTransition = { fadeOut(screenFade) },
                        popEnterTransition = { fadeIn(screenFade) },
                        popExitTransition = { fadeOut(screenFade) }
                    ) {
                        composable(HOME_SCREEN) { entry ->
                            HomeRoute(
                                viewModel = viewModel,
                                onAddTrip = {
                                    if (controller.currentBackStackEntry?.id == entry.id) {
                                        controller.navigate(CREATE_TRIP_SCREEN)
                                    }
                                },
                                onOpenCategory = { category ->
                                    navigation.open(TravelDestination.CategoryPlaces, bundleOf("CATEGORY" to category))
                                    overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                                },
                                onEditTrip = { tripId ->
                                    navigation.open(TravelDestination.EditTrip, bundleOf("TRIP_ID" to tripId))
                                    overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                                },
                                onShareTrip = ::shareTrip
                            )
                        }

                        composable(CREATE_TRIP_SCREEN) { entry ->
                            CreateTripRoute(
                                viewModel = hiltViewModel(entry),
                                navigation = navigation,
                                onClose = {
                                    if (controller.currentBackStackEntry?.id == entry.id) {
                                        controller.popBackStack()
                                    }
                                }
                            )
                        }

                        travelActivityDestinations()
                    }
                }
            }
        }
    }

    private fun shareTrip(tripId: Long) {
        lifecycleScope.launch {
            val text = viewModel.buildShareText(tripId) ?: return@launch
            val intent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, text)
                type = "text/plain"
            }
            startActivity(Intent.createChooser(intent, "Поделиться поездкой"))
        }
    }
}
