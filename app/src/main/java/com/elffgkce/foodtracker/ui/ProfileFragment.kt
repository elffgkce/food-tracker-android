package com.elffgkce.foodtracker.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.AppDatabase
import com.elffgkce.foodtracker.data.CalorieCalculator
import com.elffgkce.foodtracker.data.Profile
import com.elffgkce.foodtracker.databinding.FragmentProfileBinding
import com.elffgkce.foodtracker.databinding.ItemActivityLevelBinding
import com.elffgkce.foodtracker.reminder.ReminderScheduler
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt
import com.google.android.material.R as MaterialR

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val activityItems = mutableListOf<ItemActivityLevelBinding>()
    private var selectedActivity = 1
    private var pendingMealReminder: Boolean? = null

    private val activityIcons = intArrayOf(
        R.drawable.ic_activity_sedentary,
        R.drawable.ic_activity_light,
        R.drawable.ic_activity_moderate,
        R.drawable.ic_activity_active,
        R.drawable.ic_activity_extra
    )

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val isMeal = pendingMealReminder ?: return@registerForActivityResult
            pendingMealReminder = null
            if (granted) {
                applyReminder(isMeal, true)
            } else {
                if (isMeal) binding.switchMeal.isChecked = false else binding.switchWater.isChecked = false
                Toast.makeText(requireContext(), R.string.reminders_permission_denied, Toast.LENGTH_LONG).show()
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        binding.inputAge.doOnTextChanged { _, _, _, _ -> binding.layoutAge.error = null }
        binding.inputHeight.doOnTextChanged { _, _, _, _ -> binding.layoutHeight.error = null }
        binding.inputWeight.doOnTextChanged { _, _, _, _ -> binding.layoutWeight.error = null }

        setupActivityList()
        setupReminders()
        binding.buttonSave.setOnClickListener { saveProfile() }
        loadProfile()
    }

    private fun setupReminders() {
        val context = requireContext()
        binding.switchMeal.isChecked = ReminderScheduler.isMealEnabled(context)
        binding.switchWater.isChecked = ReminderScheduler.isWaterEnabled(context)

        binding.switchMeal.setOnCheckedChangeListener { _, checked -> onReminderToggled(true, checked) }
        binding.switchWater.setOnCheckedChangeListener { _, checked -> onReminderToggled(false, checked) }
    }

    private fun onReminderToggled(isMeal: Boolean, checked: Boolean) {
        if (!checked) {
            applyReminder(isMeal, false)
            return
        }
        if (needsNotificationPermission()) {
            pendingMealReminder = isMeal
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            applyReminder(isMeal, true)
        }
    }

    private fun needsNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED

    private fun applyReminder(isMeal: Boolean, enabled: Boolean) {
        val context = requireContext().applicationContext
        if (isMeal) {
            ReminderScheduler.setMealEnabled(context, enabled)
        } else {
            ReminderScheduler.setWaterEnabled(context, enabled)
        }
    }

    private fun setupActivityList() {
        val titles = resources.getStringArray(R.array.activity_levels)
        val descriptions = resources.getStringArray(R.array.activity_descriptions)
        activityItems.clear()
        binding.activityList.removeAllViews()

        titles.forEachIndexed { index, title ->
            val item = ItemActivityLevelBinding.inflate(layoutInflater, binding.activityList, true)
            item.icon.setImageResource(activityIcons[index])
            item.title.text = title
            item.description.text = descriptions[index]
            item.root.setOnClickListener { selectActivity(index) }
            activityItems += item
        }
        selectActivity(selectedActivity)
    }

    private fun selectActivity(level: Int) {
        selectedActivity = level
        val density = resources.displayMetrics.density

        activityItems.forEachIndexed { index, item ->
            val selected = index == level
            val card = item.root

            card.setCardBackgroundColor(
                color(card, if (selected) MaterialR.attr.colorPrimaryContainer else MaterialR.attr.colorSurfaceContainer)
            )
            card.strokeColor = color(
                card,
                if (selected) androidx.appcompat.R.attr.colorPrimary else MaterialR.attr.colorOutlineVariant
            )
            card.strokeWidth = ((if (selected) 2 else 1) * density).roundToInt()

            val titleColor = color(card, if (selected) MaterialR.attr.colorOnPrimaryContainer else MaterialR.attr.colorOnSurface)
            val subColor = color(card, if (selected) MaterialR.attr.colorOnPrimaryContainer else MaterialR.attr.colorOnSurfaceVariant)
            item.title.setTextColor(titleColor)
            item.description.setTextColor(subColor)
            ImageViewCompat.setImageTintList(item.icon, ColorStateList.valueOf(subColor))
            item.check.visibility = if (selected) View.VISIBLE else View.INVISIBLE
        }
    }

    private fun loadProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = AppDatabase.getInstance(requireContext()).profileDao().get() ?: return@launch
            binding.inputAge.setText(profile.age.toString())
            binding.inputHeight.setText(profile.heightCm.toString())
            binding.inputWeight.setText(formatWeight(profile.weightKg))
            binding.toggleGender.check(if (profile.isMale) R.id.button_male else R.id.button_female)
            selectActivity(profile.activityLevel)
            showResult(profile)
        }
    }

    private fun saveProfile() {
        val age = binding.inputAge.text.toString().trim().toIntOrNull()
        val height = binding.inputHeight.text.toString().trim().toIntOrNull()
        val weight = binding.inputWeight.text.toString().trim().replace(',', '.').toDoubleOrNull()

        val ageInvalid = age == null || age !in 10..100
        val heightInvalid = height == null || height !in 100..250
        val weightInvalid = weight == null || weight !in 30.0..300.0

        binding.layoutAge.error = if (ageInvalid) getString(R.string.error_age) else null
        binding.layoutHeight.error = if (heightInvalid) getString(R.string.error_height) else null
        binding.layoutWeight.error = if (weightInvalid) getString(R.string.error_weight) else null

        if (age == null || height == null || weight == null ||
            ageInvalid || heightInvalid || weightInvalid
        ) return

        val isMale = binding.toggleGender.checkedButtonId == R.id.button_male
        val goal = CalorieCalculator.dailyGoal(age, height, weight, isMale, selectedActivity)

        val profile = Profile(
            age = age,
            heightCm = height,
            weightKg = weight,
            isMale = isMale,
            activityLevel = selectedActivity,
            dailyGoal = goal
        )

        hideKeyboard()
        viewLifecycleOwner.lifecycleScope.launch {
            AppDatabase.getInstance(requireContext()).profileDao().save(profile)
            showResult(profile)
            Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showResult(profile: Profile) {
        val bmr = CalorieCalculator
            .bmr(profile.age, profile.heightCm, profile.weightKg, profile.isMale)
            .roundToInt()
        val bmi = CalorieCalculator.bmi(profile.heightCm, profile.weightKg)
        val bmiText = String.format(Locale.forLanguageTag("tr"), "%.1f", bmi)
        val bmiCategory = resources.getStringArray(R.array.bmi_categories)[CalorieCalculator.bmiCategory(bmi)]
        val titles = resources.getStringArray(R.array.activity_levels)

        binding.textGoalValue.text = profile.dailyGoal.toString()
        binding.textGoalHint.isVisible = false
        binding.chipRow.isVisible = true
        binding.textBmrChip.text = getString(R.string.profile_bmr_chip, bmr)
        binding.textActivityChip.text = titles[profile.activityLevel]
        binding.textBmiChip.text = getString(R.string.profile_bmi_chip, bmiText, bmiCategory)
    }

    private fun hideKeyboard() {
        val root = view ?: return
        root.clearFocus()
        WindowCompat.getInsetsController(requireActivity().window, root)
            .hide(WindowInsetsCompat.Type.ime())
    }

    private fun color(view: View, attr: Int): Int = MaterialColors.getColor(view, attr)

    private fun formatWeight(kg: Double): String =
        if (kg % 1.0 == 0.0) kg.toInt().toString() else kg.toString()

    override fun onDestroyView() {
        super.onDestroyView()
        activityItems.clear()
        _binding = null
    }
}