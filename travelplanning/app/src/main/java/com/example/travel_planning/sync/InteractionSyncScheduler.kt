package com.example.travel_planning.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.travel_planning.BuildConfig
import com.example.travel_planning.db.dao.InteractionEventDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class InteractionSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val events: InteractionEventDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start() {
        if (!BuildConfig.DEBUG) return
        scope.launch {
            events.newestEventId().distinctUntilChanged().filterNotNull().collect { schedule() }
        }
    }

    private fun schedule() {
        try {
            val request = OneTimeWorkRequestBuilder<InteractionSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("interaction-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        } catch (error: IllegalStateException) {
            Log.w("InteractionSync", "Could not schedule interaction upload", error)
        }
    }
}
