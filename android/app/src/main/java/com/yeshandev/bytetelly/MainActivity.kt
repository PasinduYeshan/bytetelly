package com.yeshandev.bytetelly

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.yeshandev.bytetelly.ui.ByteTellyRoot
import com.yeshandev.bytetelly.ui.theme.ByteTellyTheme

class MainActivity : ComponentActivity() {

    private val container get() = (application as ByteTellyApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ByteTellyTheme { ByteTellyRoot(container, onExit = ::finish) } }
    }

    override fun onResume() {
        super.onResume()
        // The user may have granted Usage Access or installed/removed apps while we were away.
        container.usageAccess.refresh()
        container.catalog.invalidate()
    }
}
