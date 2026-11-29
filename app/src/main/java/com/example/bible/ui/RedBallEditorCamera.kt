package com.example.bible.ui

import com.example.bible.games.RedBallDraft
import kotlin.math.min

internal const val EDITOR_VIEW_ROWS = 14f

/** Дальше этого отдалять нельзя: сетка ещё читается, сцена не схлопывается в точку. */
internal const val EDITOR_ZOOM_MIN = 0.08f

/** Ближе этого клетка уже крупнее пальца, ставить предметы неудобно. */
internal const val EDITOR_ZOOM_MAX = 3.2f

/** Шаг кнопок «+» и «−». */
internal const val EDITOR_ZOOM_STEP = 1.28f

internal data class EditorCamRange(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
)

internal data class EditorBounds(val l: Float, val t: Float, val r: Float, val b: Float)

internal data class EditorFit(val zoom: Float, val camX: Float, val camY: Float)

/** Базовый кадр: по высоте холста умещается [EDITOR_VIEW_ROWS] рядов. Зум 1. */
internal fun editorScale(heightPx: Float, cell: Float): Float {
    if (heightPx <= 1f || cell <= 1f) return 1f
    return heightPx / (EDITOR_VIEW_ROWS * cell)
}

internal fun editorZoomClamped(zoom: Float): Float = zoom.coerceIn(EDITOR_ZOOM_MIN, EDITOR_ZOOM_MAX)

/** Пиксели экрана на одну мировую единицу с учётом зума. */
internal fun editorWorldScale(heightPx: Float, cell: Float, zoom: Float): Float {
    return editorScale(heightPx, cell) * editorZoomClamped(zoom)
}

/**
 * Мир под точкой экрана [focusX]/[focusY] остаётся на месте, когда масштаб меняется
 * с [oldScale] на [newScale].
 */
internal fun cameraAfterZoom(
    camX: Float,
    camY: Float,
    focusX: Float,
    focusY: Float,
    oldScale: Float,
    newScale: Float,
): Pair<Float, Float> {
    if (oldScale <= 1e-4f || newScale <= 1e-4f) return camX to camY
    val worldX = focusX / oldScale + camX
    val worldY = focusY / oldScale + camY
    return (worldX - focusX / newScale) to (worldY - focusY / newScale)
}

/** Камеру можно увести за край нарисованного: туда и ставят новые клетки, мир растёт. */
internal fun editorCamRange(
    widthPx: Float,
    heightPx: Float,
    draft: RedBallDraft,
    zoom: Float = 1f,
): EditorCamRange {
    val cell = draft.cell
    val scale = editorWorldScale(heightPx, cell, zoom)
    val viewW = if (scale <= 1e-4f) cell else widthPx / scale
    val viewH = if (scale <= 1e-4f) EDITOR_VIEW_ROWS * cell else heightPx / scale
    val margin = cell * 8f
    var left = 0f
    var top = 0f
    var right = draft.cols * cell
    var bottom = draft.rows * cell
    if (draft.pieces.isNotEmpty()) {
        left = draft.pieces.minOf { it.c * cell }
        top = draft.pieces.minOf { it.r * cell }
        right = draft.pieces.maxOf { (it.c + it.w) * cell }
        bottom = draft.pieces.maxOf { (it.r + it.h) * cell }
    }
    return EditorCamRange(
        minX = axisMin(left - margin, right + margin, viewW),
        maxX = axisMax(left - margin, right + margin, viewW),
        minY = axisMin(top - margin, bottom + margin, viewH),
        maxY = axisMax(top - margin, bottom + margin, viewH),
    )
}

internal fun editorContentBounds(draft: RedBallDraft): EditorBounds {
    val cell = draft.cell
    if (draft.pieces.isEmpty()) {
        return EditorBounds(0f, 0f, draft.cols * cell, draft.rows * cell)
    }
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY
    for (piece in draft.pieces) {
        val l = piece.c * cell
        val t = piece.r * cell
        val r = (piece.c + piece.w) * cell
        val b = (piece.r + piece.h) * cell
        if (l < left) left = l
        if (t < top) top = t
        if (r > right) right = r
        if (b > bottom) bottom = b
    }
    return EditorBounds(left, top, right, bottom)
}

/** Зум и камера, при которых вся сцена помещается в холст. Маленькая сцена не раздувается сверх [EDITOR_ZOOM_MAX]. */
internal fun editorFitScene(
    widthPx: Float,
    heightPx: Float,
    cell: Float,
    bounds: EditorBounds,
): EditorFit {
    val base = editorScale(heightPx, cell)
    val margin = cell * 2f
    val contentW = (bounds.r - bounds.l).coerceAtLeast(cell) + margin * 2f
    val contentH = (bounds.b - bounds.t).coerceAtLeast(cell) + margin * 2f
    val viewAt1W = if (base <= 1e-4f) contentW else widthPx / base
    val viewAt1H = if (base <= 1e-4f) contentH else heightPx / base
    val zoom = editorZoomClamped(min(viewAt1W / contentW, viewAt1H / contentH))
    val scale = base * zoom
    val viewW = if (scale <= 1e-4f) contentW else widthPx / scale
    val viewH = if (scale <= 1e-4f) contentH else heightPx / scale
    return EditorFit(
        zoom = zoom,
        camX = (bounds.l + bounds.r) / 2f - viewW / 2f,
        camY = (bounds.t + bounds.b) / 2f - viewH / 2f,
    )
}

/**
 * Шаг сетки в клетках. На экране между линиями остаётся хотя бы ~14 пикселей,
 * иначе при отдалении сетка сливается в белую пелену.
 */
internal fun editorGridStride(cell: Float, scale: Float): Int {
    val spacing = cell * scale
    if (spacing >= 14f || spacing <= 0f) return 1
    var stride = 1
    while (stride < 256 && spacing * stride < 14f) stride *= 2
    return stride
}

internal fun editorGridStart(min: Int, stride: Int): Int {
    if (stride <= 1) return min
    return min - Math.floorMod(min, stride)
}

internal fun overlapsView(
    l: Float,
    t: Float,
    r: Float,
    b: Float,
    viewL: Float,
    viewT: Float,
    viewR: Float,
    viewB: Float,
): Boolean = r >= viewL && l <= viewR && b >= viewT && t <= viewB

/** Если кадр шире сцены, камера одна — сцена по центру. Иначе можно ездить от края до края. */
private fun axisMin(spanStart: Float, spanEnd: Float, view: Float): Float {
    val span = spanEnd - spanStart
    return if (view >= span) spanStart - (view - span) / 2f else spanStart
}

private fun axisMax(spanStart: Float, spanEnd: Float, view: Float): Float {
    val span = spanEnd - spanStart
    return if (view >= span) spanStart - (view - span) / 2f else spanEnd - view
}
