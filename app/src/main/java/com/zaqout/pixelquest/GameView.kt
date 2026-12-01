package com.zaqout.pixelquest

import android.content.Context
import android.graphics.*
import android.media.ToneGenerator
import android.media.AudioManager
import android.view.MotionEvent
import android.view.View
import kotlin.math.sin

class GameView(context: Context) : View(context) {
    private val paint = Paint().apply { isAntiAlias = true; textSize = 42f; typeface = Typeface.DEFAULT_BOLD }
    private val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    var playerX = 100f; var playerY = 500f; var velocityY = 0f; var isJumping = false
    var facingRight = true; var score = 0; var lives = 3; var level = 1
    var gameOver = false; var levelComplete = false
    var isPaused = false
fun pauseGame() { isPaused = true }
fun resumeGame() { isPaused = false }
fun playJump() { try { toneGen.startTone(ToneGenerator.TONE_CDMA_PIP, 120) } catch(e: Exception) {} }
fun playCoin() { try { toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 150) } catch(e: Exception) {} }
fun playHit() { try { toneGen.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 250) } catch(e: Exception) {} }
fun playWin() { try { toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_NETWORK_LITE, 400) } catch(e: Exception) {} }
    var moveLeft = false; var moveRight = false; var cameraX = 0f
    var isBig = false; var isStar = false; var starTime = 0; var cloudOffset = 0f
    data class Plat(val x: Float, val y: Float, val w: Float, val h: Float)
    data class CoinM(var x: Float, var y: Float, var taken: Boolean = false)
    data class EnemyM(var x: Float, var y: Float, var dir: Float = 1f, var alive: Boolean = true, var isTurtle: Boolean = false, var isFly: Boolean = false, var baseY: Float = 0f)
    data class PowerM(var x: Float, var y: Float, var type: String, var taken: Boolean = false)
    fun platforms(): List<Plat> {
        return if (level == 1) listOf(Plat(0f,650f,3000f,100f),Plat(400f,520f,180f,30f),Plat(700f,420f,180f,30f),Plat(1000f,520f,180f,30f),Plat(1350f,400f,200f,30f),Plat(1700f,520f,180f,30f),Plat(2050f,420f,200f,30f),Plat(2400f,520f,200f,30f))
        else listOf(Plat(0f,650f,1200f,100f),Plat(1400f,650f,400f,100f),Plat(2000f,650f,1500f,100f),Plat(500f,500f,150f,25f),Plat(800f,400f,150f,25f),Plat(1450f,500f,150f,25f),Plat(2100f,480f,180f,25f),Plat(2500f,380f,180f,25f),Plat(2900f,500f,180f,25f))
    }
    var coins = mutableListOf<CoinM>(); var enemies = mutableListOf<EnemyM>(); var powers = mutableListOf<PowerM>()
    init { setupLevel(1) }
    fun setupLevel(lv: Int) {
        level = lv; playerX = 100f; playerY = 500f; velocityY = 0f; isBig = false; isStar = false
        coins.clear(); enemies.clear(); powers.clear()
        if (lv == 1) {
            coins.addAll(listOf(CoinM(450f,470f),CoinM(750f,370f),CoinM(1050f,470f),CoinM(1400f,350f),CoinM(1750f,470f),CoinM(2100f,370f),CoinM(2450f,470f)))
            enemies.addAll(listOf(EnemyM(900f,610f),EnemyM(1500f,610f),EnemyM(2200f,610f)))
            powers.add(PowerM(800f,600f,"mushroom")); powers.add(PowerM(1800f,470f,"star"))
        } else {
            coins.addAll(listOf(CoinM(550f,450f),CoinM(850f,350f),CoinM(1500f,450f),CoinM(2150f,430f),CoinM(2550f,330f),CoinM(2950f,450f)))
            enemies.addAll(listOf(EnemyM(1000f,610f,isTurtle=true),EnemyM(1600f,610f),EnemyM(2300f,610f,isTurtle=true),EnemyM(2700f,500f,isFly=true,baseY=500f),EnemyM(3100f,610f,isTurtle=true)))
            powers.add(PowerM(900f,350f,"mushroom")); powers.add(PowerM(2600f,330f,"star"))
        }
    }
    fun playCoin(){ try{toneGen.startTone(ToneGenerator.TONE_CDMA_PIP,120)}catch(e:Exception){} }
    fun playJump(){ try{toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,100)}catch(e:Exception){} }
    fun playPower(){ try{toneGen.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT,200)}catch(e:Exception){} }
    fun update() {
        if (gameOver || levelComplete) return
        cloudOffset = (cloudOffset + 0.5f) % 1000f
        if (isStar){ starTime--; if(starTime<=0) isStar=false }
        val speed = if(isStar) 9f else 6.5f
        if(moveLeft){ playerX-=speed; facingRight=false }
        if(moveRight){ playerX+=speed; facingRight=true }
        if(playerX<0) playerX=0f
        val endX = if(level==1) 2850f else 3350f
        if(playerX>endX){ if(level==1) setupLevel(2) else levelComplete=true; return }
        velocityY += 1.2f; playerY += velocityY
        val pH = if(isBig) 80f else 60f; val pW = 40f
        for(p in platforms()){ if(playerX+pW>p.x && playerX<p.x+p.w && playerY+pH>=p.y && playerY+pH<=p.y+28 && velocityY>=0){ playerY=p.y-pH; velocityY=0f; isJumping=false } }
        if(playerY>900f){ lives--; if(lives<=0) gameOver=true else { playerX=100f; playerY=500f; velocityY=0f; isBig=false } }
        for(c in coins) if(!c.taken && kotlin.math.abs(playerX+20-c.x)<35 && kotlin.math.abs(playerY+30-c.y)<45){ c.taken=true; score+=100; playCoin() }
        for(pu in powers) if(!pu.taken && kotlin.math.abs(playerX+20-pu.x)<40 && kotlin.math.abs(playerY+30-pu.y)<45){ pu.taken=true; playPower(); if(pu.type=="mushroom"){ isBig=true; score+=50 } else { isStar=true; starTime=300; score+=150 } }
        for(e in enemies){
            if(!e.alive) continue
            e.x += e.dir * (if(e.isTurtle) 2.8f else 1.5f)
            if(e.isFly) e.y = e.baseY + sin(System.currentTimeMillis()/300.0).toFloat()*60f
            if(e.x>3400||e.x<80) e.dir*=-1
            if(kotlin.math.abs(playerX+20-(e.x+20))<35 && kotlin.math.abs(playerY+30-(e.y+20))<40){
                if(velocityY>0 && playerY+pH<e.y+30){ e.alive=false; score+=if(e.isTurtle)300 else 200; velocityY=-16f; playCoin() }
                else if(isStar){ e.alive=false; score+=300; playCoin() }
                else if(isBig){ isBig=false; playerX-=100f }
                else { lives-- playHit();; if(lives<=0) gameOver=true else { playerX=100f; playerY=500f; velocityY=0f } }
            }
        }
        cameraX = (playerX-200f).coerceIn(0f,2700f)
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas); update()
        canvas.drawColor(Color.rgb(92,148,252))
        paint.color = Color.YELLOW; canvas.drawCircle(900f-cameraX*0.1f, 80f, 50f, paint)
        paint.color = Color.rgb(144,238,144); canvas.drawCircle(300f-cameraX*0.3f, 650f, 180f, paint)
        paint.color = Color.rgb(34,139,34); canvas.drawCircle(900f-cameraX*0.3f, 650f, 220f, paint)
        paint.color = Color.WHITE
        for(i in 0..5){ val cx=(i*500f+cloudOffset)%3000f-cameraX*0.4f; canvas.drawCircle(cx,100f,35f,paint); canvas.drawCircle(cx+40f,100f,45f,paint); canvas.drawCircle(cx+80f,100f,35f,paint) }
        for(p in platforms()){
            val isGround = p.h>50
            paint.color = if(isGround) Color.rgb(200,76,12) else Color.rgb(222,184,135)
            canvas.drawRect(p.x-cameraX, p.y, p.x-cameraX+p.w, p.y+p.h, paint)
            paint.color = Color.rgb(50,205,50); canvas.drawRect(p.x-cameraX, p.y, p.x-cameraX+p.w, p.y+14f, paint)
        }
        for(c in coins) if(!c.taken){ val bounce = sin(System.currentTimeMillis()/200.0).toFloat()*3f; paint.color = Color.rgb(255,215,0); canvas.drawCircle(c.x-cameraX, c.y+bounce, 16f, paint); paint.color = Color.YELLOW; canvas.drawCircle(c.x-cameraX, c.y+bounce, 6f, paint) }
        for(pu in powers) if(!pu.taken){
            if(pu.type=="mushroom"){ paint.color=Color.RED; canvas.drawCircle(pu.x-cameraX, pu.y, 18f, paint); paint.color=Color.WHITE; canvas.drawCircle(pu.x-cameraX-8, pu.y-5, 5f, paint); canvas.drawCircle(pu.x-cameraX+8, pu.y-5, 5f, paint); paint.color=Color.rgb(255,218,185); canvas.drawRect(pu.x-cameraX-10, pu.y+5, pu.x-cameraX+10, pu.y+20, paint) }
            else { paint.color=Color.YELLOW; canvas.drawCircle(pu.x-cameraX, pu.y, 20f, paint); paint.color=Color.WHITE; canvas.drawCircle(pu.x-cameraX, pu.y, 8f, paint) }
        }
        for(e in enemies) if(e.alive){
            if(e.isFly){ paint.color=Color.rgb(128,0,128); canvas.drawCircle(e.x-cameraX+20, e.y+20, 22f, paint); paint.color=Color.WHITE; canvas.drawRect(e.x-cameraX-5, e.y+5, e.x-cameraX+10, e.y+15, paint); canvas.drawRect(e.x-cameraX+30, e.y+5, e.x-cameraX+45, e.y+15, paint) }
            else if(e.isTurtle){ paint.color=Color.GREEN; canvas.drawRect(e.x-cameraX, e.y+15, e.x-cameraX+40, e.y+40, paint); canvas.drawCircle(e.x-cameraX+20, e.y+15, 15f, paint) }
            else { paint.color=Color.rgb(139,0,0); canvas.drawRect(e.x-cameraX, e.y, e.x-cameraX+40, e.y+40, paint); paint.color=Color.WHITE; canvas.drawCircle(e.x-cameraX+12, e.y+18, 6f, paint); canvas.drawCircle(e.x-cameraX+28, e.y+18, 6f, paint); paint.color=Color.BLACK; canvas.drawCircle(e.x-cameraX+12, e.y+18, 3f, paint); canvas.drawCircle(e.x-cameraX+28, e.y+18, 3f, paint) }
        }
        val pH = if(isBig) 80f else 60f; val mx = playerX-cameraX
        val marioColor = if(isStar) Color.YELLOW else Color.RED
        paint.color = Color.BLUE; canvas.drawRect(mx+5, playerY+pH-15, mx+17, playerY+pH, paint); canvas.drawRect(mx+23, playerY+pH-15, mx+35, playerY+pH, paint)
        paint.color = marioColor; canvas.drawRect(mx, playerY+25, mx+40, playerY+pH-15, paint)
        paint.color = Color.YELLOW; canvas.drawCircle(mx+20, playerY+35, 4f, paint)
        paint.color = Color.rgb(255,218,185); canvas.drawCircle(mx+20, playerY+15, 20f, paint)
        paint.color = Color.BLACK; canvas.drawRect(mx+8, playerY+20, mx+32, playerY+25, paint)
        paint.color = marioColor; canvas.drawRect(mx, playerY-5, mx+40, playerY+7, paint)
        val eyeX = if(facingRight) mx+28 else mx+12; paint.color=Color.BLACK; canvas.drawCircle(eyeX, playerY+12, 4f, paint)
        if(isStar){ paint.color=Color.YELLOW; canvas.drawCircle(mx+20, playerY-15, 10f, paint) }
        paint.color = Color.WHITE; paint.textSize = 42f
        canvas.drawText("Score $score  Lives x$lives  Level $level/2", 20f, 60f, paint)
        paint.color = Color.argb(150,0,0,0)
        canvas.drawRect(30f, height-180f, 150f, height-60f, paint); canvas.drawRect(170f, height-180f, 290f, height-60f, paint); canvas.drawRect(width-200f, height-180f, width-30f, height-60f, paint)
        paint.color = Color.WHITE; paint.textSize = 60f
        canvas.drawText("<", 70f, height-90f, paint); canvas.drawText(">", 210f, height-90f, paint); canvas.drawText("^", width-150f, height-90f, paint)
        if(gameOver){ paint.color=Color.argb(180,0,0,0); canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint); paint.color=Color.WHITE; paint.textSize=70f; canvas.drawText("Game Over", width/2f-150f, height/2f, paint); paint.textSize=40f; canvas.drawText("Score: $score  Tap to restart", width/2f-300f, height/2f+80f, paint) }
        if(levelComplete){ paint.color=Color.argb(180,34,139,34); canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint); paint.color=Color.WHITE; paint.textSize=60f; canvas.drawText("You Win! Trophy!", width/2f-300f, height/2f, paint); paint.textSize=40f; canvas.drawText("Score: $score", width/2f-150f, height/2f+80f, paint) }
        postInvalidateDelayed(16)
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x; val y = event.y
        when(event.action){
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                moveLeft = x in 30f..150f && y > height-180f
                moveRight = x in 170f..290f && y > height-180f
                if(x > width-200f && y > height-180f && !isJumping){ velocityY = -22f; isJumping = true; playJump() }
                if(gameOver || levelComplete){ score=0; lives=3; gameOver=false; levelComplete=false; setupLevel(1) }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { moveLeft=false; moveRight=false }
        }
        return true
    }
}
