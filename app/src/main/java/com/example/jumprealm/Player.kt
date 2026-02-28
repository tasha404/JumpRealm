package com.example.jumprealm
//player small asf
import android.content.Context
import android.graphics.*

private const val TILE_SIZE = 100

class Player(context: Context) {

    private val rawPlayer =
        BitmapFactory.decodeResource(context.resources, R.drawable.player)

    private val bitmap = Bitmap.createScaledBitmap(rawPlayer, TILE_SIZE, TILE_SIZE, false)

    var x = 200f
    var y = 0f

    var velocityX = 0f
    var velocityY = 0f

    private val moveSpeed = 12f
    private val gravity = 1.2f
    private val jumpPower = -25f
    var onGround = false
    var movingLeft = false
    var movingRight = false

    var maxHearts = 3
    var currentHearts = 3
    private var invincibleTimer = 0
    private val INVINCIBLE_DURATION = 60
    private var blinkTimer = 0

    val rect: RectF
        get() = RectF(x, y, x + TILE_SIZE, y + TILE_SIZE)

    fun update() {
        velocityX = 0f
        if (movingLeft) velocityX = -moveSpeed
        if (movingRight) velocityX = moveSpeed

        velocityY += gravity

        x += velocityX
        y += velocityY

        if (invincibleTimer > 0) {
            invincibleTimer--
            blinkTimer++
        }
    }

    fun jump() {
        if (onGround) {
            velocityY = jumpPower
            onGround = false
        }
    }

    fun hit(): Boolean {
        if (invincibleTimer <= 0) {
            currentHearts -= 1
            invincibleTimer = INVINCIBLE_DURATION
            blinkTimer = 0
            return true
        }
        return false
    }

    fun isAlive(): Boolean {
        return currentHearts > 0
    }

    fun getHeartType(index: Int): HeartType {
        val heartValue = currentHearts * 2
        val heartIndex = index * 2

        return when {
            heartIndex + 1 <= heartValue -> HeartType.FULL
            heartIndex < heartValue -> HeartType.HALF
            else -> HeartType.EMPTY
        }
    }

    fun draw(canvas: Canvas, cameraX: Float) {
        if (invincibleTimer <= 0 || blinkTimer % 10 < 5) {
            canvas.drawBitmap(bitmap, x - cameraX, y, null)
        }
    }
}
//hearts -0.5 every hit , halfheart.png
// 3 fullhearts.png is default
