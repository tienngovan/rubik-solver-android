package com.rubik.solver.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlin.math.min

/**
 * Samples the average colour of the 9 cells of a centred square grid.
 * The grid covers [GRID_FRACTION] of the shorter side of the (upright) image, which matches
 * the overlay drawn on a square, center-cropped preview.
 */
class ColorAnalyzer(private val onColors: (IntArray) -> Unit) : ImageAnalysis.Analyzer {

    companion object {
        const val GRID_FRACTION = 0.72f
    }

    override fun analyze(image: ImageProxy) {
        try {
            val plane = image.planes[0]
            val buf = plane.buffer
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val w = image.width
            val h = image.height
            val rot = image.imageInfo.rotationDegrees
            val side = min(w, h) * GRID_FRACTION
            val cx = w / 2f
            val cy = h / 2f
            val out = IntArray(9)
            val steps = 7
            for (r in 0 until 3) for (c in 0 until 3) {
                var sr = 0L; var sg = 0L; var sb = 0L; var n = 0
                for (a in 0 until steps) for (b in 0 until steps) {
                    // display-normalised coords inside the square (inner 50% of each cell)
                    val u = (c + 0.25f + 0.5f * a / (steps - 1)) / 3f
                    val v = (r + 0.25f + 0.5f * b / (steps - 1)) / 3f
                    val (x, y) = when (rot) {
                        90 -> v to 1f - u
                        180 -> 1f - u to 1f - v
                        270 -> 1f - v to u
                        else -> u to v
                    }
                    val px = (cx + (x - 0.5f) * side).toInt().coerceIn(0, w - 1)
                    val py = (cy + (y - 0.5f) * side).toInt().coerceIn(0, h - 1)
                    val off = py * rowStride + px * pixelStride
                    sr += buf.get(off).toInt() and 0xFF
                    sg += buf.get(off + 1).toInt() and 0xFF
                    sb += buf.get(off + 2).toInt() and 0xFF
                    n++
                }
                out[r * 3 + c] = ColorUtils.argb((sr / n).toInt(), (sg / n).toInt(), (sb / n).toInt())
            }
            onColors(out)
        } finally {
            image.close()
        }
    }
}
