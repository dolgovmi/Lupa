package com.example.lupa.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lupa.data.local.AppDatabase
import com.example.lupa.data.service.CatalogService
import com.example.lupa.data.service.LibraryServiceImpl
import com.example.lupa.data.service.MlKitTranslationService
import com.example.lupa.data.service.ReviewServiceImpl
import com.example.lupa.data.service.WordServiceImpl
import com.example.lupa.ui.library.LibraryScreen
import com.example.lupa.ui.library.LibraryViewModel
import com.example.lupa.ui.navigation.Screen
import com.example.lupa.ui.navigation.bottomNavScreens
import com.example.lupa.ui.onboarding.OnboardingScreen
import com.example.lupa.ui.onboarding.OnboardingViewModel
import com.example.lupa.ui.reader.ReaderScreen
import com.example.lupa.ui.reader.ReaderViewModel
import com.example.lupa.ui.review.ReviewScreen
import com.example.lupa.ui.review.ReviewViewModel
import com.example.lupa.ui.settings.SettingsScreen
import com.example.lupa.ui.settings.SettingsViewModel
import com.example.lupa.ui.theme.LupaTheme
import com.example.lupa.ui.words.WordsScreen
import com.example.lupa.ui.words.WordsViewModel

@Composable
fun LupaApp() {
    val context = LocalContext.current
    val database = AppDatabase.getDatabase(context)
    val libraryService = LibraryServiceImpl(context, database)
    val catalogService = CatalogService(context, database)
    val translationService = MlKitTranslationService(context)
    val wordService = WordServiceImpl(database)
    val reviewService = ReviewServiceImpl(database)

    LupaTheme {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val showBottomBar = bottomNavScreens.any { it.route == currentRoute }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        bottomNavScreens.forEach { screen ->
                            NavigationBarItem(
                                selected = currentRoute == screen.route,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    screen.icon?.let { icon ->
                                        Icon(imageVector = icon, contentDescription = screen.title)
                                    }
                                },
                                label = { Text(screen.title) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavNavHost(navController, libraryService, catalogService, translationService, wordService, reviewService, context, innerPadding)
        }
    }
}

@Composable
private fun NavNavHost(
    navController: androidx.navigation.NavHostController,
    libraryService: LibraryServiceImpl,
    catalogService: CatalogService,
    translationService: MlKitTranslationService,
    wordService: WordServiceImpl,
    reviewService: ReviewServiceImpl,
    context: android.content.Context,
    innerPadding: androidx.compose.foundation.layout.PaddingValues
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Library.route,
        modifier = Modifier.padding(innerPadding)
    ) {
        composable(Screen.Onboarding.route) {
            val onboardingViewModel = viewModel<OnboardingViewModel> {
                OnboardingViewModel(translationService)
            }
            OnboardingScreen(
                viewModel = onboardingViewModel,
                onModelReady = {
                    navController.navigate(Screen.Library.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Library.route) {
            val libraryViewModel = viewModel<LibraryViewModel> {
                LibraryViewModel(libraryService, catalogService)
            }
            LibraryScreen(
                viewModel = libraryViewModel,
                onBookClick = { bookId ->
                    navController.navigate(Screen.Reader.createRoute(bookId))
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        composable(
            route = Screen.Reader.route,
            arguments = listOf(navArgument("bookId") { type = NavType.LongType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getLong("bookId") ?: 0L
            val readerViewModel = viewModel<ReaderViewModel> {
                ReaderViewModel(bookId, libraryService, translationService, wordService)
            }
            ReaderScreen(
                viewModel = readerViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.Words.route) {
            val wordsViewModel = viewModel<WordsViewModel> {
                WordsViewModel(wordService)
            }
            WordsScreen(viewModel = wordsViewModel)
        }
        composable(Screen.Review.route) {
            val reviewViewModel = viewModel<ReviewViewModel> {
                ReviewViewModel(reviewService, context)
            }
            ReviewScreen(viewModel = reviewViewModel)
        }
        composable(Screen.Settings.route) {
            val settingsViewModel = viewModel<SettingsViewModel> {
                SettingsViewModel(translationService)
            }
            SettingsScreen(
                viewModel = settingsViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
