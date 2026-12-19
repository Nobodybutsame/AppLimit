package com.example.frein

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var hint: LinearLayout
    private var dark = false

    override fun onCreate(b: Bundle?) {
        Ui.applyTheme(this)
        super.onCreate(b)
        val a = this
        dark = Ui.isDark(a)
        val p = Ui.pal(a)
        val root = Ui.page(a)
        setContentView(Ui.scroll(a, root))

        val header = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        val titles = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            addView(Ui.text(a, "AppliLimit", 32f, p.text, true))
            addView(Ui.text(a, "Un petit frein pour tes applis", 15f, p.sub))
        }
        header.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(Ui.text(a, "Options", 15f, p.accent, true).apply {
            background = Ui.ripple(Ui.shape(a, Color.TRANSPARENT, 20, p.accent))
            setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8))
            setOnClickListener { startActivity(Intent(a, OptionsActivity::class.java)) }
        })
        root.addView(header)

        hint = Ui.card(a).apply {
            background = Ui.ripple(Ui.shape(a, p.card, 20, p.accent))
            layoutParams = Ui.lp(a, 20, 0)
            addView(Ui.text(a, "Le service n'est pas encore activé.", 16f, p.text, true))
            addView(Ui.text(a, "Touche ici pour l'activer dans les options.", 14f, p.sub))
            setOnClickListener { startActivity(Intent(a, OptionsActivity::class.java)) }
        }
        root.addView(hint)

        root.addView(Ui.section(a, "Mes règles"))
        list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        root.addView(Ui.button(a, "+ Ajouter une règle") {
            startActivity(Intent(a, RuleActivity::class.java))
        })
    }

    override fun onResume() {
        super.onResume()
        if (Ui.isDark(this) != dark) { recreate(); return }
        val a = this
        val p = Ui.pal(a)
        hint.visibility = if (Ui.serviceEnabled(a)) View.GONE else View.VISIBLE
        list.removeAllViews()
        val rules = Prefs.rules(a)
        if (rules.isEmpty()) {
            list.addView(Ui.text(a, "Aucune règle pour l'instant. Ajoutes-en une pour commencer.", 15f, p.sub)
                .apply { layoutParams = Ui.lp(a, 0, 12) })
        }
        rules.forEach { r ->
            val card = Ui.card(a)
            card.background = Ui.ripple(Ui.shape(a, p.card, 20, p.stroke))
            card.addView(Ui.text(a, appsText(r), 18f, p.text, true))
            card.addView(Ui.text(a, "${Prefs.fmt(r.start)} → ${Prefs.fmt(r.end)}", 16f, p.accent, true)
                .apply { layoutParams = Ui.lp(a, 4, 0) })
            card.addView(Ui.text(a, daysText(r), 14f, p.sub))
            card.setOnClickListener {
                startActivity(Intent(a, RuleActivity::class.java).putExtra("id", r.id))
            }
            list.addView(card)
        }
    }

    private fun appsText(r: Rule): String {
        val names = r.apps.map { p ->
            try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(p, 0)).toString() }
            catch (e: Exception) { p }
        }.sorted()
        return if (names.size <= 2) names.joinToString(", ") else "${names[0]}, ${names[1]} +${names.size - 2}"
    }

    private fun daysText(r: Rule): String =
        if (r.days.size == 7) "Tous les jours" else
            listOf("L" to 2, "M" to 3, "M" to 4, "J" to 5, "V" to 6, "S" to 7, "D" to 1)
                .filter { it.second in r.days }.joinToString("  ") { it.first }
}
