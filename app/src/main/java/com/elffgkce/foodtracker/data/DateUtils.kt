package com.elffgkce.foodtracker.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun todayLabel(): String =
        SimpleDateFormat("d MMMM EEEE", Locale.forLanguageTag("tr")).format(Date())

    fun time(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))
}