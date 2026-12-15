package com.elffgkce.foodtracker.ml

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object FoodRecognizer {

    private val lock = Mutex()
    private var classifier: FoodClassifier? = null

    suspend fun classify(context: Context, bitmap: Bitmap): List<Prediction> =
        withContext(Dispatchers.Default) {
            lock.withLock {
                val current = classifier
                    ?: FoodClassifier(context.applicationContext).also { classifier = it }
                current.classify(bitmap)
            }
        }
}