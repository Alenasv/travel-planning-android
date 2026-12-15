package com.example.travel_planning.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.travel_planning.network.Api
import com.example.travel_planning.network.downloadPlacesJson
import com.example.travel_planning.utils.Place
import com.example.travel_planning.utils.loadJsonListFromInternal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

data class PlaceCatalogState(
    val places: List<Place> = emptyList(),
    val isLoading: Boolean = true
)

@Singleton
class PlaceCatalog @Inject constructor(
    private val api: Api,
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshLock = Mutex()
    private val _state = MutableStateFlow(PlaceCatalogState())
    val state = _state.asStateFlow()

    private val _online = MutableStateFlow(false)
    val online = _online.asStateFlow()

    init {
        scope.launch {
            refreshLock.withLock {
                if (_state.value.isLoading) {
                    _state.value = PlaceCatalogState(loadJsonListFromInternal(context, "places.json"), false)
                }
            }
            val connectivity = context.getSystemService(ConnectivityManager::class.java)
            callbackFlow<Pair<Network, Boolean>?> {
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                        trySend(network to capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                    }

                    override fun onLost(network: Network) {
                        trySend(null)
                    }
                }
                connectivity.registerDefaultNetworkCallback(callback)
                awaitClose { connectivity.unregisterNetworkCallback(callback) }
            }.distinctUntilChanged().collectLatest { connection ->
                _online.value = connection != null
                if (connection != null) refreshLock.withLock { updateCatalog() }
            }
        }
    }

    fun refresh() {
        scope.launch {
            if (!refreshLock.tryLock()) return@launch
            try {
                updateCatalog()
            } finally {
                refreshLock.unlock()
            }
        }
    }

    private suspend fun updateCatalog() {
        var places = loadJsonListFromInternal(context, "places.json")
        _state.value = PlaceCatalogState(places, true)
        try {
            places = downloadPlacesJson(api, context) ?: places
        } finally {
            _state.value = PlaceCatalogState(places, false)
        }
    }
}
