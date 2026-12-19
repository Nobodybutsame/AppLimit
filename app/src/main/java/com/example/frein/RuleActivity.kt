
package com.example.frein

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class RuleActivity : Activity() {

    override fun onCreate(b: Bundle?) {
        Ui.applyTheme(this)
        super.onCreate(b)

        val a = this
        val p = Ui.pal(a)

        val id = intent.getStringExtra("id")
        val existing = id?.let { i ->
            Prefs.rules(a).firstOrNull { it.id == i }
        }

        var start = existing?.start ?: 22 * 60
        var end = existing?.end ?: 7 * 60

        val days = (existing?.days ?: (1..7).toSet()).toMutableSet()
        val apps = (existing?.apps ?: emptySet()).toMutableSet()

        // Conteneur principal
        val container = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL

            setOnApplyWindowInsetsListener { v, ins ->
                val i = ins.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(0, i.top, 0, i.bottom)
                ins
            }
        }

        // Partie défilante
        val root = Ui.page(a)

        val scrollView = ScrollView(a).apply {
            addView(root)
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        container.addView(scrollView)

        // Zone fixe en bas
        val footer = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                Ui.dp(a, 20),
                Ui.dp(a, 2),
                Ui.dp(a, 20),
                Ui.dp(a, 8)
            )
        }

        // Deux flèches verticales rapprochées
        val scrollHint = Ui.text(
            a,
            "⌄\n⌄",
            22f,
            p.sub,
            true
        ).apply {
            gravity = Gravity.CENTER
            setLineSpacing(-8f, 1f)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        footer.addView(scrollHint)

        // Mise à jour des flèches selon le défilement
        fun updateScrollHint() {
            scrollHint.visibility =
                if (scrollView.canScrollVertically(1)) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
        }

        scrollView.setOnScrollChangeListener {
                _: View, _, _, _, _ ->
            updateScrollHint()
        }

        setContentView(container)

        // Titre
        root.addView(
            Ui.text(
                a,
                if (existing == null) "Nouvelle règle"
                else "Modifier la règle",
                28f,
                p.text,
                true
            )
        )

        // Plage horaire
        root.addView(Ui.section(a, "Plage horaire"))

        val startVal = Ui.text(a, "", 26f, p.text, true)
        val endVal = Ui.text(a, "", 26f, p.text, true)

        fun refresh() {
            startVal.text = Prefs.fmt(start)
            endVal.text = Prefs.fmt(end)
        }

        refresh()

        fun timeCard(
            label: String,
            value: TextView,
            pick: () -> Unit
        ): LinearLayout =
            LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL
                background = Ui.ripple(
                    Ui.shape(a, p.card, 20, p.stroke)
                )

                setPadding(
                    Ui.dp(a, 16),
                    Ui.dp(a, 14),
                    Ui.dp(a, 16),
                    Ui.dp(a, 14)
                )

                addView(Ui.text(a, label, 13f, p.sub))
                addView(value)

                setOnClickListener { pick() }

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    marginStart = Ui.dp(a, 4)
                    marginEnd = Ui.dp(a, 4)
                }
            }

        val times = LinearLayout(a)

        times.addView(timeCard("Début", startVal) {
            TimePickerDialog(
                a,
                { _, h, m ->
                    start = h * 60 + m
                    refresh()
                },
                start / 60,
                start % 60,
                true
            ).show()
        })

        times.addView(timeCard("Fin", endVal) {
            TimePickerDialog(
                a,
                { _, h, m ->
                    end = h * 60 + m
                    refresh()
                },
                end / 60,
                end % 60,
                true
            ).show()
        })

        root.addView(times)

        // Jours
        root.addView(Ui.section(a, "Jours"))

        val row = LinearLayout(a)

        listOf(
            "L" to 2,
            "M" to 3,
            "M" to 4,
            "J" to 5,
            "V" to 6,
            "S" to 7,
            "D" to 1
        ).forEach { (label, day) ->

            val chip = Ui.chip(a, label)
            var selected = day in days

            Ui.chipStyle(chip, selected)

            chip.setOnClickListener {
                selected = !selected

                if (selected) {
                    days.add(day)
                } else {
                    days.remove(day)
                }

                Ui.chipStyle(chip, selected)
            }

            row.addView(chip)
        }

        root.addView(row)

        root.addView(
            Ui.text(
                a,
                "Si la plage passe minuit, c'est le jour du début qui compte.",
                13f,
                p.sub
            ).apply {
                layoutParams = Ui.lp(a, 8, 0)
            }
        )

        // Applications
        root.addView(Ui.section(a, "Applications"))

        val card = Ui.card(a)

        packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER),
            0
        )
            .map {
                it.activityInfo.packageName to
                    it.loadLabel(packageManager).toString()
            }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
            .forEach { (pkg, name) ->

                card.addView(
                    Ui.check(a, name, pkg in apps) { checked ->

                        if (checked) {
                            apps.add(pkg)
                        } else {
                            apps.remove(pkg)
                        }

                        saveButton.visibility =
                            if (apps.isNotEmpty()) {
                                View.VISIBLE
                            } else {
                                View.GONE
                            }
                    }
                )
            }

        root.addView(card)

        // Bouton Enregistrer fixe
        val saveButton = Ui.button(a, "Enregistrer") {

            if (apps.isEmpty() || days.isEmpty()) {
                Toast.makeText(
                    a,
                    "Choisis au moins une appli et un jour",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Prefs.upsert(
                    a,
                    Rule(
                        id ?: UUID.randomUUID().toString(),
                        apps.toSet(),
                        start,
                        end,
                        days.toSet()
                    )
                )

                finish()
            }
        }

        saveButton.visibility =
            if (apps.isNotEmpty()) View.VISIBLE
            else View.GONE

        footer.addView(saveButton)

        // Bouton Supprimer fixe pour les règles existantes
        if (existing != null) {

            val deleteButton = Ui.button(
                a,
                "Supprimer cette règle",
                false
            ) {
                AlertDialog.Builder(a)
                    .setTitle("Supprimer cette règle ?")
                    .setMessage(
                        "Cette règle sera définitivement supprimée."
                    )
                    .setNegativeButton("Annuler", null)
                    .setPositiveButton("Supprimer") { _, _ ->
                        Prefs.delete(a, existing.id)
                        finish()
                    }
                    .show()
            }

            footer.addView(deleteButton)
        }

        container.addView(footer)

        scrollView.post {
            updateScrollHint()
        }
    }
}
