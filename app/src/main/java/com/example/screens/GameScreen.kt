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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.Joystick
import com.example.game.RoomGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

@Composable
fun GameScreen(onExit: () -> Unit) {
    var phase by remember { mutableStateOf("elevator_opening") } // elevator_opening -> playing -> game_over
    var timeLeftOpening by remember { mutableIntStateOf(15) }
    var roomNumber by remember { mutableIntStateOf(1) }
    var room by remember { mutableStateOf(RoomGenerator.generate(1)) }

    // État du joueur (réinitialisé au spawn à chaque nouvelle pièce)
    var playerPos by remember(room) { mutableStateOf(Offset(room.spawnX, room.spawnY)) }
    var joystickInput by remember { mutableStateOf(Offset.Zero) }

    // État du monstre (réinitialisé à chaque nouvelle pièce : impossible de
    // garder l'alerte active en s'échappant par la porte)
    var monsterActive by remember(room) { mutableStateOf(false) }
    var monsterTimer by remember(room) { mutableIntStateOf(0) }
    var isHiding by remember(room) { mutableStateOf(false) }

    // Butin
    var coins by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf(listOf<String>()) }
    var drawerLooted by remember(room) { mutableStateOf(false) }
    var lootMessage by remember { mutableStateOf<String?>(null) }

    val speed = 10f

    fun enterNextRoom() {
        roomNumber += 1
        room = RoomGenerator.generate(roomNumber)
    }

    fun searchDrawer() {
        if (drawerLooted) return
        drawerLooted = true
        val roll = Random.nextFloat()
        when {
            roll < 0.50f -> {
                val found = Random.nextInt(1, 26)
                coins += found
                lootMessage = "Vous trouvez $found pièces !"
            }
            roll < 0.65f -> {
                items = items + "Clé"
                lootMessage = "Vous trouvez une clé !"
            }
            roll < 0.80f -> {
                items = items + "Briquet"
                lootMessage = "Vous trouvez un briquet !"
            }
            roll < 0.90f -> {
                items = items + "Pile"
                lootMessage = "Vous trouvez une pile !"
            }
            else -> lootMessage = "Le tiroir est vide..."
        }
    }

    LaunchedEffect(phase) {
        if (phase == "elevator_opening") {
            while (timeLeftOpening > 0) {
                delay(1000)
                timeLeftOpening--
            }
            phase = "playing"
        }
    }

    // Le message de butin disparaît après quelques secondes
    LaunchedEffect(lootMessage) {
        if (lootMessage != null) {
            delay(2500)
            lootMessage = null
        }
    }

    // Déplacement (avec collisions sur les meubles) + franchissement de la porte
    LaunchedEffect(phase, joystickInput, isHiding, room) {
        if (phase == "playing") {
            while (isActive) {
                if (joystickInput != Offset.Zero && !isHiding) {
                    val nx = (playerPos.x + joystickInput.x * speed).coerceIn(120f, 880f)
                    val ny = (playerPos.y + joystickInput.y * speed).coerceIn(120f, 880f)
                    val px = if (room.collides(nx, playerPos.y)) playerPos.x else nx
                    val py = if (room.collides(px, ny)) playerPos.y else ny
                    playerPos = Offset(px, py)
                }
                if (!isHiding && room.door.contains(playerPos.x, playerPos.y, margin = 30f)) {
                    enterNextRoom()
                }
                delay(16) // ~60fps
            }
        }
    }

    // Monstre : apparition aléatoire, délai d'approche et durée d'avertissement aléatoires
    LaunchedEffect(room, phase) {
        if (phase == "playing" && room.number > 1 && Random.nextFloat() < room.monsterChance) {
            delay(Random.nextLong(1500, 4000)) // il rôde, on ne sait pas quand il frappera...
            monsterActive = true
            monsterTimer = room.monsterDuration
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
                    modifier = Modifier.padding(top = 24.dp).align(Alignment.CenterHorizontally),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = room.flavor,
                    color = Color.Gray,
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)
                )
                Text(
                    text = "💰 $coins" + if (items.isEmpty()) "" else "   " + items.joinToString(" • "),
                    color = Color(0xFFD4AF37),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val inHidingRange = room.hiding.rect.contains(playerPos.x, playerPos.y, margin = 40f)
                    val inDrawerRange = room.drawer.rect.contains(playerPos.x, playerPos.y, margin = 40f)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height

                        // Map internal 1000x1000 coordinates to actual canvas size
                        val scaleX = canvasWidth / 1000f
                        val scaleY = canvasHeight / 1000f

                        // Draw Floor
                        drawRect(
                            color = room.floorColor,
                            topLeft = Offset(100f * scaleX, 100f * scaleY),
                            size = Size(800f * scaleX, 800f * scaleY)
                        )

                        // Draw Room Bounds
                        drawRect(
                            color = Color.DarkGray,
                            topLeft = Offset(100f * scaleX, 100f * scaleY),
                            size = Size(800f * scaleX, 800f * scaleY),
                            style = Stroke(width = 4.dp.toPx())
                        )

                        // Draw Door (random wall + random position)
                        drawRect(
                            color = Color(0xFF8B4513),
                            topLeft = Offset(room.door.x * scaleX, room.door.y * scaleY),
                            size = Size(room.door.width * scaleX, room.door.height * scaleY)
                        )
                        drawCircle(
                            color = Color(0xFFD4AF37),
                            radius = 6f * scaleX,
                            center = Offset(room.door.centerX * scaleX, room.door.centerY * scaleY)
                        )

                        // Draw Furniture (rugs first, solid furniture on top)
                        room.obstacles.sortedBy { it.solid }.forEach { piece ->
                            drawRect(
                                color = piece.color,
                                topLeft = Offset(piece.rect.x * scaleX, piece.rect.y * scaleY),
                                size = Size(piece.rect.width * scaleX, piece.rect.height * scaleY)
                            )
                        }

                        // Draw Hiding Spot (closet or bed)
                        drawRect(
                            color = room.hiding.color,
                            topLeft = Offset(room.hiding.rect.x * scaleX, room.hiding.rect.y * scaleY),
                            size = Size(room.hiding.rect.width * scaleX, room.hiding.rect.height * scaleY)
                        )

                        // Draw Drawer
                        drawRect(
                            color = room.drawer.color,
                            topLeft = Offset(room.drawer.rect.x * scaleX, room.drawer.rect.y * scaleY),
                            size = Size(room.drawer.rect.width * scaleX, room.drawer.rect.height * scaleY)
                        )
                        drawCircle(
                            color = Color(0xFFD4AF37),
                            radius = 4f * scaleX,
                            center = Offset(room.drawer.rect.centerX * scaleX, room.drawer.rect.centerY * scaleY)
                        )

                        // Highlight interactables
                        if (inHidingRange && !isHiding) {
                            drawRect(
                                color = Color.Yellow.copy(alpha = 0.7f),
                                topLeft = Offset(room.hiding.rect.x * scaleX, room.hiding.rect.y * scaleY),
                                size = Size(room.hiding.rect.width * scaleX, room.hiding.rect.height * scaleY),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                        if (inDrawerRange && !drawerLooted) {
                            drawRect(
                                color = Color(0xFFD4AF37).copy(alpha = 0.7f),
                                topLeft = Offset(room.drawer.rect.x * scaleX, room.drawer.rect.y * scaleY),
                                size = Size(room.drawer.rect.width * scaleX, room.drawer.rect.height * scaleY),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        // Draw Player
                        if (!isHiding) {
                            drawCircle(
                                color = Color.White,
                                radius = 20f * scaleX,
                                center = Offset(playerPos.x * scaleX, playerPos.y * scaleY)
                            )
                        } else {
                            // Glimpsed inside the hiding spot
                            drawCircle(
                                color = Color.White.copy(alpha = 0.35f),
                                radius = 20f * scaleX,
                                center = Offset(
                                    room.hiding.rect.centerX * scaleX,
                                    room.hiding.rect.centerY * scaleY
                                )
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

                    // Interaction Buttons Overlay
                    Column(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 200.dp)) {
                        if (inHidingRange) {
                            Button(onClick = { isHiding = !isHiding }) {
                                Text(if (isHiding) "Sortir" else "Se cacher")
                            }
                        }
                        if (inDrawerRange && !isHiding) {
                            Button(onClick = { searchDrawer() }, enabled = !drawerLooted) {
                                Text(if (drawerLooted) "Tiroir vide" else "Fouiller le tiroir")
                            }
                        }
                    }

                    // Loot toast
                    lootMessage?.let { message ->
                        Text(
                            text = message,
                            color = Color(0xFFD4AF37),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center).padding(bottom = 140.dp)
                        )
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
                Text("Pièces ramassées : $coins", color = Color(0xFFD4AF37), fontSize = 18.sp)
                Spacer(modifier = Modifier.height(32.dp))
                Button(onClick = onExit) {
                    Text("Retour au Lobby")
                }
            }
        }
    }
}
