package com.ironman.ai

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class HomeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(3, 9, 20)
        window.navigationBarColor = Color.rgb(3, 9, 20)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 30, 24, 30)
            setBackgroundColor(Color.rgb(3, 9, 20))
        }

        val title = TextView(this).apply {
            text = "MYRA  •  IRON MAN AI"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "SELECT YOUR AI ASSISTANT"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 30)
        }

        root.addView(title)
        root.addView(subtitle)

        addAiButton(root, "🔵  J.A.R.V.I.S", "BLUE SYSTEM • INTELLIGENT AI",
            Color.rgb(0, 110, 180)) {
            openJarvis()
        }

        addAiButton(root, "🔴  U.L.T.R.O.N", "RED SYSTEM • ADVANCED AI",
            Color.rgb(170, 35, 45)) {
            openUltron()
        }

        addAiButton(root, "🟣  M.Y.R.A", "PURPLE SYSTEM • PERSONAL AI",
            Color.rgb(105, 45, 160)) {
            startActivity(Intent(this, MyraActivity::class.java))
        }
        
        val footer = TextView(this).apply {
            text = "ONE APP  •  THREE AI SYSTEMS"
            textSize = 12f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 35, 0, 0)
        }
        root.addView(footer)

        setContentView(root)
    }

    private fun addAiButton(
        root: LinearLayout,
        name: String,
        description: String,
        color: Int,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = "$name\n$description"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
            setPadding(10, 18, 10, 18)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 10, 0, 10)
        root.addView(button, params)
    }

    private fun openJarvis() {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("AI_MODE", "JARVIS")
        startActivity(intent)
    }

    private fun openUltron() {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("AI_MODE", "ULTRON")
        startActivity(intent)
    }
}
