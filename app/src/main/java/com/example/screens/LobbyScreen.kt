package com.example.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(username: String, onEnterElevator: (Int) -> Unit) {
    var selectedElevator by remember { mutableStateOf<Int?>(null) }
    var maxPlayers by remember { mutableFloatStateOf(1f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Doors 2D - Lobby", color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF1E1E1E))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Bienvenue, $username", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))
            Text("Choisissez un ascenseur :", color = Color.LightGray, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(8) { index ->
                    ElevatorCard(index = index + 1, onClick = { selectedElevator = index + 1 })
                }
            }
        }

        if (selectedElevator != null) {
            AlertDialog(
                onDismissRequest = { selectedElevator = null },
                title = { Text("Ascenseur ${selectedElevator}") },
                text = {
                    Column {
                        Text("Combien de joueurs max (1-5) ?")
                        Spacer(modifier = Modifier.height(16.dp))
                        Slider(
                            value = maxPlayers,
                            onValueChange = { maxPlayers = it },
                            valueRange = 1f..5f,
                            steps = 3
                        )
                        Text("${maxPlayers.toInt()} Joueurs", modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onEnterElevator(maxPlayers.toInt())
                        selectedElevator = null
                    }) {
                        Text("Entrer")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedElevator = null }) {
                        Text("Annuler")
                    }
                }
            )
        }
    }
}

@Composable
fun ElevatorCard(index: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.DarkGray),
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Ascenseur $index", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
