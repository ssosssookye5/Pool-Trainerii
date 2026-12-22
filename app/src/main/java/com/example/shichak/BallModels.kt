
package com.example.shichak

import android.graphics.PointF
import android.graphics.RectF

enum class BallType {
    CUE,
    SOLID,
    STRIPE,
    EIGHT,
    UNKNOWN
}

data class PoolBall(
    val id: Int,
    val center: PointF,
    val radius: Float,
    val type: BallType = BallType.UNKNOWN,
    val number: Int? = null,
    val confidence: Float = 0f
) {
    val left: Float get() = center.x - radius
    val right: Float get() = center.x + radius
    val top: Float get() = center.y - radius
    val bottom: Float get() = center.y + radius

    fun bounds(): RectF =
        RectF(left, top, right, bottom)

    fun isValid(): Boolean =
        radius > 0f &&
        center.x.isFinite() &&
        center.y.isFinite() &&
        radius.isFinite() &&
        confidence in 0f..1f
}

data class BallDetectionFrame(
    val balls: List<PoolBall>,
    val timestamp: Long,
    val imageWidth: Int,
    val imageHeight: Int,
    val detectionSuccessful: Boolean
) {
    val cueBall: PoolBall?
        get() = balls.firstOrNull { it.type == BallType.CUE }

    val validBalls: List<PoolBall>
        get() = balls.filter { it.isValid() }

    fun getBallById(id: Int): PoolBall? =
        balls.firstOrNull { it.id == id }
}
