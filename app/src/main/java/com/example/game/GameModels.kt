package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.R

enum class FruitKind(
    val displayName: String,
    @DrawableRes val spriteRes: Int,
    val juiceColor: Color,
    val juiceHighlight: Color,
    val fleshColor: Color,
    val rindColor: Color,
    val seedColor: Color,
    val basePoints: Int,
    val radiusScale: Float,
) {
    APPLE(
        displayName = "Green Apple",
        spriteRes = R.drawable.sprite_apple,
        juiceColor = Color(0xFF7CD938),
        juiceHighlight = Color(0xFFD6FF94),
        fleshColor = Color(0xFFF3F6DF),
        rindColor = Color(0xFF5FA622),
        seedColor = Color(0xFF4A2B16),
        basePoints = 1,
        radiusScale = 1.0f,
    ),
    ORANGE(
        displayName = "Navel Orange",
        spriteRes = R.drawable.sprite_orange,
        juiceColor = Color(0xFFFF8C1A),
        juiceHighlight = Color(0xFFFFD066),
        fleshColor = Color(0xFFFFA02B),
        rindColor = Color(0xFFE66A00),
        seedColor = Color(0xFFFFF4D6),
        basePoints = 1,
        radiusScale = 0.98f,
    ),
    WATERMELON(
        displayName = "Watermelon",
        spriteRes = R.drawable.sprite_watermelon,
        juiceColor = Color(0xFFE82C3C),
        juiceHighlight = Color(0xFFFF8B94),
        fleshColor = Color(0xFFE53344),
        rindColor = Color(0xFF285E23),
        seedColor = Color(0xFF1F1612),
        basePoints = 2,
        radiusScale = 1.18f,
    ),
    STRAWBERRY(
        displayName = "Strawberry",
        spriteRes = R.drawable.sprite_strawberry,
        juiceColor = Color(0xFFD91E2A),
        juiceHighlight = Color(0xFFFF7A85),
        fleshColor = Color(0xFFED454C),
        rindColor = Color(0xFFB3121E),
        seedColor = Color(0xFFFFDB73),
        basePoints = 1,
        radiusScale = 0.86f,
    ),
    PINEAPPLE(
        displayName = "Pineapple",
        spriteRes = R.drawable.sprite_pineapple,
        juiceColor = Color(0xFFF7C931),
        juiceHighlight = Color(0xFFFFF2A6),
        fleshColor = Color(0xFFFFDC52),
        rindColor = Color(0xFFA66B14),
        seedColor = Color(0xFFD9981E),
        basePoints = 2,
        radiusScale = 1.14f,
    ),
    GOLDEN_APPLE(
        displayName = "Golden Apple",
        spriteRes = R.drawable.sprite_apple,
        juiceColor = Color(0xFFFFCA3A),
        juiceHighlight = Color(0xFFFFF6B3),
        fleshColor = Color(0xFFFFF0A8),
        rindColor = Color(0xFFD99B16),
        seedColor = Color(0xFF7D4B14),
        basePoints = 5,
        radiusScale = 1.02f,
    ),
}

enum class GameMode(
    val title: String,
    val subtitle: String,
    val durationSec: Float?,
    val hasBombs: Boolean,
    val maxLives: Int,
) {
    CLASSIC(
        title = "Classic",
        subtitle = "3 lives • Avoid bombs",
        durationSec = null,
        hasBombs = true,
        maxLives = 3,
    ),
    ZEN(
        title = "Zen",
        subtitle = "90s • Pure combos, no bombs",
        durationSec = 90f,
        hasBombs = false,
        maxLives = 0,
    ),
    BLITZ(
        title = "Blitz",
        subtitle = "60s • High speed, -10 bomb hit",
        durationSec = 60f,
        hasBombs = true,
        maxLives = 0,
    ),
}

enum class BladeStyle(
    val title: String,
    val coreColor: Color,
    val glowColor: Color,
) {
    STEEL_KATANA(
        title = "Steel Katana",
        coreColor = Color(0xFFFFFFFF),
        glowColor = Color(0xFF9ED8FF),
    ),
    EMBER_FLAME(
        title = "Ember Flame",
        coreColor = Color(0xFFFFF3CC),
        glowColor = Color(0xFFFF6A1A),
    ),
    JADE_FROST(
        title = "Jade Frost",
        coreColor = Color(0xFFE8FFF4),
        glowColor = Color(0xFF42E88D),
    ),
}

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

data class ActiveTarget(
    val id: Long,
    val isBomb: Boolean,
    val fruitKind: FruitKind?,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val rotationDeg: Float,
    val angularVelDeg: Float,
    val fusePhase: Float = 0f,
)

data class SlicedHalf(
    val id: Long,
    val fruitKind: FruitKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val spriteRotationDeg: Float,
    val sliceAngleRad: Float,
    val isTopHalf: Boolean,
    val angularVelDeg: Float,
    val alpha: Float = 1f,
)

data class JuiceParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isSpark: Boolean = false,
)

data class WallSplatter(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val rotationDeg: Float,
    val life: Float,
    val maxLife: Float,
    val dropletOffsets: List<Offset>,
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val subText: String?,
    val x: Float,
    val y: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
)

data class BladePoint(
    val x: Float,
    val y: Float,
    val ageSec: Float = 0f,
)

data class GameUiState(
    val phase: GamePhase = GamePhase.MENU,
    val selectedMode: GameMode = GameMode.CLASSIC,
    val score: Int = 0,
    val bestScores: Map<GameMode, Int> = emptyMap(),
    val livesRemaining: Int = 3,
    val timeRemainingSec: Float = 0f,
    val fruitsSliced: Int = 0,
    val maxCombo: Int = 0,
    val bombsHit: Int = 0,
    val activeTargets: List<ActiveTarget> = emptyList(),
    val slicedHalves: List<SlicedHalf> = emptyList(),
    val particles: List<JuiceParticle> = emptyList(),
    val splatters: List<WallSplatter> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val bladeTrail: List<BladePoint> = emptyList(),
    val screenShake: Float = 0f,
    val explosionAlpha: Float = 0f,
    val explosionOrigin: Offset = Offset.Zero,
    val isFrenzy: Boolean = false,
    val gameOverReason: String = "",
    val isNewBest: Boolean = false,
)
