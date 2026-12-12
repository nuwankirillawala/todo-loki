package com.todoloki.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import com.todoloki.app.ui.AppRoot
import com.todoloki.app.ui.AppViewModel
import com.todoloki.app.ui.theme.AppTheme
import com.todoloki.app.ui.theme.LocalPalette
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.isSystemInDarkTheme
import com.todoloki.app.ui.theme.buildPalette

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_TASK = "openTask" }

    private val vm: AppViewModel by viewModels()
    private val openTask = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handle(intent)
        setContent {
            val settings by vm.settings.collectAsState()
            val s = settings ?: return@setContent
            val dark = buildPalette(s, isSystemInDarkTheme()).isDark
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            AppTheme(s) {
                AppRoot(vm, s, openTask.value) { openTask.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        val id = i?.getLongExtra(EXTRA_TASK, 0L) ?: 0L
        if (id != 0L) { openTask.value = id; vm.splashDone.value = true }
    }
}
