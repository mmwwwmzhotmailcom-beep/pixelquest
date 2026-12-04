package com.zaqout.pixelquest

import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var gameView: GameView
    private lateinit var menuLayout: LinearLayout
    private lateinit var hudLayout: LinearLayout
    private lateinit var playButton: Button
    private lateinit var continueButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        menuLayout = findViewById(R.id.menuLayout)
        hudLayout = findViewById(R.id.hudLayout)
        playButton = findViewById(R.id.playButton)
        continueButton = findViewById(R.id.continueButton)

        val btnLeft = findViewById<ImageButton>(R.id.btnLeft)
        val btnRight = findViewById<ImageButton>(R.id.btnRight)
        val btnJump = findViewById<ImageButton>(R.id.btnJump)
        val btnPause = findViewById<ImageButton>(R.id.btnPause)
        val btnRestart = findViewById<ImageButton>(R.id.btnRestart)

        playButton.setOnClickListener {
            menuLayout.visibility = View.GONE
            hudLayout.visibility = View.VISIBLE
            gameView.restartGame()
            gameView.resumeGame()
        }

        continueButton.setOnClickListener {
            menuLayout.visibility = View.GONE
            hudLayout.visibility = View.VISIBLE
            gameView.resumeGame()
        }

        btnPause.setOnClickListener {
            gameView.pauseGame()
            menuLayout.visibility = View.VISIBLE
            hudLayout.visibility = View.GONE
        }

        btnRestart.setOnClickListener {
            gameView.restartGame()
            gameView.resumeGame()
        }

        // أزرار اللمس - تضل تشتغل وانت ضاغط
        setHoldButton(btnLeft) { gameView.moveLeft() }
        setHoldButton(btnRight) { gameView.moveRight() }
        setHoldButton(btnJump) { gameView.jump() }
    }

    private fun setHoldButton(button: ImageButton, action: () -> Unit) {
        button.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    button.tag = true
                    Thread {
                        while (button.tag == true) {
                            runOnUiThread { action() }
                            Thread.sleep(16)
                        }
                    }.start()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    button.tag = false
                    true
                }
                else -> false
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        // ما بنرجع نشغل لحالنا، اللاعب بيكبس كمل
    }
}
