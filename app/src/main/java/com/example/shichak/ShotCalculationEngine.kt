package com.example.shichak

import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.sqrt

data class ShotPath(
    val targetBallId: Int,
    val ghostBall: PointF,
    val cuePath: List<PointF>,
    val targetPath: List<PointF>,
    val pocket: PoolPocket?,
    val angleDegrees: Float,
    val score: Float,
    val valid: Boolean
)

class ShotCalculationEngine {

    fun calculate(
        frame: BallDetectionFrame,
        table: PoolTable
    ): List<ShotPath> {

        if (!table.detected || frame.cueBall == null) {
            return emptyList()
        }

        val cue = frame.cueBall
        val targets = frame.validBalls.filter {
            it.id != cue.id && it.radius > 0f
        }

        val results = mutableListOf<ShotPath>()

        for (target in targets) {
            val pockets = table.pockets

            for (pocket in pockets) {
                val path = calculateShot(
                    cue,
                    target,
                    pocket,
                    targets,
                    table.bounds
                )

                if (path != null) {
                    results.add(path)
                }
            }
        }

        return results.sortedByDescending { it.score }
    }

    private fun calculateShot(
        cue: PoolBall,
        target: PoolBall,
        pocket: PoolPocket,
        allBalls: List<PoolBall>,
        bounds: RectF
    ): ShotPath? {

        val targetToPocket = normalize(
            pocket.center.x - target.center.x,
            pocket.center.y - target.center.y
        ) ?: return null

        val diameter = cue.radius + target.radius

        val ghost = PointF(
            target.center.x - targetToPocket.x * diameter,
            target.center.y - targetToPocket.y * diameter
        )

        val cueDirection = normalize(
            ghost.x - cue.center.x,
            ghost.y - cue.center.y
        ) ?: return null

        val targetDirection = targetToPocket

        if (!inside(bounds, ghost)) return null

        val cueDistance = distance(cue.center, ghost)
        val targetDistance = distance(
            target.center,
            pocket.center
        )

        if (cueDistance < 1f || targetDistance < 1f) {
            return null
        }

        if (isBlocked(
                cue.center, ghost, allBalls,
                cue.id, target.id
            )
        ) return null

        if (isBlocked(
                target.center, pocket.center, allBalls,
                target.id, cue.id
            )
        ) return null

        val angle = angleBetween(
            cueDirection,
            targetDirection
        )

        val score = (
            100f -
            angle * 0.5f -
            cueDistance * 0.03f -
            targetDistance * 0.02f
        ).coerceIn(0f, 100f)

        return ShotPath(
            targetBallId = target.id,
            ghostBall = ghost,
            cuePath = listOf(
                PointF(cue.center.x, cue.center.y),
                ghost
            ),
            targetPath = listOf(
                PointF(target.center.x, target.center.y),
                pocket.center
            ),
            pocket = pocket,
            angleDegrees = angle,
            score = score,
            valid = true
        )
    }

    private fun isBlocked(
        start: PointF,
        end: PointF,
        balls: List<PoolBall>,
        ignoredId1: Int,
        ignoredId2: Int
    ): Boolean {

        for (ball in balls) {
            if (ball.id == ignoredId1 ||
                ball.id == ignoredId2
            ) continue

            val d = distanceToSegment(
                ball.center, start, end
            )

            if (d < ball.radius * 1.8f) {
                return true
            }
        }

        return false
    }

    private fun distanceToSegment(
        p: PointF,
        a: PointF,
        b: PointF
    ): Float {

        val dx = b.x - a.x
        val dy = b.y - a.y

        val lengthSquared = dx * dx + dy * dy

        if (lengthSquared == 0f) {
            return distance(p, a)
        }

        val t = (
            ((p.x - a.x) * dx +
            (p.y - a.y) * dy) / lengthSquared
        ).coerceIn(0f, 1f)

        val closest = PointF(
            a.x + t * dx,
            a.y + t * dy
        )

        return distance(p, closest)
    }

    private fun normalize(x: Float, y: Float): PointF? {
        val length = sqrt(x * x + y * y)

        if (length < 0.0001f) return null

        return PointF(x / length, y / length)
    }

    private fun distance(a: PointF, b: PointF): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y

        return sqrt(dx * dx + dy * dy)
    }

    private fun angleBetween(a: PointF, b: PointF): Float {
        val dot = (a.x * b.x + a.y * b.y)
            .coerceIn(-1f, 1f)

        return Math.toDegrees(
            kotlin.math.acos(dot).toDouble()
        ).toFloat()
    }

    private fun inside(bounds: RectF, point: PointF): Boolean {
        return point.x in bounds.left..bounds.right &&
            point.y in bounds.top..bounds.bottom
    }
}
