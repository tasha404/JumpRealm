package com.example.jumprealm

import android.content.Context
import android.graphics.*

private const val TILE_SIZE = 100

class Platform(
    context: Context,
    var x: Float,
    var y: Float,
    val type: PlatformType
) {

    private val rawBlock =
        BitmapFactory.decodeResource(context.resources, R.drawable.block)

    private val rawGround =
        BitmapFactory.decodeResource(context.resources, R.drawable.ground)

    private val rawCoinBlock =
        BitmapFactory.decodeResource(context.resources, R.drawable.coin)

    private val rawCoin =
        BitmapFactory.decodeResource(context.resources, R.drawable.coin)

    private val blockBitmap = Bitmap.createScaledBitmap(rawBlock, TILE_SIZE, TILE_SIZE, false)
    private val groundBitmap = Bitmap.createScaledBitmap(rawGround, TILE_SIZE, TILE_SIZE, false)
    private val coinBlockBitmap = Bitmap.createScaledBitmap(rawCoinBlock, TILE_SIZE, TILE_SIZE, false)
    private val coinBitmap = Bitmap.createScaledBitmap(rawCoin, TILE_SIZE / 2, TILE_SIZE / 2, false)

    var isUsed = false
    var showCoin = false
    private var coinX = x + TILE_SIZE/4f
    private var coinY = y - TILE_SIZE.toFloat()
    private var coinVelocity = -12f
    private var coinActive = false

    val rect: RectF
        get() = RectF(x, y, x + TILE_SIZE, y + TILE_SIZE)

    fun update() {
        if (coinActive) {
            coinY += coinVelocity
            coinVelocity += 0.8f

            if (coinVelocity > 0 && coinY > y - TILE_SIZE) {
                coinActive = false
                showCoin = false
            }
        }
    }

    fun draw(canvas: Canvas, cameraX: Float) {

        val screenX = x - cameraX

        when (type) {
            PlatformType.NORMAL -> {
                canvas.drawBitmap(groundBitmap, screenX, y, null)
            }
            PlatformType.COIN_BLOCK -> {
                if (!isUsed) {
                    canvas.drawBitmap(coinBlockBitmap, screenX, y, null)
                } else {
                    canvas.drawBitmap(blockBitmap, screenX, y, null)
                }
            }
        }

        if (showCoin && coinActive) {
            canvas.drawBitmap(coinBitmap,
                screenX + TILE_SIZE/4f,
                coinY,
                null)
        }
    }

    fun hit(): Int {
        if (type == PlatformType.COIN_BLOCK && !isUsed) {
            isUsed = true
            showCoin = true
            coinActive = true
            coinY = y - TILE_SIZE.toFloat()
            coinVelocity = -12f
            return 5
        }
        return 0
    }
}