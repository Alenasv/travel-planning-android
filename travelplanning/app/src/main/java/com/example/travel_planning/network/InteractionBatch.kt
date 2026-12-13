package com.example.travel_planning.network

import com.example.travel_planning.db.entities.InteractionEventEntity
import com.google.gson.annotations.SerializedName

data class InteractionBatch(val events: List<InteractionPayload>)

data class InteractionPayload(
    val id: String,
    @SerializedName("installation_id") val installationId: String,
    val type: String,
    val category: String,
    @SerializedName("place_id") val placeId: String?,
    @SerializedName("occurred_at") val occurredAt: Long
) {
    constructor(event: InteractionEventEntity) : this(
        event.id, event.installationId, event.type, event.category, event.placeId, event.occurredAt
    )
}

data class InteractionBatchResponse(
    @SerializedName("accepted_ids") val acceptedIds: List<String>?,
    val rejected: List<RejectedInteraction>?
)

data class RejectedInteraction(val index: Int?, val id: String?, val code: String?)
