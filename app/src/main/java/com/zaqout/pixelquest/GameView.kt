package com.zaqout.pixelquest

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint()
    private val handler = Handler(Looper.getMainLooper())
    private var running = true
    private var paused = false

    private var playerBmp: Bitmap? = null
    private var enemiesBmp: Bitmap? = null

    private var level = 1
    private var playerX = 150f
    private var playerY = 600f
    private var playerVy = 0f
    private var onGround = true
    private var facingRight = true
    private var isMoving = false
    private var frame = 0
    private var frameY = 2
    private var frameTick = 0
    private var score = 0
    private var lives = 3
    private var gameOver = false
    private var gameWon = false
    private var showLevelMsg = true
    private var levelMsgTick = 0

    private var coins = mutableListOf<RectF>()
    private var enemies = mutableListOf<Enemy>()
    private var spikes = mutableListOf<RectF>()
    private var platforms = mutableListOf<RectF>()
    private var star: RectF? = null
    private var bowserX = 900f
    private var bowserHp = 10

    private val groundY = 800f

    data class Enemy(var x: Float, var y: Float, var dir: Float, var type: Int, var alive: Boolean = true)

    private val runnable = object : Runnable {
        override fun run() {
            if (running && !paused && !gameOver && !gameWon) { update(); invalidate() }
            if (running) handler.postDelayed(this, 16)
        }
    }

    init {
        try { playerBmp = BitmapFactory.decodeResource(resources, R.drawable.player) } catch(e: Exception) {}
        try { enemiesBmp = BitmapFactory.decodeResource(resources, R.drawable.enemies) } catch(e: Exception) {}
        loadLevel(1)
        handler.post(runnable)
    }

    fun loadLevel(l: Int) {
        level = l
        playerX = 150f; playerY = 600f; playerVy = 0f
        coins.clear(); enemies.clear(); spikes.clear(); platforms.clear()
        showLevelMsg = true; levelMsgTick = 0
        bowserX = 900f; bowserHp = 10

        // منصات
        platforms.add(RectF(0f, groundY, 1100f, 900f))
        platforms.add(RectF(200f, 650f, 400f, 680f))
        platforms.add(RectF(600f, 550f, 800f, 580f))

        when (l) {
            1 -> {
                for (i in 0 until 5) coins.add(RectF(350f + i*180f, 620f, 390f + i*180f, 660f))
                enemies.add(Enemy(500f, groundY-90, 2f, 0))
                enemies.add(Enemy(800f, groundY-90, -2f, 0))
                star = RectF(850f, 480f, 910f, 540f)
            }
            2 -> {
                for (i in 0 until 6) coins.add(RectF(300f + i*160f, 500f, 340f + i*160f, 540f))
                enemies.add(Enemy(400f, groundY-90, 3f, 1))
                enemies.add(Enemy(700f, groundY-90, 3f, 2))
                enemies.add(Enemy(900f, groundY-90, 2f, 0))
                spikes.add(RectF(550f, groundY-30, 700f, groundY))
                star = RectF(750f, 450f, 810f, 510f)
            }
            3 -> {
                for (i in 0 until 4) coins.add(RectF(300f + i*200f, 600f, 340f + i*200f, 640f))
                enemies.add(Enemy(400f, groundY-90, 4f, 1))
                enemies.add(Enemy(650f, groundY-90, 4f, 3))
                spikes.add(RectF(300f, groundY-30, 450f, groundY))
                spikes.add(RectF(650f, groundY-30, 800f, groundY))
                star = null // المرحلة 3 فيها باوزر
            }
        }
    }

    private fun update() {
        levelMsgTick++
        if (levelMsgTick > 120) showLevelMsg = false

        playerVy += 1.2f
        playerY += playerVy
        // أرض ومنصات
        if (playerY >= groundY - 150) { playerY = groundY - 150; playerVy = 0f; onGround = true }
        for (p in platforms) {
            val pr = RectF(playerX, playerY, playerX+110, playerY+150)
            if (RectF.intersects(pr, p) && playerVy >= 0 && playerY < p.top) {
                playerY = p.top - 150; playerVy = 0f; onGround = true
            }
        }

        frameTick++
        if (!onGround) { frameY = if (playerVy < 0) 3 else 4; frame = 0 }
        else if (isMoving) { frameY = if (facingRight) 0 else 1; if (frameTick % 6 == 0) frame = (frame+1)%8 }
        else { frameY = 2; if (frameTick % 12 == 0) frame = (frame+1)%6 }
        isMoving = false

        val playerRect = RectF(playerX, playerY, playerX+110, playerY+150)

        // أعداء
        for (e in enemies) {
            if (!e.alive) continue
            e.x += e.dir
            if (e.x > 1000f) e.dir = -kotlin.math.abs(e.dir)
            if (e.x < 100f) e.dir = kotlin.math.abs(e.dir)
            val er = RectF(e.x, groundY-90, e.x+90, groundY)
            if (RectF.intersects(playerRect, er)) {
                // قفز فوق العدو يقتله
                if (playerVy > 0 && playerY < e.y - 20) { e.alive = false; score += 50; playerVy = -15f }
                else { hitPlayer() }
            }
        }
        // باوزر في المرحلة 3
        if (level == 3) {
            bowserX += 2f * if (bowserX < playerX) 1 else -1
            val br = RectF(bowserX, groundY-180, bowserX+180, groundY)
            if (RectF.intersects(playerRect, br)) {
                if (playerVy > 0 && playerY < groundY-180) { bowserHp--; playerVy = -15f; score += 100; if (bowserHp <= 0) gameWon = true }
                else hitPlayer()
            }
        }
        // أشواك
        for (s in spikes) if (RectF.intersects(playerRect, s)) hitPlayer()
        // عملات
        val it = coins.iterator()
        while (it.hasNext()) { val c = it.next(); if (RectF.intersects(playerRect, c)) { it.remove(); score += 10 } }
        // نجمة
        star?.let { if (RectF.intersects(playerRect, it)) { star = null; score += 100; nextLevel() } }
        // سقوط
        if (playerY > 1200) hitPlayer()
        // خلصت عملات المرحلة 1 و 2 ؟ روح للبعدها
        if (level < 3 && coins.isEmpty() && enemies.all { !it.alive }) nextLevel()
    }

    private fun hitPlayer() {
        lives--
        playerX = 150f; playerY = 500f; playerVy = 0f
        if (lives <= 0) gameOver = true
    }

    private fun nextLevel() {
        if (level < 3) loadLevel(level + 1) else gameWon = true
    }

    fun pauseGame() { paused = true }
    fun resumeGame() { paused = false }
    fun restartGame() { lives = 3; score = 0; gameOver = false; gameWon = false; loadLevel(1); invalidate() }
    fun moveLeft() { playerX = (playerX-20f).coerceAtLeast(0f); facingRight=false; isMoving=true }
    fun moveRight() { playerX = (playerX+20f).coerceAtMost(980f); facingRight=true; isMoving=true }
    fun jump() { if (onGround) { playerVy = -23f; onGround=false } }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver || gameWon) { restartGame(); return true }
            if (event.y < height-300 && event.x > width/2) jump()
            else if (event.x > width/2) moveRight() else moveLeft()
        }
        return true
    }

    private fun drawEnemy(canvas: Canvas, e: Enemy) {
        val bmp = enemiesBmp
        if (bmp == null) { paint.color = Color.RED; canvas.drawRect(e.x, groundY-90, e.x+90, groundY, paint); return }
        // تقسيم تقريبي لصورة الأعداء: 9 أعمدة × 6 صفوف
        val cols = 9f; val rows = 6f
        val fw = bmp.width / cols; val fh = bmp.height / rows
        // type 0=جومبا (0,0) 1=كوبا (3,0) 2=شبح (5,1) 3=نبات (7,1)
        val (cx, cy) = when(e.type) { 0 -> 0f to 0f; 1 -> 3f to 0f; 2 -> 5f to 1f; else -> 7f to 1f }
        val src = Rect((cx*fw).toInt(), (cy*fh).toInt(), ((cx+1)*fw).toInt(), ((cy+1)*fh).toInt())
        val dst = RectF(e.x, groundY-100, e.x+100, groundY)
        canvas.drawBitmap(bmp, src, dst, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // سماء حسب المرحلة
        canvas.drawColor(when(level){1->Color.rgb(135,206,235); 2->Color.rgb(255,165,0); else->Color.rgb(50,50,50)})
        // منصات
        paint.color = Color.rgb(34,139,34)
        for (p in platforms) canvas.drawRect(p, paint)
        // أشواك
        paint.color = Color.GRAY
        for (s in spikes) canvas.drawRect(s, paint)
        // عملات - من صورة الأعداء (عملة في الصف 5)
        val bmp = enemiesBmp
        for (c in coins) {
            if (bmp != null) {
                val fw = bmp.width/9f; val fh = bmp.height/6f
                val src = Rect(0, (4*fh).toInt(), fw.toInt(), (5*fh).toInt())
                canvas.drawBitmap(bmp, src, c, paint)
            } else { paint.color = Color.YELLOW; canvas.drawOval(c, paint) }
        }
        // نجمة
        star?.let {
            if (bmp != null) {
                val fw = bmp.width/9f; val fh = bmp.height/6f
                val src = Rect((2*fw).toInt(), (4*fh).toInt(), (3*fw).toInt(), (5*fh).toInt())
                canvas.drawBitmap(bmp, src, it, paint)
            } else { paint.color = Color.YELLOW; canvas.drawOval(it, paint) }
        }
        for (e in enemies) if (e.alive) drawEnemy(canvas, e)
        // باوزر
        if (level == 3 && !gameWon) {
            if (bmp != null) {
                val fw = bmp.width/9f; val fh = bmp.height/6f
                val src = Rect(0, (3*fh).toInt(), fw.toInt(), (4*fh).toInt())
                canvas.drawBitmap(bmp, src, RectF(bowserX, groundY-180, bowserX+180, groundY), paint)
            } else { paint.color = Color.rgb(255,100,0); canvas.drawRect(bowserX, groundY-180, bowserX+180, groundY, paint) }
        }
        // اللاعب من صورتك
        val pb = playerBmp
        if (pb != null) {
            val fw = pb.width/8; val fh = pb.height/5
            val src = Rect(frame*fw, frameY*fh, (frame+1)*fw, (frameY+1)*fh)
            val dst = RectF(playerX, playerY, playerX+130, playerY+150)
            canvas.drawBitmap(pb, src, dst, paint)
        } else { paint.color = Color.BLUE; canvas.drawRect(playerX, playerY, playerX+110, playerY+150, paint) }

        // HUD
        paint.color = Color.WHITE; paint.textSize = 46f
        canvas.drawText("المرحلة: $level  النقاط: $score  ❤️: $lives", 20f, 60f, paint)
        if (level==3) { paint.color = Color.YELLOW; canvas.drawText("باوزر ❤️: $bowserHp", 20f, 110f, paint) }
        if (showLevelMsg) { paint.color = Color.WHITE; paint.textSize = 70f; canvas.drawText("المرحلة $level", 350f, 350f, paint) }
        if (gameOver) { paint.color = Color.BLACK; paint.textSize = 70f; canvas.drawText("خسرت! اضغط لتعيد", 150f, 400f, paint) }
        if (gameWon) { paint.color = Color.BLACK; paint.textSize = 70f; canvas.drawText("فزت! ختمت اللعبة! 🏆", 100f, 400f, paint) }
    }

    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); running=false; handler.removeCallbacks(runnable) }
}
