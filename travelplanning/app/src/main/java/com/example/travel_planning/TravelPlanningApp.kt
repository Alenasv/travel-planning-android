package com.example.travel_planning

import android.app.Application
import com.example.travel_planning.sync.InteractionSyncScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TravelPlanningApp : Application() {
    @Inject lateinit var interactionSync: InteractionSyncScheduler

    override fun onCreate() {
        super.onCreate()
        interactionSync.start()
    }
}
