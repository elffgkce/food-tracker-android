package com.elffgkce.foodtracker.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.elffgkce.foodtracker.MainActivity
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.AppDatabase
import com.elffgkce.foodtracker.data.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> ReminderScheduler.rescheduleAll(appContext)

            ReminderScheduler.ACTION_MEAL -> {
                val type = intent.getStringExtra(ReminderScheduler.EXTRA_MEAL_TYPE) ?: return
                runAsync { handleMeal(appContext, type) }
            }

            ReminderScheduler.ACTION_WATER -> runAsync { handleWater(appContext) }
        }
    }

    private fun runAsync(block: suspend () -> Unit) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handleMeal(context: Context, type: String) {
        if (!ReminderScheduler.isMealEnabled(context)) return
        ReminderScheduler.scheduleNextMeal(context, type)

        val meals = AppDatabase.getInstance(context).mealDao().observeByDate(DateUtils.today()).first()
        if (meals.any { it.mealType == type }) return

        val titleRes = when (type) {
            "breakfast" -> R.string.reminder_breakfast_title
            "lunch" -> R.string.reminder_lunch_title
            else -> R.string.reminder_dinner_title
        }
        notify(
            context,
            MEAL_NOTIFICATION_ID,
            context.getString(titleRes),
            context.getString(R.string.reminder_meal_text)
        )
    }

    private suspend fun handleWater(context: Context) {
        if (!ReminderScheduler.isWaterEnabled(context)) return
        ReminderScheduler.scheduleWater(context)

        val db = AppDatabase.getInstance(context)
        val total = db.waterDao().observeTotal(DateUtils.today()).first()
        val profile = db.profileDao().get()
        val goal = if (profile == null) {
            DEFAULT_WATER_GOAL
        } else {
            (profile.weightKg * WATER_PER_KG / 100.0).roundToInt() * 100
        }
        if (total >= goal) return

        notify(
            context,
            WATER_NOTIFICATION_ID,
            context.getString(R.string.reminder_water_title),
            context.getString(R.string.reminder_water_text, total, goal)
        )
    }

    private fun notify(context: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        createChannel(context)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setColor(ContextCompat.getColor(context, R.color.health_good))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.reminder_channel_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "reminders"
        private const val MEAL_NOTIFICATION_ID = 1001
        private const val WATER_NOTIFICATION_ID = 1002
        private const val WATER_PER_KG = 35
        private const val DEFAULT_WATER_GOAL = 2000
    }
}