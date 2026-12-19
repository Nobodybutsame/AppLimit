package com.example.frein

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object Ui {
    class Pal(val text: Int, val sub: Int, val card: Int, val stroke: Int, val accent: Int, val onAccent: Int)

    private val LIGHT = Pal(
        Color.parseColor("#24312B"), Color.parseColor("#66746C"), Color.parseColor("#FFFFFF"),
        Color.parseColor("#E6E2D8"), Color.parseColor("#2E7D4F"), Color.parseColor("#FFFFFF")
    )
    private val DARK = Pal(
        Color.parseColor("#E8EFEA"), Color.parseColor("#9BA9A1"), Color.parseColor("#1E2723"),
        Color.parseColor("#2C3832"), Color.parseColor("#6FC28B"), Color.parseColor("#0E1A13")
    )
    val BLOCK = Pal(
        Color.parseColor("#EAF2ED"), Color.parseColor("#A9BBB1"), Color.parseColor("#1F2D27"),
        Color.parseColor("#2C3C35"), Color.parseColor("#6FC28B"), Color.parseColor("#0E1A13")
    )

    private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun isDark(c: Context): Boolean = when (Prefs.theme(c)) {
        1 -> false
        2 -> true
        else -> (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun pal(c: Context) = if (isDark(c)) DARK else LIGHT

    fun applyTheme(a: Activity) = a.setTheme(if (isDark(a)) R.style.AppThemeDark else R.style.AppThemeLight)

    fun serviceEnabled(c: Context): Boolean {
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return s.split(':').any { it.startsWith(c.packageName + "/") }
    }

    fun shape(c: Context, fill: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(c, radius).toFloat()
        if (stroke != null) setStroke(dp(c, 1), stroke)
    }

    fun ripple(d: Drawable): Drawable =
        RippleDrawable(ColorStateList.valueOf(Color.argb(40, 128, 128, 128)), d, null)

    fun lp(c: Context, top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(c, top); bottomMargin = dp(c, bottom) }

    fun text(c: Context, t: String, size: Float, color: Int, medium: Boolean = false) = TextView(c).apply {
        text = t
        textSize = size
        setTextColor(color)
        setLineSpacing(0f, 1.2f)
        typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    }

    fun section(c: Context, label: String) =
        text(c, label.uppercase(), 12f, pal(c).sub, true).apply {
            letterSpacing = 0.1f
            layoutParams = lp(c, 20, 8)
        }

    fun card(c: Context) = LinearLayout(c).apply {
        val p = pal(c)
        orientation = LinearLayout.VERTICAL
        background = shape(c, p.card, 20, p.stroke)
        setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16))
        layoutParams = lp(c, 0, 12)
    }

    fun button(c: Context, label: String, primary: Boolean = true, p: Pal = pal(c), onClick: () -> Unit) =
        Button(c).apply {
            text = label
            isAllCaps = false
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            stateListAnimator = null
            setTextColor(if (primary) p.onAccent else p.accent)
            background = ripple(
                if (primary) shape(c, p.accent, 26) else shape(c, Color.TRANSPARENT, 26, p.accent)
            )
            minHeight = dp(c, 52)
            minimumHeight = dp(c, 52)
            setOnClickListener { onClick() }
            layoutParams = lp(c, 8, 0)
        }

    fun chip(c: Context, label: String) = TextView(c).apply {
        text = label
        textSize = 15f
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        minHeight = dp(c, 44)
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply {
            marginStart = dp(c, 3); marginEnd = dp(c, 3)
        }
    }

    fun chipStyle(v: TextView, selected: Boolean) {
        val c = v.context
        val p = pal(c)
        v.background = ripple(
            if (selected) shape(c, p.accent, 22) else shape(c, Color.TRANSPARENT, 22, p.stroke)
        )
        v.setTextColor(if (selected) p.onAccent else p.text)
    }

    fun check(c: Context, label: String, checked: Boolean, onChange: (Boolean) -> Unit) = CheckBox(c).apply {
        val p = pal(c)
        text = label
        textSize = 16f
        setTextColor(p.text)
        isChecked = checked
        buttonTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(p.accent, p.sub)
        )
        setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8))
        setOnCheckedChangeListener { _, on -> onChange(on) }
    }

    fun scroll(a: Activity, root: View) = ScrollView(a).apply {
        addView(root)
        isVerticalScrollBarEnabled = false
        setOnApplyWindowInsetsListener { v, ins ->
            val i = ins.getInsets(WindowInsets.Type.systemBars())
            v.setPadding(0, i.top, 0, i.bottom)
            ins
        }
    }

    fun page(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 28))
    }
}
