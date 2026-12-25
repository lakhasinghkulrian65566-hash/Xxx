package com.example

import androidx.compose.ui.geometry.Offset
import com.example.game.ActiveTarget
import com.example.game.EngineEvent
import com.example.game.FruitKind
import com.example.game.FruitSliceEngine
import com.example.game.GameMode
import com.example.game.GamePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FruitSliceEngineTest {

    @Test
    fun `swiping through fruit splits it into two halves and increments score`() {
        val engine = FruitSliceEngine()
        val initial = engine.startNewRound(GameMode.CLASSIC).copy(
            activeTargets = listOf(
                ActiveTarget(
                    id = 1L,
                    isBomb = false,
                    fruitKind = FruitKind.APPLE,
                    x = 500f,
                    y = 500f,
                    vx = 0f,
                    vy = 0f,
                    radius = 90f,
                    rotationDeg = 0f,
                    angularVelDeg = 0f,
                )
            )
        )

        val (afterSlice, events) = engine.handleSwipeSegment(
            state = initial,
            prevPoint = Offset(350f, 500f),
            currPoint = Offset(650f, 500f),
            widthPx = 1080f,
            heightPx = 1920f,
        )

        assertTrue(afterSlice.score >= 1)
        assertEquals(1, afterSlice.fruitsSliced)
        assertTrue(afterSlice.activeTargets.isEmpty())
        assertEquals(2, afterSlice.slicedHalves.size)
        assertTrue(afterSlice.particles.isNotEmpty())
        assertTrue(afterSlice.splatters.isNotEmpty())
        assertTrue(events.any { it is EngineEvent.FruitSliced })
    }

    @Test
    fun `slicing bomb in classic ends round while blitz deducts points`() {
        val engine = FruitSliceEngine()
        val bomb = ActiveTarget(
            id = 2L,
            isBomb = true,
            fruitKind = null,
            x = 500f,
            y = 500f,
            vx = 0f,
            vy = 0f,
            radius = 90f,
            rotationDeg = 0f,
            angularVelDeg = 0f,
        )

        val classicState = engine.startNewRound(GameMode.CLASSIC).copy(activeTargets = listOf(bomb))
        val (classicAfter, _) = engine.handleSwipeSegment(
            state = classicState,
            prevPoint = Offset(350f, 500f),
            currPoint = Offset(650f, 500f),
            widthPx = 1080f,
            heightPx = 1920f,
        )
        assertEquals(GamePhase.GAME_OVER, classicAfter.phase)

        val blitzState = engine.startNewRound(GameMode.BLITZ).copy(
            score = 25,
            activeTargets = listOf(bomb),
        )
        val (blitzAfter, _) = engine.handleSwipeSegment(
            state = blitzState,
            prevPoint = Offset(350f, 500f),
            currPoint = Offset(650f, 500f),
            widthPx = 1080f,
            heightPx = 1920f,
        )
        assertEquals(GamePhase.PLAYING, blitzAfter.phase)
        assertEquals(15, blitzAfter.score)
    }

    @Test
    fun `slicing three fruits in one swipe triggers combo bonus`() {
        val engine = FruitSliceEngine()
        val fruits = listOf(0, 1, 2).map { i ->
            ActiveTarget(
                id = (i + 10).toLong(),
                isBomb = false,
                fruitKind = FruitKind.ORANGE,
                x = 300f + i * 200f,
                y = 600f,
                vx = 0f,
                vy = 0f,
                radius = 90f,
                rotationDeg = 0f,
                angularVelDeg = 0f,
            )
        }
        val state = engine.startNewRound(GameMode.ZEN).copy(activeTargets = fruits)
        val (afterSwipe, _) = engine.handleSwipeSegment(
            state = state,
            prevPoint = Offset(150f, 600f),
            currPoint = Offset(850f, 600f),
            widthPx = 1080f,
            heightPx = 1920f,
        )
        engine.endSwipe()
        val (midState, events1) = engine.step(afterSwipe, 0.03f, 1080f, 1920f)
        val (afterFlush, events2) = engine.step(midState, 0.03f, 1080f, 1920f)
        val events = events1 + events2
        assertTrue(events.any { it is EngineEvent.ComboAchieved && it.count == 3 })
        assertTrue(afterFlush.score >= 6)
        assertEquals(3, afterFlush.maxCombo)
    }
}
