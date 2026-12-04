package com.zaqout.pixelquest

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint()
    private val handler = Handler(Looper.getMainLooper())
    private var running = true
    private var paused = false

    private var playerX = 200f
    private var playerY = 600f
    private var playerVy = 0f
    private var onGround = true
    private var score = 0
    private var coins = mutableListOf<RectF>()
    private var enemyX = 900f
    private var enemyDir = 1f
    private var gameOver = false
    private var gameWon = false

    private val groundY = 800f

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (running && !paused && !gameOver && !gameWon) {
                update()
                invalidate()
            }
            if (running) handler.postDelayed(this, 16)
        }
    }

    init {
        resetCoins()
        handler.post(updateRunnable)
    }

    private fun resetCoins() {
        coins.clear()
        for (i in 0 until 6) {
            coins.add(RectF(400f + i * 220f, 650f, 440f + i * 220f, 690f))
        }
    }

    private fun update() {
        // جاذبية
        playerVy += 1.2f
        playerY += playerVy
        if (playerY >= groundY - 80) {
            playerY = groundY - 80
            playerVy = 0f
            onGround = true
        }
        // عدو يتحرك
        enemyX += 4f * enemyDir
        if (enemyX > 1000f) enemyDir = -1f
        if (enemyX < 300f) enemyDir = 1f

        // جمع عملات
        val playerRect = RectF(playerX, playerY, playerX + 70, playerY + 80)
        val iterator = coins.iterator()
        while (iterator.hasNext()) {
            val c = iterator.next()
            if (RectF.intersects(playerRect, c)) {
                iterator.remove()
                score += 10
            }
        }
        if (coins.isEmpty()) {
            gameWon = true
        }
        // اصطدام بالعدو
        val enemyRect = RectF(enemyX, groundY - 70, enemyX + 70, groundY)
        if (RectF.intersects(playerRect, enemyRect)) {
            gameOver = true
        }
    }

    fun pauseGame() {
        paused = true
    }

    fun resumeGame() {
        paused = false
    }

    fun restartGame() {
        playerX = 200f
        playerY = 600f
        playerVy = 0f
        score = 0
        gameOver = false
        gameWon = false
        paused = false
        resetCoins()
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver || gameWon) {
                restartGame()
                return true
            }
            if (onGround) {
                playerVy = -22f
                onGround = false
            }
            // تحريك يمين ويسار حسب مكان اللمس
            if (event.x > width / 2) {
                playerX = min(playerX + 40f, width - 80f)
            } else {
                playerX = max(playerX - 40f, 0f)
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(135, 206, 235))

        // أرض
        paint.color = Color.rgb(34, 139, 34)
        canvas.drawRect(0f, groundY, width.toFloat(), height.toFloat(), paint)

        // عملات
        paint.color = Color.YELLOW
        for (c in coins) {
            canvas.drawOval(c, paint)
        }

        // عدو
        paint.color = Color.RED
        canvas.drawRect(enemyX, groundY - 70, enemyX + 70, groundY, paint)

        // لاعب
        paint.color = Color.BLUE
        canvas.drawRect(playerX, playerY, playerX + 70, playerY + 80, paint)

        // نقاط
        paint.color = Color.WHITE
        paint.textSize = 50f
        canvas.drawText("النقاط: $score", 30f, 70f, paint)

        if (gameOver) {
            paint.color = Color.BLACK
            paint.textSize = 70f
            canvas.drawText("خسرت! اضغط لتعيد", 100f, 400f, paint)
        }
        if (gameWon) {
            paint.color = Color.BLACK
            paint.textSize = 70f
            canvas.drawText("فزت! بطل!", 200f, 400f, paint)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        running = false
        handler.removeCallbacks(updateRunnable)
    }
}
