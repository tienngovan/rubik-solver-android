package com.rubik.solver.scan

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

object ColorUtils {
    data class Ref(val name: String, val argb: Int, val hue: Float)

    /** Standard sticker colours used for display. hue < 0 marks white. */
    val REFS = listOf(
        Ref("Trắng", 0xFFF4F4F4.toInt(), -1f),
        Ref("Vàng", 0xFFFFD500.toInt(), 55f),
        Ref("Đỏ", 0xFFD7263D.toInt(), 355f),
        Ref("Cam", 0xFFFF7B00.toInt(), 25f),
        Ref("Xanh dương", 0xFF1E5BD8.toInt(), 220f),
        Ref("Xanh lá", 0xFF16A34A.toInt(), 118f),
    )

    /** Default colour scheme (Western): U white, R red, F green, D yellow, L orange, B blue → indices into REFS. */
    val DEFAULT_SCHEME = intArrayOf(0, 2, 5, 1, 3, 4)

    fun r(c: Int) = (c shr 16) and 0xFF
    fun g(c: Int) = (c shr 8) and 0xFF
    fun b(c: Int) = c and 0xFF
    fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    /** h in [0,360), s and v in [0,1]. */
    fun hsv(c: Int): FloatArray {
        val rf = r(c) / 255f; val gf = g(c) / 255f; val bf = b(c) / 255f
        val mx = max(rf, max(gf, bf)); val mn = min(rf, min(gf, bf))
        val d = mx - mn
        var h = when {
            d == 0f -> 0f
            mx == rf -> 60f * (((gf - bf) / d) % 6f)
            mx == gf -> 60f * ((bf - rf) / d + 2f)
            else -> 60f * ((rf - gf) / d + 4f)
        }
        if (h < 0) h += 360f
        val s = if (mx == 0f) 0f else d / mx
        return floatArrayOf(h, s, mx)
    }

    private fun hueDist(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }

    fun refCost(c: Int, ref: Ref): Float {
        val (h, s, v) = hsv(c)
        return if (ref.hue < 0) {
            s * 4f + max(0f, 0.35f - v) * 4f
        } else {
            hueDist(h, ref.hue) / 60f + max(0f, 0.3f - s) * 5f + max(0f, 0.2f - v) * 5f
        }
    }

    /** Quick per-sticker classification used for the live camera overlay. */
    fun liveClassify(c: Int): Int = REFS.indices.minBy { refCost(c, REFS[it]) }

    /** Assigns each of the 6 centre colours to a distinct standard colour (min total cost). */
    fun assignCenters(centers: IntArray): IntArray {
        var best = IntArray(6) { it }
        var bestCost = Float.MAX_VALUE
        val perm = IntArray(6) { it }
        fun rec(k: Int, used: Int, cost: Float) {
            if (cost >= bestCost) return
            if (k == 6) { bestCost = cost; best = perm.copyOf(); return }
            for (j in 0 until 6) if (used and (1 shl j) == 0) {
                perm[k] = j
                rec(k + 1, used or (1 shl j), cost + refCost(centers[k], REFS[j]))
            }
        }
        rec(0, 0, 0f)
        return best
    }

    fun lab(c: Int): FloatArray {
        fun lin(u: Int): Float {
            val x = u / 255f
            return if (x <= 0.04045f) x / 12.92f else ((x + 0.055f) / 1.055f).pow(2.4f)
        }
        val rl = lin(r(c)); val gl = lin(g(c)); val bl = lin(b(c))
        val x = (rl * 0.4124f + gl * 0.3576f + bl * 0.1805f) / 0.95047f
        val y = rl * 0.2126f + gl * 0.7152f + bl * 0.0722f
        val z = (rl * 0.0193f + gl * 0.1192f + bl * 0.9505f) / 1.08883f
        fun f(t: Float) = if (t > 0.008856f) t.pow(1f / 3f) else 7.787f * t + 16f / 116f
        val fx = f(x); val fy = f(y); val fz = f(z)
        return floatArrayOf(116f * fy - 16f, 500f * (fx - fy), 200f * (fy - fz))
    }

    private fun dist(a: FloatArray, b: FloatArray): Float {
        val dl = (a[0] - b[0]) * 0.6f // lightness varies a lot with lighting – weigh it less
        val da = a[1] - b[1]; val db = a[2] - b[2]
        return sqrt(dl * dl + da * da + db * db)
    }

    /**
     * Groups 54 sampled colours (facelet order) into 6 classes of exactly 9,
     * seeded by the centre stickers. Class k = face whose centre has that colour.
     */
    fun cluster(samples: IntArray): IntArray {
        val labs = samples.map { lab(it) }
        val means = Array(6) { labs[it * 9 + 4].copyOf() }
        var cls = IntArray(54) { -1 }
        repeat(4) {
            cls = IntArray(54) { -1 }
            val count = IntArray(6)
            for (k in 0 until 6) { cls[k * 9 + 4] = k; count[k] = 1 }
            val pairs = ArrayList<Triple<Float, Int, Int>>(54 * 6)
            for (i in 0 until 54) if (i % 9 != 4) for (k in 0 until 6) pairs.add(Triple(dist(labs[i], means[k]), i, k))
            pairs.sortBy { it.first }
            for ((_, i, k) in pairs) if (cls[i] < 0 && count[k] < 9) { cls[i] = k; count[k]++ }
            for (k in 0 until 6) {
                val m = FloatArray(3); var n = 0
                for (i in 0 until 54) if (cls[i] == k) { for (j in 0..2) m[j] += labs[i][j]; n++ }
                for (j in 0..2) means[k][j] = m[j] / n
            }
        }
        return cls
    }

    fun isLight(argb: Int): Boolean = (0.299 * r(argb) + 0.587 * g(argb) + 0.114 * b(argb)) > 150
}
