package com.example.frein

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView

class OptionsActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(b: Bundle?) {
        Ui.applyTheme(this)
        super.onCreate(b)
        val a = this
        val p = Ui.pal(a)
        val root = Ui.page(a)
        setContentView(Ui.scroll(a, root))

        root.addView(Ui.text(a, "← Retour", 16f, p.accent, true).apply {
            setPadding(0, Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8))
            setOnClickListener { finish() }
        })
        root.addView(Ui.text(a, "Options", 30f, p.text, true))

        root.addView(Ui.section(a, "Apparence"))
        val themeCard = Ui.card(a)
        themeCard.addView(Ui.text(a, "Thème", 16f, p.text, true))
        val row = LinearLayout(a).apply { layoutParams = Ui.lp(a, 12, 0) }
        listOf("Système" to 0, "Clair" to 1, "Sombre" to 2).forEach { (label, mode) ->
            val chip = Ui.chip(a, label)
            Ui.chipStyle(chip, Prefs.theme(a) == mode)
            chip.setOnClickListener {
                if (Prefs.theme(a) != mode) { Prefs.setTheme(a, mode); recreate() }
            }
            row.addView(chip)
        }
        themeCard.addView(row)
        root.addView(themeCard)

        root.addView(Ui.section(a, "Blocage"))
        val delayCard = Ui.card(a)
        val titleRow = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(Ui.text(a, "Durée avant blocage", 16f, p.text, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(Ui.text(a, "?", 16f, p.accent, true).apply {
            gravity = Gravity.CENTER
            background = Ui.shape(a, p.card, 30, p.accent)
            setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4))
            contentDescription = "Explication de la durée avant blocage"
            setOnClickListener {
                AlertDialog.Builder(a)
                    .setTitle("Durée avant blocage")
                    .setMessage("Définit le délai entre l'heure prévue du blocage et le blocage effectif de l'application. Si tu utilises encore l'application à l'heure prévue, un message t'avertira que le blocage va bientôt commencer. Une fois le délai écoulé, l'application sera bloquée automatiquement.")
                    .setPositiveButton("Compris", null)
                    .show()
            }
        })
        delayCard.addView(titleRow)

        val savedMs = Prefs.warningDurationMs(a)
        val minutePicker = NumberPicker(a).apply {
            minValue = 0
            maxValue = 1439
            value = (savedMs / 60_000L).toInt().coerceIn(minValue, maxValue)
            wrapSelectorWheel = false
            contentDescription = "Minutes avant blocage"
        }
        val secondPicker = NumberPicker(a).apply {
            minValue = 0
            maxValue = 59
            value = ((savedMs % 60_000L) / 1000L).toInt()
            wrapSelectorWheel = false
            contentDescription = "Secondes avant blocage"
        }
        val pickers = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = Ui.lp(a, 12, 0)
        }
        fun pickerColumn(picker: NumberPicker, label: String): LinearLayout =
            LinearLayout(a).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                addView(picker)
                addView(Ui.text(a, label, 13f, p.sub).apply { gravity = Gravity.CENTER })
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        pickers.addView(pickerColumn(minutePicker, "minutes"))
        pickers.addView(pickerColumn(secondPicker, "secondes"))
        delayCard.addView(pickers)
        delayCard.addView(Ui.button(a, "Enregistrer la durée") {
            val duration = minutePicker.value * 60_000L + secondPicker.value * 1000L
            Prefs.setWarningDurationMs(a, duration)
            android.widget.Toast.makeText(a, "Durée enregistrée", android.widget.Toast.LENGTH_SHORT).show()
        })
        root.addView(delayCard)

        val continueCard = Ui.card(a)
        continueCard.addView(Ui.text(a, "Attente avant de continuer", 16f, p.text, true))
        continueCard.addView(Ui.text(a,
            "Définit le temps d'attente sur l'écran de blocage avant que le bouton « Continuer quand même » soit disponible. Tu peux choisir jusqu'à 5 minutes.",
            13f, p.sub).apply { layoutParams = Ui.lp(a, 6, 0) })

        val continueMs = Prefs.continueDelayMs(a)
        val continueMinutePicker = NumberPicker(a).apply {
            minValue = 0
            maxValue = 5
            value = (continueMs / 60_000L).toInt().coerceIn(minValue, maxValue)
            wrapSelectorWheel = false
            contentDescription = "Minutes d'attente avant de continuer"
        }
        val continueSecondPicker = NumberPicker(a).apply {
            minValue = 0
            maxValue = 59
            value = ((continueMs % 60_000L) / 1000L).toInt()
            wrapSelectorWheel = false
            contentDescription = "Secondes d'attente avant de continuer"
        }
        continueMinutePicker.setOnValueChangedListener { _, newValue, _ ->
            if (newValue == 5 && continueSecondPicker.value > 0) continueSecondPicker.value = 0
        }
        continueSecondPicker.setOnValueChangedListener { _, _, newValue ->
            if (continueMinutePicker.value == 5 && newValue > 0) continueSecondPicker.value = 0
        }
        val continuePickers = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = Ui.lp(a, 12, 0)
        }
        continuePickers.addView(pickerColumn(continueMinutePicker, "minutes"))
        continuePickers.addView(pickerColumn(continueSecondPicker, "secondes"))
        continueCard.addView(continuePickers)
        continueCard.addView(Ui.button(a, "Enregistrer le délai") {
            val duration = continueMinutePicker.value * 60_000L + continueSecondPicker.value * 1000L
            Prefs.setContinueDelayMs(a, duration)
            android.widget.Toast.makeText(a, "Délai enregistré", android.widget.Toast.LENGTH_SHORT).show()
        })
        root.addView(continueCard)

        val svc = Ui.card(a)
        svc.addView(Ui.text(a, "Service d'accessibilité", 16f, p.text, true))
        status = Ui.text(a, "", 15f, p.accent, true).apply { layoutParams = Ui.lp(a, 4, 8) }
        svc.addView(status)
        svc.addView(Ui.text(a, "Nécessaire pour détecter l'ouverture des applis bloquées. Aucun contenu n'est lu.", 14f, p.sub))
        svc.addView(Ui.button(a, "Ouvrir les réglages d'accessibilité") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }.apply { layoutParams = Ui.lp(a, 16, 0) })
        svc.addView(Ui.text(a, "Si l'option est grisée : Réglages > Applications > AppliLimit > ⋮ > Autoriser les paramètres restreints.", 13f, p.sub)
            .apply { layoutParams = Ui.lp(a, 12, 0) })
        root.addView(svc)
    }

    override fun onResume() {
        super.onResume()
        status.text = if (Ui.serviceEnabled(this)) "✓ Activé" else "Désactivé"
    }
}
