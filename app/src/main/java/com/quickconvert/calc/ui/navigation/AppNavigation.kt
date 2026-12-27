package com.quickconvert.calc.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.quickconvert.calc.R
import com.quickconvert.calc.ui.calculators.CalculatorsRoute
import com.quickconvert.calc.ui.converter.ConverterRoute
import com.quickconvert.calc.ui.history.HistoryRoute
import com.quickconvert.calc.ui.settings.SettingsRoute

enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    CONVERTER("converter", R.string.nav_converter, Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz),
    CALCULATORS("calculators", R.string.nav_calculators, Icons.Filled.Calculate, Icons.Outlined.Calculate),
    HISTORY("history", R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    showMessage: (String) -> Unit,
    onActionCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.CONVERTER.route,
        modifier = modifier
    ) {
        composable(TopLevelDestination.CONVERTER.route) {
            ConverterRoute(showMessage = showMessage, onActionCompleted = onActionCompleted)
        }
        composable(TopLevelDestination.CALCULATORS.route) {
            CalculatorsRoute(showMessage = showMessage, onActionCompleted = onActionCompleted)
        }
        composable(TopLevelDestination.HISTORY.route) {
            HistoryRoute(
                onOpenConverter = { navController.navigateTopLevel(TopLevelDestination.CONVERTER.route) },
                onOpenCalculators = { navController.navigateTopLevel(TopLevelDestination.CALCULATORS.route) }
            )
        }
        composable(TopLevelDestination.SETTINGS.route) {
            SettingsRoute()
        }
    }
}
