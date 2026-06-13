package com.aistudio.outreachpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aistudio.outreachpro.ui.Screen
import com.aistudio.outreachpro.ui.bottomNavItems
import com.aistudio.outreachpro.ui.screens.*
import com.aistudio.outreachpro.ui.theme.AIOutreachProTheme
import com.aistudio.outreachpro.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AIOutreachProTheme {
                MainApp(vm)
            }
        }
    }
}

@Composable
fun MainApp(vm: MainViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // Routes yang tampilkan bottom nav
    val bottomNavRoutes = bottomNavItems.map { it.screen.route }

    Scaffold(
        bottomBar = {
            if (currentRoute in bottomNavRoutes) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.screen.route,
                            onClick = {
                                navController.navigate(item.screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, item.label) },
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(vm = vm, onNavigate = { route -> navController.navigate(route) })
                }

                composable(Screen.Campaign.route) {
                    CampaignScreen(
                        vm = vm,
                        onNavigateToQueue = {
                            navController.navigate(Screen.Queue.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Queue.route) {
                    QueueScreen(vm = vm)
                }

                composable(Screen.Template.route) {
                    TemplateScreen(vm = vm)
                }

                composable(Screen.Import.route) {
                    ImportScreen(vm = vm)
                }

                composable(Screen.Analytics.route) {
                    AnalyticsScreen(vm = vm)
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(vm = vm)
                }
            }
        }
    }
}
