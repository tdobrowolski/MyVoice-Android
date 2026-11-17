package com.infinity.MyVoiceApp

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.infinity.MyVoiceApp.core.navigation.MyVoiceRoute
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.feature.display.DisplayScreen
import com.infinity.MyVoiceApp.feature.help.HelpScreen
import com.infinity.MyVoiceApp.feature.main.MainScreen
import com.infinity.MyVoiceApp.feature.settings.SettingsScreen
import com.infinity.MyVoiceApp.feature.voicepicker.VoicePickerScreen

@Composable
fun MyVoiceApp() {
    val navController = rememberNavController()

    // The default crossfade leaves both screens partly transparent mid-transition — paint the
    // themed background behind them so the window never shows through.
    NavHost(
        navController = navController,
        startDestination = MyVoiceRoute.Main,
        modifier = Modifier.background(LocalMyVoiceColors.current.background),
    ) {
        composable<MyVoiceRoute.Main> {
            MainScreen(
                onOpenHelp = { navController.navigate(MyVoiceRoute.Help) },
                onOpenSettings = { navController.navigate(MyVoiceRoute.Settings) },
                onOpenVoicePicker = { navController.navigate(MyVoiceRoute.VoicePicker) },
                onOpenDisplay = { text -> navController.navigate(MyVoiceRoute.Display(text)) },
            )
        }
        composable<MyVoiceRoute.Settings> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenVoicePicker = { navController.navigate(MyVoiceRoute.VoicePicker) },
            )
        }
        composable<MyVoiceRoute.VoicePicker> {
            VoicePickerScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable<MyVoiceRoute.Display> { backStackEntry ->
            val route: MyVoiceRoute.Display = backStackEntry.toRoute()
            DisplayScreen(text = route.text, onClose = { navController.popBackStack() })
        }
        composable<MyVoiceRoute.Help> {
            HelpScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
