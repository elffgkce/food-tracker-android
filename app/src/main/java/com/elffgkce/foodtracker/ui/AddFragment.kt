package com.elffgkce.foodtracker.ui

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.databinding.FragmentAddBinding
import com.elffgkce.foodtracker.ml.ImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AddFragment : Fragment(R.layout.fragment_add) {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!

    private var photoUri: Uri? = null
    private var pendingCameraUri: Uri? = null
    private var photo: Bitmap? = null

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
        }
    }

    private fun showEmpty() {
        photo = null
        binding.imagePhoto.setImageDrawable(null)
        binding.imagePhoto.isVisible = false
        binding.layoutPlaceholder.isVisible = true
    }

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
    }
}