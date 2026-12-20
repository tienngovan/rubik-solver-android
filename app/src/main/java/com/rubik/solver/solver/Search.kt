package com.rubik.solver.solver

/**
 * Kociemba two-phase search. Returns a move list (indices face*3+power) that solves the cube.
 * Not thread-safe: use one instance per solve.
 */
class Search(private val t: CoordTables = CoordTables.get()) {
    private val sol1 = IntArray(32)
    private val sol2 = IntArray(32)
    private lateinit var start: CubieCube
    private val work = CubieCube()
    private var best: IntArray? = null
    private var bestLen = 99
    private var targetLen = 20
    private var deadline = 0L
    private var nodes = 0L
    private var timedOut = false

    /**
     * @param targetLength stop as soon as a solution of at most this length is found
     * @param timeoutMs after this time the best solution found so far is returned
     */
    fun solve(cube: CubieCube, targetLength: Int = 20, timeoutMs: Long = 3000): IntArray {
        start = cube.copy()
        best = null
        bestLen = 31
        targetLen = targetLength
        deadline = System.currentTimeMillis() + timeoutMs
        timedOut = false
        nodes = 0
        if (cube.isSolved()) return IntArray(0)
        val tw = cube.twist
        val fl = cube.flip
        val sl = cube.slice
        for (d1 in 0..20) {
            if (d1 >= bestLen) break
            if (phase1(tw, fl, sl, 0, d1, -1)) break
            if (timedOut && best != null) break
        }
        return best ?: throw IllegalStateException("Không tìm được lời giải")
    }

    private fun checkTime(): Boolean {
        if ((++nodes and 0x3FFF) == 0L && System.currentTimeMillis() > deadline) timedOut = true
        return timedOut && best != null
    }

    private fun skip(f: Int, last: Int): Boolean =
        last >= 0 && (f == last || (f % 3 == last % 3 && f < last))

    private fun phase1(tw: Int, fl: Int, sl: Int, depth: Int, togo: Int, lastFace: Int): Boolean {
        if (togo == 0) {
            if (tw == 0 && fl == 0 && sl == 0) {
                if (depth > 0 && CoordTables.IS_PHASE2[sol1[depth - 1]]) return false
                return phase2Start(depth)
            }
            return false
        }
        if (checkTime()) return true
        for (m in 0 until 18) {
            val f = m / 3
            if (skip(f, lastFace)) continue
            val ntw = t.twistMove[tw * 18 + m]
            val nfl = t.flipMove[fl * 18 + m]
            val nsl = t.sliceMove[sl * 18 + m]
            val p = maxOf(
                t.pruneSliceTwist[nsl * CoordTables.N_TWIST + ntw].toInt(),
                t.pruneSliceFlip[nsl * CoordTables.N_FLIP + nfl].toInt()
            )
            if (p > togo - 1) continue
            sol1[depth] = m
            if (phase1(ntw, nfl, nsl, depth + 1, togo - 1, f)) return true
        }
        return false
    }

    private fun phase2Start(d1: Int): Boolean {
        work.set(start)
        for (i in 0 until d1) work.move(sol1[i])
        val cp = work.cornerPerm
        val ude = work.udEdgePerm
        val sp = work.slicePerm
        val limit = minOf(bestLen - 1 - d1, 18)
        if (limit < 0) return false
        val p0 = maxOf(
            t.pruneCpSp[cp * 24 + sp].toInt(),
            t.pruneUdeSp[ude * 24 + sp].toInt()
        )
        if (p0 > limit) return false
        val lastFace = if (d1 > 0) sol1[d1 - 1] / 3 else -1
        for (d2 in p0..limit) {
            if (phase2(cp, ude, sp, 0, d2, lastFace)) {
                bestLen = d1 + d2
                best = IntArray(bestLen).also {
                    sol1.copyInto(it, 0, 0, d1)
                    sol2.copyInto(it, d1, 0, d2)
                }
                return bestLen <= targetLen || timedOut
            }
            if (timedOut && best != null) return true
        }
        return false
    }

    private fun phase2(cp: Int, ude: Int, sp: Int, depth: Int, togo: Int, lastFace: Int): Boolean {
        if (togo == 0) return cp == 0 && ude == 0 && sp == 0
        if (checkTime()) return false
        for (m in CoordTables.PHASE2_MOVES) {
            val f = m / 3
            if (skip(f, lastFace)) continue
            val ncp = t.cpMove[cp * 18 + m]
            val nude = t.udeMove[ude * 18 + m]
            val nsp = t.spMove[sp * 18 + m]
            val p = maxOf(
                t.pruneCpSp[ncp * 24 + nsp].toInt(),
                t.pruneUdeSp[nude * 24 + nsp].toInt()
            )
            if (p > togo - 1) continue
            sol2[depth] = m
            if (phase2(ncp, nude, nsp, depth + 1, togo - 1, f)) return true
        }
        return false
    }
}

object Moves {
    private val FACE = charArrayOf('U', 'R', 'F', 'D', 'L', 'B')
    private val FACE_VI = arrayOf("Mặt trên", "Mặt phải", "Mặt trước", "Mặt dưới", "Mặt trái", "Mặt sau")

    fun notation(m: Int): String = FACE[m / 3] + when (m % 3) { 0 -> ""; 1 -> "2"; else -> "'" }

    fun faceName(m: Int): String = FACE_VI[m / 3]

    fun description(m: Int): String = when (m % 3) {
        0 -> "Xoay 90° theo chiều kim đồng hồ"
        1 -> "Xoay 180° (2 lần)"
        else -> "Xoay 90° ngược chiều kim đồng hồ"
    }

    fun inverse(m: Int): Int = m / 3 * 3 + (2 - m % 3)

    fun parse(s: String): List<Int> = s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map { tok ->
        val f = FACE.indexOf(tok[0])
        require(f >= 0) { "Bad move $tok" }
        f * 3 + when (tok.drop(1)) { "" -> 0; "2" -> 1; "'" -> 2; else -> error("Bad move $tok") }
    }
}
