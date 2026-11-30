package com.yeshandev.bytetelly

import android.app.Application
import com.yeshandev.bytetelly.core.UsageMonitor
import com.yeshandev.bytetelly.data.AppCatalog
import com.yeshandev.bytetelly.data.DeviceThroughputSampler
import com.yeshandev.bytetelly.data.NetworkStateMonitor
import com.yeshandev.bytetelly.data.PassiveMonitor
import com.yeshandev.bytetelly.data.SystemUsageReader
import com.yeshandev.bytetelly.data.UsageAccess

class ByteTellyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency wiring. Small enough that a DI framework would cost more than it saves. */
class AppContainer(app: Application) {
    val usageAccess = UsageAccess(app)
    val network = NetworkStateMonitor(app)
    val catalog = AppCatalog(app)
    val monitor: UsageMonitor = PassiveMonitor(SystemUsageReader(app), DeviceThroughputSampler())
}
