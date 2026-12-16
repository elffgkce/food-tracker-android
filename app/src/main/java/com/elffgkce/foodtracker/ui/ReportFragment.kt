package com.elffgkce.foodtracker.ui

import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.AppDatabase
import com.elffgkce.foodtracker.data.Meal
import com.elffgkce.foodtracker.data.Profile
import com.elffgkce.foodtracker.data.WaterEntry
import com.elffgkce.foodtracker.databinding.FragmentReportBinding
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import com.google.android.material.R as MaterialR

class ReportFragment : Fragment(R.layout.fragment_report) {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private val dates = mutableListOf<String>()
    private val dayLabels = mutableListOf<String>()
    private var showWater = false
    private var lastData: WeekData? = null

    private data class WeekData(
        val profile: Profile?,
        val meals: List<Meal>,
        val water: List<WaterEntry>
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentReportBinding.bind(view)

        buildWeek()

        binding.toggleChart.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            showWater = checkedId == R.id.button_tab_water
            lastData?.let { render(it) }
        }

        val db = AppDatabase.getInstance(requireContext())
        val from = dates.first()
        val to = dates.last()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    db.profileDao().observe(),
                    db.mealDao().observeBetween(from, to),
                    db.waterDao().observeBetween(from, to)
                ) { profile, meals, water -> WeekData(profile, meals, water) }
                    .collect { data ->
                        lastData = data
                        render(data)
                    }
            }
        }
    }

    private fun buildWeek() {
        val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFormat = SimpleDateFormat("EEE", TURKISH)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -(DAYS - 1))
        val first = calendar.clone() as Calendar

        dates.clear()
        dayLabels.clear()
        repeat(DAYS) { index ->
            dates += keyFormat.format(calendar.time)
            dayLabels += if (index == DAYS - 1) {
                getString(R.string.report_today)
            } else {
                dayFormat.format(calendar.time)
            }
            if (index < DAYS - 1) calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        val sameMonth = first.get(Calendar.MONTH) == calendar.get(Calendar.MONTH)
        val start = SimpleDateFormat(if (sameMonth) "d" else "d MMMM", TURKISH).format(first.time)
        val end = SimpleDateFormat("d MMMM", TURKISH).format(calendar.time)
        binding.textRange.text = getString(R.string.report_range, start, end)
    }

    private fun render(data: WeekData) {
        val kcalByDay = dates.map { day -> data.meals.filter { it.date == day }.sumOf { it.calories } }
        val waterByDay = dates.map { day -> data.water.filter { it.date == day }.sumOf { it.amountMl } }
        val kcalGoal = data.profile?.dailyGoal ?: 0
        val waterGoal = waterGoal(data.profile)
        val avgKcal = average(kcalByDay)
        val avgWater = average(waterByDay)
        val empty = getString(R.string.report_empty_value)

        binding.textAvgKcal.text = avgKcal?.toString() ?: empty
        binding.textGoalDays.text = if (kcalGoal > 0) {
            getString(R.string.report_days_value, kcalByDay.count { it in 1..kcalGoal })
        } else {
            empty
        }
        binding.textAvgWater.text = avgWater?.let { String.format(TURKISH, "%.1f", it / 1000.0) } ?: empty

        if (showWater) {
            renderWaterChart(waterByDay, waterGoal, avgWater)
        } else {
            renderKcalChart(kcalByDay, kcalGoal, avgKcal)
        }
        renderHealth(data.meals)
    }

    private fun renderKcalChart(values: List<Int>, goal: Int, avg: Int?) {
        val primary = color(androidx.appcompat.R.attr.colorPrimary)
        binding.chart.setColors(
            bar = primary,
            over = color(androidx.appcompat.R.attr.colorError),
            goalLine = ColorUtils.setAlphaComponent(primary, 150),
            empty = color(MaterialR.attr.colorSurfaceContainerHighest),
            label = color(MaterialR.attr.colorOnSurfaceVariant),
            labelToday = color(MaterialR.attr.colorOnSurface)
        )
        binding.chart.setData(values, dayLabels, goal)

        binding.textChartValue.text = avg?.toString() ?: getString(R.string.report_empty_value)
        binding.textChartUnit.text = getString(R.string.report_unit_kcal_day)
        binding.textChartGoal.isVisible = goal > 0
        binding.textChartGoal.text = getString(R.string.report_goal_kcal, goal)
        binding.layoutLegend.isVisible = goal > 0
    }

    private fun renderWaterChart(values: List<Int>, goal: Int, avg: Int?) {
        val water = colorRes(R.color.water)
        binding.chart.setColors(
            bar = water,
            over = water,
            goalLine = ColorUtils.setAlphaComponent(water, 150),
            empty = color(MaterialR.attr.colorSurfaceContainerHighest),
            label = color(MaterialR.attr.colorOnSurfaceVariant),
            labelToday = color(MaterialR.attr.colorOnSurface)
        )
        binding.chart.setData(values, dayLabels, goal)

        binding.textChartValue.text = avg?.toString() ?: getString(R.string.report_empty_value)
        binding.textChartUnit.text = getString(R.string.report_unit_ml_day)
        binding.textChartGoal.isVisible = true
        binding.textChartGoal.text = getString(R.string.report_goal_water, goal)
        binding.layoutLegend.isVisible = false
    }

    private fun renderHealth(meals: List<Meal>) {
        val good = meals.count { it.health == "good" }
        val warn = meals.count { it.health == "warn" }
        val bad = meals.size - good - warn
        val counts = listOf(good, warn, bad)
        val percents = percents(counts)

        binding.barHealth.setTrackColor(color(MaterialR.attr.colorSurfaceContainerHighest))
        binding.barHealth.setParts(
            listOf(
                good to colorRes(R.color.health_good),
                warn to colorRes(R.color.health_warn),
                bad to colorRes(R.color.health_bad)
            )
        )

        binding.textHealthTotal.isVisible = meals.isNotEmpty()
        binding.textHealthTotal.text = getString(R.string.report_health_total, meals.size)

        binding.layoutHealthGood.isVisible = good > 0
        binding.layoutHealthWarn.isVisible = warn > 0
        binding.layoutHealthBad.isVisible = bad > 0
        binding.textHealthGood.text = getString(R.string.report_health_good, percents[0])
        binding.textHealthWarn.text = getString(R.string.report_health_warn, percents[1])
        binding.textHealthBad.text = getString(R.string.report_health_bad, percents[2])

        binding.layoutHealthLegend.isVisible = meals.isNotEmpty()
        binding.textHealthEmpty.isVisible = meals.isEmpty()
    }

    private fun percents(counts: List<Int>): List<Int> {
        val total = counts.sum()
        if (total == 0) return counts.map { 0 }
        val result = counts.map { (it * 100.0 / total).roundToInt() }.toMutableList()
        val diff = 100 - result.sum()
        if (diff != 0) {
            val largest = counts.indexOf(counts.max())
            result[largest] += diff
        }
        return result
    }

    private fun average(values: List<Int>): Int? {
        val logged = values.filter { it > 0 }
        return if (logged.isEmpty()) null else logged.average().roundToInt()
    }

    private fun waterGoal(profile: Profile?): Int {
        if (profile == null) return DEFAULT_WATER_GOAL
        return (profile.weightKg * WATER_PER_KG / 100.0).roundToInt() * 100
    }

    private fun color(attr: Int): Int = MaterialColors.getColor(binding.root, attr)

    private fun colorRes(res: Int): Int = ContextCompat.getColor(requireContext(), res)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val DAYS = 7
        private const val WATER_PER_KG = 35
        private const val DEFAULT_WATER_GOAL = 2000
        private val TURKISH: Locale = Locale.forLanguageTag("tr-TR")
    }
}