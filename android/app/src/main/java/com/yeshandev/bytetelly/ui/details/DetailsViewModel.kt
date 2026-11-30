package com.yeshandev.bytetelly.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.DailySeries
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.core.Traffic
import com.yeshandev.bytetelly.data.OwnerInfo
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.historyLoader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

data class DetailsUi(val series: DailySeries, val today: Traffic, val week: Traffic, val month: Traffic)

class DetailsViewModel(private val c: AppContainer, val owner: Owner.App) : ViewModel() {
    val info: OwnerInfo = c.catalog.describe(owner)
    private val manual = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val state: StateFlow<Load<DetailsUi>> = historyLoader(c.usageAccess, manual) {
        val series = c.monitor.dailyOwnerUsage(owner, DAYS, System.currentTimeMillis(), TimeZone.getDefault())
        fun sumLast(n: Int) = series.days.takeLast(n).fold(Traffic.ZERO) { a, d -> a + d.traffic }
        DetailsUi(series, sumLast(1), sumLast(7), sumLast(DAYS))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    fun refresh() {
        manual.tryEmit(Unit)
    }

    companion object {
        const val DAYS = 30
    }
}
