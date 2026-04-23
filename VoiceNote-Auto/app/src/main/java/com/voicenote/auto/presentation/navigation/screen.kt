package com.voicenote.auto.presentation.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object History : Screen("history")
    data object Settings : Screen("settings")
    data object Detail : Screen("detail/{taskId}") {
        fun createRoute(taskId: String): String = "detail/$taskId"
    }
}

sealed class BottomNavItem(val route: String, val label: String, val icon: String) {
    data object Home : BottomNavItem("home", "首页", "🏠")
    data object History : BottomNavItem("history", "历史", "📋")
    data object Settings : BottomNavItem("settings", "设置", "⚙️")
}

val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.History,
    BottomNavItem.Settings
)
