package com.smartscheduler

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.smartscheduler.ui.theme.LocalThemeImage

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartscheduler.data.preferences.UserPreferences
import com.smartscheduler.theme.ThemeManager
import com.smartscheduler.ui.navigation.Screen
import com.smartscheduler.ui.navigation.bottomNavItems
import com.smartscheduler.ui.screens.dashboard.DashboardScreen
import com.smartscheduler.ui.screens.reminders.RemindersScreen
import com.smartscheduler.ui.screens.schedule.ScheduleScreen
import com.smartscheduler.ui.screens.settings.SettingsScreen
import com.smartscheduler.ui.screens.tasks.TasksScreen
import com.smartscheduler.ui.theme.SmartSchedulerTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val userPreferences = UserPreferences(applicationContext)

        setContent {
            val selectedTheme by userPreferences.selectedTheme
                .collectAsStateWithLifecycle(initialValue = "light")
            val customImageUri by userPreferences.customThemeImageUri
                .collectAsStateWithLifecycle(initialValue = "")

            var customColors by remember { mutableStateOf<ThemeManager.ExtractedColors?>(null) }

            LaunchedEffect(selectedTheme, customImageUri) {
                customColors = if (selectedTheme == "custom" && customImageUri.isNotBlank()) {
                    ThemeManager.extractColorsFromImage(applicationContext, Uri.parse(customImageUri))
                } else {
                    null
                }
            }

            val accentArgb by userPreferences.themeAccent.collectAsStateWithLifecycle(initialValue = 0)
            val dimPercent by userPreferences.themeDim.collectAsStateWithLifecycle(initialValue = 35)
            val themeScope by userPreferences.themeScope.collectAsStateWithLifecycle(initialValue = "all")
            val isDarkTheme = when (selectedTheme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            SmartSchedulerTheme(
                darkTheme = isDarkTheme,
                customColors = customColors,
                accent = if (accentArgb != 0) Color(accentArgb) else null,
                imageAsBackground = themeScope == "all"
            ) {
              val themeImage = if (customColors != null && customImageUri.isNotBlank()) Uri.parse(customImageUri) else null
              CompositionLocalProvider(LocalThemeImage provides themeImage) {
              Box(modifier = Modifier.fillMaxSize().background(
                  if (themeImage != null && themeScope == "all") Color.Black else MaterialTheme.colorScheme.background
              )) {
                if (themeImage != null && themeScope == "all") {
                    // Ảnh theme làm nền toàn app, phủ một lớp mờ để chữ trên thẻ vẫn rõ.
                    AsyncImage(
                        model = themeImage,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            if (customColors?.isDark != false) Color.Black.copy(alpha = dimPercent / 100f)
                            else Color.White.copy(alpha = dimPercent / 100f)
                        )
                    )
                }
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                val navigateToTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            bottomNavItems.forEach { screen ->
                                val selected = currentRoute == screen.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(screen.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) screen.selectedIcon else screen.icon,
                                            contentDescription = screen.title
                                        )
                                    },
                                    label = { Text(screen.title, maxLines = 1) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Dashboard.route) {
                            DashboardScreen(
                                onNavigateToTasks = { navigateToTab(Screen.Tasks.route) },
                                onNavigateToReminders = { navigateToTab(Screen.Reminders.route) },
                                onNavigateToSchedule = { navigateToTab(Screen.Schedule.route) }
                            )
                        }
                        composable(Screen.Schedule.route) {
                            ScheduleScreen()
                        }
                        composable(Screen.Tasks.route) {
                            TasksScreen()
                        }
                        composable(Screen.Reminders.route) {
                            RemindersScreen()
                        }
                        composable(Screen.Settings.route) {
                            SettingsScreen()
                        }
                    }
                }
              }
              }
            }
        }
    }
}
