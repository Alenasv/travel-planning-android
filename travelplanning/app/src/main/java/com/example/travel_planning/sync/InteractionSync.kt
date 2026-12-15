package com.example.travel_planning.sync

import android.util.Log
import com.example.travel_planning.BuildConfig
import com.example.travel_planning.db.dao.InteractionEventDao
import com.example.travel_planning.network.Api
import com.example.travel_planning.network.InteractionBatch
import com.example.travel_planning.network.InteractionBatchResponse
import com.example.travel_planning.network.InteractionPayload
import com.google.gson.JsonParseException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

internal val uploadableInteractionTypes = buildList {
    addAll(listOf("category_opened", "category_filtered", "place_added", "recommendation_excluded"))
    if (BuildConfig.UPLOAD_PLACE_REMOVED) add("place_removed")
}

class InteractionSync internal constructor(
    private val events: InteractionEventDao,
    private val uploadTypes: List<String> = uploadableInteractionTypes,
    private val send: suspend (InteractionBatch) -> Response<InteractionBatchResponse>
) {
    @Inject
    constructor(events: InteractionEventDao, api: Api) : this(events, send = api::sendInteractions)

    suspend fun needsRetry(): Boolean {
        var limit = 100
        repeat(8) {
            val batch = events.pendingForUpload(uploadTypes, limit)
            if (batch.isEmpty()) return false
            Log.d("InteractionSync", "Sending interaction batch of ${batch.size}")
            val response = try {
                send(InteractionBatch(batch.map(::InteractionPayload)))
            } catch (error: IOException) {
                Log.w("InteractionSync", "Network error; will retry: ${error.javaClass.simpleName}")
                return true
            } catch (error: JsonParseException) {
                Log.w("InteractionSync", "Invalid response for interaction batch", error)
                return false
            }

            val status = response.code()
            response.errorBody()?.close()
            Log.d("InteractionSync", "Interaction batch HTTP $status")
            if (status == 413 && batch.size > 1) {
                limit = batch.size / 2
                return@repeat
            }
            if (status == 429 || status in 500..599) return true
            val body = response.body()
            if (status != 200 || body == null) {
                Log.w("InteractionSync", "Interaction batch retained after HTTP $status")
                return false
            }

            val acceptedIds = body.acceptedIds.orEmpty().toSet()
            val rejectedIds = body.rejected.orEmpty().mapNotNull { rejection ->
                val row = rejection.index?.let(batch::getOrNull)
                if (row != null &&
                    (rejection.id == null || rejection.id == row.id) &&
                    (rejection.code == "invalid_event" || rejection.code == "event_id_conflict")
                ) row.id else null
            }
            val terminalIds = batch.map { it.id }.filter { it in acceptedIds || it in rejectedIds }
            if (terminalIds.isEmpty()) {
                Log.w("InteractionSync", "Interaction batch response did not confirm any entries")
                return false
            }
            events.deleteByIds(terminalIds)
            Log.d("InteractionSync", "Removed ${terminalIds.size} completed interaction events")
            if (terminalIds.size < batch.size) return true
        }
        return events.hasPendingForUpload(uploadTypes)
    }
}
