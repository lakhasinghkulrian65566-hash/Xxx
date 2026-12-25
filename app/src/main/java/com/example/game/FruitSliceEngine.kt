package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

sealed interface EngineEvent {
    data class FruitSliced(val fruitKind: FruitKind, val isCritical: Boolean) : EngineEvent
    data class ComboAchieved(val count: Int, val bonusPoints: Int) : EngineEvent
    data object BombExploded : EngineEvent
    data object FruitMissed : EngineEvent
    data object GameOverTriggered : EngineEvent
}

class FruitSliceEngine {

    private var nextId = 1L
    private val rng = Random(System.currentTimeMillis())

    private var waveCooldownSec = 0f
    private var frenzyCooldownSec = 0f
    private var blitzFrenzyTimerSec = 0f

    private var pendingComboCount = 0
    private var pendingComboTimerSec = 0f
    private var lastComboX = 0f
    private var lastComboY = 0f

    private var lastSwipeSoundCooldown = 0f

    fun startNewRound(mode: GameMode): GameUiState {
        waveCooldownSec = 0.35f
        frenzyCooldownSec = 14f
        blitzFrenzyTimerSec = 0f
        pendingComboCount = 0
        pendingComboTimerSec = 0f
        lastSwipeSoundCooldown = 0f
        return GameUiState(
            phase = GamePhase.PLAYING,
            selectedMode = mode,
            score = 0,
            livesRemaining = mode.maxLives,
            timeRemainingSec = mode.durationSec ?: 0f,
            fruitsSliced = 0,
            maxCombo = 0,
            bombsHit = 0,
        )
    }

    fun step(
        state: GameUiState,
        dtRaw: Float,
        widthPx: Float,
        heightPx: Float,
    ): Pair<GameUiState, List<EngineEvent>> {
        if (widthPx <= 1f || heightPx <= 1f) return state to emptyList()
        val dt = dtRaw.coerceIn(0.001f, 0.045f)
        val events = mutableListOf<EngineEvent>()

        // Always age blade trail & explosion effects even on menu/game over
        val updatedTrail = state.bladeTrail
            .mapNotNull { pt ->
                val age = pt.ageSec + dt
                if (age > 0.16f) null else pt.copy(ageSec = age)
            }
        val nextShake = (state.screenShake - dt * 38f).coerceAtLeast(0f)
        val nextExplosionAlpha = (state.explosionAlpha - dt * 1.4f).coerceAtLeast(0f)

        val gravity = heightPx * 1.32f
        val updatedParticles = stepParticles(state.particles, gravity * 0.55f, dt)
        val updatedHalves = stepHalves(state.slicedHalves, gravity, heightPx, dt)
        val updatedSplatters = state.splatters.mapNotNull { splat ->
            val nl = splat.life - dt
            if (nl <= 0f) null else splat.copy(life = nl)
        }
        val updatedCallouts = state.callouts.mapNotNull { c ->
            val nl = c.life - dt
            if (nl <= 0f) null else c.copy(y = c.y - dt * heightPx * 0.055f, life = nl)
        }

        if (state.phase != GamePhase.PLAYING) {
            return state.copy(
                bladeTrail = updatedTrail,
                particles = updatedParticles,
                slicedHalves = updatedHalves,
                splatters = updatedSplatters,
                callouts = updatedCallouts,
                screenShake = nextShake,
                explosionAlpha = nextExplosionAlpha,
            ) to events
        }

        lastSwipeSoundCooldown = (lastSwipeSoundCooldown - dt).coerceAtLeast(0f)

        var score = state.score
        var lives = state.livesRemaining
        var maxCombo = state.maxCombo
        var timeRemaining = state.timeRemainingSec
        var phase = state.phase
        var gameOverReason = state.gameOverReason
        var isFrenzy = state.isFrenzy
        val newCallouts = updatedCallouts.toMutableList()
        val extraParticles = updatedParticles.toMutableList()

        // Timer for Zen & Blitz
        if (state.selectedMode.durationSec != null) {
            timeRemaining = (timeRemaining - dt).coerceAtLeast(0f)
            if (timeRemaining <= 0f) {
                phase = GamePhase.GAME_OVER
                gameOverReason = "Time's Up!"
                events += EngineEvent.GameOverTriggered
            }
        }

        // Flush combo window
        if (pendingComboCount > 0) {
            pendingComboTimerSec -= dt
            if (pendingComboTimerSec <= 0f) {
                if (pendingComboCount >= 3) {
                    val bonus = pendingComboCount
                    score += bonus
                    if (pendingComboCount > maxCombo) maxCombo = pendingComboCount
                    newCallouts += FloatingCallout(
                        id = nextId++,
                        text = "$pendingComboCount FRUIT COMBO!",
                        subText = "+$bonus BONUS",
                        x = lastComboX.coerceIn(widthPx * 0.18f, widthPx * 0.82f),
                        y = lastComboY.coerceIn(heightPx * 0.18f, heightPx * 0.72f),
                        color = Color(0xFFFFD875),
                        life = 1.15f,
                        maxLife = 1.15f,
                    )
                    events += EngineEvent.ComboAchieved(pendingComboCount, bonus)
                }
                pendingComboCount = 0
            }
        }

        // Blitz frenzy mode handling
        if (state.selectedMode == GameMode.BLITZ && phase == GamePhase.PLAYING) {
            if (isFrenzy) {
                blitzFrenzyTimerSec -= dt
                if (blitzFrenzyTimerSec <= 0f) {
                    isFrenzy = false
                    frenzyCooldownSec = 14f + rng.nextFloat() * 5f
                }
            } else {
                frenzyCooldownSec -= dt
                if (frenzyCooldownSec <= 0f && timeRemaining > 7f) {
                    isFrenzy = true
                    blitzFrenzyTimerSec = 5.5f
                    newCallouts += FloatingCallout(
                        id = nextId++,
                        text = "FRENZY WAVE!",
                        subText = "SLICE EVERYTHING",
                        x = widthPx * 0.5f,
                        y = heightPx * 0.28f,
                        color = Color(0xFFFF9F1C),
                        life = 1.35f,
                        maxLife = 1.35f,
                    )
                }
            }
        }

        // Update active projectiles & emit live sparks from bomb fuses
        val remainingTargets = mutableListOf<ActiveTarget>()
        for (target in state.activeTargets) {
            val nx = target.x + target.vx * dt
            val ny = target.y + target.vy * dt
            val nvy = target.vy + gravity * dt
            val nRot = target.rotationDeg + target.angularVelDeg * dt

            if (target.isBomb && extraParticles.size < 260) {
                val rad = Math.toRadians(nRot.toDouble()).toFloat()
                // Tip of rope fuse in bomb sprite local space
                val lx = target.radius * 0.08f
                val ly = -target.radius * 0.98f
                val tipX = nx + lx * cos(rad) - ly * sin(rad)
                val tipY = ny + lx * sin(rad) + ly * cos(rad)
                if (rng.nextFloat() < 0.72f) {
                    val sparkAngle = rng.nextFloat() * 2f * PI.toFloat()
                    val sparkSpeed = widthPx * (0.14f + rng.nextFloat() * 0.24f)
                    extraParticles += JuiceParticle(
                        x = tipX,
                        y = tipY,
                        vx = cos(sparkAngle) * sparkSpeed + target.vx * 0.25f,
                        vy = sin(sparkAngle) * sparkSpeed - heightPx * 0.08f,
                        radius = (3.5f + rng.nextFloat() * 4.5f),
                        color = if (rng.nextBoolean()) Color(0xFFFFD86B) else Color(0xFFFF6E24),
                        life = 0.22f,
                        maxLife = 0.22f,
                        isSpark = true,
                    )
                }
            }

            val fellOffBottom = ny > heightPx + target.radius * 1.9f && nvy > 0f
            if (fellOffBottom) {
                if (!target.isBomb && state.selectedMode == GameMode.CLASSIC && phase == GamePhase.PLAYING) {
                    lives = (lives - 1).coerceAtLeast(0)
                    events += EngineEvent.FruitMissed
                    newCallouts += FloatingCallout(
                        id = nextId++,
                        text = "MISSED!",
                        subText = if (lives == 0) "OUT OF LIVES" else "$lives LEFT",
                        x = nx.coerceIn(widthPx * 0.16f, widthPx * 0.84f),
                        y = heightPx * 0.85f,
                        color = Color(0xFFE8453C),
                        life = 0.85f,
                        maxLife = 0.85f,
                    )
                    if (lives <= 0) {
                        phase = GamePhase.GAME_OVER
                        gameOverReason = "3 Fruits Missed"
                        events += EngineEvent.GameOverTriggered
                    }
                }
            } else {
                remainingTargets += target.copy(
                    x = nx,
                    y = ny,
                    vy = nvy,
                    rotationDeg = nRot,
                    fusePhase = target.fusePhase + dt,
                )
            }
        }

        // Spawn waves when playing
        if (phase == GamePhase.PLAYING) {
            waveCooldownSec -= dt
            if (waveCooldownSec <= 0f) {
                val spawned = spawnWave(
                    mode = state.selectedMode,
                    score = score,
                    isFrenzy = isFrenzy,
                    widthPx = widthPx,
                    heightPx = heightPx,
                )
                remainingTargets += spawned
                val difficulty = (score / 45f).coerceIn(0f, 1f)
                waveCooldownSec = when {
                    isFrenzy -> 0.58f
                    state.selectedMode == GameMode.BLITZ -> 1.35f - difficulty * 0.42f
                    state.selectedMode == GameMode.ZEN -> 1.55f - difficulty * 0.35f
                    else -> 2.15f - difficulty * 0.75f
                }
            }
        }

        return state.copy(
            phase = phase,
            score = score,
            livesRemaining = lives,
            timeRemainingSec = timeRemaining,
            maxCombo = maxCombo,
            isFrenzy = isFrenzy,
            activeTargets = remainingTargets,
            slicedHalves = updatedHalves,
            particles = extraParticles,
            splatters = updatedSplatters,
            callouts = newCallouts,
            bladeTrail = updatedTrail,
            screenShake = nextShake,
            explosionAlpha = nextExplosionAlpha,
            gameOverReason = gameOverReason,
        ) to events
    }

    fun handleSwipeSegment(
        state: GameUiState,
        prevPoint: Offset?,
        currPoint: Offset,
        widthPx: Float,
        heightPx: Float,
    ): Pair<GameUiState, List<EngineEvent>> {
        val events = mutableListOf<EngineEvent>()
        val trail = (state.bladeTrail + BladePoint(currPoint.x, currPoint.y, 0f)).takeLast(18)

        if (state.phase != GamePhase.PLAYING || prevPoint == null) {
            return state.copy(bladeTrail = trail) to events
        }

        val dx = currPoint.x - prevPoint.x
        val dy = currPoint.y - prevPoint.y
        val dist = hypot(dx, dy)
        // Require intentional swipe motion to slice
        if (dist < 4f) {
            return state.copy(bladeTrail = trail) to events
        }

        val sliceAngle = atan2(dy, dx)
        var score = state.score
        var fruitsSliced = state.fruitsSliced
        var bombsHit = state.bombsHit
        var phase = state.phase
        var gameOverReason = state.gameOverReason
        var shake = state.screenShake
        var explosionAlpha = state.explosionAlpha
        var explosionOrigin = state.explosionOrigin

        val remainingTargets = mutableListOf<ActiveTarget>()
        val newHalves = state.slicedHalves.toMutableList()
        val newParticles = state.particles.toMutableList()
        val newSplatters = state.splatters.toMutableList()
        val newCallouts = state.callouts.toMutableList()

        for (target in state.activeTargets) {
            val hitRadius = target.radius * if (target.isBomb) 0.78f else 0.94f
            val segDist = pointToSegmentDistance(
                px = target.x,
                py = target.y,
                ax = prevPoint.x,
                ay = prevPoint.y,
                bx = currPoint.x,
                by = currPoint.y,
            )

            if (segDist <= hitRadius && phase == GamePhase.PLAYING) {
                if (target.isBomb) {
                    bombsHit += 1
                    shake = 28f
                    explosionAlpha = 0.92f
                    explosionOrigin = Offset(target.x, target.y)
                    newParticles += spawnExplosionParticles(target.x, target.y, widthPx)
                    events += EngineEvent.BombExploded

                    if (state.selectedMode == GameMode.CLASSIC) {
                        phase = GamePhase.GAME_OVER
                        gameOverReason = "Bomb Detonated!"
                        events += EngineEvent.GameOverTriggered
                    } else {
                        score = (score - 10).coerceAtLeast(0)
                        pendingComboCount = 0
                        newCallouts += FloatingCallout(
                            id = nextId++,
                            text = "-10 BOMB!",
                            subText = null,
                            x = target.x.coerceIn(widthPx * 0.16f, widthPx * 0.84f),
                            y = target.y.coerceIn(heightPx * 0.18f, heightPx * 0.78f),
                            color = Color(0xFFE8453C),
                            life = 1.0f,
                            maxLife = 1.0f,
                        )
                    }
                } else {
                    val fruit = target.fruitKind ?: FruitKind.APPLE
                    val isCritical = fruit != FruitKind.GOLDEN_APPLE && rng.nextFloat() < 0.08f
                    val pointsEarned = fruit.basePoints + if (isCritical) 10 else 0
                    score += pointsEarned
                    fruitsSliced += 1

                    pendingComboCount += 1
                    pendingComboTimerSec = 0.24f
                    lastComboX = target.x
                    lastComboY = target.y

                    events += EngineEvent.FruitSliced(fruit, isCritical)

                    if (isCritical || fruit == FruitKind.GOLDEN_APPLE) {
                        newCallouts += FloatingCallout(
                            id = nextId++,
                            text = if (fruit == FruitKind.GOLDEN_APPLE) "GOLDEN +${pointsEarned}!" else "CRITICAL +$pointsEarned!",
                            subText = null,
                            x = target.x.coerceIn(widthPx * 0.18f, widthPx * 0.82f),
                            y = target.y.coerceIn(heightPx * 0.18f, heightPx * 0.78f),
                            color = Color(0xFFFFD875),
                            life = 0.95f,
                            maxLife = 0.95f,
                        )
                    }

                    // Split into two halves perpendicular to blade cut
                    val normalX = -sin(sliceAngle)
                    val normalY = cos(sliceAngle)
                    val splitSpeed = widthPx * 0.24f
                    val forwardPush = widthPx * 0.10f
                    val bladeDirX = cos(sliceAngle)
                    val bladeDirY = sin(sliceAngle)

                    newHalves += SlicedHalf(
                        id = nextId++,
                        fruitKind = fruit,
                        x = target.x + normalX * (target.radius * 0.08f),
                        y = target.y + normalY * (target.radius * 0.08f),
                        vx = target.vx - normalX * splitSpeed + bladeDirX * forwardPush,
                        vy = target.vy - normalY * splitSpeed + bladeDirY * forwardPush - heightPx * 0.08f,
                        radius = target.radius,
                        spriteRotationDeg = target.rotationDeg,
                        sliceAngleRad = sliceAngle,
                        isTopHalf = true,
                        angularVelDeg = -140f - rng.nextFloat() * 140f,
                    )
                    newHalves += SlicedHalf(
                        id = nextId++,
                        fruitKind = fruit,
                        x = target.x - normalX * (target.radius * 0.08f),
                        y = target.y - normalY * (target.radius * 0.08f),
                        vx = target.vx + normalX * splitSpeed + bladeDirX * forwardPush,
                        vy = target.vy + normalY * splitSpeed + bladeDirY * forwardPush - heightPx * 0.04f,
                        radius = target.radius,
                        spriteRotationDeg = target.rotationDeg,
                        sliceAngleRad = sliceAngle,
                        isTopHalf = false,
                        angularVelDeg = 140f + rng.nextFloat() * 140f,
                    )

                    newParticles += spawnJuiceParticles(
                        x = target.x,
                        y = target.y,
                        sliceAngle = sliceAngle,
                        fruit = fruit,
                        widthPx = widthPx,
                    )

                    newSplatters += WallSplatter(
                        x = target.x,
                        y = target.y,
                        radius = target.radius * (0.95f + rng.nextFloat() * 0.35f),
                        color = fruit.juiceColor,
                        rotationDeg = rng.nextFloat() * 360f,
                        life = 4.5f,
                        maxLife = 4.5f,
                        dropletOffsets = List(7) {
                            val a = rng.nextFloat() * 2f * PI.toFloat()
                            val r = target.radius * (0.55f + rng.nextFloat() * 0.85f)
                            Offset(cos(a) * r, sin(a) * r)
                        },
                    )
                }
            } else {
                remainingTargets += target
            }
        }

        // Keep splatter list bounded for crisp performance
        val boundedSplatters = if (newSplatters.size > 16) newSplatters.takeLast(16) else newSplatters

        return state.copy(
            phase = phase,
            score = score,
            fruitsSliced = fruitsSliced,
            bombsHit = bombsHit,
            activeTargets = remainingTargets,
            slicedHalves = newHalves,
            particles = newParticles,
            splatters = boundedSplatters,
            callouts = newCallouts,
            bladeTrail = trail,
            screenShake = shake,
            explosionAlpha = explosionAlpha,
            explosionOrigin = explosionOrigin,
            gameOverReason = gameOverReason,
        ) to events
    }

    fun endSwipe() {
        // Trigger combo evaluation slightly faster when lifting finger
        if (pendingComboCount >= 3) {
            pendingComboTimerSec = min(pendingComboTimerSec, 0.05f)
        }
    }

    fun shouldPlaySwipeSound(): Boolean {
        if (lastSwipeSoundCooldown > 0f) return false
        lastSwipeSoundCooldown = 0.22f
        return true
    }

    private fun spawnWave(
        mode: GameMode,
        score: Int,
        isFrenzy: Boolean,
        widthPx: Float,
        heightPx: Float,
    ): List<ActiveTarget> {
        val baseRadius = min(widthPx, heightPx) * 0.115f
        val gravity = heightPx * 1.32f
        val difficulty = (score / 50f).coerceIn(0f, 1f)

        val count = when {
            isFrenzy -> 3 + rng.nextInt(3)
            mode == GameMode.BLITZ -> 2 + rng.nextInt(3)
            else -> 1 + rng.nextInt(2 + (difficulty * 2.5f).toInt())
        }.coerceAtMost(5)

        val results = mutableListOf<ActiveTarget>()
        var bombsInWave = 0

        for (i in 0 until count) {
            val bombChance = when {
                !mode.hasBombs || isFrenzy -> 0f
                mode == GameMode.BLITZ -> 0.16f
                else -> (0.12f + difficulty * 0.14f)
            }
            val spawnBomb = bombsInWave < 2 && rng.nextFloat() < bombChance
            if (spawnBomb) bombsInWave++

            val fruitKind = if (spawnBomb) {
                null
            } else if (rng.nextFloat() < 0.045f) {
                FruitKind.GOLDEN_APPLE
            } else {
                val standard = listOf(
                    FruitKind.APPLE,
                    FruitKind.ORANGE,
                    FruitKind.WATERMELON,
                    FruitKind.STRAWBERRY,
                    FruitKind.PINEAPPLE,
                )
                standard[rng.nextInt(standard.size)]
            }

            val radius = baseRadius * (fruitKind?.radiusScale ?: 1.0f)
            val spawnX = if (isFrenzy && i % 2 == 0) {
                widthPx * (0.12f + rng.nextFloat() * 0.22f)
            } else if (isFrenzy) {
                widthPx * (0.66f + rng.nextFloat() * 0.22f)
            } else {
                widthPx * (0.14f + rng.nextFloat() * 0.72f)
            }
            val spawnY = heightPx + radius * (1.1f + i * 0.22f)

            val peakHeight = heightPx * (0.62f + rng.nextFloat() * 0.26f)
            val vy = -sqrt(2f * gravity * peakHeight)

            // Aim gently toward center half of screen
            val targetX = widthPx * (0.28f + rng.nextFloat() * 0.44f)
            val flightTimeToPeak = -vy / gravity
            val vx = ((targetX - spawnX) / (flightTimeToPeak * 1.1f))
                .coerceIn(-widthPx * 0.45f, widthPx * 0.45f)

            results += ActiveTarget(
                id = nextId++,
                isBomb = spawnBomb,
                fruitKind = fruitKind,
                x = spawnX,
                y = spawnY,
                vx = vx,
                vy = vy,
                radius = radius,
                rotationDeg = rng.nextFloat() * 360f,
                angularVelDeg = (if (rng.nextBoolean()) 1f else -1f) * (55f + rng.nextFloat() * 125f),
            )
        }
        return results
    }

    private fun spawnJuiceParticles(
        x: Float,
        y: Float,
        sliceAngle: Float,
        fruit: FruitKind,
        widthPx: Float,
    ): List<JuiceParticle> {
        val count = 18
        val list = ArrayList<JuiceParticle>(count)
        for (i in 0 until count) {
            val spread = (rng.nextFloat() - 0.5f) * PI.toFloat() * 1.6f
            val angle = sliceAngle + spread
            val speed = widthPx * (0.16f + rng.nextFloat() * 0.46f)
            val life = 0.45f + rng.nextFloat() * 0.35f
            list += JuiceParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - widthPx * 0.08f,
                radius = 4f + rng.nextFloat() * 9f,
                color = if (i % 3 == 0) fruit.juiceHighlight else fruit.juiceColor,
                life = life,
                maxLife = life,
                isSpark = false,
            )
        }
        return list
    }

    private fun spawnExplosionParticles(x: Float, y: Float, widthPx: Float): List<JuiceParticle> {
        val count = 42
        val list = ArrayList<JuiceParticle>(count)
        for (i in 0 until count) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val speed = widthPx * (0.20f + rng.nextFloat() * 0.85f)
            val life = 0.45f + rng.nextFloat() * 0.45f
            val color = when (i % 4) {
                0 -> Color(0xFFFFFFFF)
                1 -> Color(0xFFFFD15C)
                2 -> Color(0xFFFF6E1A)
                else -> Color(0xFF423632)
            }
            list += JuiceParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 5f + rng.nextFloat() * 14f,
                color = color,
                life = life,
                maxLife = life,
                isSpark = i % 4 != 3,
            )
        }
        return list
    }

    private fun stepParticles(
        particles: List<JuiceParticle>,
        gravity: Float,
        dt: Float,
    ): List<JuiceParticle> {
        if (particles.isEmpty()) return particles
        val out = ArrayList<JuiceParticle>(particles.size)
        for (p in particles) {
            val nl = p.life - dt
            if (nl > 0f) {
                out += p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vx = p.vx * (1f - dt * 1.4f),
                    vy = p.vy + (if (p.isSpark) gravity * 0.3f else gravity) * dt,
                    life = nl,
                )
            }
        }
        return out
    }

    private fun stepHalves(
        halves: List<SlicedHalf>,
        gravity: Float,
        heightPx: Float,
        dt: Float,
    ): List<SlicedHalf> {
        if (halves.isEmpty()) return halves
        val out = ArrayList<SlicedHalf>(halves.size)
        for (h in halves) {
            val ny = h.y + h.vy * dt
            if (ny < heightPx + h.radius * 2.2f) {
                out += h.copy(
                    x = h.x + h.vx * dt,
                    y = ny,
                    vy = h.vy + gravity * dt,
                    spriteRotationDeg = h.spriteRotationDeg + h.angularVelDeg * dt,
                )
            }
        }
        return out
    }

    private fun pointToSegmentDistance(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 0.0001f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val cx = ax + t * abx
        val cy = ay + t * aby
        return hypot(px - cx, py - cy)
    }
}
