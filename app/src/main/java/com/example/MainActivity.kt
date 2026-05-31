package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.BacktestingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignalsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TraderViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TraderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDark by viewModel.isDarkTheme.collectAsState()
            
            MyApplicationTheme(darkTheme = isDark, dynamicColor = false) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Dashboard.route

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        Column {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                                thickness = 1.dp
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                val items = listOf(
                                    Screen.Dashboard,
                                    Screen.Signals,
                                    Screen.Backtesting,
                                    Screen.Settings
                                )
                                items.forEach { screen ->
                                    val selected = currentRoute == screen.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (currentRoute != screen.route) {
                                                navController.navigate(screen.route) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = screen.icon,
                                                contentDescription = screen.title,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = screen.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(
                            route = Screen.Dashboard.route,
                            enterTransition = { fadeIn(animationSpec = spring()) },
                            exitTransition = { fadeOut(animationSpec = spring()) }
                        ) {
                            DashboardScreen(viewModel = viewModel)
                        }

                        composable(
                            route = Screen.Signals.route,
                            enterTransition = { fadeIn(animationSpec = spring()) },
                            exitTransition = { fadeOut(animationSpec = spring()) }
                        ) {
                            SignalsScreen(viewModel = viewModel)
                        }

                        composable(
                            route = Screen.Backtesting.route,
                            enterTransition = { fadeIn(animationSpec = spring()) },
                            exitTransition = { fadeOut(animationSpec = spring()) }
                        ) {
                            BacktestingScreen(viewModel = viewModel)
                        }

                        composable(
                            route = Screen.Settings.route,
                            enterTransition = { fadeIn(animationSpec = spring()) },
                            exitTransition = { fadeOut(animationSpec = spring()) }
                        ) {
                            SettingsScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Dashboard : Screen("dashboard", "Market", Icons.Default.TrendingUp)
    object Signals : Screen("signals", "AI Signals", Icons.Default.AutoAwesome)
    object Backtesting : Screen("backtesting", "Backtest", Icons.Default.QueryStats)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}
