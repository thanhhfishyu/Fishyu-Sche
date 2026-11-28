package com.smartscheduler.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    data object Dashboard : Screen("dashboard", "Tổng quan", Icons.Outlined.Dashboard, Icons.Filled.Dashboard)
    data object Schedule : Screen("schedule", "Lịch trình", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth)
    data object Tasks : Screen("tasks", "Công việc", Icons.Outlined.Assignment, Icons.Filled.Assignment)
    data object Reminders : Screen("reminders", "Nhắc nhở", Icons.Outlined.Notifications, Icons.Filled.Notifications)
    data object Settings : Screen("settings", "Cài đặt", Icons.Outlined.Settings, Icons.Filled.Settings)
}

val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Schedule,
    Screen.Tasks,
    Screen.Reminders,
    Screen.Settings
)
