package com.yeshandev.bytetelly.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.DailySeries
import com.yeshandev.bytetelly.core.DailyUsage
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.core.TimeRanges
import com.yeshandev.bytetelly.core.Traffic
import com.yeshandev.bytetelly.data.OwnerInfo
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.historyLoader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

data class DetailsUi(val series: DailySeries, val today: Traffic, val thisMonth: Traffic, val days30: Traffic, val days90: Traffic)

class DetailsViewModel(private val c: AppContainer, val owner: Owner.App) : ViewModel() {
    val info: OwnerInfo = c.catalog.describe(owner)
    private val manual = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val state: StateFlow<Load<DetailsUi>> = historyLoader(c.usageAccess, manual) {
        val now = System.currentTimeMillis()
        val zone = TimeZone.getDefault()
        val series = c.monitor.dailyOwnerUsage(owner, DAYS, now, zone)
        fun sum(days: List<DailyUsage>) = days.fold(Traffic.ZERO) { a, d -> a + d.traffic }
        val monthStart = TimeRanges.startOfMonth(now, zone)
        DetailsUi(
            series,
            today = sum(series.days.takeLast(1)),
            thisMonth = sum(series.days.filter { it.day.startMillis >= monthStart }),
            days30 = sum(series.days.takeLast(30)),
            days90 = sum(series.days),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    fun refresh() {
        manual.tryEmit(Unit)
    }

    companion object {
        /** Android keeps per-app history for about 90 days. */
        const val DAYS = 90
    }
}
