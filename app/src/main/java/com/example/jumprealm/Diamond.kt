package com.example.jumprealm

import android.content.Context
import android.graphics.*

private const val TILE_SIZE = 100

class Diamond(context: Context, var x: Float, var y: Float) {

    private val raw =
        BitmapFactory.decodeResource(context.resources, R.drawable.diamond)  // diamond.png for floating +1 makrs, cooked

    private val bitmap =
        Bitmap.createScaledBitmap(raw, TILE_SIZE / 2, TILE_SIZE / 2, false)

    var collected = false
    private var floatOffset = 0f
    private var direction = 1

    val rect: RectF
        get() = RectF(x, y + floatOffset,
            x + TILE_SIZE / 2,
            y + TILE_SIZE / 2 + floatOffset)

    fun update() {
        floatOffset += direction * 1.5f
        if (floatOffset > 10) direction = -1
        if (floatOffset < -10) direction = 1
    }

    fun draw(canvas: Canvas, cameraX: Float) {
        if (!collected)
            canvas.drawBitmap(bitmap,
                x - cameraX,
                y + floatOffset,
                null)
    }
}