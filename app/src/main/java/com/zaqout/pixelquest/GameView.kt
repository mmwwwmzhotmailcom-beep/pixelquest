package com.example.mario

import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    // ===== الأصوات =====
    private var toneGen: ToneGenerator? = null
    init {
        try { toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100) } catch(e: Exception) {}
    }
    private fun playTone(freq: Int, dur: Int) {
        try { toneGen?.startTone(freq, dur) } catch(e: Exception) {}
    }
    private fun playCoin() { playTone(ToneGenerator.TONE_DTMF_1, 120) }
    private fun playJump() { playTone(ToneGenerator.TONE_DTMF_2, 100) }
    private fun playHit() { playTone(ToneGenerator.TONE_DTMF_0, 200) }
    private fun playPower() { playTone(ToneGenerator.TONE_DTMF_8, 250) }
    private fun playWin() { playTone(ToneGenerator.TONE_DTMF_9, 400) }
    private fun playGameOver() { playTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 400) }

    // ===== حالة اللعبة =====
    var score = 0
    var lives = 3
    var level = 1
    var gameOver = false
    var levelComplete = false
    var isBig = false

    private var playerX = 100f
    private var playerY = 500f
    private var velocityY = 0f
    private var onGround = false
    private var facingRight = true

    private val gravity = 1.2f
    private val jumpPower = -22f
    private val moveSpeed = 10f

    private var cameraX = 0f
    private var worldWidth = 4000f
    private var leftPressed = false
    private var rightPressed = false

    // ===== العناصر =====
    data class Plat(var x: Float, var y: Float, var w: Float, var h: Float)
    data class Coin(var x: Float, var y: Float, var taken: Boolean = false)
    data class Enemy(var x: Float, var y: Float, var dir: Int = 1, var alive: Boolean = true)
    data class Power(var x: Float, var y: Float, var taken: Boolean = false)

    private var platforms = mutableListOf<Plat>()
    private var coins = mutableListOf<Coin>()
    private var enemies = mutableListOf<Enemy>()
    private var powerups = mutableListOf<Power>()
    private var flagX = 3600f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 50f; typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }

    init { loadLevel(1) }

    fun loadLevel(lv: Int) {
        level = lv
        platforms.clear(); coins.clear(); enemies.clear(); powerups.clear()
        playerX = 100f; playerY = 500f; velocityY = 0f; cameraX = 0f
        gameOver = false; levelComplete = false; isBig = false
        if (lv == 1) {
            platforms.add(Plat(0f, 900f, 4000f, 200f))
            platforms.add(Plat(400f, 750f, 200f, 40f))
            platforms.add(Plat(800f, 650f, 200f, 40f))
            platforms.add(Plat(1300f, 750f, 250f, 40f))
            platforms.add(Plat(1800f, 650f, 200f, 40f))
            platforms.add(Plat(2300f, 750f, 250f, 40f))
            platforms.add(Plat(2800f, 650f, 200f, 40f))
            for (i in 0..15) coins.add(Coin(300f + i * 220f, 600f - (i % 3) * 80f))
            enemies.add(Enemy(1000f, 850f)); enemies.add(Enemy(1600f, 850f))
            enemies.add(Enemy(2100f, 850f)); enemies.add(Enemy(3000f, 850f))
            powerups.add(Power(1350f, 680f))
        } else {
            platforms.add(Plat(0f, 900f, 4500f, 200f))
            platforms.add(Plat(500f, 700f, 200f, 40f))
            platforms.add(Plat(1000f, 600f, 200f, 40f))
            platforms.add(Plat(1600f, 700f, 250f, 40f))
            platforms.add(Plat(2200f, 600f, 200f, 40f))
            platforms.add(Plat(2800f, 700f, 250f, 40f))
            for (i in 0..18) coins.add(Coin(400f + i * 200f, 550f - (i % 3) * 80f))
            enemies.add(Enemy(1200f, 850f)); enemies.add(Enemy(1900f, 850f))
            enemies.add(Enemy(2500f, 850f)); enemies.add(Enemy(3200f, 850f))
            powerups.add(Power(1650f, 630f))
            flagX = 4100f
        }
    }

    fun pressLeft(down: Boolean) { leftPressed = down }
    fun pressRight(down: Boolean) { rightPressed = down }
    fun jump() {
        if (onGround && !gameOver && !levelComplete) {
            velocityY = jumpPower; onGround = false; playJump()
        }
    }

    private fun update() {
        if (gameOver || levelComplete) return

        if (leftPressed) { playerX -= moveSpeed; facingRight = false }
        if (rightPressed) { playerX += moveSpeed; facingRight = true }
        if (playerX < 0f) playerX = 0f
        if (playerX > worldWidth) playerX = worldWidth

        velocityY += gravity
        playerY += velocityY
        onGround = false

        val pW = if (isBig) 70f else 55f
        val pH = if (isBig) 100f else 80f

        for (pl in platforms) {
            if (playerX + pW > pl.x && playerX < pl.x + pl.w &&
                playerY + pH > pl.y && playerY + pH < pl.y + 30f && velocityY >= 0) {
                playerY = pl.y - pH; velocityY = 0f; onGround = true
            }
        }
        if (playerY > 1200f) {
            lives--; playHit()
            if (lives <= 0) { gameOver = true; playGameOver() }
            else { playerX = 100f; playerY = 500f; velocityY = 0f }
        }

        // عملات
        for (c in coins) {
            if (!c.taken && abs(playerX + pW/2 - c.x) < 45f && abs(playerY + pH/2 - c.y) < 55f) {
                c.taken = true; score += 100; playCoin()
            }
        }
        // قوة
        for (p in powerups) {
            if (!p.taken && abs(playerX + pW/2 - p.x) < 45f && abs(playerY + pH/2 - p.y) < 55f) {
                p.taken = true; isBig = true; score += 50; playPower()
            }
        }
        // أعداء
        for (e in enemies) {
            if (!e.alive) continue
            e.x += 2f * e.dir
            if (e.x < 200f || e.x > worldWidth) e.dir *= -1
            if (abs(playerX + pW/2 - (e.x+30f)) < 55f && abs(playerY + pH/2 - (e.y+30f)) < 60f) {
                if (velocityY > 0 && playerY + pH - e.y < 40f) {
                    e.alive = false; score += 200; velocityY = -14f; playCoin()
                } else if (isBig) {
                    isBig = false; playerX -= 80f; playHit()
                } else {
                    lives--; playHit()
                    if (lives <= 0) { gameOver = true; playGameOver() }
                    else { playerX = 100f; playerY = 500f; velocityY = 0f }
                }
            }
        }
        // علم النهاية
        if (playerX > flagX) { levelComplete = true; score += 500; playWin() }

        cameraX = (playerX - width / 3f).coerceIn(0f, (worldWidth - width).coerceAtLeast(0f))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        update()

        // سماء
        val sky = LinearGradient(0f, 0f, 0f, height.toFloat(),
            Color.rgb(90, 170, 255), Color.rgb(180, 230, 255), Shader.TileMode.CLAMP)
        paint.shader = sky
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        // شمس
        paint.color = Color.YELLOW
        canvas.drawCircle(200f - cameraX * 0.1f, 130f, 60f, paint)
        // غيوم
        paint.color = Color.WHITE
        for (i in 0..5) {
            val cx = i * 700f - cameraX * 0.3f
            canvas.drawOval(cx, 100f, cx + 180f, 160f, paint)
            canvas.drawOval(cx + 50f, 80f, cx + 230f, 140f, paint)
        }
        // جبال
        paint.color = Color.rgb(120, 200, 120)
        for (i in 0..4) {
            val mx = i * 900f - cameraX * 0.5f
            canvas.drawCircle(mx, 900f, 300f, paint)
        }

        canvas.save(); canvas.translate(-cameraX, 0f)

        // منصات
        for (pl in platforms) {
            paint.color = Color.rgb(60, 180, 80)
            canvas.drawRect(pl.x, pl.y, pl.x + pl.w, pl.y + pl.h, paint)
            paint.color = Color.rgb(140, 90, 40)
            canvas.drawRect(pl.x, pl.y, pl.x + pl.w, pl.y + 15f, paint)
        }
        // علم
        paint.color = Color.WHITE
        canvas.drawRect(flagX, 500f, flagX + 10f, 900f, paint)
        paint.color = Color.RED
        canvas.drawRect(flagX + 10f, 500f, flagX + 130f, 560f, paint)

        // عملات
        for (c in coins) if (!c.taken) {
            paint.color = Color.rgb(255, 210, 0)
            canvas.drawCircle(c.x, c.y, 22f, paint)
            paint.color = Color.rgb(255, 170, 0)
            canvas.drawCircle(c.x, c.y, 14f, paint)
        }
        // قوة - فطر
        for (p in powerups) if (!p.taken) {
            paint.color = Color.RED
            canvas.drawArc(p.x - 28f, p.y - 28f, p.x + 28f, p.y + 28f, 180f, 180f, true, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(p.x - 12f, p.y - 10f, 5f, paint)
            canvas.drawCircle(p.x + 12f, p.y - 10f, 5f, paint)
            paint.color = Color.rgb(255, 220, 180)
            canvas.drawRect(p.x - 18f, p.y, p.x + 18f, p.y + 22f, paint)
        }
        // أعداء
        for (e in enemies) if (e.alive) {
            paint.color = Color.rgb(200, 40, 40)
            canvas.drawRect(e.x, e.y, e.x + 60f, e.y + 60f, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(e.x + 15f, e.y + 20f, 8f, paint)
            canvas.drawCircle(e.x + 45f, e.y + 20f, 8f, paint)
            paint.color = Color.BLACK
            canvas.drawCircle(e.x + 15f, e.y + 20f, 4f, paint)
            canvas.drawCircle(e.x + 45f, e.y + 20f, 4f, paint)
        }

        // اللاعب
        val pW = if (isBig) 70f else 55f
        val pH = if (isBig) 100f else 80f
        paint.color = Color.RED
        canvas.drawRect(playerX + 8f, playerY + 10f, playerX + pW - 8f, playerY + pH - 30f, paint)
        paint.color = Color.rgb(255, 200, 150)
        canvas.drawRect(playerX + 5f, playerY - 5f, playerX + pW - 5f, playerY + 15f, paint)
        paint.color = Color.RED
        canvas.drawRect(playerX, playerY - 15f, playerX + pW, playerY - 2f, paint)
        paint.color = Color.BLUE
        canvas.drawRect(playerX + 8f, playerY + pH - 30f, playerX + pW - 8f, playerY + pH, paint)

        canvas.restore()

        // نص فوق
        canvas.drawText("Score: $score   Lives: $lives   Level: $level", 20f, 60f, textPaint)
        if (gameOver) {
            paint.color = Color.argb(180, 0, 0, 0)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            canvas.drawText("GAME OVER", width/2f - 150f, height/2f, textPaint)
        }
        if (levelComplete) {
            canvas.drawText("YOU WIN! 🎉", width/2f - 150f, height/2f, textPaint)
        }
        postInvalidateDelayed(16)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (event.x < width / 2f) {
                if (event.y > height - 300f) jump()
            } else jump()
        }
        return true
    }
}
