package com.yeshandev.bytetelly.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.DailySeries
import com.yeshandev.bytetelly.core.DeviceUsage
import com.yeshandev.bytetelly.core.TimeRanges
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.historyLoader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

data class HistoryUi(val periods: List<Pair<String, DeviceUsage>>, val daily: DailySeries)

class HistoryViewModel(private val c: AppContainer) : ViewModel() {
    private val manual = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val state: StateFlow<Load<HistoryUi>> = historyLoader(c.usageAccess, manual) {
        val now = System.currentTimeMillis()
        val zone = TimeZone.getDefault()
        val periods = listOf(
            "Today" to TimeRanges.today(now, zone),
            "Yesterday" to TimeRanges.yesterday(now, zone),
            "Last 7 days" to TimeRanges.lastDays(7, now, zone),
            "This month" to TimeRanges.thisMonth(now, zone),
            "Last month" to TimeRanges.lastMonth(now, zone),
            "Last 90 days" to TimeRanges.lastDays(90, now, zone),
        ).map { (label, range) -> label to c.monitor.deviceUsage(range) }
        HistoryUi(periods, c.monitor.dailyDeviceUsage(90, now, zone))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    fun refresh() {
        manual.tryEmit(Unit)
    }
}
