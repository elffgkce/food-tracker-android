package com.elffgkce.foodtracker.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.AppDatabase
import com.elffgkce.foodtracker.data.DateUtils
import com.elffgkce.foodtracker.data.Meal
import com.elffgkce.foodtracker.data.Profile
import com.elffgkce.foodtracker.databinding.FragmentTodayBinding
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.min
import com.google.android.material.R as MaterialR

class TodayFragment : Fragment(R.layout.fragment_today) {

    private var _binding: FragmentTodayBinding? = null
    private val binding get() = _binding!!

    private val mealAdapter = MealAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTodayBinding.bind(view)

        binding.textDate.text = DateUtils.todayLabel()
        binding.listMeals.adapter = mealAdapter
        binding.buttonGoProfile.setOnClickListener { openTab(R.id.nav_profile) }
        binding.buttonAddMeal.setOnClickListener { openTab(R.id.nav_add) }

        val db = AppDatabase.getInstance(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    db.profileDao().observe(),
                    db.mealDao().observeByDate(DateUtils.today())
                ) { profile, meals -> profile to meals }
                    .collect { (profile, meals) -> render(profile, meals) }
            }
        }
    }

    private fun render(profile: Profile?, meals: List<Meal>) {
        val eaten = meals.sumOf { it.calories }

        binding.cardNoProfile.isVisible = profile == null
        binding.cardRing.isVisible = profile != null
        if (profile != null) showRing(eaten, profile.dailyGoal)

        mealAdapter.submitList(meals)
        binding.listMeals.isVisible = meals.isNotEmpty()
        binding.cardEmpty.isVisible = meals.isEmpty()
        binding.textMealCount.text = getString(R.string.today_meal_count, meals.size)
    }

    private fun showRing(eaten: Int, goal: Int) {
        val over = eaten > goal

        binding.ring.max = goal
        binding.ring.setProgressCompat(min(eaten, goal), true)
        binding.ring.setIndicatorColor(
            color(if (over) androidx.appcompat.R.attr.colorError else androidx.appcompat.R.attr.colorPrimary)
        )

        binding.textEaten.text = eaten.toString()
        binding.textGoalSmall.text = getString(R.string.today_goal_small, goal)
        binding.textGoalChip.text = getString(R.string.today_goal_chip, goal)

        val chip = binding.textRemainingChip
        if (over) {
            chip.text = getString(R.string.today_over_chip, eaten - goal)
            chip.backgroundTintList = ColorStateList.valueOf(color(MaterialR.attr.colorErrorContainer))
            chip.setTextColor(color(MaterialR.attr.colorOnErrorContainer))
        } else {
            chip.text = getString(R.string.today_remaining_chip, goal - eaten)
            chip.backgroundTintList = null
            chip.setTextColor(color(MaterialR.attr.colorOnPrimaryContainer))
        }
    }

    private fun openTab(itemId: Int) {
        requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = itemId
    }

    private fun color(attr: Int): Int = MaterialColors.getColor(binding.root, attr)

    override fun onDestroyView() {
        super.onDestroyView()
        binding.listMeals.adapter = null
        _binding = null
    }
}