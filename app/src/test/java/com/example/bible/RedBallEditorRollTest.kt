package com.example.bible

import com.example.bible.games.RedBallDraft
import com.example.bible.games.RedBallPieceKind
import com.example.bible.games.RedBallScene
import com.example.bible.games.RedBallSim
import com.example.bible.games.rollAngleDelta
import com.example.bible.games.rotateRoll
import com.example.bible.ui.EDITOR_ZOOM_MAX
import com.example.bible.ui.EDITOR_ZOOM_MIN
import com.example.bible.ui.cameraAfterZoom
import com.example.bible.ui.editorCamRange
import com.example.bible.ui.editorContentBounds
import com.example.bible.ui.editorFitScene
import com.example.bible.ui.editorGridStride
import com.example.bible.ui.editorWorldScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot

class RedBallEditorRollTest {

    @Test
    fun customScenePlacesPastTheOldPieceCap() {
        var draft = RedBallDraft.fresh("Без лимита")
        val before = draft.pieces.size
        repeat(1000) { index ->
            draft = draft.withPlaced(RedBallPieceKind.STAR, 80 + index, -40, false)
        }
        assertEquals(before + 1000, draft.pieces.size)
        val far = draft.withPlaced(RedBallPieceKind.SPIKE, 2000, 2000, false)
        assertTrue(far.pieces.any { it.kind == RedBallPieceKind.SPIKE && it.c == 2000 && it.r == 2000 })
        val parsed = RedBallDraft.fromJson(far.toJson())
        assertTrue(parsed!!.pieces.any { it.c == 2000 && it.r == 2000 })
    }

    @Test
    fun zoomKeepsThePointUnderTheFinger() {
        val scale = editorWorldScale(560f, 40f, 1f)
        assertEquals(1f, scale, 0.001f)
        assertEquals(2f, editorWorldScale(560f, 40f, 2f), 0.001f)
        assertEquals(EDITOR_ZOOM_MIN, editorWorldScale(560f, 40f, 0.01f) / editorWorldScale(560f, 40f, 1f), 0.001f)

        val camX = 10f
        val camY = 20f
        val focusX = 100f
        val focusY = 50f
        val (nextX, nextY) = cameraAfterZoom(camX, camY, focusX, focusY, oldScale = 1f, newScale = 2f)
        val beforeX = focusX / 1f + camX
        val beforeY = focusY / 1f + camY
        assertEquals(beforeX, focusX / 2f + nextX, 0.01f)
        assertEquals(beforeY, focusY / 2f + nextY, 0.01f)
    }

    @Test
    fun fitZoomShowsTheWholeSceneAndGridStaysSparse() {
        val draft = RedBallDraft.fresh("Длинная")
        val wide = draft.copy(
            pieces = draft.pieces + com.example.bible.games.RedBallPiece(
                id = 500,
                kind = RedBallPieceKind.GROUND,
                c = 80,
                r = 12,
                w = 2,
                h = 2,
            ),
        )
        val bounds = editorContentBounds(wide)
        assertTrue(bounds.r > 80f * wide.cell)
        val fit = editorFitScene(400f, 560f, wide.cell, bounds)
        assertTrue("отдаление: ${fit.zoom}", fit.zoom < 0.7f)
        assertTrue(fit.zoom >= EDITOR_ZOOM_MIN)
        assertTrue(fit.zoom <= EDITOR_ZOOM_MAX)
        val range = editorCamRange(400f, 560f, wide, fit.zoom)
        val camX = fit.camX.coerceIn(range.minX, range.maxX)
        val camY = fit.camY.coerceIn(range.minY, range.maxY)
        val scale = editorWorldScale(560f, wide.cell, fit.zoom)
        val viewL = camX
        val viewR = camX + 400f / scale
        val viewT = camY
        val viewB = camY + 560f / scale
        assertTrue("левый край сцены за кадром", bounds.l >= viewL - wide.cell)
        assertTrue("правый край сцены за кадром", bounds.r <= viewR + wide.cell)
        assertTrue(bounds.t >= viewT - wide.cell * 3f)
        assertTrue(bounds.b <= viewB + wide.cell * 3f)
        assertEquals(1, editorGridStride(40f, 1f))
        assertTrue(editorGridStride(40f, 0.1f) >= 4)
    }

    @Test
    fun rollAngleIsDistanceOverRadiusAndEyesTravelClockwise() {
        val radius = RedBallScene.BALL_R
        val dt = 0.5f
        val vx = 100f
        assertEquals(vx * dt / radius, rollAngleDelta(vx, 0f, grounded = false, radius, dt), 0.0001f)
        val along = hypot(80f, 60f)
        assertEquals(along / radius, rollAngleDelta(80f, 60f, grounded = true, radius, 1f), 0.0001f)
        assertEquals(0f, rollAngleDelta(0f, 400f, grounded = true, radius, 1f), 0.0001f)
        assertTrue(rollAngleDelta(-120f, 0f, grounded = false, radius, 0.25f) < 0f)

        val (x, y) = rotateRoll(0f, -10f, (PI / 2.0).toFloat())
        assertEquals(10f, x, 0.02f)
        assertEquals(0f, y, 0.02f)

        val sim = RedBallSim()
        repeat(40) { sim.step(1f / 60f, 1f) }
        assertTrue("мяч не крутанул лицо: ${sim.ballAngle}", sim.ballAngle > 0.15f)
        assertTrue(abs(sim.ballAngle) < 20f)
    }
}
