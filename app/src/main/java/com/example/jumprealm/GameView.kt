package com.example.jumprealm
///kcockoff mario + pacmmamn
//
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceView
import kotlin.math.sqrt

private const val TILE_SIZE = 100 //120 too big, 80 too small
class GameView(context: Context) : SurfaceView(context), Runnable {
    private var levelReady = false
    private var thread: Thread? = null
    private var isPlaying = true

    private val sky = BitmapFactory.decodeResource(resources, R.drawable.sky)
    private val diamonds = mutableListOf<Diamond>()
    private val cloud1 = BitmapFactory.decodeResource(resources, R.drawable.cloud1)
    private val cloud2 = BitmapFactory.decodeResource(resources, R.drawable.cloud2)
    private val cloud3 = BitmapFactory.decodeResource(resources, R.drawable.cloud3)

    private lateinit var flagBitmap: Bitmap
    private var flagX = 0f
    private var flagY = 0f
    private var levelComplete = false

    private lateinit var scaledSky: Bitmap
    private lateinit var bigCloud: Bitmap

    private lateinit var fullHeart: Bitmap
    private lateinit var halfHeart: Bitmap
    private lateinit var emptyHeart: Bitmap

    private val player = Player(context)
    private val platforms = mutableListOf<Platform>()

    private lateinit var boss: Boss
    private var bossDefeated = false

    private var cameraX = 0f
    private var score = 0
    private var gameState = "MENU"

    private var leftPressed = false
    private var rightPressed = false
    private var jumpPressed = false

    private var victoryTimer = 0
    private val VICTORY_DELAY = 120
//menu styling
    private val paint = Paint().apply {
        textSize = 60f
        color = Color.WHITE
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(5f, 3f, 3f, Color.BLACK)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        scaledSky = Bitmap.createScaledBitmap(sky, w, h, false)

        val cloudWidth = cloud1.width + cloud2.width + cloud3.width
        val cloudHeight = maxOf(cloud1.height, cloud2.height, cloud3.height)

        bigCloud = Bitmap.createBitmap(
            cloudWidth,
            cloudHeight,
            Bitmap.Config.ARGB_8888
        )

        val cloudCanvas = Canvas(bigCloud)
        cloudCanvas.drawBitmap(cloud1, 0f, 0f, null)
        cloudCanvas.drawBitmap(cloud2, cloud1.width.toFloat(), 0f, null)
        cloudCanvas.drawBitmap(
            cloud3,
            (cloud1.width + cloud2.width).toFloat(),
            0f,
            null
        )

        val rawFlag = BitmapFactory.decodeResource(resources, R.drawable.flag)
        flagBitmap = Bitmap.createScaledBitmap(rawFlag, TILE_SIZE / 2, TILE_SIZE, false)

        fullHeart = BitmapFactory.decodeResource(resources, R.drawable.fullheart)
        //maybe dont want to use
        // remember to remove if not used before submitting to sir
        halfHeart = BitmapFactory.decodeResource(resources, R.drawable.halfheart)
        emptyHeart = BitmapFactory.decodeResource(resources, R.drawable.noheart)

        levelReady = true
        createSimpleLevel(context, h)
    }

    private fun createSimpleLevel(context: Context, screenHeight: Int) {
        platforms.clear()
        diamonds.clear()

        val groundY = (screenHeight - TILE_SIZE).toFloat()
// making this was a mess, but it works kot
        for (i in -20..150) {
            platforms.add(
                Platform(
                    context,
                    i * TILE_SIZE.toFloat(),
                    groundY,
                    PlatformType.NORMAL
                )
            )
        }

        var hillX = 1500f
        var hillY = groundY - TILE_SIZE //120

        for (i in 0..2) {
            platforms.add(
                Platform(
                    context,
                    hillX + (i * TILE_SIZE),
                    hillY,
                    PlatformType.NORMAL
                )
            )
        }

        hillY -= TILE_SIZE
        for (i in 1..2) {
            platforms.add(
                Platform(
                    context,
                    hillX + (i * TILE_SIZE),
                    hillY,
                    PlatformType.NORMAL
                )
            )
        }

        hillY -= TILE_SIZE
        platforms.add(
            Platform(
                context,
                hillX + TILE_SIZE,
                hillY,
                PlatformType.COIN_BLOCK
            )
        )

        val gapEnd = 2800f
//stairs abd gaps
        for (i in 0..3) {
            platforms.add(
                Platform(
                    context,
                    gapEnd + (i * TILE_SIZE),
                    groundY,
                    PlatformType.NORMAL
                )
            )
        }

        var stairX = 3500f
        var stairY = groundY - TILE_SIZE

        for (step in 0..3) {
            platforms.add(
                Platform(
                    context,
                    stairX,
                    stairY,
                    if (step == 2) PlatformType.COIN_BLOCK else PlatformType.NORMAL
                )
            )
            stairX += TILE_SIZE
            stairY -= TILE_SIZE
        }

        for (i in 0..30) {
            platforms.add(
                Platform(
                    context,
                    5000f + (i * TILE_SIZE),
                    groundY,
                    PlatformType.NORMAL
                )
            )
        }

        flagX = 8000f
        flagY = groundY - TILE_SIZE

        for (i in 0..20) {
            diamonds.add(
                Diamond(
                    context,
                    800f + (i * 300f),
                    groundY - TILE_SIZE * 2
                )
            )
        }

        player.x = 200f
        player.y = groundY - TILE_SIZE
        player.velocityY = 0f
        player.velocityX = 0f
        player.onGround = true
        player.currentHearts = player.maxHearts

        boss = Boss(context, player.x - 500f, player.y - 200f)
        bossDefeated = false

        levelComplete = false
        victoryTimer = 0
    }

    override fun run() {
        while (isPlaying) {
            val start = System.currentTimeMillis()

            if (holder.surface.isValid) {
                update()
                draw()
            }

            val frameTime = System.currentTimeMillis() - start
            if (frameTime < 16)
                Thread.sleep(16 - frameTime)
        }
    }

    private fun update() {
        for (diamond in diamonds)
            diamond.update()

        handleDiamondCollision()

        if (gameState != "PLAY") {
            if (gameState == "VICTORY") {
                victoryTimer++
                if (victoryTimer > VICTORY_DELAY) {
                    score = 0
                    createSimpleLevel(context, height)
                    gameState = "MENU"
                }
            }
            return
        }

        if (!levelReady) return

        player.update()

        if (!player.isAlive()) {
            gameState = "GAME_OVER"
        }

        if (!bossDefeated) {
            boss.update(player.x, player.y, platforms)

            if (boss.active && RectF.intersects(player.rect, boss.rect)) {
                if (player.hit()) {
                    if (player.x < boss.x) {
                        player.velocityX = -15f
                    } else {
                        player.velocityX = 15f
                    }
                    player.velocityY = -10f
                }
            }

            for (projectile in boss.projectiles) {
                if (RectF.intersects(player.rect, projectile.rect)) {
                    if (player.hit()) {
                        boss.projectiles.remove(projectile)
                        break
                    }
                }
            }

            if (boss.active && player.velocityY > 0 &&
                player.rect.bottom >= boss.rect.top &&
                player.rect.bottom <= boss.rect.top + 20 &&
                player.rect.right > boss.rect.left &&
                player.rect.left < boss.rect.right) {

                player.velocityY = -15f
                if (boss.hit()) {
                    bossDefeated = true
                    score += 100
                }
            }
        }

        if (!levelComplete && player.x + TILE_SIZE > flagX && player.x < flagX + TILE_SIZE) {
            levelComplete = true
            score += 50 //50 because who can stop me (might change)
            gameState = "VICTORY"
        }

        cameraX = player.x - width / 3
        if (cameraX < -200) cameraX = -200f

        handleCollisions()
// +1 score for every coin.png lalu
// +5 score for every coin.png kena kepala like mario
        for (platform in platforms)
            platform.update()

        if (player.y > height + 200) {
            player.hit()
            player.y = height - TILE_SIZE * 2f
            player.velocityY = -20f
        }
    }

    private fun handleDiamondCollision() {
        for (diamond in diamonds) {
            if (!diamond.collected &&
                RectF.intersects(player.rect, diamond.rect)
            ) {
                diamond.collected = true
                score += 1
            }
        }
    }

    private fun handleCollisions() {
        player.onGround = false

        for (platform in platforms) {
            val playerRect = player.rect
            val platformRect = platform.rect

            if (RectF.intersects(playerRect, platformRect)) {

                if (player.velocityY > 0 &&
                    playerRect.bottom - player.velocityY <= platformRect.top + 5) {
                    player.y = platformRect.top - TILE_SIZE
                    player.velocityY = 0f
                    player.onGround = true
                }
                else if (player.velocityY < 0 &&
                    playerRect.top - player.velocityY >= platformRect.bottom - 5) {
                    player.y = platformRect.bottom
                    player.velocityY = 0f
                    val points = platform.hit()
                    if (points > 0) {
                        score += points
                    }
                }
                else {
                    if (player.velocityX > 0) {
                        player.x = platformRect.left - TILE_SIZE
                    } else if (player.velocityX < 0) {
                        player.x = platformRect.right
                    }
                    player.velocityX = 0f
                }
            }
        }
    }

    private fun draw() {
        val canvas = holder.lockCanvas() ?: return

        canvas.drawColor(Color.rgb(135, 206, 235))

        canvas.drawBitmap(bigCloud, 400f - cameraX * 0.3f, 200f, null)
        canvas.drawBitmap(bigCloud, 1000f - cameraX * 0.2f, 400f, null)

        when (gameState) {
            "MENU" -> drawMenu(canvas)
            "PLAY" -> drawGame(canvas)
            "GAME_OVER" -> drawGameOver(canvas)
            "VICTORY" -> drawVictory(canvas)
        }

        holder.unlockCanvasAndPost(canvas)
    }

    private fun drawGame(canvas: Canvas) {
        for (platform in platforms)
            platform.draw(canvas, cameraX)

        if (!bossDefeated) {
            boss.draw(canvas, cameraX)
        }

        canvas.drawBitmap(flagBitmap, flagX - cameraX, flagY, null)

        for (diamond in diamonds)
            diamond.draw(canvas, cameraX)

        player.draw(canvas, cameraX)

        val heartSize = 40
        val startX = 50f
        val startY = 120f

        for (i in 0 until player.maxHearts) {
            val heartX = startX + (i * (heartSize + 10))
            val heartBitmap = when (player.getHeartType(i)) {
                HeartType.FULL -> fullHeart
                HeartType.HALF -> halfHeart
                HeartType.EMPTY -> emptyHeart
            }
            canvas.drawBitmap(heartBitmap, heartX, startY, null)
        }

        paint.textSize = 50f
        canvas.drawText("COINS: $score", 50f, 200f, paint)

        if (!bossDefeated) {
            paint.textSize = 40f
            paint.color = Color.RED
            canvas.drawText("BOSS IS CHASING YOU! LARRRRIIIIII", width / 2f - 150f, 250f, paint)
            paint.color = Color.WHITE
        }

        drawControls(canvas)
    }

    private fun drawMenu(canvas: Canvas) {
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 120f
        canvas.drawText("JUMP REALM", width / 2f, 250f, paint)

        paint.textSize = 50f
        canvas.drawText("A boss is chasing you from behind!", width / 2f, 450f, paint) // lol from behind :3
        canvas.drawText("Reach the flag to win!", width / 2f, 520f, paint) //

        paint.textSize = 60f
        canvas.drawText("▶ TAP TO START ◀", width / 2f, height - 150f, paint)

        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawGameOver(canvas: Canvas) {
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 100f
        canvas.drawText("GAME OVER", width / 2f, height / 2f, paint)

        paint.textSize = 50f
        canvas.drawText("Coins: $score", width / 2f, height / 2f + 80f, paint)
        canvas.drawText("The boss caught you!", width / 2f, height / 2f + 160f, paint)
        canvas.drawText("Tap to try again", width / 2f, height / 2f + 240f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawVictory(canvas: Canvas) {
        for (platform in platforms)
            platform.draw(canvas, cameraX)
        if (!bossDefeated) {
            boss.draw(canvas, cameraX)
        }
        canvas.drawBitmap(flagBitmap, flagX - cameraX, flagY, null)
        for (diamond in diamonds)
            diamond.draw(canvas, cameraX)
        player.draw(canvas, cameraX)
        drawControls(canvas)

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 100f
        paint.color = Color.YELLOW
        canvas.drawText("VICTORY!", width / 2f, height / 3f, paint)

        paint.textSize = 50f
        paint.color = Color.WHITE
        canvas.drawText("You escaped the boss!", width / 2f, height / 2f, paint)
        canvas.drawText("Final Score: $score", width / 2f, height / 2f + 70f, paint) // score
        canvas.drawText("Returning to menu...", width / 2f, height / 2f + 140f, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.WHITE
    }

    private fun drawControls(canvas: Canvas) {
        val radius = 80f
        val yPos = height - 150f

        val leftX = 150f
        val rightX = 350f
        val jumpX = width - 180f

        val buttonPaint = Paint().apply {
            color = Color.argb(180, 100, 100, 100)
            isAntiAlias = true
            setShadowLayer(10f, 5f, 5f, Color.BLACK)
        }

        val pressedPaint = Paint().apply {
            color = Color.argb(220, 150, 150, 150)
            isAntiAlias = true
            setShadowLayer(10f, 5f, 5f, Color.BLACK)
        }

        val iconPaint = Paint().apply {
            color = Color.WHITE
            textSize = 70f
            textAlign = Paint.Align.CENTER
            setShadowLayer(5f, 3f, 3f, Color.BLACK)
        }

        canvas.drawCircle(leftX, yPos, radius,
            if (leftPressed) pressedPaint else buttonPaint)
        canvas.drawText("◀", leftX, yPos + 25f, iconPaint)

        canvas.drawCircle(rightX, yPos, radius,
            if (rightPressed) pressedPaint else buttonPaint)
        canvas.drawText("▶", rightX, yPos + 25f, iconPaint)

        canvas.drawCircle(jumpX, yPos, radius,
            if (jumpPressed) pressedPaint else buttonPaint)
        canvas.drawText("⬆", jumpX, yPos + 25f, iconPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (gameState) {
            "MENU" -> {
                if (event.action == MotionEvent.ACTION_DOWN)
                    gameState = "PLAY"
            }

            "GAME_OVER" -> {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    score = 0
                    createSimpleLevel(context, height)
                    gameState = "PLAY"
                }
            }

            "VICTORY" -> {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    score = 0
                    createSimpleLevel(context, height)
                    gameState = "MENU"
                }
            }

            "PLAY" -> {
                val radius = 90f
                val yPos = height - 150f
                val leftX = 150f
                val rightX = 350f
                val jumpX = width - 180f

                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_POINTER_DOWN,
                    MotionEvent.ACTION_MOVE -> {
                        for (i in 0 until event.pointerCount) {
                            val x = event.getX(i)
                            val y = event.getY(i)

                            if (distance(x, y, leftX, yPos) < radius) {
                                leftPressed = true
                            }
                            if (distance(x, y, rightX, yPos) < radius) {
                                rightPressed = true
                            }
                            if (distance(x, y, jumpX, yPos) < radius) {
                                jumpPressed = true
                            }
                        }

                        player.movingLeft = leftPressed
                        player.movingRight = rightPressed

                        if (jumpPressed) player.jump()
                    }

                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_POINTER_UP -> {
                        if (event.pointerCount <= 1) {
                            leftPressed = false
                            rightPressed = false
                            jumpPressed = false
                            player.movingLeft = false
                            player.movingRight = false
                        } else {
                            leftPressed = false
                            rightPressed = false
                            jumpPressed = false
                            for (i in 0 until event.pointerCount) {
                                val x = event.getX(i)
                                val y = event.getY(i)

                                if (distance(x, y, leftX, yPos) < radius) {
                                    leftPressed = true
                                }
                                if (distance(x, y, rightX, yPos) < radius) {
                                    rightPressed = true
                                }
                                if (distance(x, y, jumpX, yPos) < radius) {
                                    jumpPressed = true
                                }
                            }
                            player.movingLeft = leftPressed
                            player.movingRight = rightPressed
                        }
                    }
                }
            }
        }
        return true
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        thread = Thread(this)
        thread!!.start()
    }
}