package com.example.lupa.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Onboarding : Screen("onboarding", "Загрузка")
    object Library : Screen("library", "Библиотека", Icons.AutoMirrored.Filled.MenuBook)
    object Reader : Screen("reader/{bookId}", "Читалка") {
        fun createRoute(bookId: Long) = "reader/$bookId"
    }
    object Words : Screen("words", "Мои слова", Icons.Default.Translate)
    object Review : Screen("review", "Повторение", Icons.Default.Psychology)
    object Settings : Screen("settings", "Настройки", Icons.Default.Settings)
}

val bottomNavScreens = listOf(
    Screen.Library,
    Screen.Words,
    Screen.Review
)
