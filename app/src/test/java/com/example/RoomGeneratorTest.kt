package com.example

import com.example.game.RoomGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomGeneratorTest {

    @Test
    fun `les pieces generees sont variees`() {
        val layouts = (1..60).map { n ->
            val room = RoomGenerator.generate(n, Random(n * 7919))
            Triple(room.door, room.hiding.rect, room.drawer.rect)
        }.toSet()
        assertTrue(
            "attendu au moins 10 agencements distincts, obtenu ${layouts.size}",
            layouts.size >= 10
        )
    }

    @Test
    fun `la cachette et le tiroir ne chevauchent ni la porte ni entre eux`() {
        for (number in 1..100) {
            val room = RoomGenerator.generate(number, Random(number))
            assertFalse("cachette sur la porte (piece $number)", room.hiding.rect.overlaps(room.door, margin = 20f))
            assertFalse("tiroir sur la porte (piece $number)", room.drawer.rect.overlaps(room.door, margin = 20f))
            assertFalse(
                "tiroir sur la cachette (piece $number)",
                room.drawer.rect.overlaps(room.hiding.rect, margin = 20f)
            )
        }
    }

    @Test
    fun `le spawn est oppose a la porte et jamais bloque`() {
        for (number in 1..100) {
            val room = RoomGenerator.generate(number, Random(number))
            val distance = abs(room.spawnX - room.door.centerX) + abs(room.spawnY - room.door.centerY)
            assertTrue("spawn trop proche de la porte (piece $number)", distance > 400f)
            assertFalse("spawn dans un meuble solide (piece $number)", room.collides(room.spawnX, room.spawnY))
        }
    }

    @Test
    fun `le couloir perimetrique reste degage`() {
        for (number in 1..100) {
            val room = RoomGenerator.generate(number, Random(number))
            room.obstacles.filter { it.solid }.forEach { furniture ->
                assertTrue(
                    "meuble solide hors de la zone centrale (piece $number)",
                    furniture.rect.x >= 300f && furniture.rect.right <= 700f &&
                        furniture.rect.y >= 300f && furniture.rect.bottom <= 700f
                )
            }
        }
    }

    @Test
    fun `tous les meubles restent dans la piece`() {
        for (number in 1..100) {
            val room = RoomGenerator.generate(number, Random(number))
            val rects = listOf(room.door, room.hiding.rect, room.drawer.rect) +
                room.obstacles.map { it.rect }
            rects.forEach {
                assertTrue("rectangle hors limites (piece $number)", it.x >= 0f && it.right <= 1000f)
                assertTrue("rectangle hors limites (piece $number)", it.y >= 0f && it.bottom <= 1000f)
            }
        }
    }

    @Test
    fun `generation deterministe pour une meme graine`() {
        val a = RoomGenerator.generate(7, Random(123))
        val b = RoomGenerator.generate(7, Random(123))
        assertEquals(a, b)
    }

    @Test
    fun `le monstre devient plus probable en profondeur`() {
        val early = (1..200).map { RoomGenerator.generate(2, Random(it)).monsterChance }.average()
        val late = (1..200).map { RoomGenerator.generate(20, Random(it)).monsterChance }.average()
        assertTrue(
            "attendu chance(${late}) > chance(${early})",
            late > early
        )
    }
}
