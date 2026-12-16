package com.elffgkce.foodtracker.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class StackedBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private var parts: List<Pair<Int, Int>> = emptyList()

    fun setTrackColor(color: Int) {
        trackPaint.color = color
        invalidate()
    }

    fun setParts(parts: List<Pair<Int, Int>>) {
        this.parts = parts
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = h / 2

        clipPath.reset()
        clipPath.addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawRect(0f, 0f, w, h, trackPaint)

        val total = parts.sumOf { it.first }
        if (total > 0) {
            var x = 0f
            parts.forEach { (count, color) ->
                if (count == 0) return@forEach
                val partWidth = w * count / total
                paint.color = color
                canvas.drawRect(x, 0f, x + partWidth, h, paint)
                x += partWidth
            }
        }
        canvas.restore()
    }
}