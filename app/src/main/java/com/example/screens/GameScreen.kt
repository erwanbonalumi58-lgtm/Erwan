package com.example.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.Joystick
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

@Composable
fun GameScreen(onExit: () -> Unit) {
    var phase by remember { mutableStateOf("elevator_opening") } // elevator_opening -> playing -> game_over
    var timeLeftOpening by remember { mutableIntStateOf(15) }
    var roomNumber by remember { mutableIntStateOf(1) }
    
    // Player State
    var playerPos by remember { mutableStateOf(Offset(500f, 800f)) }
    var joystickInput by remember { mutableStateOf(Offset.Zero) }
    
    // Monster State
    var monsterActive by remember { mutableStateOf(false) }
    var monsterTimer by remember { mutableIntStateOf(0) }
    var isHiding by remember { mutableStateOf(false) }

    val speed = 10f

    LaunchedEffect(phase) {
        if (phase == "elevator_opening") {
            while (timeLeftOpening > 0) {
                delay(1000)
                timeLeftOpening--
            }
            phase = "playing"
        }
    }

    LaunchedEffect(phase, joystickInput, isHiding) {
        if (phase == "playing") {
            while (isActive) {
                if (joystickInput != Offset.Zero && !isHiding) {
                    playerPos = Offset(
                        x = (playerPos.x + joystickInput.x * speed).coerceIn(100f, 900f),
                        y = (playerPos.y + joystickInput.y * speed).coerceIn(100f, 900f)
                    )
                }
                delay(16) // ~60fps
            }
        }
    }
    
    // Monster logic
    LaunchedEffect(roomNumber) {
        if (roomNumber > 1 && Random.nextFloat() < 0.2f) {
            monsterActive = true
            monsterTimer = 5
            while (monsterTimer > 0) {
                delay(1000)
                monsterTimer--
            }
            if (!isHiding) {
                phase = "game_over"
            }
            monsterActive = false
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        if (phase == "elevator_opening") {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("L'ascenseur s'ouvre dans...", color = Color.Gray, fontSize = 18.sp)
                Text("$timeLeftOpening", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            }
        } else if (phase == "playing") {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "The Hotel - Room $roomNumber",
                    color = Color.White,
                    modifier = Modifier.padding(32.dp).align(Alignment.CenterHorizontally),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height
                        
                        // Map internal 1000x1000 coordinates to actual canvas size
                        val scaleX = canvasWidth / 1000f
                        val scaleY = canvasHeight / 1000f

                        // Draw Room Bounds
                        drawRect(
                            color = Color.DarkGray,
                            topLeft = Offset(100f * scaleX, 100f * scaleY),
                            size = Size(800f * scaleX, 800f * scaleY),
                            style = Stroke(width = 4.dp.toPx())
                        )

                        // Draw Door (Top)
                        drawRect(
                            color = Color(0xFF8B4513),
                            topLeft = Offset(400f * scaleX, 80f * scaleY),
                            size = Size(200f * scaleX, 40f * scaleY)
                        )
                        
                        // Draw Closet (Left)
                        drawRect(
                            color = Color(0xFF5C4033),
                            topLeft = Offset(80f * scaleX, 400f * scaleY),
                            size = Size(60f * scaleX, 150f * scaleY)
                        )

                        // Draw Drawer (Right)
                        drawRect(
                            color = Color(0xFFA0522D),
                            topLeft = Offset(880f * scaleX, 600f * scaleY),
                            size = Size(40f * scaleX, 100f * scaleY)
                        )

                        // Draw Player
                        if (!isHiding) {
                            drawCircle(
                                color = Color.White,
                                radius = 20f * scaleX,
                                center = Offset(playerPos.x * scaleX, playerPos.y * scaleY)
                            )
                        }

                        // Monster warning effect
                        if (monsterActive) {
                            drawRect(
                                color = Color.Red.copy(alpha = 0.2f),
                                size = size
                            )
                        }
                    }
                    
                    // Interaction Logic
                    LaunchedEffect(playerPos) {
                        // Check Door overlap
                        if (playerPos.y < 150f && playerPos.x in 400f..600f) {
                            roomNumber++
                            playerPos = Offset(500f, 800f) // reset to bottom
                        }
                    }
                    
                    val inClosetRange = playerPos.x < 200f && playerPos.y in 400f..550f
                    val inDrawerRange = playerPos.x > 800f && playerPos.y in 600f..700f

                    // Interaction Buttons Overlay
                    Column(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 200.dp)) {
                        if (inClosetRange) {
                            Button(onClick = { isHiding = !isHiding }) {
                                Text(if (isHiding) "Sortir du placard" else "Se cacher")
                            }
                        }
                        if (inDrawerRange && !isHiding) {
                            Button(onClick = { /* Loot logic */ }) {
                                Text("Fouiller le tiroir")
                            }
                        }
                    }

                    if (monsterActive) {
                        Text(
                            text = "MONSTRE EN APPROCHE ! CACHEZ-VOUS ! ($monsterTimer)",
                            color = Color.Red,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
                        )
                    }

                    Joystick(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(32.dp),
                        onDirectionChanged = { joystickInput = it }
                    )
                }
            }
        } else if (phase == "game_over") {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("VOUS ÊTES MORT", color = Color.Red, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Text("Porte atteinte : $roomNumber", color = Color.White, fontSize = 24.sp)
                Spacer(modifier = Modifier.height(32.dp))
                Button(onClick = onExit) {
                    Text("Retour au Lobby")
                }
            }
        }
    }
}
