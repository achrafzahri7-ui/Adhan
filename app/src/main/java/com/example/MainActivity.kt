package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.PrayerViewModel
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PrayerTimesTheme

private sealed class AppDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  data object Prayers : AppDestination("prayers", "المواقيت", Icons.Filled.AccessTimeFilled, Icons.Outlined.AccessTime, "nav_prayers")
  data object Qibla : AppDestination("qibla", "القبلة", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_qibla")
  data object Adhkar : AppDestination("adhkar", "الأذكار", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_adhkar")
  data object Settings : AppDestination("settings", "الإعدادات", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

private val destinations = listOf(
  AppDestination.Prayers,
  AppDestination.Qibla,
  AppDestination.Adhkar,
  AppDestination.Settings,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: PrayerViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      PrayerTimesTheme(themeMode = uiState.settings.themeMode) {
        PrayerAppShell(viewModel = viewModel, uiState = uiState)
      }
    }
  }
}

@Composable
private fun PrayerAppShell(
  viewModel: PrayerViewModel,
  uiState: com.example.ui.PrayerUiState,
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  val onNavigate: (AppDestination) -> Unit = { dest ->
    navController.navigate(dest.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            destinations.forEach { dest ->
              val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail {
            destinations.forEach { dest ->
              val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = AppDestination.Prayers.route,
          modifier = Modifier.weight(1f),
        ) {
          composable(AppDestination.Prayers.route) {
            PrayerTimesScreen(
              uiState = uiState,
              onDetectLocation = viewModel::detectCurrentLocation,
              onSelectCity = viewModel::selectCity,
              onTogglePrayerAlert = viewModel::togglePrayerNotification,
              onStopAdhan = viewModel::stopAdhan,
              onTestAdhan = { viewModel.triggerTestAdhan(context) },
            )
          }
          composable(AppDestination.Qibla.route) {
            QiblaScreen(uiState = uiState)
          }
          composable(AppDestination.Adhkar.route) {
            AdhkarScreen(
              uiState = uiState,
              onIncrementTasbih = viewModel::incrementTasbih,
              onResetTasbih = viewModel::resetTasbih,
              onSelectTasbihPhrase = viewModel::selectTasbihPhrase,
              onIncrementDhikr = viewModel::incrementDhikr,
              onResetDhikr = viewModel::resetDhikr,
            )
          }
          composable(AppDestination.Settings.route) {
            SettingsScreen(
              uiState = uiState,
              onSelectMethod = viewModel::setCalculationMethod,
              onSelectMadhhab = viewModel::setAsrMadhhab,
              onSelectSound = viewModel::setAdhanSound,
              onToggleMasterNotifications = viewModel::setNotificationsEnabled,
              onTogglePrayerNotification = viewModel::togglePrayerNotification,
              onHijriAdjustment = viewModel::setHijriAdjustment,
              onThemeModeChange = viewModel::setThemeMode,
              onPreviewSound = { opt -> viewModel.previewAdhanSound(context, opt) },
              onStopSound = viewModel::stopAdhan,
              onTestAdhan = { viewModel.triggerTestAdhan(context) },
            )
          }
        }
      }
    }
  }
}
