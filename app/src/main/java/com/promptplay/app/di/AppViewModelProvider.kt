package com.promptplay.app.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.promptplay.app.PromptPlayApplication
import com.promptplay.app.ui.screens.home.HomeViewModel
import com.promptplay.app.ui.screens.prompt.PromptViewModel
import com.promptplay.app.ui.screens.planning.PlanningViewModel
import com.promptplay.app.ui.screens.variant.VariantViewModel
import com.promptplay.app.ui.screens.preview.PreviewViewModel
import com.promptplay.app.ui.screens.editor.EditorViewModel
import com.promptplay.app.ui.screens.assets.AssetViewModel
import com.promptplay.app.ui.screens.settings.SettingsViewModel
import com.promptplay.app.ui.screens.export.ExportViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            HomeViewModel(
                projectRepository = promptPlayApplication().container.projectRepository,
                templateRepository = promptPlayApplication().container.templateRepository
            )
        }
        initializer {
            PromptViewModel(
                sessionManager = promptPlayApplication().container.gameDesignSessionManager
            )
        }
        initializer {
            PlanningViewModel(
                planner = promptPlayApplication().container.gamePlanner,
                sessionManager = promptPlayApplication().container.gameDesignSessionManager
            )
        }
        initializer {
            VariantViewModel(
                sessionManager = promptPlayApplication().container.gameDesignSessionManager,
                variantGenerator = promptPlayApplication().container.variantImageGenerator,
                planner = promptPlayApplication().container.gamePlanner
            )
        }
        initializer {
            SettingsViewModel(
                keyStore = promptPlayApplication().container.userKeyStore,
                providerManager = promptPlayApplication().container.providerManager,
                applicationContext = promptPlayApplication().applicationContext
            )
        }
        initializer {
            com.promptplay.app.ui.screens.library.LibraryViewModel(
                projectRepository = promptPlayApplication().container.projectRepository
            )
        }
        initializer {
            PreviewViewModel(
                sessionManager = promptPlayApplication().container.gameDesignSessionManager
            )
        }
        initializer {
            EditorViewModel(
                sessionManager = promptPlayApplication().container.gameDesignSessionManager,
                providerManager = promptPlayApplication().container.providerManager
            )
        }
        initializer {
            AssetViewModel(
                sessionManager = promptPlayApplication().container.gameDesignSessionManager,
                variantImageGenerator = promptPlayApplication().container.variantImageGenerator
            )
        }
        initializer {
            ExportViewModel(
                projectRepository = promptPlayApplication().container.projectRepository,
                applicationContext = promptPlayApplication().applicationContext
            )
        }
    }
}

fun CreationExtras.promptPlayApplication(): PromptPlayApplication =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PromptPlayApplication)
