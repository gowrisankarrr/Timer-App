package com.example.timerapp

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class PieChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 32f
        textAlign = Paint.Align.CENTER
        style = Paint.Style.FILL
    }
    private val rectF = RectF()
    private var data = mapOf<String, Int>()

    private val colors = listOf(
        Color.parseColor("#FF6200EE"), // Purple
        Color.parseColor("#FF03DAC5"), // Teal
        Color.parseColor("#FF018786"), // Dark Teal
        Color.parseColor("#FF3700B3"), // Dark Purple
        Color.parseColor("#FFBB86FC"), // Light Purple
        Color.RED, Color.BLUE, Color.GREEN
    )

    fun setData(newData: Map<String, Int>) {
        data = newData
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val total = data.values.sum().toFloat()
        var startAngle = 0f

        val size = Math.min(width, height).toFloat()
        val margin = 60f
        rectF.set(margin, margin, size - margin, size - margin)

        var colorIndex = 0
        data.forEach { (label, value) ->
            if (value <= 0) return@forEach

            val sweepAngle = (value / total) * 360f

            // Draw slice
            paint.color = colors[colorIndex % colors.size]
            canvas.drawArc(rectF, startAngle, sweepAngle, true, paint)

            // Draw label and percentage text inside slice
            if (sweepAngle > 30) {
                val angle = Math.toRadians((startAngle + sweepAngle / 2).toDouble())
                val radius = size / 2.8f
                val x = (width / 2 + Math.cos(angle) * radius).toFloat()
                val y = (height / 2 + Math.sin(angle) * radius).toFloat()

                val percentage = (value / total * 100).toInt()

                // Draw label slightly above center of slice
                canvas.drawText(label, x, y - 10, textPaint)
                // Draw percentage slightly below center of slice
                canvas.drawText("$percentage%", x, y + 30, textPaint)
            }

            startAngle += sweepAngle
            colorIndex++
        }
    }

    fun getColorForIndex(index: Int): Int {
        return colors[index % colors.size]
    }
}
