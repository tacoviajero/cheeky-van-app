package com.machinedashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.machinedashboard.data.ObdSessionController
import com.machinedashboard.domain.ConnectionError
import com.machinedashboard.domain.ConnectionPhase
import com.machinedashboard.domain.ConnectionStatus
import com.machinedashboard.domain.ConnectionTarget
import com.machinedashboard.domain.SimulationScenario
import com.machinedashboard.domain.TelemetryRepository
import com.machinedashboard.domain.TelemetrySample
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class DashboardSource { DEMO, TEST_ADAPTER, BLUETOOTH }

data class DashboardUiState(
    val source: DashboardSource = DashboardSource.DEMO,
    val sample: TelemetrySample? = null,
    val connection: ConnectionStatus = ConnectionStatus(),
    val retrying: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val scenarios: MutableStateFlow<SimulationScenario>,
    repository: TelemetryRepository,
    private val session: ObdSessionController,
    private val startLiveService: (Long) -> Unit
) : ViewModel() {
    val uiState = session.selection.flatMapLatest { selected ->
        val mode = when (selected.target) {
            null -> DashboardSource.DEMO
            ConnectionTarget.TestAdapter -> DashboardSource.TEST_ADAPTER
            is ConnectionTarget.Bluetooth -> DashboardSource.BLUETOOTH
        }
        if (mode == DashboardSource.DEMO) {
            repository.samples.map { DashboardUiState(mode, it) }
        } else {
            combine(session.samples, session.status) { sample, status ->
                val displayedStatus = if (selected.requested) {
                    status
                } else {
                    selected.startupError?.let {
                        ConnectionStatus(ConnectionPhase.ERROR, error = it)
                    } ?: ConnectionStatus()
                }
                DashboardUiState(
                    mode,
                    sample.takeIf {
                        selected.requested && status.phase == ConnectionPhase.CONNECTED
                    },
                    displayedStatus,
                    retrying = selected.liveRequested && status.phase == ConnectionPhase.ERROR
                )
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0),
        DashboardUiState()
    )

    fun selectScenario(scenario: SimulationScenario) {
        showDemo()
        scenarios.value = scenario
    }

    fun connect(target: ConnectionTarget) {
        val generation = session.request(target)
        if (target is ConnectionTarget.Bluetooth) {
            try {
                startLiveService(generation)
            } catch (_: SecurityException) {
                session.fail(generation, ConnectionError.PERMISSION)
            } catch (_: IllegalStateException) {
                session.fail(generation, ConnectionError.CONNECTION)
            }
        } else {
            session.activate(generation)
        }
    }

    fun disconnect() = session.disconnect()

    fun showDemo() = session.showDemo()

    fun simulateLoss() = session.simulateLoss()

    override fun onCleared() {
        if (session.selection.value.target == ConnectionTarget.TestAdapter) {
            session.showDemo()
        }
    }
}
