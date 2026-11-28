package com.nexvora.writeai.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.writeai.engine.PREF_ONBOARDED
import com.nexvora.writeai.engine.PREF_THEME
import com.nexvora.writeai.engine.WriteAiViewModel

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val TABS = listOf(
  Tab("home", "Home", Icons.Outlined.Home), Tab("write", "Write", Icons.Outlined.Edit),
  Tab("history", "History", Icons.Outlined.History), Tab("favorites", "Favorites", Icons.Outlined.Favorite),
  Tab("settings", "Settings", Icons.Outlined.Settings),
)

@Composable
fun WriteAiRoot(mm: ModelManagerViewModel) {
  val vm: WriteAiViewModel = viewModel()
  vm.attach(mm)
  val prefs by vm.prefs.collectAsState()
  WriteTheme(pureBlack = prefs?.get(PREF_THEME) == "Pure Black") {
    AppBackground { WriteAiNav(vm, mm) }
  }
}

@Composable
private fun WriteAiNav(vm: WriteAiViewModel, mm: ModelManagerViewModel) {
  val nav = rememberNavController()
  val prefs by vm.prefs.collectAsState()
  val entry by nav.currentBackStackEntryAsState()
  val route = entry?.destination?.route
  val showBar = TABS.any { it.route == route }

  fun tool(id: String) = nav.navigate("tool/$id")
  fun tab(r: String) = nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
  fun enterApp() = nav.navigate("home") { popUpTo(0) { inclusive = true } }
  fun saved(t: String, id: Long) = nav.navigate("saved/$t/$id")

  androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f)) {
      NavHost(nav, startDestination = "splash") {
        composable("splash") {
          SplashScreen {
            if (vm.prefs.value?.get(PREF_ONBOARDED) == "true") enterApp() else nav.navigate("onboarding") { popUpTo(0) { inclusive = true } }
          }
        }
        composable("onboarding") { OnboardingScreen(vm, mm) { vm.setPref(PREF_ONBOARDED, "true"); enterApp() } }
        composable("home") {
          HomeScreen(vm, mm, ::tool, { tab("write") }, { nav.navigate("models") }, { nav.navigate("premium") }, { tab("history") }, { tab("favorites") }, ::saved)
        }
        composable("write") { WriteTab(::tool) }
        composable("history") { HistoryTab(vm, ::saved) }
        composable("favorites") { FavoritesTab(vm, ::saved) }
        composable("settings") { SettingsTab(vm, mm, { nav.navigate("models") }, { nav.navigate("premium") }, { nav.navigate("about") }) }
        composable("tool/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
          ToolScreen(vm, e.arguments?.getString("id").orEmpty(), { nav.popBackStack() }, { nav.navigate("models") })
        }
        composable("saved/{type}/{id}", arguments = listOf(navArgument("type") { type = NavType.StringType }, navArgument("id") { type = NavType.LongType })) { e ->
          SavedDetailScreen(vm, e.arguments?.getString("type").orEmpty(), e.arguments?.getLong("id") ?: 0L, { nav.popBackStack() }, ::tool)
        }
        composable("models") { ModelCenterScreen(vm, mm, { nav.popBackStack() }) }
        composable("premium") { PremiumScreen { nav.popBackStack() } }
        composable("about") { AboutScreen { nav.popBackStack() } }
      }
    }
    if (showBar) {
      NavigationBar(containerColor = NV.Surface) {
        for (t in TABS) NavigationBarItem(
          selected = route == t.route, onClick = { tab(t.route) },
          icon = { Icon(t.icon, t.label) }, label = { Text(t.label) },
          colors = NavigationBarItemDefaults.colors(selectedIconColor = NV.Accent, selectedTextColor = NV.Accent,
            unselectedIconColor = NV.TextDim, unselectedTextColor = NV.TextDim, indicatorColor = NV.Primary.copy(alpha = 0.35f)),
        )
      }
    }
  }
}
