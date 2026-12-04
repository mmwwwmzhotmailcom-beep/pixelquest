package com.zaqout.pixelquest

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var gameView: GameView
    private lateinit var menuLayout: LinearLayout
    private lateinit var hudLayout: LinearLayout
    private lateinit var playButton: Button
    private lateinit var continueButton: Button
    private lateinit var titleText: TextView
    private lateinit var bestScoreText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var moveLeftPressed = false
    private var moveRightPressed = false

    private val moveRunnable = object : Runnable {
        override fun run() {
            if (moveLeftPressed) gameView.moveLeft()
            if (moveRightPressed) gameView.moveRight()
            if (moveLeftPressed || moveRightPressed) handler.postDelayed(this, 30)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        menuLayout = findViewById(R.id.menuLayout)
        hudLayout = findViewById(R.id.hudLayout)
        playButton = findViewById(R.id.playButton)
        continueButton = findViewById(R.id.continueButton)
        titleText = findViewById(R.id.titleText)
        bestScoreText = findViewById(R.id.bestScoreText)

        // أفضل نتيجة محفوظة
        val prefs = getSharedPreferences("PixelQuest", MODE_PRIVATE)
        val best = prefs.getInt("bestScore", 0)
        val lastLevel = prefs.getInt("lastLevel", 1)
        if (best > 0) bestScoreText.text = "🏆 أفضل نتيجة: $best - وصلت للمرحلة $lastLevel"
        else bestScoreText.text = "لعبة جديدة - 20 مرحلة بانتظارك!"

        if (lastLevel > 1) {
            continueButton.visibility = View.VISIBLE
            continueButton.text = "▶️ كمل من المرحلة $lastLevel"
        } else {
            continueButton.visibility = View.GONE
        }

        playButton.setOnClickListener {
            startGame(fromContinue = false)
        }
        continueButton.setOnClickListener {
            startGame(fromContinue = true)
        }

        // أزرار التحكم
        val btnLeft = findViewById<ImageButton>(R.id.btnLeft)
        val btnRight = findViewById<ImageButton>(R.id.btnRight)
        val btnJump = findViewById<ImageButton>(R.id.btnJump)
        val btnPause = findViewById<ImageButton>(R.id.btnPause)
        val btnRestart = findViewById<ImageButton>(R.id.btnRestart)

        // زر يسار - اضغط مطولا
        btnLeft.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { moveLeftPressed = true; handler.post(moveRunnable); true }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { moveLeftPressed = false; true }
                else -> false
            }
        }
        // زر يمين
        btnRight.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { moveRightPressed = true; handler.post(moveRunnable); true }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { moveRightPressed = false; true }
                else -> false
            }
        }
        // زر قفز
        btnJump.setOnClickListener { gameView.jump() }
        // زر إيقاف
        btnPause.setOnClickListener {
            gameView.pauseGame()
            // ارجع للقائمة
            menuLayout.visibility = View.VISIBLE
            hudLayout.visibility = View.GONE
            titleText.text = "⏸️ استراحة"
            playButton.text = "▶️ كمل اللعب"
            continueButton.visibility = View.GONE
        }
        // زر إعادة
        btnRestart.setOnClickListener { gameView.restartGame() }

        // في البداية اللعبة واقفة على القائمة
        gameView.pauseGame()
    }

    private fun startGame(fromContinue: Boolean) {
        menuLayout.visibility = View.GONE
        hudLayout.visibility = View.VISIBLE
        if (!fromContinue) {
            gameView.restartGame()
        }
        gameView.resumeGame()
    }

    override fun onPause() {
        super.onPause()
        gameView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        // لا تشغل تلقائيا اذا القائمة ظاهرة
        if (menuLayout.visibility != View.VISIBLE) {
            gameView.resumeGame()
        }
    }
}
