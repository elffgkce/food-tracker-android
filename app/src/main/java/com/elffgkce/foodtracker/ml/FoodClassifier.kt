package com.elffgkce.foodtracker.ml

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.exp

data class Prediction(val label: String, val confidence: Float)

class FoodClassifier(context: Context) : AutoCloseable {

    private val labels: List<String> = context.assets.open(LABELS_FILE)
        .bufferedReader(Charsets.UTF_8)
        .useLines { lines -> lines.map { it.trim() }.filter { it.isNotEmpty() }.toList() }

    private val interpreter = Interpreter(loadModel(context))

    fun classify(bitmap: Bitmap): List<Prediction> {
        val input = toInputBuffer(bitmap)
        val output = Array(1) { FloatArray(labels.size) }
        interpreter.run(input, output)

        val probabilities = normalize(output[0])
        return labels.indices
            .map { Prediction(labels[it], probabilities[it]) }
            .sortedByDescending { it.confidence }
    }

    override fun close() {
        interpreter.close()
    }

    private fun toInputBuffer(bitmap: Bitmap): ByteBuffer {
        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            bitmap.config == Bitmap.Config.HARDWARE
        ) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
        val scaled = Bitmap.createScaledBitmap(source, INPUT_SIZE, INPUT_SIZE, true)

        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        scaled.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        val buffer = ByteBuffer
            .allocateDirect(FLOAT_BYTES * INPUT_SIZE * INPUT_SIZE * CHANNELS)
            .order(ByteOrder.nativeOrder())
        for (pixel in pixels) {
            buffer.putFloat(((pixel shr 16) and 0xFF).toFloat())
            buffer.putFloat(((pixel shr 8) and 0xFF).toFloat())
            buffer.putFloat((pixel and 0xFF).toFloat())
        }
        buffer.rewind()
        return buffer
    }

    private fun normalize(scores: FloatArray): FloatArray {
        val looksLikeProbabilities = scores.all { it >= 0f } && abs(scores.sum() - 1f) < 0.01f
        if (looksLikeProbabilities) return scores

        val max = scores.max()
        val exps = scores.map { exp((it - max).toDouble()) }
        val total = exps.sum()
        return FloatArray(scores.size) { (exps[it] / total).toFloat() }
    }

    private fun loadModel(context: Context): ByteBuffer {
        val bytes = context.assets.open(MODEL_FILE).use { it.readBytes() }
        return ByteBuffer.allocateDirect(bytes.size)
            .order(ByteOrder.nativeOrder())
            .apply {
                put(bytes)
                rewind()
            }
    }

    companion object {
        private const val MODEL_FILE = "food_model.tflite"
        private const val LABELS_FILE = "labels.txt"
        private const val INPUT_SIZE = 224
        private const val CHANNELS = 3
        private const val FLOAT_BYTES = 4
    }
}