package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

/** Les quatre murs possibles pour la porte (l'espace de jeu fait 1000x1000 en interne). */
enum class Wall { TOP, BOTTOM, LEFT, RIGHT }

/** Rectangle en coordonnées internes de la pièce. */
data class Rect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f

    /** Le point (avec une marge) se trouve-t-il dans le rectangle ? */
    fun contains(px: Float, py: Float, margin: Float = 0f): Boolean =
        px >= x - margin && px <= right + margin &&
            py >= y - margin && py <= bottom + margin

    /** Chevauche-t-il un autre rectangle (avec une marge) ? */
    fun overlaps(other: Rect, margin: Float = 0f): Boolean =
        x - margin < other.right && other.x < right + margin &&
            y - margin < other.bottom && other.y < bottom + margin
}

/** Un meuble de la pièce : cachette, tiroir, table, tapis... */
data class Furniture(
    val rect: Rect,
    val color: Color,
    val label: String,
    val solid: Boolean = true
)

/** Une pièce générée aléatoirement, à la façon de Roblox Doors. */
data class Room(
    val number: Int,
    val doorWall: Wall,
    val door: Rect,
    val hiding: Furniture,
    val drawer: Furniture,
    val obstacles: List<Furniture>,
    val floorColor: Color,
    val flavor: String,
    val monsterChance: Float,
    val monsterDuration: Int,
    val spawnX: Float,
    val spawnY: Float
) {
    /** Le joueur (assimilé à un carré de côté ~44) percute-t-il un meuble solide ? */
    fun collides(px: Float, py: Float): Boolean =
        obstacles.any { it.solid && it.rect.contains(px, py, margin = 22f) }
}

/** Génère des pièces toujours différentes mais toujours jouables. */
object RoomGenerator {

    private val floorColors = listOf(
        Color(0xFF1C1A17), Color(0xFF201D24), Color(0xFF17211C),
        Color(0xFF231D1A), Color(0xFF1A2027), Color(0xFF262019)
    )

    private val woodColors = listOf(
        Color(0xFF5C4033), Color(0xFF6B4226), Color(0xFF8B4513),
        Color(0xFF4E342E), Color(0xFF7A5230)
    )

    private val rugColors = listOf(
        Color(0xFF5D2E2E), Color(0xFF2E3A5D), Color(0xFF3D5D2E)
    )

    private val plantColor = Color(0xFF2E5D34)

    private val flavors = listOf(
        "Les lumières grésillent...",
        "Un courant d'air froid traverse la pièce.",
        "Des grattements résonnent derrière les murs.",
        "Une odeur de poussière flotte dans l'air.",
        "Quelque chose a bougé dans l'ombre.",
        "Le parquet craque sous vos pas.",
        "Un tableau semble vous fixer du regard.",
        "C'est calme. Trop calme..."
    )

    /** Génère la pièce numéro [number] : agencement, meubles et événements aléatoires. */
    fun generate(number: Int, rng: Random = Random.Default): Room {
        // 1) La porte : mur aléatoire, position aléatoire le long du mur.
        val doorWall = Wall.values().random(rng)
        val door = when (doorWall) {
            Wall.TOP -> Rect(rng.nextInt(140, 661).toFloat(), 80f, 200f, 40f)
            Wall.BOTTOM -> Rect(rng.nextInt(140, 661).toFloat(), 880f, 200f, 40f)
            Wall.LEFT -> Rect(80f, rng.nextInt(140, 661).toFloat(), 40f, 200f)
            Wall.RIGHT -> Rect(880f, rng.nextInt(140, 661).toFloat(), 40f, 200f)
        }

        // 2) La cachette (placard ou lit) : sur un mur différent de la porte.
        val useBed = rng.nextBoolean()
        val hiding = placeOnWall(
            rng = rng,
            walls = Wall.values().filter { it != doorWall },
            length = if (useBed) 160f else 150f,
            depth = if (useBed) 110f else 70f,
            color = woodColors.random(rng),
            label = if (useBed) "lit" else "placard",
            avoid = listOf(door)
        )

        // 3) Le tiroir : sur n'importe quel mur, loin de la porte et de la cachette.
        val drawer = placeOnWall(
            rng = rng,
            walls = Wall.values().toList(),
            length = 90f,
            depth = 50f,
            color = Color(0xFFA0522D),
            label = "tiroir",
            avoid = listOf(door, hiding.rect)
        )

        // 4) Les meubles du centre : ils ne touchent jamais les murs, donc un
        //    couloir périmétrique reste toujours libre pour circuler.
        val obstacles = mutableListOf<Furniture>()
        repeat(rng.nextInt(2, 5)) {
            val piece = randomObstacle(rng, obstacles)
            if (piece != null) obstacles.add(piece)
        }

        // 5) Le monstre : plus la pièce est profonde, plus il est probable et long.
        val monsterChance = (0.10f + 0.02f * (number - 1) + (rng.nextFloat() - 0.5f) * 0.08f)
            .coerceIn(0.05f, 0.45f)
        val monsterDuration = rng.nextInt(4, 7) // 4 à 6 secondes d'avertissement

        // 6) On apparaît toujours à l'opposé de la porte.
        val spawn = when (doorWall) {
            Wall.TOP -> 500f to 780f
            Wall.BOTTOM -> 500f to 220f
            Wall.LEFT -> 780f to 500f
            Wall.RIGHT -> 220f to 500f
        }

        return Room(
            number = number,
            doorWall = doorWall,
            door = door,
            hiding = hiding,
            drawer = drawer,
            obstacles = obstacles,
            floorColor = floorColors.random(rng),
            flavor = flavors.random(rng),
            monsterChance = monsterChance,
            monsterDuration = monsterDuration,
            spawnX = spawn.first,
            spawnY = spawn.second
        )
    }

    /** Place un meuble contre un mur, en évitant les rectangles donnés. */
    private fun placeOnWall(
        rng: Random,
        walls: List<Wall>,
        length: Float,
        depth: Float,
        color: Color,
        label: String,
        avoid: List<Rect>
    ): Furniture {
        val candidates = walls.flatMap { wall ->
            listOf(150f, 330f, 510f, 660f).map { along -> wallRect(wall, along, length, depth) }
        }.filter { rect -> avoid.none { it.overlaps(rect, margin = 30f) } }
        val rect = if (candidates.isNotEmpty()) candidates.random(rng)
        else wallRect(walls.first(), 510f, length, depth)
        return Furniture(rect, color, label)
    }

    /** Rectangle collé à un mur : [along] = position le long du mur, [depth] = profondeur vers l'intérieur. */
    private fun wallRect(wall: Wall, along: Float, length: Float, depth: Float): Rect = when (wall) {
        Wall.TOP -> Rect(along, 70f, length, depth)
        Wall.BOTTOM -> Rect(along, 930f - depth, length, depth)
        Wall.LEFT -> Rect(70f, along, depth, length)
        Wall.RIGHT -> Rect(930f - depth, along, depth, length)
    }

    /** Un meuble aléatoire au centre de la pièce (table, étagère, plante ou tapis). */
    private fun randomObstacle(rng: Random, existing: List<Furniture>): Furniture? {
        var tries = 0
        while (tries < 15) {
            tries++
            val piece = when (rng.nextInt(0, 4)) {
                0 -> Furniture(
                    rect = centerRect(rng, 130f, 90f),
                    color = woodColors.random(rng),
                    label = "table"
                )
                1 -> Furniture(
                    rect = centerRect(rng, 50f, 160f),
                    color = woodColors.random(rng),
                    label = "étagère"
                )
                2 -> Furniture(
                    rect = centerRect(rng, 45f, 45f),
                    color = plantColor,
                    label = "plante"
                )
                else -> Furniture(
                    rect = centerRect(rng, 170f, 120f),
                    color = rugColors.random(rng),
                    label = "tapis",
                    solid = false
                )
            }
            if (existing.none { it.rect.overlaps(piece.rect, margin = 50f) }) {
                return piece
            }
        }
        return null
    }

    /** Rectangle au centre de la pièce (zone 300..700), pour que le pourtour reste praticable. */
    private fun centerRect(rng: Random, width: Float, height: Float): Rect = Rect(
        x = rng.nextInt(320, (681 - width).toInt()).toFloat(),
        y = rng.nextInt(320, (681 - height).toInt()).toFloat(),
        width = width,
        height = height
    )
}
