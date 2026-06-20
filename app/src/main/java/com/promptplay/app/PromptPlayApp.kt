package com.promptplay.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.runtime.LaunchedEffect
import com.promptplay.app.util.DebugLogger
import com.promptplay.app.util.DebugEvent
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.promptplay.app.navigation.HomeRoute
import com.promptplay.app.navigation.PromptRoute
import com.promptplay.app.navigation.LibraryRoute
import com.promptplay.app.navigation.SettingsRoute
import com.promptplay.app.navigation.PreviewRoute
import com.promptplay.app.navigation.EditorRoute
import com.promptplay.app.navigation.PromptPlayNavigation

@Composable
fun PromptPlayApp() {
    val navController = rememberNavController()
    
    LaunchedEffect(navController) {
        navController.addOnDestinationChangedListener { _, destination, _ ->
            DebugLogger.log(DebugEvent.RuntimeEvent(message = "Navigated to ${destination.route}"))
        }
    }
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val context = LocalContext.current
    val application = context.applicationContext as? PromptPlayApplication
    val isOnline by (application?.container?.networkMonitor?.isOnline ?: kotlinx.coroutines.flow.MutableStateFlow(true)).collectAsStateWithLifecycle()

    // Requirements: Bottom navigation visible on Home, Library, Create(Prompt), Settings
    val showBottomNav = currentDestination?.hasRoute(HomeRoute::class) == true ||
            currentDestination?.hasRoute(LibraryRoute::class) == true ||
            currentDestination?.hasRoute(PromptRoute::class) == true ||
            currentDestination?.hasRoute(SettingsRoute::class) == true
            
    // Also explicitly hiding it on game preview and editor screens as requested
    // val hideBottomNav = currentDestination?.hasRoute(PreviewRoute::class) == true || currentDestination?.hasRoute(EditorRoute::class) == true

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            androidx.compose.foundation.layout.Column {
                AnimatedVisibility(
                    visible = showBottomNav,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentDestination?.hasRoute(HomeRoute::class) == true,
                        onClick = {
                            navController.navigate(HomeRoute) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentDestination?.hasRoute(PromptRoute::class) == true,
                        onClick = {
                            navController.navigate(PromptRoute) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Build, contentDescription = "Create") },
                        label = { Text("Create") }
                    )
                    NavigationBarItem(
                        selected = currentDestination?.hasRoute(LibraryRoute::class) == true,
                        onClick = {
                            navController.navigate(LibraryRoute) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Library") },
                        label = { Text("Library") }
                    )
                    NavigationBarItem(
                        selected = currentDestination?.hasRoute(SettingsRoute::class) == true,
                        onClick = {
                            navController.navigate(SettingsRoute) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") }
                    )
                }
            }
            AnimatedVisibility(
                visible = !isOnline,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Text(
                    text = "You are currently offline.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(8.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            }
        }
    ) { innerPadding ->
        // When hiding bottom bar, we still want to give full screen to Preview/Editor
        val modifier = if (showBottomNav) Modifier.padding(innerPadding) else Modifier
        PromptPlayNavigation(
            navController = navController,
            modifier = modifier
        )
    }
}
