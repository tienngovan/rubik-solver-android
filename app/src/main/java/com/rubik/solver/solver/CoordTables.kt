package com.rubik.solver.solver

/** Move and pruning tables for the two-phase algorithm. Build once (≈1–3 s on a phone). */
class CoordTables private constructor() {
    companion object {
        const val N_TWIST = 2187
        const val N_FLIP = 2048
        const val N_SLICE = 495
        const val N_PERM8 = 40320
        const val N_SPERM = 24
        const val N_MOVE = 18

        /** Moves allowed in phase 2: U, U2, U', R2, F2, D, D2, D', L2, B2. */
        val PHASE2_MOVES = intArrayOf(0, 1, 2, 4, 7, 9, 10, 11, 13, 16)
        val IS_PHASE2 = BooleanArray(18).also { a -> PHASE2_MOVES.forEach { a[it] = true } }

        @Volatile
        private var instance: CoordTables? = null

        fun get(): CoordTables = instance ?: synchronized(this) {
            instance ?: CoordTables().also { instance = it }
        }

        val isReady: Boolean get() = instance != null
    }

    val twistMove = IntArray(N_TWIST * N_MOVE)
    val flipMove = IntArray(N_FLIP * N_MOVE)
    val sliceMove = IntArray(N_SLICE * N_MOVE)
    val cpMove = IntArray(N_PERM8 * N_MOVE)
    val udeMove = IntArray(N_PERM8 * N_MOVE)
    val spMove = IntArray(N_SPERM * N_MOVE)

    val pruneSliceTwist: ByteArray
    val pruneSliceFlip: ByteArray
    val pruneCpSp: ByteArray
    val pruneUdeSp: ByteArray

    init {
        val c = CubieCube()
        val moves = CubieCube.MOVES
        for (i in 0 until N_TWIST) {
            for (m in 0 until N_MOVE) {
                c.twist = i; c.cornerMultiply(moves[m]); twistMove[i * N_MOVE + m] = c.twist
            }
        }
        for (i in 0 until N_FLIP) {
            for (m in 0 until N_MOVE) {
                c.flip = i; c.edgeMultiply(moves[m]); flipMove[i * N_MOVE + m] = c.flip
            }
        }
        for (i in 0 until N_SLICE) {
            for (m in 0 until N_MOVE) {
                c.slice = i; c.edgeMultiply(moves[m]); sliceMove[i * N_MOVE + m] = c.slice
            }
        }
        val base = CubieCube()
        for (i in 0 until N_PERM8) {
            base.cornerPerm = i
            for (m in 0 until N_MOVE) {
                c.set(base); c.cornerMultiply(moves[m]); cpMove[i * N_MOVE + m] = c.cornerPerm
            }
        }
        val solved = CubieCube()
        for (i in 0 until N_PERM8) {
            base.set(solved); base.udEdgePerm = i
            for (m in PHASE2_MOVES) {
                c.set(base); c.edgeMultiply(moves[m]); udeMove[i * N_MOVE + m] = c.udEdgePerm
            }
        }
        for (i in 0 until N_SPERM) {
            base.set(solved); base.slicePerm = i
            for (m in PHASE2_MOVES) {
                c.set(base); c.edgeMultiply(moves[m]); spMove[i * N_MOVE + m] = c.slicePerm
            }
        }

        val all = IntArray(18) { it }
        pruneSliceTwist = bfs(N_SLICE * N_TWIST, all) { s, m ->
            sliceMove[(s / N_TWIST) * N_MOVE + m] * N_TWIST + twistMove[(s % N_TWIST) * N_MOVE + m]
        }
        pruneSliceFlip = bfs(N_SLICE * N_FLIP, all) { s, m ->
            sliceMove[(s / N_FLIP) * N_MOVE + m] * N_FLIP + flipMove[(s % N_FLIP) * N_MOVE + m]
        }
        pruneCpSp = bfs(N_PERM8 * N_SPERM, PHASE2_MOVES) { s, m ->
            cpMove[(s / N_SPERM) * N_MOVE + m] * N_SPERM + spMove[(s % N_SPERM) * N_MOVE + m]
        }
        pruneUdeSp = bfs(N_PERM8 * N_SPERM, PHASE2_MOVES) { s, m ->
            udeMove[(s / N_SPERM) * N_MOVE + m] * N_SPERM + spMove[(s % N_SPERM) * N_MOVE + m]
        }
    }

    private inline fun bfs(size: Int, moves: IntArray, next: (Int, Int) -> Int): ByteArray {
        val table = ByteArray(size) { -1 }
        val queue = IntArray(size)
        var head = 0
        var tail = 0
        table[0] = 0
        queue[tail++] = 0
        while (head < tail) {
            val s = queue[head++]
            val d = (table[s] + 1).toByte()
            for (m in moves) {
                val n = next(s, m)
                if (table[n] < 0) {
                    table[n] = d
                    queue[tail++] = n
                }
            }
        }
        return table
    }
}
