package com.pecheverriam.bachewatch.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.domain.usecase.AuthenticateAnonymouslyUseCase
import com.pecheverriam.bachewatch.domain.usecase.FetchReportsUseCase
import com.pecheverriam.bachewatch.domain.usecase.ResolveAddressUseCase
import com.pecheverriam.bachewatch.domain.usecase.VoteReportUseCase
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val fetchReportsUseCase: FetchReportsUseCase,
    private val authenticateAnonymouslyUseCase: AuthenticateAnonymouslyUseCase,
    private val resolveAddressUseCase: ResolveAddressUseCase,
    private val voteReportUseCase: VoteReportUseCase
) : ViewModel() {

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching

    /**
     * Resolves written address text into coordinates and invokes a callback with them.
     */
    fun searchLocation(query: String, onResult: (LatLng) -> Unit, onError: () -> Unit) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _isSearching.value = true
            val queryWithContext = "$query, México"
            val coords = resolveAddressUseCase(queryWithContext)
            if (coords != null) {
                onResult(LatLng(coords.first, coords.second))
            } else {
                onError()
            }
            _isSearching.value = false
        }
    }

    /**
     * Cold flow from local database converted to state flow to survive configuration changes.
     */
    val cachedReports: StateFlow<List<PotholeReport>> = fetchReportsUseCase.getLocalCache()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _networkState = MutableStateFlow<NetworkResult<List<PotholeReport>>?>(null)
    val networkState: StateFlow<NetworkResult<List<PotholeReport>>?> = _networkState

    private val _authState = MutableStateFlow<NetworkResult<String>?>(null)
    val authState: StateFlow<NetworkResult<String>?> = _authState

    init {
        authenticateUser()
    }

    /**
     * Signs in user anonymously if no valid session is active in Firebase.
     */
    fun authenticateUser() {
        viewModelScope.launch {
            _authState.value = NetworkResult.Loading
            _authState.value = authenticateAnonymouslyUseCase()
        }
    }

    /**
     * Triggers a remote fetch from Firestore based on proximity bounds.
     */
    fun fetchReports(latitude: Double, longitude: Double, radiusInKm: Double = 5.0) {
        viewModelScope.launch {
            _networkState.value = NetworkResult.Loading
            _networkState.value = fetchReportsUseCase.refreshFromNetwork(latitude, longitude, radiusInKm)
        }
    }

    /**
     * Casts a vote on a pothole report.
     */
    fun voteReport(reportId: String, stillThere: Boolean) {
        viewModelScope.launch {
            voteReportUseCase(reportId, stillThere)
        }
    }
}
