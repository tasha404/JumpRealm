package com.example.jumprealm

import android.content.Context
import android.graphics.*
import kotlin.math.sqrt

private const val TILE_SIZE = 100
private const val BOSS_SIZE = 150

class Boss(context: Context, var x: Float, var y: Float) {

    private val rawBoss =
        BitmapFactory.decodeResource(context.resources, R.drawable.boss)

    private val bitmap = Bitmap.createScaledBitmap(rawBoss, BOSS_SIZE, BOSS_SIZE, false)

    var health = 10
    var active = true
    var speed = 5f

    private var shootingTimer = 0
    private val SHOOT_INTERVAL = 60 // between 120milis or 60milis

    val projectiles = mutableListOf<BossProjectile>()

    val rect: RectF
        get() = RectF(x, y, x + BOSS_SIZE, y + BOSS_SIZE)

    fun update(playerX: Float, playerY: Float, platforms: List<Platform>) {
        if (!active) return

        val dx = playerX - x
        val dy = playerY - y
        val distance = sqrt(dx * dx + dy * dy)

        if (distance > 50) {
            val moveX = (dx / distance) * speed
            val moveY = (dy / distance) * speed
            x += moveX
            y += moveY
        }

        shootingTimer++
        if (shootingTimer >= SHOOT_INTERVAL) {
            shootAt(playerX, playerY, platforms)
            shootingTimer = 0
        }

        val iterator = projectiles.iterator()
        while (iterator.hasNext()) {
            val projectile = iterator.next()
            projectile.update()

            var hitPlatform = false
            for (platform in platforms) {
                if (RectF.intersects(projectile.rect, platform.rect)) {
                    hitPlatform = true
                    break
                }
            }

            if (hitPlatform || projectile.isOffScreen()) {
                iterator.remove()
            }
        }
    }

    private fun shootAt(targetX: Float, targetY: Float, platforms: List<Platform>) {
        val centerX = x + BOSS_SIZE / 2
        val centerY = y + BOSS_SIZE / 2

        val dx = targetX + TILE_SIZE/2 - centerX
        val dy = targetY + TILE_SIZE/2 - centerY
        val length = sqrt(dx * dx + dy * dy)

        if (length > 0) {
            val velX = (dx / length) * 8f
            val velY = (dy / length) * 8f
            projectiles.add(BossProjectile(centerX, centerY, velX, velY))
        }
    }

    fun draw(canvas: Canvas, cameraX: Float) {
        if (!active) return

        val screenX = x - cameraX
        canvas.drawBitmap(bitmap, screenX, y, null)

        val healthPaint = Paint().apply {
            color = Color.RED
            style = Paint.Style.FILL
        }
        val healthWidth = (BOSS_SIZE * health / 10f)
        canvas.drawRect(screenX, y - 20, screenX + healthWidth, y - 10, healthPaint)

        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(screenX, y - 20, screenX + BOSS_SIZE, y - 10, borderPaint)

        for (projectile in projectiles) {
            projectile.draw(canvas, cameraX)
        }
    }

    fun hit(): Boolean {
        health--
        if (health <= 0) {
            active = false
            return true
        }
        return false
    }
}

class BossProjectile(var x: Float, var y: Float, var velX: Float, var velY: Float) {

    val rect: RectF
        get() = RectF(x - 10, y - 10, x + 10, y + 10)

    fun update() {
        x += velX
        y += velY
    }
//laser beam dari boss.png
    fun draw(canvas: Canvas, cameraX: Float) {
        val screenX = x - cameraX
        val paint = Paint().apply {
            color = Color.RED
            style = Paint.Style.FILL
        }
        canvas.drawCircle(screenX, y, 10f, paint)

        paint.color = Color.argb(100, 255, 0, 0)
        canvas.drawCircle(screenX, y, 15f, paint)
    }

    fun isOffScreen(): Boolean {
        return x < -100 || x > 10000 || y < -100 || y > 2000
    }
}

//summary of boss.png
// shoots laser every 2 secss
// laser blocked by blocks but boss.png liek floats and can go through blocks
// boss bigger than player
// boss got healthbar where player can kill them when jumping on them (will do it if have time)