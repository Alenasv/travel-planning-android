package com.example.travel_planning.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import com.example.travel_planning.BuildConfig
import com.example.travel_planning.db.dao.InteractionEventDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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
            events.newestUploadableEventId(uploadableInteractionTypes)
                .distinctUntilChanged().filterNotNull().collect { schedule() }
        }
    }

    private suspend fun schedule() {
        try {
            val workManager = WorkManager.getInstance(context)
            val active = workManager.getWorkInfosForUniqueWorkFlow("interaction-sync")
                .first()
                .filterNot { it.state.isFinished }
            val policy = when {
                active.size > 2 -> ExistingWorkPolicy.REPLACE
                active.isEmpty() -> ExistingWorkPolicy.KEEP
                active.any { it.state != WorkInfo.State.RUNNING } -> return
                else -> ExistingWorkPolicy.APPEND_OR_REPLACE
            }
            val request = OneTimeWorkRequestBuilder<InteractionSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            workManager.enqueueUniqueWork("interaction-sync", policy, request).await()
            Log.d("InteractionSync", "Interaction upload requested")
        } catch (error: IllegalStateException) {
            Log.w("InteractionSync", "Could not schedule interaction upload", error)
        }
    }
}
