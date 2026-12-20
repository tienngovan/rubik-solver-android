package com.rubik.solver.cube

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.cos
import kotlin.math.sin

/** Animation of one face turn: [move] index and [progress] 0..1. */
data class TurnAnim(val move: Int, val progress: Float)

private class F3(var x: Float, var y: Float, var z: Float)

private class Quad(val pts: FloatArray, val depth: Float, val color: Int, val sticker: Boolean)

/**
 * Software-rendered 3D Rubik's cube (painter's algorithm on a Compose Canvas).
 * Drag to orbit the camera.
 */
@Composable
fun Cube3DView(
    model: CubeModel,
    classColors: IntArray,
    modifier: Modifier = Modifier,
    anim: TurnAnim? = null,
    interactive: Boolean = true,
) {
    var yaw by remember { mutableFloatStateOf(-35f) }
    var pitch by remember { mutableFloatStateOf(28f) }
    val bodyPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            color = 0xFF14161C.toInt()
        }
    }
    val stickerPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
        }
    }
    val path = remember { android.graphics.Path() }
    val byPos = remember(model) { model.stickers.groupBy { it.pos } }

    Canvas(
        if (!interactive) modifier else modifier.pointerInput(Unit) {
            detectDragGestures { change, drag ->
                change.consume()
                yaw += drag.x * 0.4f
                pitch = (pitch + drag.y * 0.4f).coerceIn(-85f, 85f)
            }
        }
    ) {
        val axis = anim?.let { CubeModel.FACE_NORMAL[it.move / 3] }
        val turns = anim?.let { when (it.move % 3) { 0 -> 1; 1 -> 2; else -> -1 } } ?: 0
        val angle = Math.toRadians((-90.0 * turns * (anim?.progress ?: 0f))).toFloat()
        val ca = cos(angle); val sa = sin(angle)
        val yr = Math.toRadians(yaw.toDouble()).toFloat()
        val pr = Math.toRadians(pitch.toDouble()).toFloat()
        val cy = cos(yr); val sy = sin(yr); val cp = cos(pr); val sp = sin(pr)
        val camD = 9f
        val scale = size.minDimension / 5.0f * camD
        val cx0 = size.width / 2f; val cy0 = size.height / 2f

        fun inLayer(p: V3) = axis != null && (p dot axis) == 1

        // world (grid frame) -> animated -> view
        fun transform(v: F3, animate: Boolean): F3 {
            var x = v.x; var y = v.y; var z = v.z
            if (animate && axis != null) {
                val ax = axis.x.toFloat(); val ay = axis.y.toFloat(); val az = axis.z.toFloat()
                val dot = ax * x + ay * y + az * z
                val crx = ay * z - az * y; val cry = az * x - ax * z; val crz = ax * y - ay * x
                val nx = x * ca + crx * sa + ax * dot * (1 - ca)
                val ny = y * ca + cry * sa + ay * dot * (1 - ca)
                val nz = z * ca + crz * sa + az * dot * (1 - ca)
                x = nx; y = ny; z = nz
            }
            // yaw around Y
            val x1 = x * cy + z * sy
            val z1 = -x * sy + z * cy
            // pitch around X
            val y2 = y * cp - z1 * sp
            val z2 = y * sp + z1 * cp
            return F3(x1, y2, z2)
        }

        val quads = ArrayList<Quad>(200)
        val half = 0.49f
        val inset = 0.42f
        for (px in -1..1) for (py in -1..1) for (pz in -1..1) {
            if (px == 0 && py == 0 && pz == 0) continue
            val p = V3(px, py, pz)
            val moving = inLayer(p)
            val stickers = byPos[p].orEmpty()
            for (n in CubeModel.FACE_NORMAL) {
                val nb = p + n
                val hasNeighbor = nb.x in -1..1 && nb.y in -1..1 && nb.z in -1..1
                if (hasNeighbor && inLayer(nb) == moving) continue // hidden internal face
                // tangents
                val t1 = if (n.x != 0) V3(0, 1, 0) else V3(1, 0, 0)
                val t2 = n cross t1
                val center = F3(px + n.x * half, py + n.y * half, pz + n.z * half)
                val vc = transform(center, moving)
                val vn = transform(F3(n.x.toFloat(), n.y.toFloat(), n.z.toFloat()), moving)
                // back-face culling (camera at (0,0,camD))
                if (vn.x * (0 - vc.x) + vn.y * (0 - vc.y) + vn.z * (camD - vc.z) <= 0f) continue

                fun corners(e: Float): FloatArray {
                    val out = FloatArray(8)
                    val signs = arrayOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1)
                    for ((i, s) in signs.withIndex()) {
                        val w = F3(
                            center.x + (t1.x * s.first + t2.x * s.second) * e,
                            center.y + (t1.y * s.first + t2.y * s.second) * e,
                            center.z + (t1.z * s.first + t2.z * s.second) * e,
                        )
                        val v = transform(w, moving)
                        val k = scale / (camD - v.z)
                        out[i * 2] = cx0 + v.x * k
                        out[i * 2 + 1] = cy0 - v.y * k
                    }
                    return out
                }
                quads.add(Quad(corners(half), vc.z, 0, false))
                val st = stickers.firstOrNull { it.normal == n }
                if (st != null) {
                    val col = if (st.color in classColors.indices) classColors[st.color] else 0xFF777777.toInt()
                    quads.add(Quad(corners(inset), vc.z + 0.0001f, col, true))
                }
            }
        }
        quads.sortBy { it.depth }
        val corner = size.minDimension / 70f
        stickerPaint.pathEffect = android.graphics.CornerPathEffect(corner)
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            for (q in quads) {
                path.reset()
                path.moveTo(q.pts[0], q.pts[1])
                for (i in 1 until 4) path.lineTo(q.pts[i * 2], q.pts[i * 2 + 1])
                path.close()
                if (q.sticker) {
                    stickerPaint.color = q.color
                    nc.drawPath(path, stickerPaint)
                } else {
                    nc.drawPath(path, bodyPaint)
                }
            }
        }
    }
}
