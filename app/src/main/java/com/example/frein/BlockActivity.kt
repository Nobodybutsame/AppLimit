package com.example.frein

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.WindowInsets
import android.widget.LinearLayout

class BlockActivity : Activity() {
    private var timer: CountDownTimer? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val a = this
        val p = Ui.BLOCK
        val pkg = intent.getStringExtra("pkg") ?: ""
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }
        val from = Prefs.fmt(intent.getIntExtra("start", 0))
        val to = Prefs.fmt(intent.getIntExtra("end", 0))
        val pad = Ui.dp(a, 28)

        val root = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, pad)
            setOnApplyWindowInsetsListener { v, ins ->
                val s = ins.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(pad, s.top + pad, pad, s.bottom + pad); ins
            }
        }
        root.addView(Ui.text(a, "$label est bloqué", 30f, p.text, true).apply { gravity = Gravity.CENTER })
        root.addView(Ui.text(a, "de $from à $to", 20f, p.accent, true).apply {
            gravity = Gravity.CENTER; layoutParams = Ui.lp(a, 8, 0)
        })
        root.addView(Ui.text(a, "Respire un instant, ça peut attendre.", 15f, p.sub).apply {
            gravity = Gravity.CENTER; layoutParams = Ui.lp(a, 12, 32)
        })
        root.addView(Ui.button(a, "Retour", true, p) { goHome() })
        val delayMs = Prefs.continueDelayMs(a)
        val cont = Ui.button(a, if (delayMs > 0L) "Continuer quand même (${Prefs.formatDuration(delayMs)})" else "Continuer quand même", false, p) {
            Prefs.snooze(a, pkg); finish()
        }
        cont.isEnabled = delayMs == 0L
        cont.alpha = if (cont.isEnabled) 1f else 0.5f
        root.addView(cont)
        setContentView(root)

        if (delayMs > 0L) {
            timer = object : CountDownTimer(delayMs, 1_000L) {
                override fun onTick(ms: Long) {
                    cont.text = "Continuer quand même (${Prefs.formatDuration(ms)})"
                }
                override fun onFinish() {
                    cont.text = "Continuer quand même"
                    cont.isEnabled = true
                    cont.alpha = 1f
                }
            }.start()
        }
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = goHome()

    override fun onDestroy() { timer?.cancel(); super.onDestroy() }
}
