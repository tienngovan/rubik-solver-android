package com.rubik.solver.solver

/**
 * Cube at the cubie level (Kociemba conventions).
 * Faces: U=0 R=1 F=2 D=3 L=4 B=5.
 * Corners: URF UFL ULB UBR DFR DLF DBL DRB.
 * Edges: UR UF UL UB DR DF DL DB FR FL BL BR.
 * Moves are indexed face*3 + power (power 0 = 90° clockwise, 1 = 180°, 2 = 90° counter-clockwise).
 */
class CubieCube(
    val cp: IntArray = IntArray(8) { it },
    val co: IntArray = IntArray(8),
    val ep: IntArray = IntArray(12) { it },
    val eo: IntArray = IntArray(12),
) {
    fun copy() = CubieCube(cp.copyOf(), co.copyOf(), ep.copyOf(), eo.copyOf())

    fun set(o: CubieCube) {
        o.cp.copyInto(cp); o.co.copyInto(co); o.ep.copyInto(ep); o.eo.copyInto(eo)
    }

    private val tc = IntArray(8)
    private val to = IntArray(8)
    private val te = IntArray(12)
    private val tf = IntArray(12)

    fun cornerMultiply(b: CubieCube) {
        for (i in 0 until 8) {
            tc[i] = cp[b.cp[i]]
            to[i] = (co[b.cp[i]] + b.co[i]) % 3
        }
        tc.copyInto(cp); to.copyInto(co)
    }

    fun edgeMultiply(b: CubieCube) {
        for (i in 0 until 12) {
            te[i] = ep[b.ep[i]]
            tf[i] = (eo[b.ep[i]] + b.eo[i]) and 1
        }
        te.copyInto(ep); tf.copyInto(eo)
    }

    fun multiply(b: CubieCube) {
        cornerMultiply(b); edgeMultiply(b)
    }

    fun move(m: Int) = multiply(MOVES[m])

    // ---------- Phase 1 coordinates ----------
    var twist: Int
        get() {
            var t = 0
            for (i in 0 until 7) t = 3 * t + co[i]
            return t
        }
        set(value) {
            var t = value
            var sum = 0
            for (i in 6 downTo 0) {
                co[i] = t % 3; t /= 3; sum += co[i]
            }
            co[7] = (3 - sum % 3) % 3
        }

    var flip: Int
        get() {
            var f = 0
            for (i in 0 until 11) f = 2 * f + eo[i]
            return f
        }
        set(value) {
            var f = value
            var sum = 0
            for (i in 10 downTo 0) {
                eo[i] = f and 1; f = f shr 1; sum += eo[i]
            }
            eo[11] = sum and 1
        }

    /** Positions of the 4 UD-slice edges (FR FL BL BR) among the 12 edge slots: 0..494, solved = 0. */
    var slice: Int
        get() {
            var a = 0
            var x = 0
            for (j in 11 downTo 0) {
                if (ep[j] >= 8) {
                    a += cnk(11 - j, x + 1); x++
                }
            }
            return a
        }
        set(value) {
            var a = value
            var x = 4
            var s = 8
            var o = 0
            for (j in 0 until 12) {
                if (x > 0 && a - cnk(11 - j, x) >= 0) {
                    a -= cnk(11 - j, x); x--
                    ep[j] = s++
                } else {
                    ep[j] = o++
                }
            }
        }

    // ---------- Phase 2 coordinates ----------
    var cornerPerm: Int
        get() = permToIndex(cp, 0, 8)
        set(value) = indexToPerm(value, cp, 0, 8, 0)

    /** Permutation of the 8 U/D layer edges (valid only inside phase-2 group). */
    var udEdgePerm: Int
        get() = permToIndex(ep, 0, 8)
        set(value) = indexToPerm(value, ep, 0, 8, 0)

    /** Permutation of the 4 slice edges inside the slice (valid only inside phase-2 group). */
    var slicePerm: Int
        get() = permToIndex(ep, 8, 4)
        set(value) = indexToPerm(value, ep, 8, 4, 8)

    fun cornerParity(): Int {
        var s = 0
        for (i in 7 downTo 1) for (j in i - 1 downTo 0) if (cp[j] > cp[i]) s++
        return s and 1
    }

    fun edgeParity(): Int {
        var s = 0
        for (i in 11 downTo 1) for (j in i - 1 downTo 0) if (ep[j] > ep[i]) s++
        return s and 1
    }

    fun isSolved(): Boolean {
        for (i in 0 until 8) if (cp[i] != i || co[i] != 0) return false
        for (i in 0 until 12) if (ep[i] != i || eo[i] != 0) return false
        return true
    }

    companion object {
        private val C = Array(13) { IntArray(13) }.also { c ->
            for (n in 0..12) {
                c[n][0] = 1
                for (k in 1..n) c[n][k] = c[n - 1][k - 1] + (if (k <= n - 1) c[n - 1][k] else 0)
            }
        }

        fun cnk(n: Int, k: Int): Int = if (k < 0 || n < k) 0 else C[n][k]

        private fun permToIndex(p: IntArray, off: Int, n: Int): Int {
            var idx = 0
            for (i in 0 until n) {
                var c = 0
                for (j in i + 1 until n) if (p[off + j] < p[off + i]) c++
                idx = idx * (n - i) + c
            }
            return idx
        }

        private fun indexToPerm(value: Int, p: IntArray, off: Int, n: Int, base: Int) {
            val digits = IntArray(n)
            var idx = value
            for (i in n - 1 downTo 0) {
                digits[i] = idx % (n - i); idx /= (n - i)
            }
            val avail = MutableList(n) { base + it }
            for (i in 0 until n) p[off + i] = avail.removeAt(digits[i])
        }

        private val BASIC = arrayOf(
            // U
            CubieCube(
                intArrayOf(3, 0, 1, 2, 4, 5, 6, 7), IntArray(8),
                intArrayOf(3, 0, 1, 2, 4, 5, 6, 7, 8, 9, 10, 11), IntArray(12)
            ),
            // R
            CubieCube(
                intArrayOf(4, 1, 2, 0, 7, 5, 6, 3), intArrayOf(2, 0, 0, 1, 1, 0, 0, 2),
                intArrayOf(8, 1, 2, 3, 11, 5, 6, 7, 4, 9, 10, 0), IntArray(12)
            ),
            // F
            CubieCube(
                intArrayOf(1, 5, 2, 3, 0, 4, 6, 7), intArrayOf(1, 2, 0, 0, 2, 1, 0, 0),
                intArrayOf(0, 9, 2, 3, 4, 8, 6, 7, 1, 5, 10, 11), intArrayOf(0, 1, 0, 0, 0, 1, 0, 0, 1, 1, 0, 0)
            ),
            // D
            CubieCube(
                intArrayOf(0, 1, 2, 3, 5, 6, 7, 4), IntArray(8),
                intArrayOf(0, 1, 2, 3, 5, 6, 7, 4, 8, 9, 10, 11), IntArray(12)
            ),
            // L
            CubieCube(
                intArrayOf(0, 2, 6, 3, 4, 1, 5, 7), intArrayOf(0, 1, 2, 0, 0, 2, 1, 0),
                intArrayOf(0, 1, 10, 3, 4, 5, 9, 7, 8, 2, 6, 11), IntArray(12)
            ),
            // B
            CubieCube(
                intArrayOf(0, 1, 3, 7, 4, 5, 2, 6), intArrayOf(0, 0, 1, 2, 0, 0, 2, 1),
                intArrayOf(0, 1, 2, 11, 4, 5, 6, 10, 8, 9, 3, 7), intArrayOf(0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 1)
            ),
        )

        /** The 18 face moves as cubie cubes. */
        val MOVES: Array<CubieCube> = Array(18) { m ->
            val c = CubieCube()
            repeat(m % 3 + 1) { c.multiply(BASIC[m / 3]) }
            c
        }
    }
}
