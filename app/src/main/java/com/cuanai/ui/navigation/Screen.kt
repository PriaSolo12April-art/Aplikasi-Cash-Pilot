package com.cuanai.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "Home")
    object Analitik : Screen("analitik", "Analitik")
    object Target : Screen("target", "Target")
    object Lainnya : Screen("lainnya", "Lainnya")
    object Chat : Screen("chat", "Chat")
}

