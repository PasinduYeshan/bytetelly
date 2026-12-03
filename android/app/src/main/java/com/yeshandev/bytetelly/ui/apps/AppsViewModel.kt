package com.yeshandev.bytetelly.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Coverage
import com.yeshandev.bytetelly.core.TimeRange
import com.yeshandev.bytetelly.core.TimeRanges
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.dashboard.OwnerRow
import com.yeshandev.bytetelly.ui.historyLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

enum class Period(val label: String) {
    TODAY("Today"),
    WEEK("7 days"),
    THIS_MONTH("This month"),
    DAYS_30("30 days"),
    DAYS_90("90 days"),
    ;

    fun range(now: Long, zone: TimeZone): TimeRange = when (this) {
        TODAY -> TimeRanges.today(now, zone)
        WEEK -> TimeRanges.lastDays(7, now, zone)
        THIS_MONTH -> TimeRanges.thisMonth(now, zone)
        DAYS_30 -> TimeRanges.lastDays(30, now, zone)
        // Android keeps per-app history for about 90 days.
        DAYS_90 -> TimeRanges.lastDays(90, now, zone)
    }
}

enum class Sort(val label: String) {
    TOTAL("Most data"), DOWNLOAD("Download"), UPLOAD("Upload"), NAME("Name");

    fun next(): Sort = entries[(ordinal + 1) % entries.size]
}

data class AppsUi(val rows: List<OwnerRow>, val coverage: Coverage, val hiddenSystem: Int)

class AppsViewModel(private val c: AppContainer) : ViewModel() {

    val period = MutableStateFlow(Period.TODAY)
    val sort = MutableStateFlow(Sort.TOTAL)
    val showSystem = MutableStateFlow(true)
    private val manual = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val loaded = period.flatMapLatest { p ->
        historyLoader(c.usageAccess, manual) {
            val range = p.range(System.currentTimeMillis(), TimeZone.getDefault())
            val report = c.monitor.ownerUsage(range)
            report.owners.map { OwnerRow(it, c.catalog.describe(it.owner)) } to report.coverage
        }
    }

    /** Sorting happens only when data or the user's choice changes, so focus does not jump around. */
    val state: StateFlow<Load<AppsUi>> = combine(loaded, sort, showSystem) { load, s, system ->
        when (load) {
            is Load.Ready -> {
                val (rows, coverage) = load.value
                val visible = if (system) rows else rows.filterNot { it.info.isSystem }
                Load.Ready(AppsUi(sortRows(visible, s), coverage, rows.size - visible.size))
            }
            Load.Loading -> Load.Loading
            Load.NeedsAccess -> Load.NeedsAccess
            is Load.Failed -> load
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Load.Loading)

    fun refresh() {
        manual.tryEmit(Unit)
    }
}

fun sortRows(rows: List<OwnerRow>, sort: Sort): List<OwnerRow> = when (sort) {
    Sort.TOTAL -> rows.sortedByDescending { it.usage.traffic.totalBytes }
    Sort.DOWNLOAD -> rows.sortedByDescending { it.usage.traffic.rxBytes }
    Sort.UPLOAD -> rows.sortedByDescending { it.usage.traffic.txBytes }
    Sort.NAME -> rows.sortedBy { it.info.label.lowercase() }
}
