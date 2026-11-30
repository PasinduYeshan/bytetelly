package com.yeshandev.bytetelly.ui

import com.yeshandev.bytetelly.data.UsageAccess
import com.yeshandev.bytetelly.data.UsageAccessRequiredException
import com.yeshandev.bytetelly.ui.components.Load
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest

/**
 * Loads Android-history data when Usage Access is granted: once on start, again every
 * [periodMillis] while collected, and whenever [manual] fires. Android only persists network
 * history periodically, so polling faster would cost CPU without showing fresher data.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> historyLoader(
    access: UsageAccess,
    manual: MutableSharedFlow<Unit>,
    periodMillis: Long = 5 * 60_000L,
    load: suspend () -> T,
): Flow<Load<T>> = access.granted.flatMapLatest { granted ->
    if (!granted) {
        flowOf(Load.NeedsAccess)
    } else {
        val ticks = flow {
            while (true) {
                emit(Unit)
                delay(periodMillis)
            }
        }
        merge(ticks, manual).transformLatest {
            emit(
                try {
                    Load.Ready(load())
                } catch (e: UsageAccessRequiredException) {
                    access.refresh()
                    Load.NeedsAccess
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    Load.Failed("Android could not provide network statistics: ${e.message ?: e.javaClass.simpleName}")
                },
            )
        }.onStart { emit(Load.Loading) }
    }
}
