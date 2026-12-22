
package com.example.shichak

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.abs

data class PoolPocket(
    val id: Int,
    val center: PointF,
    val radius: Float
)

data class PoolTable(
    val bounds: RectF,
    val pockets: List<PoolPocket>,
    val confidence: Float,
    val detected: Boolean
)

class TableDetectionEngine {

    fun detect(bitmap: Bitmap): PoolTable {
        if (bitmap.isRecycled ||
            bitmap.width < 100 ||
            bitmap.height < 100
        ) {
            return emptyTable()
        }

        val width = bitmap.width
        val height = bitmap.height

        val sampleStep = 3
        val colors = IntArray(width * height)

        bitmap.getPixels(
            colors, 0, width,
            0, 0, width, height
        )

        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1

        for (y in 0 until height step sampleStep) {
            for (x in 0 until width step sampleStep) {
                val color = colors[y * width + x]

                if (isTableColor(color)) {
                    minX = minOf(minX, x)
                    minY = minOf(minY, y)
                    maxX = maxOf(maxX, x)
                    maxY = maxOf(maxY, y)
                }
            }
        }

        if (maxX <= minX || maxY <= minY) {
            return emptyTable()
        }

        val bounds = RectF(
            minX.toFloat(),
            minY.toFloat(),
            maxX.toFloat(),
            maxY.toFloat()
        )

        val pockets = createPocketCandidates(bounds)

        return PoolTable(
            bounds = bounds,
            pockets = pockets,
            confidence = 0.25f,
            detected = false
        )
    }

    private fun isTableColor(color: Int): Boolean {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)

        val greenTable =
            g > r * 1.12f &&
            g > b * 0.85f &&
            g in 45..210

        val blueTable =
            b > r * 1.10f &&
            b > g * 0.80f &&
            b in 45..220

        return greenTable || blueTable
    }

    private fun createPocketCandidates(
        bounds: RectF
    ): List<PoolPocket> {

        val insetX = bounds.width() * 0.015f
        val insetY = bounds.height() * 0.015f

        val left = bounds.left + insetX
        val right = bounds.right - insetX
        val top = bounds.top + insetY
        val bottom = bounds.bottom - insetY
        val middleX = (left + right) / 2f

        val radius = minOf(
            bounds.width(),
            bounds.height()
        ) * 0.025f

        return listOf(
            PoolPocket(1, PointF(left, top), radius),
            PoolPocket(2, PointF(middleX, top), radius),
            PoolPocket(3, PointF(right, top), radius),
            PoolPocket(4, PointF(left, bottom), radius),
            PoolPocket(5, PointF(middleX, bottom), radius),
            PoolPocket(6, PointF(right, bottom), radius)
        )
    }

    private fun emptyTable() = PoolTable(
        bounds = RectF(),
        pockets = emptyList(),
        confidence = 0f,
        detected = false
    )
}
