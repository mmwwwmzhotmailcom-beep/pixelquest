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
import kotlin.math.abs
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    // ============ رسم وأدوات ============
    private val paint = Paint()
    private val handler = Handler(Looper.getMainLooper())
    private var running = true
    private var paused = false

    private var playerBmp: Bitmap? = null
    private var enemiesBmp: Bitmap? = null

    // ============ حالة اللعبة ============
    private var level = 1
    private val maxLevel = 20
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
    private var lives = 5
    fun pauseGame() { paused = true }

fun resumeGame() { paused = false }

fun moveLeft() {
    facingRight = false
    isMoving = true
    playerX -= 15f
}

fun moveRight() {
    facingRight = true
    isMoving = true
    playerX += 15f
}

fun jump() {
    if (onGround) {
        playerVy = -25f
        onGround = false
    }
}
    private var coinsCollected = 0
    private var enemiesKilled = 0
    private var gameOver = false
    private var gameWon = false
    private var showLevelMsg = true
    private var levelMsgTick = 0
    private var invincibleTick = 0
    private var jumpPower = -23f
    private var speedMultiplier = 1f

    private var coins = mutableListOf<RectF>()
    private var hearts = mutableListOf<RectF>()
private var crowns = mutableListOf<RectF>()
private var heartsCollected = 0
private var crownsCollected = 0
private var showMsg = ""
private var showMsgTick = 0
    private var enemies = mutableListOf<Enemy>()
    private var spikes = mutableListOf<RectF>()
    private var platforms = mutableListOf<Platform>()
    private var movingPlatforms = mutableListOf<MovingPlatform>()
    private var star: RectF? = null
    private var bowserX = 900f
    private var bowserY = 620f
    private var bowserHp = 15
    private var bowserMaxHp = 15
    private var bowserDir = 1f
    private var fireballs = mutableListOf<Fireball>()
    private var fireTick = 0
    private var cameraX = 0f

    private val groundY = 800f
    private val worldWidth = 2400f

    // ============ كلاسات ============
    data class Enemy(var x: Float, var y: Float, var dir: Float, var type: Int, var speed: Float, var alive: Boolean = true, var baseY: Float = 0f, var flyTick: Int = 0)
    data class Platform(var rect: RectF, var isGround: Boolean = false)
    data class MovingPlatform(var x: Float, var y: Float, var w: Float, var h: Float, var minX: Float, var maxX: Float, var dir: Float, var speed: Float)
    data class Fireball(var x: Float, var y: Float, var vx: Float, var vy: Float)

    // تعريف كل مرحلة
    data class LevelConfig(
        val coinCount: Int,
        val enemyTypes: List<Int>,
        val enemyCount: Int,
        val enemySpeed: Float,
        val spikeCount: Int,
        val movingPlatformCount: Int,
        val skyColor: Int,
        val groundColor: Int,
        val isBoss: Boolean = false,
        val title: String
    )

    private fun getLevelConfig(l: Int): LevelConfig {
        return when (l) {
            1 -> LevelConfig(6, listOf(0), 1, 1.5f, 0, 0, Color.rgb(135,206,235), Color.rgb(34,139,34), false, "المرحلة 1 - البداية")
            2 -> LevelConfig(6, listOf(0), 2, 1.8f, 0, 0, Color.rgb(135,206,235), Color.rgb(34,139,34), false, "المرحلة 2 - تعلم القفز")
            3 -> LevelConfig(7, listOf(0,0), 3, 2f, 1, 0, Color.rgb(135,206,250), Color.rgb(46,160,67), false, "المرحلة 3 - أشواك أول مرة")
            4 -> LevelConfig(7, listOf(0,1), 3, 2.2f, 1, 1, Color.rgb(140,210,240), Color.rgb(60,140,50), false, "المرحلة 4 - منصات متحركة")
            5 -> LevelConfig(8, listOf(0,1), 4, 2.5f, 2, 1, Color.rgb(150,220,255), Color.rgb(70,150,60), false, "المرحلة 5 - أسرع!")
            6 -> LevelConfig(8, listOf(0,1,2), 4, 2.8f, 2, 1, Color.rgb(255,200,100), Color.rgb(180,120,40), false, "المرحلة 6 - الصحراء")
            7 -> LevelConfig(9, listOf(1,2), 5, 3f, 3, 2, Color.rgb(255,180,80), Color.rgb(160,100,30), false, "المرحلة 7 - الأشباح")
            8 -> LevelConfig(9, listOf(0,1,2,3), 5, 3.2f, 3, 2, Color.rgb(255,160,60), Color.rgb(140,90,20), false, "المرحلة 8 - النباتات")
            9 -> LevelConfig(10, listOf(1,2,3), 6, 3.5f, 4, 2, Color.rgb(100,150,255), Color.rgb(40,80,160), false, "المرحلة 9 - الليل")
            10 -> LevelConfig(10, listOf(0,1,2,3), 6, 3.8f, 4, 3, Color.rgb(80,120,220), Color.rgb(30,60,140), false, "المرحلة 10 - نصف الطريق!")
            11 -> LevelConfig(11, listOf(1,2,3), 7, 4f, 5, 3, Color.rgb(200,100,100), Color.rgb(120,40,40), false, "المرحلة 11 - النار")
            12 -> LevelConfig(11, listOf(0,1,2,3), 7, 4.2f, 5, 3, Color.rgb(180,80,80), Color.rgb(100,30,30), false, "المرحلة 12 - الجحيم")
            13 -> LevelConfig(12, listOf(2,3), 8, 4.5f, 6, 4, Color.rgb(120,80,180), Color.rgb(60,30,100), false, "المرحلة 13 - البنفسجي")
            14 -> LevelConfig(12, listOf(0,1,2,3), 8, 4.8f, 6, 4, Color.rgb(100,60,160), Color.rgb(50,20,90), false, "المرحلة 14 - الظلام")
            15 -> LevelConfig(13, listOf(1,2,3), 9, 5f, 7, 4, Color.rgb(50,50,80), Color.rgb(30,30,60), false, "المرحلة 15 - قبل الزعيم")
            16 -> LevelConfig(13, listOf(0,1,2,3), 9, 5.2f, 7, 5, Color.rgb(40,40,70), Color.rgb(20,20,50), false, "المرحلة 16 - النخبة")
            17 -> LevelConfig(14, listOf(1,2,3), 10, 5.5f, 8, 5, Color.rgb(30,30,60), Color.rgb(15,15,40), false, "المرحلة 17 - مستحيل؟")
            18 -> LevelConfig(14, listOf(0,1,2,3), 10, 5.8f, 8, 5, Color.rgb(20,20,50), Color.rgb(10,10,30), false, "المرحلة 18 - الجحيم 2")
            19 -> LevelConfig(15, listOf(0,1,2,3), 11, 6f, 9, 6, Color.rgb(10,10,30), Color.rgb(5,5,20), false, "المرحلة 19 - الأخيرة قبل باوزر")
            else -> LevelConfig(10, listOf(0,1,2,3), 5, 4f, 4, 2, Color.rgb(0,0,0), Color.rgb(80,0,0), true, "المرحلة 20 - باوزر الزعيم!")
        }
    }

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

    // ============ تحميل المرحلة ============
    fun loadLevel(l: Int) {
        level = l
        val cfg = getLevelConfig(l)
        playerX = 150f; playerY = 600f; playerVy = 0f
        coins.clear(); enemies.clear(); spikes.clear(); platforms.clear(); movingPlatforms.clear(); fireballs.clear()
        hearts.clear(); crowns.clear()
hearts.add(RectF(1200f, 450f, 1250f, 500f))
crowns.add(RectF(1800f, 320f, 1860f, 380f))
        showLevelMsg = true; levelMsgTick = 0
        bowserX = 1900f; bowserHp = 15 + (l - 20) * 0; bowserMaxHp = bowserHp
        cameraX = 0f
        speedMultiplier = 1f + (l - 1) * 0.03f
        jumpPower = -23f

        // أرض
        platforms.add(Platform(RectF(0f, groundY, worldWidth, 950f), true))
        // منصات ثابتة عشوائية حسب المرحلة
        val rnd = Random(l * 100L)
        for (i in 0 until 4 + l / 3) {
            val px = 250f + i * 420f + rnd.nextInt(100)
            val py = 650f - (i % 3) * 110f
            platforms.add(Platform(RectF(px, py, px + 220f, py + 28f)))
        }
        // منصات متحركة
        for (i in 0 until cfg.movingPlatformCount) {
            val mx = 500f + i * 380f
            movingPlatforms.add(MovingPlatform(mx, 550f - (i % 2) * 120f, 180f, 26f, mx - 120f, mx + 180f, 1f, 1.5f + l * 0.1f))
        }
        // عملات
        for (i in 0 until cfg.coinCount) {
            val cx = 350f + i * ((worldWidth - 600) / cfg.coinCount)
            val cy = if (i % 2 == 0) 620f else 480f
            coins.add(RectF(cx, cy, cx + 42f, cy + 42f))
        }
        // أعداء
        for (i in 0 until cfg.enemyCount) {
            val type = cfg.enemyTypes[i % cfg.enemyTypes.size]
            val ex = 450f + i * 180f + rnd.nextInt(80)
            enemies.add(Enemy(ex, groundY - 90, if (i % 2 == 0) cfg.enemySpeed else -cfg.enemySpeed, type, cfg.enemySpeed, true, groundY - 90, 0))
        }
        // أشواك
        for (i in 0 until cfg.spikeCount) {
            val sx = 600f + i * 260f + rnd.nextInt(60)
            spikes.add(RectF(sx, groundY - 32f, sx + 140f, groundY))
        }
        // نجمة نهاية المرحلة
        if (!cfg.isBoss) {
            star = RectF(worldWidth - 250f, 450f, worldWidth - 190f, 510f)
        } else {
            star = null
        }
    }

    // ============ تحديث ============
    private fun update() {
        levelMsgTick++
        if (levelMsgTick > 140) showLevelMsg = false
        if (invincibleTick > 0) invincibleTick--

        // جاذبية
        playerVy += 1.2f
        playerY += playerVy

        // أرض
        var landed = false
        if (playerY >= groundY - 150) { playerY = groundY - 150; playerVy = 0f; onGround = true; landed = true }
        // منصات ثابتة
        for (p in platforms) {
            val pr = RectF(playerX, playerY, playerX + 110, playerY + 150)
            if (RectF.intersects(pr, p.rect) && playerVy >= 0 && playerY + 150 <= p.rect.top + 30) {
                playerY = p.rect.top - 150; playerVy = 0f; onGround = true; landed = true
            }
        }
        // منصات متحركة
        for (mp in movingPlatforms) {
            mp.x += mp.dir * mp.speed
            if (mp.x > mp.maxX) mp.dir = -1f
            if (mp.x < mp.minX) mp.dir = 1f
            val mRect = RectF(mp.x, mp.y, mp.x + mp.w, mp.y + mp.h)
            val pr = RectF(playerX, playerY, playerX + 110, playerY + 150)
            if (RectF.intersects(pr, mRect) && playerVy >= 0 && playerY + 150 <= mRect.top + 30) {
                playerY = mRect.top - 150; playerVy = 0f; onGround = true; landed = true
                playerX += mp.dir * mp.speed
            }
        }
        if (!landed && playerY < groundY - 150) onGround = false

        // حركة اللاعب - أنيميشن
        frameTick++
        if (!onGround) { frameY = if (playerVy < 0) 3 else 4; frame = 0 }
        else if (isMoving) { frameY = if (facingRight) 0 else 1; if (frameTick % 5 == 0) frame = (frame + 1) % 8 }
        else { frameY = 2; if (frameTick % 12 == 0) frame = (frame + 1) % 6 }
        isMoving = false

        // كاميرا تتبع اللاعب
        val targetCam = (playerX - 400f).coerceIn(0f, worldWidth - 1100f)
        cameraX += (targetCam - cameraX) * 0.1f

        val playerRect = RectF(playerX, playerY, playerX + 110, playerY + 150)

        // أعداء
        for (e in enemies) {
            if (!e.alive) continue
            e.x += e.dir * speedMultiplier
            if (e.type == 2) { // شبح يطير
                e.flyTick++
                e.y = e.baseY + kotlin.math.sin(e.flyTick * 0.05f) * 60f
            }
            if (e.x > worldWidth - 100) e.dir = -abs(e.dir)
            if (e.x < 100) e.dir = abs(e.dir)
            val er = RectF(e.x, e.y, e.x + 90, e.y + 90)
            if (RectF.intersects(playerRect, er)) {
                if (playerVy > 0 && playerY + 100 < e.y + 30) {
                    e.alive = false; enemiesKilled++; score += 50 + level * 5; playerVy = -16f
                } else if (invincibleTick == 0) {
                    hitPlayer()
                }
            }
        }

        // باوزر - المرحلة 20
        if (level == 20) {
            fireTick++
            // باوزر يطارد اللاعب
            val dirToPlayer = if (bowserX < playerX) 1f else -1f
            bowserX += dirToPlayer * (2.5f + (15 - bowserHp) * 0.15f)
            bowserY += kotlin.math.sin(fireTick * 0.03f) * 1f
            // كرات نار كل 60 فريم
            if (fireTick % 60 == 0) {
                fireballs.add(Fireball(bowserX, bowserY + 60, dirToPlayer * 8f, 0f))
            }
            val br = RectF(bowserX, bowserY, bowserX + 200, bowserY + 200)
            if (RectF.intersects(playerRect, br)) {
                if (playerVy > 0 && playerY + 100 < bowserY + 40) {
                    bowserHp--; playerVy = -18f; score += 200
                    if (bowserHp <= 0) gameWon = true
                } else if (invincibleTick == 0) hitPlayer()
            }
            // تحديث كرات النار
            val fit = fireballs.iterator()
            while (fit.hasNext()) {
                val f = fit.next()
                f.x += f.vx; f.y += f.vy
                val fr = RectF(f.x, f.y, f.x + 30, f.y + 30)
                if (RectF.intersects(playerRect, fr) && invincibleTick == 0) { hitPlayer(); fit.remove() }
                else if (f.x < 0 || f.x > worldWidth) fit.remove()
            }
        }

        // أشواك
        for (s in spikes) if (RectF.intersects(playerRect, s) && invincibleTick == 0) hitPlayer()

        // عملات
        val it = coins.iterator()
        while (it.hasNext()) {
            val c = it.next()
            if (RectF.intersects(playerRect, c)) { it.remove(); score += 10 + level; coinsCollected++ }
        }
        val hit = hearts.iterator()
while (hit.hasNext()) {
val h = hit.next()
if (hit.rect.intersects(p.rect)) { hit.remove(); if (lives < 5) lives++; heartsCollected++; }
val cit = crowns.iterator()
while (cit.hasNext()) {
val cr = cit.next()
if (RectF.intersects(playerRect, cr)) { cit.remove(); score += 500 * level; invincibleTick = 300; crownsCollected++; }

        // نجمة - نهاية المرحلة
        star?.let {
            if (RectF.intersects(playerRect, it)) {
                star = null; score += 100 + level * 20
                nextLevel()
            }
        }

        // سقطت؟
        if (playerY > 1100) hitPlayer()
        // خرجت من العالم؟
        if (playerX < 0) playerX = 0f
        if (playerX > worldWidth - 110) playerX = worldWidth - 110
    }

    private fun hitPlayer() {
        if (invincibleTick > 0) return
        lives--
        invincibleTick = 90
        playerX = 150f; playerY = 500f; playerVy = 0f
        cameraX = 0f
        if (lives <= 0) gameOver = true
    }

    private fun nextLevel() {
        if (level < maxLevel) loadLevel(level + 1) else gameWon = true
    }

    // ============ تحكم ============
    fun pauseGame() { paused = true }
    fun resumeGame() { paused = false }
public  fun restartGame() { lives = 3; score = 0; coinsCollected = 0; heartsCollected = 0; crownsCollected = 0; enemiesKilled = 0; gameOver = false; gameWon = false; paused = false; isMoving = false; playerX = 100f; playerY = 500f; playerVy = 0f; onGround = false; level = 1; coins.clear(); hearts.clear(); crowns.clear(); showLevelMsg = true; levelMsgTick = 0; loadLevel(1) }    fun moveLeft() { playerX = (playerX - 20f * speedMultiplier).coerceAtLeast(0f); facingRight = false; isMoving = true }
    fun moveRight() { playerX = (playerX + 20f * speedMultiplier).coerceAtMost(worldWidth - 110); facingRight = true; isMoving = true }
    fun jump() { if (onGround) { playerVy = jumpPower; onGround = false } }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver || gameWon) { restartGame(); return true }
            if (event.y < height - 300 && event.x > width / 2) jump()
            else if (event.x > width / 2) moveRight() else moveLeft()
        }
        return true
    }

    // ============ رسم ============
    private fun drawEnemy(canvas: Canvas, e: Enemy) {
        val bmp = enemiesBmp
        if (bmp == null) { paint.color = Color.RED; canvas.drawRect(e.x - cameraX, e.y, e.x - cameraX + 90, e.y + 90, paint); return }
        val cols = 9f; val rows = 6f
        val fw = bmp.width / cols; val fh = bmp.height / rows
        val (cx, cy) = when(e.type) { 0 -> 0f to 0f; 1 -> 3f to 0f; 2 -> 5f to 1f; else -> 7f to 1f }
        val src = Rect((cx*fw).toInt(), (cy*fh).toInt(), ((cx+1)*fw).toInt(), ((cy+1)*fh).toInt())
        val dst = RectF(e.x - cameraX, e.y, e.x - cameraX + 100, e.y + 100)
        canvas.drawBitmap(bmp, src, dst, paint)
    }

    private fun drawBitmapFromEnemies(canvas: Canvas, col: Int, row: Int, dst: RectF) {
        val bmp = enemiesBmp ?: return
        val fw = bmp.width / 9f; val fh = bmp.height / 6f
        val src = Rect((col*fw).toInt(), (row*fh).toInt(), ((col+1)*fw).toInt(), ((row+1)*fh).toInt())
        canvas.drawBitmap(bmp, src, dst, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cfg = getLevelConfig(level)
        canvas.drawColor(cfg.skyColor)

        // أرض ومنصات
        paint.color = cfg.groundColor
        for (p in platforms) {
            val r = RectF(p.rect.left - cameraX, p.rect.top, p.rect.right - cameraX, p.rect.bottom)
            canvas.drawRect(r, paint)
        }
        // منصات متحركة
        paint.color = Color.rgb(139,69,19)
        for (mp in movingPlatforms) {
            canvas.drawRect(mp.x - cameraX, mp.y, mp.x - cameraX + mp.w, mp.y + mp.h, paint)
        }
        // أشواك
        paint.color = Color.LTGRAY
        for (s in spikes) canvas.drawRect(s.left - cameraX, s.top, s.right - cameraX, s.bottom, paint)

        // عملات
        for (c in coins) {
            val dst = RectF(c.left - cameraX, c.top, c.right - cameraX, c.bottom)
            if (enemiesBmp != null) drawBitmapFromEnemies(canvas, 0, 4, dst)
            else { paint.color = Color.YELLOW; canvas.drawOval(dst, paint) }
        }
        // نجمة
        star?.let {
            val dst = RectF(it.left - cameraX, it.top, it.right - cameraX, it.bottom)
            if (enemiesBmp != null) drawBitmapFromEnemies(canvas, 2, 4, dst)
            else { paint.color = Color.YELLOW; canvas.drawOval(dst, paint) }
        }
        // قلوب
for (h in hearts) {
    val dst = RectF(h.left - cameraX, h.top, h.right - cameraX, h.bottom)
    paint.color = Color.RED
    paint.textSize = 50f
    canvas.drawText("♥", dst.left, dst.bottom, paint)
}
// تيجان
for (cr in crowns) {
    val dst = RectF(cr.left - cameraX, cr.top, cr.right - cameraX, cr.bottom)
    paint.color = Color.YELLOW
    paint.textSize = 50f
    canvas.drawText("👑", dst.left, dst.bottom, paint)
}

        // أعداء
        for (e in enemies) if (e.alive) drawEnemy(canvas, e)

        // باوزر
        if (level == 20 && !gameWon) {
            val dst = RectF(bowserX - cameraX, bowserY, bowserX - cameraX + 200, bowserY + 200)
            if (enemiesBmp != null) drawBitmapFromEnemies(canvas, 0, 3, dst)
            else { paint.color = Color.rgb(255,100,0); canvas.drawRect(dst, paint) }
            // شريط حياة باوزر
            paint.color = Color.RED
            canvas.drawRect(20f, 120f, 420f, 145f, paint)
            paint.color = Color.GREEN
            canvas.drawRect(20f, 120f, 20f + 400f * bowserHp / bowserMaxHp.toFloat(), 145f, paint)
        }

        // كرات نار
        paint.color = Color.rgb(255,69,0)
        for (f in fireballs) canvas.drawOval(f.x - cameraX, f.y, f.x - cameraX + 30, f.y + 30, paint)

        // اللاعب - صورتك
        val pb = playerBmp
        if (pb != null && (invincibleTick % 10 < 7 || invincibleTick == 0)) {
            val fw = pb.width / 8; val fh = pb.height / 5
            val safeFrame = frame % 8
            val src = Rect(safeFrame * fw, frameY * fh, (safeFrame + 1) * fw, (frameY + 1) * fh)
            val dst = RectF(playerX - cameraX, playerY, playerX - cameraX + 130, playerY + 150)
            canvas.drawBitmap(pb, src, dst, paint)
        } else if (pb == null) {
            paint.color = Color.BLUE
            canvas.drawRect(playerX - cameraX, playerY, playerX - cameraX + 110, playerY + 150, paint)
        }

        // HUD - فوق كل شي
        paint.color = Color.WHITE; paint.textSize = 44f
        canvas.drawText("مرحلة $level / $maxLevel", 20f, 55f, paint)
        canvas.drawText("نقاط: $score", 20f, 105f, paint)
        paint.color = Color.RED; paint.textSize = 44f
        var heartX = 620f
        for (i in 0 until lives) { canvas.drawText("❤️", heartX, 55f, paint); heartX += 55f }
        paint.color = Color.YELLOW; paint.textSize = 38f
        canvas.drawText("🪙 $coinsCollected  💀 $enemiesKilled", 20f, 155f, paint)
        paint.color = Color.WHITE; paint.textSize = 30f
        canvas.drawText(cfg.title, 20f, 195f, paint)

        if (showLevelMsg) {
            paint.color = Color.WHITE; paint.textSize = 72f
            canvas.drawText(cfg.title, 120f, 380f, paint)
            paint.color = Color.YELLOW; paint.textSize = 44f
            canvas.drawText("اجمع العملات واوصل للنجمة!", 150f, 440f, paint)
        }
        if (gameOver) {
            paint.color = Color.BLACK; paint.textSize = 70f
            canvas.drawText("خسرت! اضغط لتعيد", 180f, 400f, paint)
            paint.color = Color.WHITE; paint.textSize = 44f
            canvas.drawText("وصلت للمرحلة $level - نقاطك $score", 180f, 460f, paint)
        }
        if (gameWon) {
            paint.color = Color.BLACK; paint.textSize = 70f
            canvas.drawText("فزت! ختمت الـ 20 مرحلة! 🏆", 80f, 400f, paint)
            paint.color = Color.WHITE; paint.textSize = 44f
            canvas.drawText("بطل! نقاطك $score - قتلت $enemiesKilled عدو", 120f, 460f, paint)
        }
    }

    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); running = false; handler.removeCallbacks(runnable) }
}
