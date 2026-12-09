// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.neomambi.iachat.app.adaptive.LocalWindowLayout
import com.neomambi.iachat.ui.catalog.ModelCatalogScreen
import com.neomambi.iachat.ui.chat.ChatScreen
import com.neomambi.iachat.ui.design.AppRail
import com.neomambi.iachat.ui.design.AppSection
import com.neomambi.iachat.ui.design.LocalRailMode
import com.neomambi.iachat.ui.models.ModelConfigScreen
import com.neomambi.iachat.ui.models.ModelsScreen
import com.neomambi.iachat.ui.settings.SettingsScreen

/**
 * Raíz de la navegación. En el móvil las secciones se abren desde el cajón del chat; en tablet,
 * iPad y plegables abiertos se muestran en el riel lateral, siempre visible.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val railMode = LocalWindowLayout.current.useNavigationRail
    val entry by navController.currentBackStackEntryAsState()
    val section = entry?.destination?.section()

    val openSection: (AppSection) -> Unit = { target ->
        if (target == AppSection.Chat) {
            navController.popBackStack(Route.Chat, inclusive = false)
        } else if (railMode) {
            navController.navigate(target.route()) {
                // Las secciones del riel son hermanas: no se apilan unas sobre otras.
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(target.route()) { launchSingleTop = true }
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        when (DemoHooks.section) {
            "models" -> openSection(AppSection.Models)
            "catalog" -> openSection(AppSection.Catalog)
            "settings" -> openSection(AppSection.Settings)
        }
    }

    CompositionLocalProvider(LocalRailMode provides railMode) {
        if (railMode) {
            Row(Modifier.fillMaxSize()) {
                AppRail(selected = section, onSelect = openSection)
                Box(Modifier.weight(1f).fillMaxSize()) {
                    AppGraph(navController, openSection, railMode = true)
                }
            }
        } else {
            AppGraph(navController, openSection, railMode = false)
        }
    }
}

@Composable
private fun AppGraph(
    navController: NavHostController,
    openSection: (AppSection) -> Unit,
    railMode: Boolean,
) {
    // En el móvil las pantallas entran desde la derecha; entre secciones del riel sólo
    // se funden, como al cambiar de pestaña en Neo Mambí.
    val enter: EnterTransition = if (railMode) fadeIn(tween(180))
    else slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(220))
    val exit: ExitTransition = if (railMode) fadeOut(tween(140)) else fadeOut(tween(160))
    val popEnter: EnterTransition = fadeIn(tween(200))
    val popExit: ExitTransition = if (railMode) fadeOut(tween(140))
    else slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(180))

    NavHost(
        navController = navController,
        startDestination = Route.Chat,
        enterTransition = { enter },
        exitTransition = { exit },
        popEnterTransition = { popEnter },
        popExitTransition = { popExit },
    ) {
        composable<Route.Chat> {
            ChatScreen(
                onOpenSettings = { openSection(AppSection.Settings) },
                onOpenModels = { openSection(AppSection.Models) },
                onOpenCatalog = { openSection(AppSection.Catalog) },
            )
        }
        composable<Route.Models> {
            ModelsScreen(
                onBack = { navController.popBackStack() },
                onAddModel = { openSection(AppSection.Catalog) },
                onConfigureModel = { modelId ->
                    navController.navigate(Route.ModelConfig(modelId)) { launchSingleTop = true }
                },
            )
        }
        composable<Route.Settings> {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenLicenses = { navController.navigate(Route.Licenses) { launchSingleTop = true } },
            )
        }
        composable<Route.Licenses> {
            com.neomambi.iachat.ui.settings.LicensesScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.Catalog> {
            ModelCatalogScreen(onBack = { navController.popBackStack() })
        }
        composable<Route.ModelConfig> { backStack ->
            val args = backStack.toRoute<Route.ModelConfig>()
            ModelConfigScreen(
                modelId = args.modelId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private fun AppSection.route(): Route = when (this) {
    AppSection.Chat -> Route.Chat
    AppSection.Models -> Route.Models
    AppSection.Catalog -> Route.Catalog
    AppSection.Settings -> Route.Settings
}

private fun NavDestination.section(): AppSection? = when {
    hasRoute<Route.Chat>() -> AppSection.Chat
    hasRoute<Route.Models>() || hasRoute<Route.ModelConfig>() -> AppSection.Models
    hasRoute<Route.Catalog>() -> AppSection.Catalog
    hasRoute<Route.Settings>() || hasRoute<Route.Licenses>() -> AppSection.Settings
    else -> null
}
