package com.rork.ballsurge.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class PoolPhysicsTest {

    @Test
    fun createRack_has16Balls_nonOverlapping_andProperPositions() {
        val balls = PoolPhysics.createRack(Random(42))
        assertEquals(16, balls.size)
        val numbers = balls.map { it.number }.toSet()
        assertEquals((0..15).toSet(), numbers)

        val cue = balls.first { it.number == 0 }
        assertEquals(Table.HEAD_X, cue.x, 0.01f)
        assertEquals(Table.WIDTH / 2f, cue.y, 0.01f)

        // Ensure no two balls overlap
        val minDist = Table.R * 2f * 0.98f
        for (i in balls.indices) {
            for (j in i + 1 until balls.size) {
                val d = hypot(balls[i].x - balls[j].x, balls[i].y - balls[j].y)
                assertTrue("Balls ${balls[i].number} and ${balls[j].number} overlap: d=$d", d >= minDist)
            }
        }
    }

    @Test
    fun breakShot_staysFinite_andStopsWithinMaxDuration() {
        val balls = PoolPhysics.createRack(Random(123))
        val cue = balls.first { it.number == 0 }
        PoolPhysics.strike(cue, angleRad = 0f, power = 1.0f, spinX = 0f, spinY = 0f, cuePowerStat = 8)

        val events = mutableListOf<PhysicsEvent>()
        var elapsed = 0f
        val dt = 1f / 60f
        var moving = true
        while (moving && elapsed < 16f) {
            moving = PoolPhysics.step(balls, dt, events)
            elapsed += dt
        }

        assertFalse("Balls should come to rest within 16s", moving)
        assertTrue("Break shot should produce ball collisions", events.any { it is PhysicsEvent.BallHit })
        balls.forEach { b ->
            assertTrue("Ball ${b.number} x must be finite", b.x.isFinite())
            assertTrue("Ball ${b.number} y must be finite", b.y.isFinite())
            assertTrue("Ball ${b.number} vx must be finite", b.vx.isFinite())
            assertTrue("Ball ${b.number} vy must be finite", b.vy.isFinite())
        }
    }

    @Test
    fun computeAim_cushionAimIsNeutral_andBallTargetIsAccurate() {
        val balls = PoolPhysics.createRack(Random(7))
        // Aim straight right at apex ball
        val aimRight = PoolPhysics.computeAim(balls, 0f, Group.OPEN, eightReady = false)
        assertTrue(aimRight.hitBallNumber != null && aimRight.hitBallNumber in 1..15)
        assertTrue(aimRight.legalTarget)

        // Aim straight left at empty cushion
        val aimLeft = PoolPhysics.computeAim(balls, Math.PI.toFloat(), Group.SOLIDS, eightReady = false)
        assertEquals(null, aimLeft.hitBallNumber)
        assertTrue("Aiming at cushion should be neutral (not illegal)", aimLeft.legalTarget)
        assertTrue(aimLeft.hitX.isFinite() && aimLeft.hitY.isFinite())
    }

    @Test
    fun findSafeCueSpot_alwaysReturnsValidPlacement() {
        val balls = PoolPhysics.createRack(Random(99))
        val (kx, ky) = PoolPhysics.findSafeCueSpot(balls, breakOnly = true)
        assertTrue(PoolPhysics.isValidCuePlacement(balls, kx, ky, breakOnly = true))

        val (fx, fy) = PoolPhysics.findSafeCueSpot(balls, breakOnly = false)
        assertTrue(PoolPhysics.isValidCuePlacement(balls, fx, fy, breakOnly = false))
    }

    @Test
    fun botAI_chooseShot_returnsValidShotOnBreakAndOpenTable() {
        val balls = PoolPhysics.createRack(Random(55))
        val breakShot = BotAI.chooseShot(balls, Group.OPEN, eightReady = false, isBreak = true, difficulty = 0.7f, random = Random(55))
        assertTrue(breakShot.angleRad.isFinite())
        assertTrue(breakShot.power in 0.25f..1.0f)

        val openShot = BotAI.chooseShot(balls, Group.SOLIDS, eightReady = false, isBreak = false, difficulty = 0.8f, random = Random(56))
        assertTrue(openShot.angleRad.isFinite())
        assertTrue(openShot.power in 0.25f..1.0f)
    }
}
