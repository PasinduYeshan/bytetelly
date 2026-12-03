package com.yeshandev.bytetelly.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yeshandev.bytetelly.AppContainer
import com.yeshandev.bytetelly.core.Coverage
import com.yeshandev.bytetelly.core.DailyUsage
import com.yeshandev.bytetelly.core.Owner
import com.yeshandev.bytetelly.core.TimeRange
import com.yeshandev.bytetelly.core.TimeRanges
import com.yeshandev.bytetelly.ui.components.Load
import com.yeshandev.bytetelly.ui.dashboard.OwnerRow
import com.yeshandev.bytetelly.ui.historyLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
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

    /** The row the remote is on. */
    val focused = MutableStateFlow<Owner?>(null)

    /** The row the preview pane shows: the focused one, or the first row before any has focus. */
    val previewed = MutableStateFlow<Owner?>(null)

    private val weekCache = HashMap<Int, Pair<Long, List<DailyUsage>>>()

    /**
     * The previewed app's last [PREVIEW_DAYS] days. Waits for focus to settle, so scrolling through
     * the list does not query Android for every row passed, and keeps results for a few minutes.
     */
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val week: StateFlow<Preview> = previewed.debounce(PREVIEW_SETTLE_MILLIS).mapLatest { owner ->
        if (owner !is Owner.App) return@mapLatest Preview(owner, null)
        val now = System.currentTimeMillis()
        val cached = weekCache[owner.uid]?.takeIf { now - it.first < PREVIEW_CACHE_MILLIS }?.second
        val days = cached ?: try {
            c.monitor.dailyOwnerUsage(owner, PREVIEW_DAYS, now, TimeZone.getDefault()).days
                .also { weekCache[owner.uid] = now to it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // The pane shows totals without the chart.
        }
        Preview(owner, days)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preview(null, null))

    fun refresh() {
        weekCache.clear()
        manual.tryEmit(Unit)
    }

    data class Preview(val owner: Owner?, val days: List<DailyUsage>?)

    companion object {
        const val PREVIEW_DAYS = 7
        private const val PREVIEW_SETTLE_MILLIS = 300L
        private const val PREVIEW_CACHE_MILLIS = 5 * 60_000L
    }
}

fun sortRows(rows: List<OwnerRow>, sort: Sort): List<OwnerRow> = when (sort) {
    Sort.TOTAL -> rows.sortedByDescending { it.usage.traffic.totalBytes }
    Sort.DOWNLOAD -> rows.sortedByDescending { it.usage.traffic.rxBytes }
    Sort.UPLOAD -> rows.sortedByDescending { it.usage.traffic.txBytes }
    Sort.NAME -> rows.sortedBy { it.info.label.lowercase() }
}
