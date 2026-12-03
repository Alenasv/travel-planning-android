package com.example.travel_planning.activity

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.ActivityNavigator
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.activity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlin.reflect.KClass

internal enum class TravelDestination(val route: String, val activityClass: KClass<out Activity>) {
    Home("home", MainActivity::class),
    EditTrip("trips/edit", EditTripActivity::class),
    CategoryPlaces("places/category", AddFromTheCategory::class),
    CategoryTrip("trips/from-category", EditTripFromCategory::class),
    PickPlaces("places/pick", AddPlaceActivity::class),
    PlaceDetail("places/detail", PlaceDetailActivity::class),
    AiTrip("trips/ai", AITripActivity::class)
}

internal class TravelActivityNavigation(private val controller: NavHostController) {
    fun open(destination: TravelDestination, arguments: Bundle? = null) {
        controller.navigate(activityDestination(destination).id, arguments)
    }

    fun intentForResult(destination: TravelDestination): Intent =
        Intent(checkNotNull(activityDestination(destination).intent))

    private fun activityDestination(destination: TravelDestination): ActivityNavigator.Destination =
        checkNotNull(controller.graph.findNode(destination.route) as? ActivityNavigator.Destination)
}

internal fun ComponentActivity.setTravelContent(
    screen: TravelDestination,
    content: @Composable (TravelActivityNavigation) -> Unit
) {
    setContent { TravelActivityNavHost(screen, content) }
}

@Composable
private fun TravelActivityNavHost(
    screen: TravelDestination,
    content: @Composable (TravelActivityNavigation) -> Unit
) {
    val controller = rememberNavController()
    val navigation = remember(controller) { TravelActivityNavigation(controller) }
    val startRoute = "${screen.route}/screen"

    NavHost(
        navController = controller,
        startDestination = startRoute,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None }
    ) {
        composable(startRoute) { content(navigation) }
        travelActivityDestinations()
    }
}

internal fun NavGraphBuilder.travelActivityDestinations() {
    TravelDestination.entries.forEach { destination ->
        activity(destination.route) { activityClass = destination.activityClass }
    }
}
