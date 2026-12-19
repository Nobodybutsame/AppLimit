package com.example.frein

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowInsets
import android.widget.LinearLayout

class WarningActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val close = Runnable { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        Ui.applyTheme(this)
        super.onCreate(savedInstanceState)
        val p = Ui.pal(this)
        val pad = Ui.dp(this, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(p.card)
            setOnApplyWindowInsetsListener { v, ins ->
                val bars = ins.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(pad, bars.top + pad, pad, bars.bottom + pad)
                ins
            }
        }
        root.addView(Ui.text(this, "Petit rappel", 28f, p.text, true).apply {
            gravity = Gravity.CENTER
        })
        root.addView(Ui.text(this, intent.getStringExtra("message") ?: "Le blocage va bientôt commencer.", 18f, p.sub).apply {
            gravity = Gravity.CENTER
            layoutParams = Ui.lp(this@WarningActivity, 16, 20)
        })
        root.addView(Ui.button(this, "Continuer", true, p) { finish() })
        setContentView(root)

        val remaining = intent.getLongExtra("remaining", 0L).coerceAtLeast(0L)
        handler.postDelayed(close, remaining)
    }

    override fun onDestroy() {
        handler.removeCallbacks(close)
        super.onDestroy()
    }
}
