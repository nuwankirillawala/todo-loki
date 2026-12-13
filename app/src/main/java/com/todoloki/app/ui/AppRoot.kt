package com.todoloki.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.todoloki.app.data.Task
import com.todoloki.app.settings.AppTheme
import com.todoloki.app.settings.Settings
import com.todoloki.app.ui.screens.AllTasksScreen
import com.todoloki.app.ui.screens.DetailScreen
import com.todoloki.app.ui.screens.DoneScreen
import com.todoloki.app.ui.screens.EditScreen
import com.todoloki.app.ui.screens.LokiSplash
import com.todoloki.app.ui.screens.MatrixScreen
import com.todoloki.app.ui.screens.SettingsScreen
import com.todoloki.app.ui.screens.TodayScreen
import com.todoloki.app.ui.theme.LocalPalette
import kotlinx.coroutines.launch

/** Everything a screen needs to act: data, navigation and the undo snackbar. */
class Ui(
    val vm: AppViewModel,
    val nav: NavHostController,
    val settings: Settings,
    val deleteWithUndo: (Task) -> Unit,
    val toast: (String) -> Unit,
) {
    fun open(id: Long) = nav.navigate("detail/$id")
    fun edit(id: Long = 0L, quadrant: Int = -1, day: Long = Long.MIN_VALUE) =
        nav.navigate("edit?id=$id&q=$quadrant&day=$day")
    fun back() { nav.popBackStack() }
    fun settings() = nav.navigate("settings")
    /** Opens All tasks on one Eisenhower view (e.g. "DO_FIRST", "URGENT"). */
    fun showView(view: String) = nav.navigate("all?view=$view") {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Today", Icons.Rounded.Today),
    Tab("all", "All tasks", Icons.AutoMirrored.Rounded.List),
    Tab("matrix", "Matrix", Icons.Rounded.GridView),
    Tab("done", "Done", Icons.Rounded.TaskAlt),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppRoot(vm: AppViewModel, settings: Settings, openTask: Long?, onOpened: () -> Unit) {
    val p = LocalPalette.current
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val ui = remember(settings) {
        Ui(vm, nav, settings,
            deleteWithUndo = { t ->
                vm.delete(t)
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val r = snackbar.showSnackbar("Task deleted", "Undo", duration = SnackbarDuration.Short)
                    if (r == SnackbarResult.ActionPerformed) vm.restore(t)
                }
            },
            toast = { msg -> scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(msg) } })
    }
    val notifAsk = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (!settings.askedPermissions) {
            vm.updateSettings { it.copy(askedPermissions = true) }
            if (android.os.Build.VERSION.SDK_INT >= 33) notifAsk.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(openTask) {
        if (openTask != null) { nav.navigate("detail/$openTask"); onOpened() }
    }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isTab = tabs.any { route?.substringBefore("?") == it.route }
    val ime = WindowInsets.isImeVisible

    Box(Modifier.fillMaxSize().background(p.bg)) {
        Scaffold(
            containerColor = p.bg,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = { if (isTab && !ime) BottomBar(route) { r ->
                nav.navigate(r) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            } },
        ) { pad ->
            NavHost(nav, startDestination = "today", modifier = Modifier.padding(pad)) {
                composable("today") { TodayScreen(ui) }
                composable("all?view={view}", arguments = listOf(navArgument("view") { type = NavType.StringType; nullable = true; defaultValue = null })) {
                    AllTasksScreen(ui, it.arguments?.getString("view"))
                }
                composable("matrix") { MatrixScreen(ui) }
                composable("done") { DoneScreen(ui) }
                composable("settings") { SettingsScreen(ui) }
                composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    DetailScreen(ui, it.arguments?.getLong("id") ?: 0L)
                }
                composable(
                    "edit?id={id}&q={q}&day={day}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("q") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("day") { type = NavType.LongType; defaultValue = Long.MIN_VALUE },
                    )
                ) {
                    val a = it.arguments
                    EditScreen(ui, a?.getLong("id") ?: 0L, a?.getInt("q") ?: -1, a?.getLong("day") ?: Long.MIN_VALUE)
                }
            }
        }
        val splashDone by vm.splashDone.collectAsState()
        AnimatedVisibility(
            visible = settings.theme == AppTheme.LOKI && settings.showSplash && !splashDone,
            enter = fadeIn(), exit = fadeOut(),
        ) {
            LokiSplash(settings) { vm.splashDone.value = true }
        }
        LaunchedEffect(Unit) { if (settings.theme != AppTheme.LOKI || !settings.showSplash) vm.splashDone.value = true }
    }
}

@Composable
private fun BottomBar(route: String?, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(if (p.isLoki) p.surface else p.bg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(64.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { t ->
                val sel = t.route == route?.substringBefore("?")
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onSelect(t.route) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(if (sel) p.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 3.dp)
                    ) {
                        Icon(t.icon, t.label, tint = if (sel) (if (p.isLoki) p.accent else p.text) else p.faint, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(t.label, fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (sel) (if (p.isLoki) p.accent else p.text) else p.faint)
                }
            }
        }
    }
}
