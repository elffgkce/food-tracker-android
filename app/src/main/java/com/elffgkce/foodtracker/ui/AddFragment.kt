package com.elffgkce.foodtracker.ui

import android.content.ActivityNotFoundException
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.AppDatabase
import com.elffgkce.foodtracker.data.DateUtils
import com.elffgkce.foodtracker.data.FoodInfo
import com.elffgkce.foodtracker.data.Meal
import com.elffgkce.foodtracker.data.NutritionRepository
import com.elffgkce.foodtracker.databinding.FragmentAddBinding
import com.elffgkce.foodtracker.databinding.ItemProbabilityBinding
import com.elffgkce.foodtracker.ml.FoodRecognizer
import com.elffgkce.foodtracker.ml.ImageLoader
import com.elffgkce.foodtracker.ml.Prediction
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt
import com.google.android.material.R as MaterialR

class AddFragment : Fragment(R.layout.fragment_add) {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!

    private var photoUri: Uri? = null
    private var pendingCameraUri: Uri? = null
    private var photo: Bitmap? = null
    private var predictions: List<Prediction> = emptyList()
    private var selectedKey: String? = null
    private var manualSelection = false
    private var portionIndex = 1
    private var mealTypeIndex = 3

    private val pickPhoto =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) showPhoto(uri)
        }

    private val takePhoto =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val uri = pendingCameraUri
            if (saved && uri != null) showPhoto(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        photoUri = savedInstanceState?.getString(KEY_PHOTO)?.toUri()
        pendingCameraUri = savedInstanceState?.getString(KEY_CAMERA)?.toUri()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentAddBinding.bind(view)

        binding.buttonGallery.setOnClickListener {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.buttonCamera.setOnClickListener { openCamera() }
        binding.buttonChange.setOnClickListener { showChangeDialog() }
        binding.buttonSave.setOnClickListener { saveMeal() }
        binding.chipGroupMealType.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            mealTypeIndex = MEAL_TYPE_CHIPS.indexOf(id).coerceAtLeast(0)
        }
        binding.togglePortion.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            portionIndex = when (checkedId) {
                R.id.button_small -> 0
                R.id.button_large -> 2
                else -> 1
            }
            renderPortion()
        }

        val restored = photoUri
        if (restored != null) showPhoto(restored) else showEmpty()
    }

    private fun openCamera() {
        val context = requireContext()
        val file = File(context.cacheDir, "camera/meal_${System.currentTimeMillis()}.jpg")
        file.parentFile?.mkdirs()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri

        try {
            takePhoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.add_camera_missing, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showPhoto(uri: Uri) {
        photoUri = uri
        val appContext = requireContext().applicationContext

        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching { ImageLoader.load(appContext, uri) }.getOrNull()
            }

            if (bitmap == null) {
                photoUri = null
                showEmpty()
                Toast.makeText(appContext, R.string.add_photo_error, Toast.LENGTH_SHORT).show()
                return@launch
            }

            photo = bitmap
            binding.imagePhoto.setImageBitmap(bitmap)
            binding.imagePhoto.isVisible = true
            binding.layoutPlaceholder.isVisible = false
            showAnalyzing()

            val result = runCatching { FoodRecognizer.classify(appContext, bitmap) }.getOrNull()
            if (result.isNullOrEmpty()) {
                binding.cardResult.isVisible = false
                Toast.makeText(appContext, R.string.add_model_error, Toast.LENGTH_SHORT).show()
                return@launch
            }

            showResult(result)
        }
    }

    private fun showAnalyzing() {
        binding.cardResult.isVisible = true
        binding.layoutAnalyzing.isVisible = true
        binding.layoutResult.isVisible = false
        binding.cardPortion.isVisible = false
    }

    private fun showResult(result: List<Prediction>) {
        predictions = result
        selectedKey = result.first().label
        manualSelection = false
        portionIndex = 1
        binding.togglePortion.check(R.id.button_medium)
        mealTypeIndex = mealTypeForNow()
        binding.chipGroupMealType.check(MEAL_TYPE_CHIPS[mealTypeIndex])

        binding.layoutAnalyzing.isVisible = false
        binding.layoutResult.isVisible = true
        renderSelection()

        val context = requireContext()
        binding.listProbabilities.removeAllViews()
        result.forEach { prediction ->
            val row = ItemProbabilityBinding.inflate(layoutInflater, binding.listProbabilities, true)
            val value = percent(prediction.confidence)
            row.textName.text = FoodLabels.name(context, prediction.label)
            row.textPercent.text = getString(R.string.add_confidence, value)
            row.progress.max = 100
            row.progress.setProgressCompat(value, true)
        }
    }

    private fun mealTypeForNow(): Int =
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..10 -> 0
            in 11..15 -> 1
            in 16..21 -> 2
            else -> 3
        }

    private fun renderSelection() {
        renderHeader()
        renderPortion()
    }

    private fun renderHeader() {
        val key = selectedKey ?: return
        val top = predictions.firstOrNull() ?: return

        binding.textFoodName.text = FoodLabels.name(requireContext(), key)

        if (manualSelection) {
            binding.textConfidence.text = getString(R.string.add_manual)
            binding.textConfidence.backgroundTintList = null
            binding.textConfidence.setTextColor(color(MaterialR.attr.colorOnPrimaryContainer))
            binding.textLowConfidence.isVisible = false
            return
        }

        val lowConfidence = top.confidence < LOW_CONFIDENCE
        binding.textConfidence.text = getString(R.string.add_confidence, percent(top.confidence))
        binding.textLowConfidence.isVisible = lowConfidence

        if (lowConfidence) {
            binding.textConfidence.backgroundTintList =
                ColorStateList.valueOf(color(MaterialR.attr.colorTertiaryContainer))
            binding.textConfidence.setTextColor(color(MaterialR.attr.colorOnTertiaryContainer))
        } else {
            binding.textConfidence.backgroundTintList = null
            binding.textConfidence.setTextColor(color(MaterialR.attr.colorOnPrimaryContainer))
        }
    }

    private fun currentFood(): FoodInfo? {
        val key = selectedKey ?: return null
        return NutritionRepository.get(requireContext(), key)
    }

    private fun gramsFor(info: FoodInfo): Int =
        (info.portionGrams * PORTION_FACTORS[portionIndex]).roundToInt()

    private fun renderPortion() {
        val context = requireContext()
        val info = currentFood()
        if (info == null) {
            binding.cardPortion.isVisible = false
            return
        }

        val grams = gramsFor(info)
        val calories = info.caloriesFor(grams)

        binding.cardPortion.isVisible = true
        binding.textCalories.text = calories.toString()
        binding.textGrams.text = getString(R.string.portion_detail, grams)

        val healthColor = ContextCompat.getColor(
            context,
            when (info.health) {
                "good" -> R.color.health_good
                "warn" -> R.color.health_warn
                else -> R.color.health_bad
            }
        )
        val titleRes = when (info.health) {
            "good" -> R.string.health_good
            "warn" -> R.string.health_warn
            else -> R.string.health_bad
        }

        binding.layoutHealth.backgroundTintList =
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(healthColor, 40))
        binding.imageHealth.setImageResource(
            if (info.health == "good") R.drawable.ic_health_good else R.drawable.ic_health_alert
        )
        ImageViewCompat.setImageTintList(binding.imageHealth, ColorStateList.valueOf(healthColor))
        binding.textHealthTitle.text = getString(titleRes)
        binding.textHealthTitle.setTextColor(healthColor)
        binding.textAdvice.text = info.advice

        val showAlternative = info.health != "good"
        binding.dividerAlternative.isVisible = showAlternative
        binding.dividerAlternative.setBackgroundColor(ColorUtils.setAlphaComponent(healthColor, 70))
        binding.textAlternative.isVisible = showAlternative
        binding.textAlternative.text = getString(R.string.health_alternative, info.alternative)
    }

    private fun saveMeal() {
        val key = selectedKey ?: return
        val info = currentFood() ?: return
        val appContext = requireContext().applicationContext

        val grams = gramsFor(info)
        val meal = Meal(
            foodKey = key,
            portion = getString(PORTION_LABELS[portionIndex]),
            grams = grams,
            calories = info.caloriesFor(grams),
            health = info.health,
            confidence = predictions.firstOrNull { it.label == key }?.confidence ?: 0f,
            date = DateUtils.today(),
            timestamp = System.currentTimeMillis(),
            mealType = MEAL_TYPE_CODES[mealTypeIndex]
        )

        binding.buttonSave.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            AppDatabase.getInstance(appContext).mealDao().insert(meal)
            Toast.makeText(appContext, R.string.add_saved, Toast.LENGTH_SHORT).show()

            photoUri = null
            pendingCameraUri = null
            showEmpty()
            binding.buttonSave.isEnabled = true

            requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav)
                .selectedItemId = R.id.nav_today
        }
    }

    private fun showChangeDialog() {
        if (predictions.isEmpty()) return
        val context = requireContext()
        val keys = predictions.map { it.label }
        val names = keys.map { FoodLabels.name(context, it) }.toTypedArray()

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.add_choose_food)
            .setSingleChoiceItems(names, keys.indexOf(selectedKey)) { dialog, which ->
                selectedKey = keys[which]
                manualSelection = keys[which] != predictions.first().label
                renderSelection()
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showEmpty() {
        photo = null
        predictions = emptyList()
        selectedKey = null
        manualSelection = false
        binding.imagePhoto.setImageDrawable(null)
        binding.imagePhoto.isVisible = false
        binding.layoutPlaceholder.isVisible = true
        binding.cardResult.isVisible = false
        binding.cardPortion.isVisible = false
    }

    private fun percent(confidence: Float): Int = (confidence * 100).roundToInt()

    private fun color(attr: Int): Int = MaterialColors.getColor(binding.root, attr)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PHOTO, photoUri?.toString())
        outState.putString(KEY_CAMERA, pendingCameraUri?.toString())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_PHOTO = "photo_uri"
        private const val KEY_CAMERA = "camera_uri"
        private const val LOW_CONFIDENCE = 0.9f
        private val PORTION_FACTORS = floatArrayOf(0.7f, 1.0f, 1.4f)
        private val PORTION_LABELS = intArrayOf(
            R.string.portion_small,
            R.string.portion_medium,
            R.string.portion_large
        )
        private val MEAL_TYPE_CODES = arrayOf("breakfast", "lunch", "dinner", "snack")
        private val MEAL_TYPE_CHIPS = intArrayOf(
            R.id.chip_breakfast,
            R.id.chip_lunch,
            R.id.chip_dinner,
            R.id.chip_snack
        )
    }
}