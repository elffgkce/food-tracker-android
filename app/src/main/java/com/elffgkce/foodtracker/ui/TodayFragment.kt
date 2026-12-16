package com.elffgkce.foodtracker.ui

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.AppDatabase
import com.elffgkce.foodtracker.data.DateUtils
import com.elffgkce.foodtracker.data.Meal
import com.elffgkce.foodtracker.data.Profile
import com.elffgkce.foodtracker.data.WaterEntry
import com.elffgkce.foodtracker.databinding.FragmentTodayBinding
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt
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
        binding.buttonWaterAdd.setOnClickListener { addWater() }
        binding.buttonWaterUndo.setOnClickListener { undoWater() }
        setupSwipeToDelete()

        val db = AppDatabase.getInstance(requireContext())
        val today = DateUtils.today()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    db.profileDao().observe(),
                    db.mealDao().observeByDate(today),
                    db.waterDao().observeTotal(today)
                ) { profile, meals, water -> Triple(profile, meals, water) }
                    .collect { (profile, meals, water) -> render(profile, meals, water) }
            }
        }
    }

    private fun render(profile: Profile?, meals: List<Meal>, water: Int) {
        val eaten = meals.sumOf { it.calories }

        binding.cardNoProfile.isVisible = profile == null
        binding.cardRing.isVisible = profile != null
        if (profile != null) showRing(eaten, profile.dailyGoal)

        showWater(water, waterGoal(profile))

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

    private fun waterGoal(profile: Profile?): Int {
        if (profile == null) return DEFAULT_WATER_GOAL
        return (profile.weightKg * WATER_PER_KG / 100.0).roundToInt() * 100
    }

    private fun showWater(total: Int, goal: Int) {
        binding.textWaterAmount.text = total.toString()
        binding.textWaterDetail.text = if (total >= goal) {
            getString(R.string.water_done)
        } else {
            getString(R.string.water_detail, total / GLASS_ML, goal)
        }
        binding.progressWater.max = goal
        binding.progressWater.setProgressCompat(min(total, goal), true)
        binding.buttonWaterUndo.isEnabled = total > 0
    }

    private fun addWater() {
        val dao = AppDatabase.getInstance(requireContext().applicationContext).waterDao()
        val entry = WaterEntry(
            amountMl = GLASS_ML,
            date = DateUtils.today(),
            timestamp = System.currentTimeMillis()
        )
        lifecycleScope.launch { dao.insert(entry) }
    }

    private fun undoWater() {
        val dao = AppDatabase.getInstance(requireContext().applicationContext).waterDao()
        lifecycleScope.launch { dao.deleteLast(DateUtils.today()) }
    }

    private fun setupSwipeToDelete() {
        val context = requireContext()
        val density = resources.displayMetrics.density
        val radius = 18 * density
        val iconSize = (24 * density).roundToInt()
        val iconMargin = (20 * density).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = color(androidx.appcompat.R.attr.colorError)
        }
        val icon = ContextCompat.getDrawable(context, R.drawable.ic_delete)?.mutate()?.apply {
            setTint(color(MaterialR.attr.colorOnError))
        }

        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                deleteMeal(mealAdapter.currentList[position])
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val item = viewHolder.itemView
                if (dX < 0) {
                    val rect = RectF(
                        item.left.toFloat(),
                        item.top.toFloat(),
                        item.right.toFloat(),
                        item.bottom.toFloat()
                    )
                    c.drawRoundRect(rect, radius, radius, paint)

                    icon?.let {
                        val top = item.top + (item.height - iconSize) / 2
                        val right = item.right - iconMargin
                        it.setBounds(right - iconSize, top, right, top + iconSize)
                        it.draw(c)
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        ItemTouchHelper(callback).attachToRecyclerView(binding.listMeals)
    }

    private fun deleteMeal(meal: Meal) {
        val dao = AppDatabase.getInstance(requireContext().applicationContext).mealDao()
        lifecycleScope.launch { dao.delete(meal) }

        Snackbar.make(binding.root, R.string.today_meal_deleted, Snackbar.LENGTH_LONG)
            .setAnchorView(requireActivity().findViewById<View>(R.id.bottom_nav))
            .setAction(R.string.today_undo) { lifecycleScope.launch { dao.insert(meal) } }
            .show()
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

    companion object {
        private const val GLASS_ML = 250
        private const val WATER_PER_KG = 35
        private const val DEFAULT_WATER_GOAL = 2000
    }
}