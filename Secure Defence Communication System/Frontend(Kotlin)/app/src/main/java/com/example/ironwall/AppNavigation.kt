package com.example.ironwall

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ironwall.Screens.AddContactScreen
import com.example.ironwall.Screens.HomeScreen
import com.example.ironwall.Screens.LoginScreen
import com.example.ironwall.Screens.RegistrationScreen
import com.example.ironwall.Screens.SettingScreen
import com.example.ironwall.Screens.TokenEntryScreen
import com.example.ironwall.ViewModels.UserVM
import io.ktor.client.HttpClient

// --------------------------
// Define all routes
// --------------------------

sealed class Screen(val route: String) {
    object Login : Screen("login_route")
    object Registration : Screen("registration_route")
    object TokenEntry : Screen("token_entry_route")
    object Home : Screen("home_route")
    object Setting : Screen("setting_route")
    object AddContact : Screen("add_contact_route")

    object Chat : Screen("chat_route/{currentUserId}/{receiverId}/{receiverName}") {
        fun createRoute(currentUserId: String, receiverId: String, receiverName: String): String {
            return "chat_route/$currentUserId/$receiverId/$receiverName"
        }
    }
}



// ------------------- AppNavigation.kt -------------------
@Composable
fun AppNavigation(httpClient: HttpClient) {
    val navController = rememberNavController()
    val userViewModel: UserVM = viewModel()
    val users by userViewModel.users.collectAsState(initial = emptyList())

    val startDestination = if (users.isNotEmpty()) Screen.Login.route else Screen.Registration.route

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Screen.Registration.route) {
            RegistrationScreen(navController = navController, httpClient = httpClient)
        }

        composable(Screen.Login.route) {
            LoginScreen(navController = navController)
        }

        // ONLY ONE TokenEntry ROUTE
        composable(Screen.TokenEntry.route) {
            TokenEntryScreen(
                navController = navController,
                httpClient = httpClient,
                userViewModel = userViewModel
            )
        }

        composable(
            route = Screen.Home.route + "/{currentUserId}",
            arguments = listOf(
                navArgument("currentUserId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val currentUserId = backStackEntry.arguments?.getString("currentUserId") ?: ""
            HomeScreen(
                navController = navController,
                httpClient = httpClient,
                currentUserId = currentUserId
            )
        }

        composable(Screen.Setting.route) {
            SettingScreen(navController = navController)
        }

        composable(Screen.AddContact.route) {
            AddContactScreen(navController = navController, userVM = userViewModel, httpClient = httpClient)
        }

        composable(
            route = Screen.Chat.route,
            arguments = listOf(
                navArgument("currentUserId") { type = NavType.StringType },
                navArgument("receiverId") { type = NavType.StringType },
                navArgument("receiverName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val currentUserId = backStackEntry.arguments?.getString("currentUserId") ?: ""
            val receiverId = backStackEntry.arguments?.getString("receiverId") ?: ""
            val receiverName = backStackEntry.arguments?.getString("receiverName") ?: ""

            ChatScreen(currentUserId, receiverId, receiverName, httpClient, navController)
        }
    }
}

