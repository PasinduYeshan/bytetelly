package com.yeshandev.bytetelly.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.DeviceUsage
import com.yeshandev.bytetelly.core.LiveThroughput
import com.yeshandev.bytetelly.core.OwnerUsage
import com.yeshandev.bytetelly.core.Rate
import com.yeshandev.bytetelly.core.TimeRanges
import com.yeshandev.bytetelly.core.Transport
import com.yeshandev.bytetelly.core.UsageReport
import com.yeshandev.bytetelly.data.OwnerInfo
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.historyLoader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

data class LiveUi(
    val current: Rate? = null,
    val history: List<Rate> = emptyList(),
    val unsupported: Boolean = false,
)

data class OwnerRow(val usage: OwnerUsage, val info: OwnerInfo)

data class TodayUi(val device: DeviceUsage, val report: UsageReport, val top: List<OwnerRow>)

class DashboardViewModel(private val c: AppContainer) : ViewModel() {

    private val stopDelay = SharingStarted.WhileSubscribed(5_000)
    private val manual = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val mode = c.monitor.mode

    /** Sampled once per second only while the dashboard is visible. */
    val live: StateFlow<LiveUi> = c.monitor.throughput()
        .scan(LiveUi()) { acc, t ->
            when (t) {
                LiveThroughput.Unsupported -> acc.copy(unsupported = true)
                is LiveThroughput.Sample -> acc.copy(current = t.rate, history = (acc.history + t.rate).takeLast(GRAPH_SECONDS))
            }
        }
        .stateIn(viewModelScope, stopDelay, LiveUi())

    val transport: StateFlow<Transport?> = c.network.transport().stateIn(viewModelScope, stopDelay, null)

    val today: StateFlow<Load<TodayUi>> = historyLoader(c.usageAccess, manual) {
        val range = TimeRanges.today(System.currentTimeMillis(), TimeZone.getDefault())
        val report = c.monitor.ownerUsage(range)
        val device = c.monitor.deviceUsage(range)
        TodayUi(device, report, report.owners.take(TOP_APPS).map { OwnerRow(it, c.catalog.describe(it.owner)) })
    }.stateIn(viewModelScope, stopDelay, Load.Loading)

    fun refresh() {
        manual.tryEmit(Unit)
    }

    companion object {
        const val GRAPH_SECONDS = 60
        const val TOP_APPS = 5
    }
}
