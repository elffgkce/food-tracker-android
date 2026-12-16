package com.elffgkce.foodtracker.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import java.util.Calendar

object ReminderScheduler {

    const val ACTION_MEAL = "com.elffgkce.foodtracker.action.MEAL_REMINDER"
    const val ACTION_WATER = "com.elffgkce.foodtracker.action.WATER_REMINDER"
    const val EXTRA_MEAL_TYPE = "meal_type"

    data class MealTime(val type: String, val hour: Int, val minute: Int, val requestCode: Int)

    val MEALS = listOf(
        MealTime("breakfast", 9, 0, 1),
        MealTime("lunch", 13, 0, 2),
        MealTime("dinner", 19, 30, 3)
    )

    private const val PREFS = "reminders"
    private const val KEY_MEAL = "meal_enabled"
    private const val KEY_WATER = "water_enabled"
    private const val WATER_REQUEST = 10
    private const val WATER_START = 10
    private const val WATER_END = 20
    private const val WATER_STEP = 2
    private const val WINDOW_MS = 5 * 60 * 1000L

    fun isMealEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_MEAL, false)

    fun isWaterEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_WATER, false)

    fun setMealEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_MEAL, enabled) }
        MEALS.forEach { meal ->
            if (enabled) scheduleMeal(context, meal) else cancel(context, mealIntent(context, meal))
        }
    }

    fun setWaterEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_WATER, enabled) }
        if (enabled) scheduleWater(context) else cancel(context, waterIntent(context))
    }

    fun rescheduleAll(context: Context) {
        if (isMealEnabled(context)) MEALS.forEach { scheduleMeal(context, it) }
        if (isWaterEnabled(context)) scheduleWater(context)
    }

    fun scheduleNextMeal(context: Context, type: String) {
        MEALS.find { it.type == type }?.let { scheduleMeal(context, it) }
    }

    fun scheduleWater(context: Context) {
        schedule(context, nextWaterTime(), waterIntent(context))
    }

    private fun scheduleMeal(context: Context, meal: MealTime) {
        schedule(context, nextTime(meal.hour, meal.minute), mealIntent(context, meal))
    }

    private fun nextTime(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }

    private fun nextWaterTime(): Long {
        val now = System.currentTimeMillis()
        for (hour in WATER_START..WATER_END step WATER_STEP) {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (calendar.timeInMillis > now) return calendar.timeInMillis
        }
        return nextTime(WATER_START, 0)
    }

    private fun schedule(context: Context, triggerAt: Long, intent: PendingIntent) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, WINDOW_MS, intent)
    }

    private fun cancel(context: Context, intent: PendingIntent) {
        context.getSystemService(AlarmManager::class.java).cancel(intent)
    }

    private fun mealIntent(context: Context, meal: MealTime): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_MEAL)
            .putExtra(EXTRA_MEAL_TYPE, meal.type)
        return PendingIntent.getBroadcast(
            context,
            meal.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun waterIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_WATER)
        return PendingIntent.getBroadcast(
            context,
            WATER_REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}