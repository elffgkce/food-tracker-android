package com.elffgkce.foodtracker.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.max
import kotlin.math.min

class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val goalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        pathEffect = DashPathEffect(floatArrayOf(6 * density, 5 * density), 0f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics)
    }
    private val rect = RectF()
    private val goalPath = Path()

    private var values: List<Int> = emptyList()
    private var labels: List<String> = emptyList()
    private var goal = 0
    private var barColor = 0
    private var overColor = 0
    private var labelColor = 0
    private var todayLabelColor = 0
    private var progress = 1f
    private var animator: ValueAnimator? = null

    fun setColors(bar: Int, over: Int, goalLine: Int, empty: Int, label: Int, labelToday: Int) {
        barColor = bar
        overColor = over
        goalPaint.color = goalLine
        emptyPaint.color = empty
        labelColor = label
        todayLabelColor = labelToday
        invalidate()
    }

    fun setData(values: List<Int>, labels: List<String>, goal: Int) {
        this.values = values
        this.labels = labels
        this.goal = goal

        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 600
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val labelArea = labelPaint.textSize + 10 * density
        val chartTop = 8 * density
        val chartBottom = height - labelArea
        val chartHeight = chartBottom - chartTop
        val slot = width.toFloat() / values.size
        val barWidth = min(slot * 0.55f, 32 * density)
        val radius = min(barWidth / 2, 8 * density)
        val maxValue = max(max(values.maxOrNull() ?: 0, goal), 1) * 1.15f

        values.forEachIndexed { index, value ->
            val centerX = slot * index + slot / 2
            val left = centerX - barWidth / 2
            val right = centerX + barWidth / 2

            if (value <= 0) {
                rect.set(left, chartBottom - 4 * density, right, chartBottom)
                canvas.drawRoundRect(rect, 2 * density, 2 * density, emptyPaint)
            } else {
                val barHeight = max(chartHeight * value / maxValue * progress, 4 * density)
                rect.set(left, chartBottom - barHeight, right, chartBottom)
                barPaint.color = if (goal > 0 && value > goal) overColor else barColor
                canvas.drawRoundRect(rect, radius, radius, barPaint)
            }

            val isToday = index == values.lastIndex
            labelPaint.color = if (isToday) todayLabelColor else labelColor
            labelPaint.typeface = if (isToday) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            canvas.drawText(labels.getOrElse(index) { "" }, centerX, height - labelPaint.descent() - 2 * density, labelPaint)
        }

        if (goal > 0) {
            val y = chartBottom - chartHeight * goal / maxValue
            goalPath.reset()
            goalPath.moveTo(0f, y)
            goalPath.lineTo(width.toFloat(), y)
            canvas.drawPath(goalPath, goalPaint)
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}