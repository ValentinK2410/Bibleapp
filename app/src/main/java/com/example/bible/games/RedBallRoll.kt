package com.example.bible.games

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Насколько повернуть лицо за шаг.
 * Положительная скорость вправо крутит мяч по часовой: точка наверху уходит вправо,
 * глаза обходят шар. На земле считается весь путь (в том числе по горке),
 * в воздухе — только горизонталь, чтобы падение не раскручивало лицо.
 */
internal fun rollAngleDelta(
    vx: Float,
    vy: Float,
    grounded: Boolean,
    radius: Float,
    dt: Float,
): Float {
    if (radius <= 1f || dt == 0f) return 0f
    val sign = when {
        vx > 0.5f -> 1f
        vx < -0.5f -> -1f
        else -> 0f
    }
    if (sign == 0f) return 0f
    val speed = if (grounded) hypot(vx, vy) else abs(vx)
    return sign * speed * dt / radius
}

/**
 * Поворот точки вокруг центра мяча. Ось Y вниз, положительный угол — по часовой.
 * Так же крутится [androidx.compose.ui.graphics.drawscope.rotate].
 */
internal fun rotateRoll(x: Float, y: Float, angleRad: Float): Pair<Float, Float> {
    val c = cos(angleRad)
    val s = sin(angleRad)
    return (x * c - y * s) to (x * s + y * c)
}
