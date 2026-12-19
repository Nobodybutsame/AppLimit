package com.example.frein

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Une règle = des applis + une plage horaire + des jours (Calendar.DAY_OF_WEEK : 1=dimanche ... 7=samedi). */
data class Rule(val id: String, val apps: Set<String>, val start: Int, val end: Int, val days: Set<Int>) {
    fun activeStartMillis(): Long? {
        val cal = Calendar.getInstance()
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = cal.get(Calendar.DAY_OF_WEEK)
        val yesterday = if (today == Calendar.SUNDAY) Calendar.SATURDAY else today - 1
        val startDay = when {
            start == end -> return null
            start < end && today in days && now in start until end -> today
            start > end && today in days && now >= start -> today
            start > end && yesterday in days && now < end -> yesterday
            else -> return null
        }
        if (startDay != today) cal.add(Calendar.DAY_OF_YEAR, -1)
        cal.set(Calendar.HOUR_OF_DAY, start / 60)
        cal.set(Calendar.MINUTE, start % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun isActiveNow(): Boolean = activeStartMillis() != null
}

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("frein", Context.MODE_PRIVATE)

    fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)

    fun warningDurationMs(c: Context): Long =
        sp(c).getLong("warning_duration_ms", 10L * 60_000L)

    fun setWarningDurationMs(c: Context, millis: Long) {
        sp(c).edit().putLong("warning_duration_ms", millis.coerceIn(0L, 86_399_000L)).apply()
    }

    /** Délai d'attente sur l'écran de blocage avant d'autoriser le déblocage manuel. */
    fun continueDelayMs(c: Context): Long =
        sp(c).getLong("continue_delay_ms", 10_000L)

    fun setContinueDelayMs(c: Context, millis: Long) {
        sp(c).edit().putLong("continue_delay_ms", millis.coerceIn(0L, 5L * 60_000L)).apply()
    }

    fun warningDeadline(c: Context, rule: Rule, startMillis: Long): Long {
        val key = "warning_deadline_${rule.id}_$startMillis"
        val prefs = sp(c)
        if (prefs.contains(key)) return prefs.getLong(key, startMillis)
        val deadline = startMillis + warningDurationMs(c)
        prefs.edit().putLong(key, deadline).apply()
        return deadline
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return when {
            minutes > 0L && seconds > 0L -> "$minutes min $seconds s"
            minutes > 0L -> "$minutes min"
            else -> "$seconds s"
        }
    }

    /** 0 = système, 1 = clair, 2 = sombre */
    fun theme(c: Context) = sp(c).getInt("theme", 0)
    fun setTheme(c: Context, m: Int) = sp(c).edit().putInt("theme", m).apply()

    fun rules(c: Context): List<Rule> {
        val arr = JSONArray(sp(c).getString("rules", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Rule(
                o.getString("id"),
                o.getJSONArray("apps").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() },
                o.getInt("start"), o.getInt("end"),
                o.getJSONArray("days").let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() }
            )
        }
    }

    private fun save(c: Context, list: List<Rule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().put("id", r.id).put("apps", JSONArray(r.apps.toList()))
                    .put("start", r.start).put("end", r.end).put("days", JSONArray(r.days.toList()))
            )
        }
        sp(c).edit().putString("rules", arr.toString()).apply()
    }

    fun upsert(c: Context, r: Rule) {
        val l = rules(c)
        save(c, if (l.any { it.id == r.id }) l.map { if (it.id == r.id) r else it } else l + r)
    }

    fun delete(c: Context, id: String) = save(c, rules(c).filter { it.id != id })

    fun activeRuleFor(c: Context, pkg: String): Rule? =
        rules(c).firstOrNull { pkg in it.apps && it.isActiveNow() }

    fun snooze(c: Context, pkg: String, minutes: Int = 5) =
        sp(c).edit().putLong("snooze_$pkg", System.currentTimeMillis() + minutes * 60_000L).apply()

    fun isSnoozed(c: Context, pkg: String) =
        System.currentTimeMillis() < sp(c).getLong("snooze_$pkg", 0L)
}
