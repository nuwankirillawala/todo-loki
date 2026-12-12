package com.todoloki.app

import android.app.Application
import com.todoloki.app.alarm.Notifications
import com.todoloki.app.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TodoApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        appScope.launch { Repo.get(this@TodoApp).rescheduleAll() }
    }
}
