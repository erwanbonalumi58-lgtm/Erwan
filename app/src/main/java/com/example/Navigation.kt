package com.example

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.screens.ElevatorScreen
import com.example.screens.GameScreen
import com.example.screens.LobbyScreen
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun Navigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    
    var username by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(Unit) {
        context.getUsername().collect { storedName ->
            if (storedName == null) {
                val newName = "Player_" + Random.nextInt(1000, 9999)
                context.saveUsername(newName)
                username = newName
            } else {
                username = storedName
            }
        }
    }
    
    if (username == null) {
        return // Loading
    }

    NavHost(navController = navController, startDestination = "lobby") {
        composable("lobby") {
            LobbyScreen(username = username!!, onEnterElevator = { players ->
                navController.navigate("elevator/$players")
            })
        }
        composable("elevator/{players}") { backStackEntry ->
            val players = backStackEntry.arguments?.getString("players")?.toIntOrNull() ?: 1
            ElevatorScreen(players = players, onCountdownFinished = {
                navController.navigate("game") {
                    popUpTo("lobby") { inclusive = false }
                }
            })
        }
        composable("game") {
            GameScreen(onExit = {
                navController.navigate("lobby") {
                    popUpTo("lobby") { inclusive = true }
                }
            })
        }
    }
}
