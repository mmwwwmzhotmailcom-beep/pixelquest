package com.zaqout.pixelquest

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class GameView(context: Context) : View(context) {

    private enum class State { MENU, PLAYING, PAUSED, OVER, WON }

    private class Platform(val x: Float, val y: Float, val w: Float)
    private class Coin(val x: Float, val y: Float) { var taken = false }
    private class Hazard(val x: Float, val w: Float)
    private class OneUp(val x: Float, val y: Float) { var taken = false }
    private class Enemy(var x: Float, var speed: Float, val minX: Float, val maxX: Float, val kind: Int) {
        var alive = true
        val w: Float = if (kind == 1) 50f else 40f
        val h: Float = if (kind == 1) 36f else 40f
        val stompable: Boolean = kind != 2
    }

    companion object {
        const val VH = 540f
        const val WORLD_W = 2300f
        const val FLOOR = 465f
        const val HERO_SCALE = 0.62f
    }

    private val prefs = context.getSharedPreferences("pixelquest", Context.MODE_PRIVATE)
    private var best = prefs.getInt("best", 0)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val dst = RectF()

    private var state = State.MENU
    private var stateTime = 0f
    private var animClock = 0f
    private var last = 0L

    private var score = 0
    private var coins = 0
    private var lives = 3
    private var level = 1
    private var camera = 0f

    private var moveLeft = false
    private var moveRight = false
    private var jumpHeld = false

    private var px = 80f
    private var py = 300f
    private var vx = 0f
    private var vy = 0f
    private val pw = 42f
    private val ph = 54f
    private var grounded = false
    private var facingRight = true
    private var invincible = 0f
    private var airTime = 0f
    private var goalX = WORLD_W - 95f

    private val platforms = ArrayList<Platform>()
    private val coinList = ArrayList<Coin>()
    private val enemyList = ArrayList<Enemy>()
    private val hazards = ArrayList<Hazard>()
    private val oneUps = ArrayList<OneUp>()

    private fun bmp(name: String): Bitmap? = try {
        context.assets.open(name).use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) {
        null
    }

    private fun frames(prefix: String, n: Int): Array<Bitmap?> = Array(n) { bmp(prefix + it + ".png") }

    private val runF = frames("hero/run_", 8)
    private val idleF = frames("hero/idle_", 7)
    private val jumpF = frames("hero/jump_", 6)
    private val fallF = frames("hero/fall_", 5)
    private val goombaF = frames("enemies/goomba_", 2)
    private val crabF = frames("enemies/crab_", 2)
    private val spinyF = frames("enemies/spiny_", 2)
    private val coinF = frames("items/coin_", 4)
    private val spikesB = bmp("items/spikes.png")
    private val mushB = bmp("items/mushroom_1up.png")

    private val sky = Color.rgb(112, 207, 242)

    // ---- scale: the game world is 540 units high; the width follows the screen ratio
    private fun scale(): Float = if (height > 0) height / VH else 1f
    private fun vw(): Float = if (width > 0) width / scale() else 960f

    init {
        isFocusable = true
        resetLevel()
    }

    private fun resetLevel() {
        px = 80f; py = FLOOR - ph; vx = 0f; vy = 0f; grounded = true
        camera = 0f; invincible = 1.2f; airTime = 0f
        platforms.clear(); coinList.clear(); enemyList.clear(); hazards.clear(); oneUps.clear()

        val specs = arrayOf(
            floatArrayOf(250f, 0.70f, 160f), floatArrayOf(500f, 0.59f, 170f),
            floatArrayOf(790f, 0.73f, 170f), floatArrayOf(1050f, 0.62f, 170f),
            floatArrayOf(1330f, 0.52f, 180f), floatArrayOf(1620f, 0.70f, 170f),
            floatArrayOf(1900f, 0.60f, 190f)
        )
        for (s in specs) platforms.add(Platform(s[0], VH * s[1], s[2]))

        var x = 290
        while (x <= 2050) {
            var top = FLOOR
            for (pl in platforms) {
                if (x >= pl.x - 30 && x <= pl.x + pl.w + 30 && pl.y < top) top = pl.y
            }
            coinList.add(Coin(x.toFloat(), top - 40f))
            x += 145
        }

        val sp = min(1f + 0.18f * (level - 1), 2.2f)
        enemyList.add(Enemy(600f, 90f * sp, 540f, 740f, 0))
        enemyList.add(Enemy(900f, -100f * sp, 840f, 1020f, 1))
        enemyList.add(Enemy(1500f, 110f * sp, 1440f, 1600f, 2))
        enemyList.add(Enemy(1960f, -105f * sp, 1880f, 2080f, 0))
        if (level >= 2) enemyList.add(Enemy(1230f, 95f * sp, 1170f, 1330f, 1))
        if (level >= 3) enemyList.add(Enemy(380f, 100f * sp, 330f, 480f, 2))

        hazards.add(Hazard(380f, 90f))
        hazards.add(Hazard(1150f, 90f))
        hazards.add(Hazard(1760f, 100f))

        oneUps.add(OneUp(1330f + 90f, VH * 0.52f))
        goalX = WORLD_W - 95f
    }

    private fun startNew() {
        score = 0; coins = 0; lives = 3; level = 1
        resetLevel()
        state = State.PLAYING; stateTime = 0f
    }

    fun pauseGame() {
        if (state == State.PLAYING) {
            state = State.PAUSED
            stateTime = 0f
        }
        moveLeft = false; moveRight = false; jumpHeld = false
    }

    private fun saveBest() {
        if (score > best) {
            best = score
            prefs.edit().putInt("best", best).apply()
        }
    }

    // ------------------------------------------------------------------ drawing

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.nanoTime()
        val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0f, 0.033f)
        last = now
        stateTime += dt
        animClock += dt
        if (state == State.PLAYING) update(dt)

        val sc = scale()
        canvas.save()
        canvas.scale(sc, sc)
        drawScene(canvas, vw())
        canvas.restore()
        postInvalidateOnAnimation()
    }

    private fun rect(c: Canvas, color: Int, x: Float, y: Float, w: Float, h: Float, radius: Float = 0f) {
        fill.color = color
        if (radius > 0f) c.drawRoundRect(x, y, x + w, y + h, radius, radius, fill)
        else c.drawRect(x, y, x + w, y + h, fill)
    }

    /** Draws a bitmap with its bottom-centre at (cx, bottom) and the given height. */
    private fun spriteH(c: Canvas, b: Bitmap?, cx: Float, bottom: Float, h: Float, flip: Boolean): Boolean {
        if (b == null) return false
        val w = h * b.width / b.height
        dst.set(cx - w / 2f, bottom - h, cx + w / 2f, bottom)
        if (flip) {
            c.save()
            c.scale(-1f, 1f, cx, bottom - h / 2f)
            c.drawBitmap(b, null, dst, spritePaint)
            c.restore()
        } else {
            c.drawBitmap(b, null, dst, spritePaint)
        }
        return true
    }

    private fun heroFrame(): Bitmap? {
        val arr: Array<Bitmap?>
        var idx: Int
        if (!grounded && vy < 0f) {
            arr = jumpF; idx = (airTime * 12f).toInt()
        } else if (!grounded) {
            arr = fallF; idx = (airTime * 8f).toInt()
        } else if (abs(vx) > 1f) {
            arr = runF; idx = (animClock * 14f).toInt()
        } else {
            arr = idleF; idx = (animClock * 6f).toInt()
        }
        if (arr === jumpF || arr === fallF) idx = min(idx, arr.size - 1) else idx %= arr.size
        return arr[idx]
    }

    private fun drawHero(c: Canvas) {
        if (invincible > 0f && ((invincible * 12f).toInt() % 2 == 0)) return
        val b = heroFrame()
        if (b != null) {
            spriteH(c, b, px + pw / 2f, py + ph + 3f, b.height * HERO_SCALE, !facingRight)
        } else {
            rect(c, Color.rgb(215, 48, 52), px, py, pw, 18f, 5f)
            rect(c, Color.rgb(255, 190, 145), px + 7, py + 15, pw - 14, 19f, 6f)
            rect(c, Color.rgb(45, 83, 175), px + 4, py + 34, pw - 8, 20f, 4f)
        }
    }

    private fun drawEnemy(c: Canvas, e: Enemy) {
        val arr = when (e.kind) { 1 -> crabF; 2 -> spinyF; else -> goombaF }
        val drawH = when (e.kind) { 1 -> 42f; 2 -> 46f; else -> 44f }
        val b = arr[(animClock * 5f).toInt() % arr.size]
        if (!spriteH(c, b, e.x + e.w / 2f, FLOOR + 2f, drawH, e.speed < 0f)) {
            rect(c, Color.rgb(135, 72, 48), e.x, FLOOR - e.h, e.w, e.h, 10f)
        }
    }

    private fun drawScene(c: Canvas, vw: Float) {
        rect(c, sky, 0f, 0f, vw, VH)

        // clouds and far hills (parallax)
        val n = (vw / 190f).toInt() + 3
        for (i in 0..n) {
            val x = i * 190f - (camera * 0.22f) % 190f
            fill.color = Color.WHITE
            c.drawCircle(x + 30, 90f + (i % 3) * 24, 22f, fill)
            c.drawCircle(x + 55, 88f + (i % 3) * 24, 28f, fill)
            c.drawCircle(x + 82, 94f + (i % 3) * 24, 19f, fill)
            rect(c, Color.rgb(111, 190, 133), x - 25, 390f, 160f, 95f, 60f)
        }

        c.save()
        c.translate(-camera, 0f)

        rect(c, Color.rgb(104, 190, 91), 0f, FLOOR, WORLD_W, 75f)
        rect(c, Color.rgb(131, 82, 48), 0f, FLOOR + 18f, WORLD_W, 100f)

        for (pl in platforms) {
            if (pl.x > camera + vw || pl.x + pl.w < camera) continue
            rect(c, Color.rgb(141, 91, 52), pl.x, pl.y, pl.w, 22f, 4f)
            rect(c, Color.rgb(79, 181, 77), pl.x, pl.y - 7f, pl.w, 9f, 3f)
            var bx = pl.x + 18f
            while (bx < pl.x + pl.w - 10f) {
                rect(c, Color.rgb(177, 119, 71), bx, pl.y + 7f, 2f, 12f)
                bx += 35f
            }
        }

        for (h in hazards) {
            if (h.x > camera + vw || h.x + h.w < camera) continue
            val b = spikesB
            if (b != null) {
                spriteH(c, b, h.x + h.w / 2f, FLOOR + 2f, h.w * b.height / b.width, false)
            } else {
                rect(c, Color.GRAY, h.x, FLOOR - 24f, h.w, 24f)
            }
        }

        for (coin in coinList) {
            if (coin.taken || coin.x > camera + vw || coin.x < camera - 40f) continue
            val b = coinF[((animClock * 8f) + coin.x * 0.02f).toInt() % coinF.size]
            if (!spriteH(c, b, coin.x, coin.y + 16f, 32f, false)) {
                fill.color = Color.rgb(255, 196, 45)
                c.drawCircle(coin.x, coin.y, 13f, fill)
            }
        }

        for (u in oneUps) {
            if (u.taken) continue
            val bob = (kotlin.math.sin(animClock * 4f) * 3f)
            if (!spriteH(c, mushB, u.x, u.y - 4f + bob, 34f, false)) {
                fill.color = Color.rgb(60, 180, 75)
                c.drawCircle(u.x, u.y - 16f, 14f, fill)
            }
        }

        for (e in enemyList) {
            if (!e.alive || e.x > camera + vw || e.x + e.w < camera) continue
            drawEnemy(c, e)
        }

        // goal pole and flag
        rect(c, Color.WHITE, goalX, 305f, 8f, 160f)
        rect(c, Color.rgb(255, 70, 80), goalX + 8f, 305f, 58f, 34f)
        fill.color = Color.rgb(255, 214, 10)
        c.drawCircle(goalX + 4f, 303f, 8f, fill)

        drawHero(c)
        c.restore()

        drawHud(c, vw)
        if (state == State.PLAYING) drawControls(c, vw) else drawOverlay(c, vw)
    }

    private fun heart(c: Canvas, cx: Float, cy: Float, s: Float, col: Int) {
        fill.color = col
        c.drawCircle(cx - s * 0.5f, cy - s * 0.25f, s * 0.55f, fill)
        c.drawCircle(cx + s * 0.5f, cy - s * 0.25f, s * 0.55f, fill)
        path.reset()
        path.moveTo(cx - s * 1.02f, cy - s * 0.05f)
        path.lineTo(cx + s * 1.02f, cy - s * 0.05f)
        path.lineTo(cx, cy + s * 1.1f)
        path.close()
        c.drawPath(path, fill)
    }

    private fun drawHud(c: Canvas, vw: Float) {
        rect(c, 0x66101827, 0f, 0f, vw, 50f)
        text.textAlign = Paint.Align.LEFT
        text.isFakeBoldText = true
        text.textSize = 23f
        text.color = Color.WHITE
        c.drawText("SCORE $score", 22f, 34f, text)
        val coinB = coinF[0]
        spriteH(c, coinB, 236f, 40f, 28f, false)
        c.drawText("x$coins", 256f, 34f, text)
        for (i in 0 until lives) heart(c, 400f + i * 30f, 24f, 10f, Color.rgb(255, 80, 95))
        c.drawText("LEVEL $level", 560f, 34f, text)
        text.textSize = 18f
        text.color = Color.rgb(255, 214, 102)
        c.drawText("BEST $best", 700f, 33f, text)
        // pause button
        if (state == State.PLAYING) {
            rect(c, 0x88000000.toInt(), vw - 56f, 8f, 40f, 36f, 8f)
            rect(c, Color.WHITE, vw - 44f, 16f, 8f, 20f, 2f)
            rect(c, Color.WHITE, vw - 30f, 16f, 8f, 20f, 2f)
        }
    }

    private fun drawArrow(c: Canvas, cx: Float, cy: Float, dir: Int) {
        path.reset()
        when (dir) {
            0 -> { path.moveTo(cx - 20f, cy); path.lineTo(cx + 14f, cy - 24f); path.lineTo(cx + 14f, cy + 24f) }
            1 -> { path.moveTo(cx + 20f, cy); path.lineTo(cx - 14f, cy - 24f); path.lineTo(cx - 14f, cy + 24f) }
            else -> { path.moveTo(cx, cy - 22f); path.lineTo(cx - 26f, cy + 16f); path.lineTo(cx + 26f, cy + 16f) }
        }
        path.close()
        fill.color = Color.WHITE
        c.drawPath(path, fill)
    }

    private fun drawControls(c: Canvas, vw: Float) {
        rect(c, if (moveLeft) 0xAA000000.toInt() else 0x66000000, 28f, 425f, 120f, 95f, 20f)
        rect(c, if (moveRight) 0xAA000000.toInt() else 0x66000000, 160f, 425f, 120f, 95f, 20f)
        rect(c, if (jumpHeld) 0xAA000000.toInt() else 0x66000000, vw - 160f, 410f, 130f, 110f, 26f)
        drawArrow(c, 88f, 472f, 0)
        drawArrow(c, 220f, 472f, 1)
        drawArrow(c, vw - 95f, 462f, 2)
        text.textAlign = Paint.Align.CENTER
        text.textSize = 16f
        text.color = Color.WHITE
        c.drawText("JUMP", vw - 95f, 508f, text)
    }

    private fun drawOverlay(c: Canvas, vw: Float) {
        rect(c, 0xB9000000.toInt(), 0f, 0f, vw, VH)
        val cx = vw / 2f
        text.textAlign = Paint.Align.CENTER
        text.isFakeBoldText = true
        text.color = Color.WHITE
        val title: String
        val sub: String
        when (state) {
            State.MENU -> { title = "PIXEL QUEST"; sub = "Touch anywhere to start" }
            State.OVER -> { title = "GAME OVER"; sub = "Touch to try again" }
            State.WON -> { title = "LEVEL COMPLETE!"; sub = "Touch to continue" }
            else -> { title = "PAUSED"; sub = "Touch to resume" }
        }
        spriteH(c, idleF[(animClock * 6f).toInt() % idleF.size], cx, 215f, 130f, false)
        text.textSize = 46f
        c.drawText(title, cx, 270f, text)
        text.textSize = 22f
        text.color = Color.rgb(255, 214, 102)
        if (stateTime > 0.5f) c.drawText(sub, cx, 312f, text)
        text.color = Color.WHITE
        text.textSize = 18f
        if (state == State.MENU) {
            c.drawText("Collect coins, stomp enemies, avoid spikes, reach the flag", cx, 352f, text)
        } else {
            c.drawText("SCORE $score    BEST $best", cx, 352f, text)
        }
        text.textAlign = Paint.Align.LEFT
    }

    // ------------------------------------------------------------------ logic

    private fun hurt() {
        if (invincible > 0f) return
        lives--
        invincible = 1.6f
        vy = -330f
        grounded = false
        px = max(20f, px + if (facingRight) -60f else 60f)
        if (lives <= 0) {
            lives = 0
            saveBest()
            state = State.OVER
            stateTime = 0f
        }
    }

    private fun update(dt: Float) {
        val oldY = py
        vx = if (moveLeft) -245f else if (moveRight) 245f else 0f
        if (vx > 0f) facingRight = true else if (vx < 0f) facingRight = false
        px += vx * dt

        if (jumpHeld && grounded) { vy = -610f; grounded = false }
        if (!jumpHeld && vy < -250f) vy = -250f   // short hop when the button is released early
        vy += 1550f * dt
        py += vy * dt
        grounded = false

        if (vy >= 0f) {
            val oldBottom = oldY + ph
            val newBottom = py + ph
            for (pl in platforms) {
                if (px + pw > pl.x && px < pl.x + pl.w && oldBottom <= pl.y + 1f && newBottom >= pl.y) {
                    py = pl.y - ph; vy = 0f; grounded = true
                }
            }
        }
        if (py + ph >= FLOOR) { py = FLOOR - ph; vy = 0f; grounded = true }
        px = px.coerceIn(0f, WORLD_W - pw)
        if (grounded) airTime = 0f else airTime += dt

        for (coin in coinList) {
            if (!coin.taken && coin.x > px - 12f && coin.x < px + pw + 12f &&
                coin.y > py - 12f && coin.y < py + ph + 12f) {
                coin.taken = true; coins++; score += 100
            }
        }
        for (u in oneUps) {
            if (!u.taken && u.x > px - 14f && u.x < px + pw + 14f &&
                u.y - 16f > py - 20f && u.y - 16f < py + ph + 14f) {
                u.taken = true
                if (lives < 5) lives++
                score += 500
            }
        }

        for (h in hazards) {
            if (px + pw > h.x + 10f && px < h.x + h.w - 10f && py + ph > FLOOR - 24f) hurt()
        }

        val prevBottom = oldY + ph
        for (e in enemyList) {
            if (!e.alive) continue
            e.x += e.speed * dt
            if (e.x < e.minX) { e.x = e.minX; e.speed = abs(e.speed) }
            else if (e.x + e.w > e.maxX) { e.x = e.maxX - e.w; e.speed = -abs(e.speed) }
            val ey = FLOOR - e.h
            val hit = px + pw > e.x + 6f && px < e.x + e.w - 6f && py + ph > ey + 6f && py < ey + e.h
            if (hit) {
                if (e.stompable && vy > 60f && prevBottom <= ey + 18f) {
                    e.alive = false
                    vy = -380f
                    score += 250
                } else {
                    hurt()
                }
            }
        }

        if (invincible > 0f) invincible -= dt
        camera = (px - vw() * 0.4f).coerceIn(0f, max(0f, WORLD_W - vw()))

        if (state == State.PLAYING && px + pw >= goalX) {
            score += 500 + lives * 50
            saveBest()
            state = State.WON
            stateTime = 0f
            moveLeft = false; moveRight = false; jumpHeld = false
        }
    }

    // ------------------------------------------------------------------ input

    private fun onMenuTap() {
        if (stateTime < 0.5f) return
        when (state) {
            State.MENU, State.OVER -> startNew()
            State.WON -> { level++; resetLevel(); state = State.PLAYING; stateTime = 0f }
            State.PAUSED -> { state = State.PLAYING; stateTime = 0f }
            State.PLAYING -> {}
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val action = e.actionMasked
        val sc = scale()
        val w = vw()

        if (action == MotionEvent.ACTION_CANCEL) {
            moveLeft = false; moveRight = false; jumpHeld = false
            return true
        }
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            val i = e.actionIndex
            val x = e.getX(i) / sc
            val y = e.getY(i) / sc
            if (state != State.PLAYING) {
                onMenuTap()
                return true
            }
            if (x > w - 70f && y < 60f) {
                pauseGame()
                return true
            }
        }

        var l = false
        var r = false
        var j = false
        if (state == State.PLAYING) {
            val lifting = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
            val skip = if (lifting) e.actionIndex else -1
            for (i in 0 until e.pointerCount) {
                if (i == skip) continue
                val x = e.getX(i) / sc
                val y = e.getY(i) / sc
                if (x > w - 230f && y > 70f) j = true
                else if (x < 150f && y > 380f) l = true
                else if (x >= 150f && x < 300f && y > 380f) r = true
            }
        }
        moveLeft = l; moveRight = r; jumpHeld = j
        return true
    }
}
