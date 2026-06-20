package com.promptplay.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import kotlinx.serialization.Serializable
import com.promptplay.app.ui.screens.home.HomeScreen
import com.promptplay.app.ui.screens.prompt.PromptScreen
import com.promptplay.app.ui.screens.planning.PlanningScreen
import com.promptplay.app.ui.screens.variant.VariantScreen
import com.promptplay.app.ui.screens.preview.PreviewScreen
import com.promptplay.app.ui.screens.editor.EditorScreen
import com.promptplay.app.ui.screens.assets.AssetScreen
import com.promptplay.app.ui.screens.export.ExportScreen
import com.promptplay.app.ui.screens.settings.SettingsScreen
import com.promptplay.app.ui.screens.preview3d.Preview3DScreen

@Serializable data object HomeRoute
@Serializable data object PromptRoute
@Serializable data class PlanningRoute(val sessionId: String?)
@Serializable data class VariantRoute(val sessionId: String, val stageIndex: Int)
@Serializable data class PreviewRoute(val sessionId: String)
@Serializable data class Preview3DRoute(val sessionId: String)
@Serializable data class EditorRoute(val sessionId: String, val fileName: String?)
@Serializable data class AssetsRoute(val sessionId: String)
@Serializable data class ExportRoute(val sessionId: String)
@Serializable data object SettingsRoute

@Serializable data object LibraryRoute

@Composable
fun PromptPlayNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier
    ) {
        composable<HomeRoute> {
            val viewModel: com.promptplay.app.ui.screens.home.HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            HomeScreen(
                onNavigateToPrompt = { navController.navigate(PromptRoute) },
                onNavigateToPreview = { sid -> navController.navigate(PreviewRoute(sid)) },
                onNavigateToSettings = { navController.navigate(SettingsRoute) },
                viewModel = viewModel
            )
        }
        composable<PromptRoute>(
            enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }, animationSpec = tween(300)) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }, animationSpec = tween(300)) + fadeOut() }
        ) {
            val viewModel: com.promptplay.app.ui.screens.prompt.PromptViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            PromptScreen(
                onNavigateToPlanning = { sessionId -> navController.navigate(PlanningRoute(sessionId)) },
                onNavigateBack = { navController.popBackStack() },
                viewModel = viewModel
            )
        }
        composable<PlanningRoute>(
            enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }, animationSpec = tween(300)) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }, animationSpec = tween(300)) + fadeOut() }
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<PlanningRoute>()
            val viewModel: com.promptplay.app.ui.screens.planning.PlanningViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            PlanningScreen(
                sessionId = route.sessionId,
                onNavigateToVariant = { sid, stage -> navController.navigate(VariantRoute(sid, stage)) },
                onNavigateBack = { navController.popBackStack() },
                viewModel = viewModel
            )
        }
        composable<VariantRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<VariantRoute>()
            val viewModel: com.promptplay.app.ui.screens.variant.VariantViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            VariantScreen(
                sessionId = route.sessionId,
                stageIndex = route.stageIndex,
                onNavigateBack = { navController.popBackStack() },
                onContinue = {
                    if (route.stageIndex < 4) {
                        navController.navigate(VariantRoute(route.sessionId, route.stageIndex + 1))
                    } else {
                        navController.navigate(PreviewRoute(route.sessionId))
                    }
                },
                viewModel = viewModel
            )
        }
        composable<PreviewRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PreviewRoute>()
            val viewModel: com.promptplay.app.ui.screens.preview.PreviewViewModel = 
                androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            PreviewScreen(
                sessionId = route.sessionId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEditor = { sid -> navController.navigate(EditorRoute(sid, null)) },
                onNavigateToAssets = { sid -> navController.navigate(AssetsRoute(sid)) },
                onNavigateToExport = { sid -> navController.navigate(ExportRoute(sid)) },
                onNavigateToPreview3D = { sid -> navController.navigate(Preview3DRoute(sid)) },
                viewModel = viewModel
            )
        }
        composable<Preview3DRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<Preview3DRoute>()
            Preview3DScreen(
                sessionId = route.sessionId,
                onBack = { navController.popBackStack() },
                onSwitchTo2D = { navController.popBackStack() }
            )
        }
        composable<EditorRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<EditorRoute>()
            val viewModel: com.promptplay.app.ui.screens.editor.EditorViewModel = 
                androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            EditorScreen(
                sessionId = route.sessionId,
                fileName = route.fileName,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAssets = { sid -> navController.navigate(AssetsRoute(sid)) },
                viewModel = viewModel
            )
        }
        composable<AssetsRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<AssetsRoute>()
            val viewModel: com.promptplay.app.ui.screens.assets.AssetViewModel = 
                androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            AssetScreen(
                sessionId = route.sessionId,
                onNavigateToExport = { sid -> navController.navigate(ExportRoute(sid)) },
                onNavigateBack = { navController.popBackStack() },
                viewModel = viewModel
            )
        }
        composable<ExportRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ExportRoute>()
            val viewModel: com.promptplay.app.ui.screens.export.ExportViewModel = 
                androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            ExportScreen(
                sessionId = route.sessionId,
                onNavigateHome = { 
                    navController.navigate(HomeRoute) {
                        popUpTo(HomeRoute) { inclusive = true }
                    }
                },
                viewModel = viewModel
            )
        }
        composable<SettingsRoute> {
            val viewModel: com.promptplay.app.ui.screens.settings.SettingsViewModel = 
                androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            SettingsScreen(viewModel = viewModel)
        }
        composable<LibraryRoute> {
            val viewModel: com.promptplay.app.ui.screens.library.LibraryViewModel = 
                androidx.lifecycle.viewmodel.compose.viewModel(factory = com.promptplay.app.di.AppViewModelProvider.Factory)
            com.promptplay.app.ui.screens.library.LibraryScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPreview = { sid -> navController.navigate(PreviewRoute(sid)) },
                viewModel = viewModel
            )
        }
    }
}
