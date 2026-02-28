package com.ewelink.geofence.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ewelink.geofence.ui.screens.AddRuleScreen
import com.ewelink.geofence.ui.screens.HomeScreen
import com.ewelink.geofence.ui.screens.LoginScreen
import com.ewelink.geofence.ui.viewmodels.MainViewModel

private const val ROUTE_LOGIN    = "login"
private const val ROUTE_HOME     = "home"
private const val ROUTE_ADD_RULE = "add_rule"

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    viewModel: MainViewModel = viewModel()
) {
    val loginState by viewModel.loginState.collectAsState()
    val startDest  = if (loginState.isLoggedIn) ROUTE_HOME else ROUTE_LOGIN

    NavHost(navController = navController, startDestination = startDest) {

        composable(ROUTE_LOGIN) {
            LoginScreen(
                viewModel      = viewModel,
                onLoginSuccess = {
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(ROUTE_LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(ROUTE_HOME) {
            HomeScreen(
                viewModel = viewModel,
                onAddRule = { navController.navigate(ROUTE_ADD_RULE) },
                onLogout  = {
                    navController.navigate(ROUTE_LOGIN) {
                        popUpTo(ROUTE_HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(ROUTE_ADD_RULE) {
            AddRuleScreen(
                viewModel = viewModel,
                onBack    = { navController.popBackStack() }
            )
        }
    }
}
