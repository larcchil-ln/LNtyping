package com.example.data

import android.app.*
import android.content.*
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import org.json.JSONObject
import java.util.Calendar

val REPEATS = listOf("Sekali", "Harian", "Mingguan", "Bulanan", "Tahunan")

/** at = first ring time. pinned = stays in the status bar, no time. */
data class Reminder(val id: Long, val title: String, val at: Long, val repeat: Int, val alarm: Boolean, val pinned: Boolean)

object Reminders {
    private fun prefs(c: Context) = c.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    fun all(c: Context): List<Reminder> = prefs(c).all.values.mapNotNull {
        runCatching {
            val o = JSONObject(it as String)
            Reminder(o.getLong("id"), o.getString("title"), o.getLong("at"), o.getInt("repeat"), o.getBoolean("alarm"), o.getBoolean("pinned"))
        }.getOrNull()
    }.sortedBy { it.at }

    fun next(r: Reminder, after: Long = System.currentTimeMillis()): Long? {
        if (r.repeat == 0) return r.at.takeIf { it > after }
        val field = listOf(0, Calendar.DAY_OF_YEAR, Calendar.WEEK_OF_YEAR, Calendar.MONTH, Calendar.YEAR)[r.repeat]
        var n = 0
        while (true) {
            // Always counted from the first time, so the 31st does not drift to the 28th.
            val t = Calendar.getInstance().apply { timeInMillis = r.at; add(field, n++) }.timeInMillis
            if (t > after) return t
        }
    }

    private fun pending(c: Context, id: Long) = PendingIntent.getBroadcast(
        c, id.hashCode(), Intent(c, ReminderReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun open(c: Context) = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    fun save(c: Context, r: Reminder) {
        remove(c, r.id)
        val o = JSONObject().put("id", r.id).put("title", r.title).put("at", r.at)
            .put("repeat", r.repeat).put("alarm", r.alarm).put("pinned", r.pinned)
        prefs(c).edit().putString(r.id.toString(), o.toString()).apply()
        schedule(c, r)
    }

    fun schedule(c: Context, r: Reminder) {
        if (r.pinned) return show(c, r)
        // A one-off missed while the phone was off still rings, right away.
        val t = next(r) ?: System.currentTimeMillis() + 1000
        runCatching {
            c.getSystemService(AlarmManager::class.java).setAlarmClock(AlarmManager.AlarmClockInfo(t, open(c)), pending(c, r.id))
        }
    }

    fun remove(c: Context, id: Long) {
        c.getSystemService(AlarmManager::class.java).cancel(pending(c, id))
        c.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
        prefs(c).edit().remove(id.toString()).apply()
    }

    fun show(c: Context, r: Reminder) {
        val channel = if (r.alarm) "alarm" else "reminder"
        val manager = c.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(channel, if (r.alarm) "Alarm" else "Pengingat", NotificationManager.IMPORTANCE_HIGH)
            if (r.alarm) ch.setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).build(),
            )
            manager.createNotificationChannel(ch)
        }
        val n = NotificationCompat.Builder(c, channel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(r.title)
            .setContentText(if (r.pinned) "Disematkan" else "Pengingat LNTyping")
            .setContentIntent(open(c))
            .setOngoing(r.pinned)
            .setAutoCancel(!r.pinned)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        if (r.alarm) n.flags = n.flags or Notification.FLAG_INSISTENT // rings until dismissed
        runCatching { manager.notify(r.id.hashCode(), n) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val all = Reminders.all(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            all.forEach { Reminders.schedule(context, it) }
            return
        }
        val r = all.find { it.id == intent.getLongExtra("id", -1) } ?: return
        Reminders.show(context, r)
        // A finished one-off keeps its notification; only the saved entry goes.
        if (r.repeat == 0) context.getSharedPreferences("reminders", Context.MODE_PRIVATE).edit().remove(r.id.toString()).apply()
        else Reminders.schedule(context, r)
    }
}
