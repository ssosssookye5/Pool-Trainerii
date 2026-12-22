
package com.example.shichak

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PointF
import kotlin.math.sqrt

/**
 * Detects circular pool-ball candidates from a screenshot.
 *
 * This is a first-stage image detector. It does not claim
 * game-ready accuracy until calibrated and tested.
 */
class BallDetectionEngine(
    private val minRadius: Int = 7,
    private val maxRadius: Int = 40,
    private val sampleStep: Int = 3
) {

    fun detect(bitmap: Bitmap): BallDetectionFrame {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return emptyFrame(bitmap.width, bitmap.height)
        }

        val width = bitmap.width
        val height = bitmap.height

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val candidates = mutableListOf<PoolBall>()

        val startX = maxOf(minRadius, maxRadius)
        val startY = maxOf(minRadius, maxRadius)

        for (y in startY until height - maxRadius step sampleStep) {
            for (x in startX until width - maxRadius step sampleStep) {

                val color = pixels[y * width + x]

                if (!isBallLikeColor(color)) continue

                val radius = estimateRadius(
                    pixels, width, height, x, y
                ) ?: continue

                if (radius !in minRadius..maxRadius) continue

                val center = PointF(x.toFloat(), y.toFloat())

                if (candidates.any {
                    distance(it.center, center) < it.radius * 1.5f
                }) continue

                val classification = classify(
                    pixels, width, height, x, y, radius
                )

                candidates.add(
                    PoolBall(
                        id = candidates.size + 1,
                        center = center,
                        radius = radius.toFloat(),
                        type = classification,
                        confidence = 0.50f
                    )
                )
            }
        }

        return BallDetectionFrame(
            balls = candidates,
            timestamp = System.currentTimeMillis(),
            imageWidth = width,
            imageHeight = height,
            detectionSuccessful = candidates.isNotEmpty()
        )
    }

    private fun isBallLikeColor(color: Int): Boolean {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)

        val brightest = maxOf(r, g, b)
        val darkest = minOf(r, g, b)

        return brightest > 135 && brightest - darkest > 18
    }

    private fun estimateRadius(
        pixels: IntArray,
        width: Int,
        height: Int,
        cx: Int,
        cy: Int
    ): Int? {
        val centerColor = pixels[cy * width + cx]
        var radius = 0

        for (r in 2..maxRadius) {
            val positions = arrayOf(
                cx + r to cy,
                cx - r to cy,
                cx to cy + r,
                cx to cy - r
            )

            if (positions.any {
                it.first !in 0 until width ||
                it.second !in 0 until height
            }) break

            val similar = positions.count { (x, y) ->
                colorDistance(
                    centerColor,
                    pixels[y * width + x]
                ) < 75
            }

            if (similar >= 3) {
                radius = r
            } else if (radius > 0) {
                break
            }
        }

        return radius.takeIf { it >= minRadius }
    }

    private fun classify(
        pixels: IntArray,
        width: Int,
        height: Int,
        cx: Int,
        cy: Int,
        radius: Int
    ): BallType {
        var whitePixels = 0
        var totalPixels = 0

        val range = maxOf(2, radius / 2)

        for (y in cy - range..cy + range) {
            for (x in cx - range..cx + range) {
                if (x !in 0 until width ||
                    y !in 0 until height
                ) continue

                val color = pixels[y * width + x]

                if (
                    Color.red(color) > 195 &&
                    Color.green(color) > 195 &&
                    Color.blue(color) > 195
                ) {
                    whitePixels++
                }

                totalPixels++
            }
        }

        val whiteRatio = if (totalPixels == 0) 0f
        else whitePixels.toFloat() / totalPixels

        return if (whiteRatio > 0.72f) {
            BallType.CUE
        } else {
            BallType.UNKNOWN
        }
    }

    private fun colorDistance(a: Int, b: Int): Int {
        return kotlin.math.abs(Color.red(a) - Color.red(b)) +
            kotlin.math.abs(Color.green(a) - Color.green(b)) +
            kotlin.math.abs(Color.blue(a) - Color.blue(b))
    }

    private fun distance(a: PointF, b: PointF): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun emptyFrame(
        width: Int,
        height: Int
    ) = BallDetectionFrame(
        balls = emptyList(),
        timestamp = System.currentTimeMillis(),
        imageWidth = width,
        imageHeight = height,
        detectionSuccessful = false
    )
}
