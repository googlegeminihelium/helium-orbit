package com.googlegeminihelium.orbit.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class GamePhase {
    READY,
    PLAYING,
    GAME_OVER
}

data class OrbitSpark(
    val id: Int,
    var angle: Float,
    var ring: Int
)

data class OrbitHazard(
    val id: Int,
    var startAngle: Float,
    var sweepAngle: Float,
    var ring: Int,
    var angularSpeed: Float
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var colorArgb: Long,
    var radius: Float
)

data class TrailPoint(
    val angle: Float,
    val ringFraction: Float,
    var alpha: Float
)

class GameEngine(initialBestScore: Int = 0) {
    var phase: GamePhase = GamePhase.READY
        private set

    var score: Int = 0
        private set

    var bestScore: Int = initialBestScore
        private set

    var combo: Int = 0
        private set

    var playerAngle: Float = -PI.toFloat() / 2f
        private set

    var playerRing: Int = 1
        private set

    var ringBlend: Float = 1f
        private set

    var orbitDirection: Float = 1f
        private set

    var pulseTime: Float = 0f
        private set

    var shakeMagnitude: Float = 0f
        private set

    var comboFlash: Float = 0f
        private set

    var lastCollectedAt: Float = 0f
        private set

    val sparks = mutableListOf<OrbitSpark>()
    val hazards = mutableListOf<OrbitHazard>()
    val particles = mutableListOf<Particle>()
    val trail = mutableListOf<TrailPoint>()

    private var nextId = 1

    var onPickup: (() -> Unit)? = null
    var onDash: (() -> Unit)? = null
    var onFlip: (() -> Unit)? = null
    var onGameOver: ((newBest: Int) -> Unit)? = null

    init {
        resetWorld()
    }

    fun startGame() {
        phase = GamePhase.PLAYING
        score = 0
        combo = 0
        playerAngle = -PI.toFloat() / 2f
        playerRing = 1
        ringBlend = 1f
        orbitDirection = 1f
        shakeMagnitude = 0f
        comboFlash = 0f
        lastCollectedAt = 0f
        resetWorld()
        onDash?.invoke()
    }

    fun switchRing() {
        if (phase != GamePhase.PLAYING) {
            startGame()
            return
        }
        playerRing = if (playerRing == 0) 1 else 0
        onDash?.invoke()
    }

    fun flipDirection() {
        if (phase != GamePhase.PLAYING) return
        orbitDirection *= -1f
        onFlip?.invoke()
    }

    private fun resetWorld() {
        sparks.clear()
        hazards.clear()
        particles.clear()
        trail.clear()
        repeat(3) { spawnSpark() }
        spawnHazard(ring = 0, startAngle = 0.6f)
        spawnHazard(ring = 1, startAngle = 3.2f)
    }

    private fun normalizeAngle(angle: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        var a = angle % twoPi
        if (a < 0f) a += twoPi
        return a
    }

    private fun angularDistance(a: Float, b: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        val diff = abs(normalizeAngle(a) - normalizeAngle(b))
        return if (diff > PI.toFloat()) twoPi - diff else diff
    }

    private fun spawnSpark() {
        val ring = Random.nextInt(2)
        var angle = Random.nextFloat() * (2f * PI.toFloat())
        var attempts = 0
        while (attempts < 10 && angularDistance(angle, playerAngle) < 0.7f) {
            angle = Random.nextFloat() * (2f * PI.toFloat())
            attempts++
        }
        sparks.add(OrbitSpark(nextId++, angle, ring))
    }

    private fun spawnHazard(ring: Int = Random.nextInt(2), startAngle: Float? = null) {
        val difficulty = (score / 12f).coerceIn(0f, 1f)
        val sweep = 0.34f + difficulty * 0.24f
        val speed = (0.45f + difficulty * 0.65f) * if (Random.nextBoolean()) 1f else -1f
        val angle = startAngle ?: Random.nextFloat() * (2f * PI.toFloat())
        hazards.add(OrbitHazard(nextId++, angle, sweep, ring, speed))
    }

    fun emitBurst(normalizedX: Float, normalizedY: Float, colorArgb: Long, count: Int) {
        repeat(count) {
            val dir = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.18f + Random.nextFloat() * 0.55f
            val life = 0.32f + Random.nextFloat() * 0.35f
            particles.add(
                Particle(
                    x = normalizedX,
                    y = normalizedY,
                    vx = cos(dir) * speed,
                    vy = sin(dir) * speed,
                    life = life,
                    maxLife = life,
                    colorArgb = colorArgb,
                    radius = 2.5f + Random.nextFloat() * 4.5f
                )
            )
        }
    }

    fun step(rawDt: Float, innerRadiusNorm: Float, outerRadiusNorm: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        pulseTime += dt
        shakeMagnitude = (shakeMagnitude - dt * 18f).coerceAtLeast(0f)
        comboFlash = (comboFlash - dt * 2.8f).coerceAtLeast(0f)

        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.94f
            p.vy *= 0.94f
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        if (phase != GamePhase.PLAYING) {
            playerAngle = normalizeAngle(playerAngle + dt * 0.7f)
            return
        }

        val difficulty = (score / 25f).coerceIn(0f, 1.5f)
        val angularSpeed = 1.95f + difficulty * 0.85f
        playerAngle = normalizeAngle(playerAngle + orbitDirection * angularSpeed * dt)

        val targetRing = playerRing.toFloat()
        ringBlend += (targetRing - ringBlend) * (dt * 18f).coerceAtMost(1f)

        trail.add(TrailPoint(playerAngle, ringBlend, 1f))
        if (trail.size > 16) trail.removeAt(0)
        trail.forEach { it.alpha = (it.alpha - dt * 3.8f).coerceAtLeast(0f) }

        val currentNormRadius = innerRadiusNorm + (outerRadiusNorm - innerRadiusNorm) * ringBlend
        val px = cos(playerAngle) * currentNormRadius
        val py = sin(playerAngle) * currentNormRadius

        val sIter = sparks.iterator()
        var pickedUp = 0
        while (sIter.hasNext()) {
            val s = sIter.next()
            if (abs(ringBlend - s.ring.toFloat()) < 0.35f &&
                angularDistance(playerAngle, s.angle) < 0.22f
            ) {
                sIter.remove()
                pickedUp++
                val withinCombo = (pulseTime - lastCollectedAt) < 2.6f
                combo = if (withinCombo) combo + 1 else 1
                lastCollectedAt = pulseTime
                score += combo
                comboFlash = 1f
                emitBurst(px, py, 0xFFFFD54F, 12)
                onPickup?.invoke()
            }
        }
        repeat(pickedUp) { spawnSpark() }

        val targetHazards = when {
            score >= 45 -> 4
            score >= 18 -> 3
            else -> 2
        }
        while (hazards.size < targetHazards) {
            spawnHazard()
        }

        for (h in hazards) {
            h.startAngle = normalizeAngle(h.startAngle + h.angularSpeed * dt)
            val center = normalizeAngle(h.startAngle + h.sweepAngle / 2f)
            val halfSweep = h.sweepAngle / 2f
            if (abs(ringBlend - h.ring.toFloat()) < 0.28f &&
                angularDistance(playerAngle, center) < (halfSweep + 0.055f)
            ) {
                phase = GamePhase.GAME_OVER
                shakeMagnitude = 14f
                emitBurst(px, py, 0xFFFF5252, 26)
                if (score > bestScore) {
                    bestScore = score
                }
                onGameOver?.invoke(bestScore)
                break
            }
        }
    }
}
