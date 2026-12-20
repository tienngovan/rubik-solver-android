package com.rubik.solver.solver

/**
 * Facelet level representation. 54 facelets, each holding a face index (U=0 R=1 F=2 D=3 L=4 B=5).
 * Order: U1..U9, R1..R9, F1..F9, D1..D9, L1..L9, B1..B9 (Kociemba layout).
 */
object FaceCube {
    const val U = 0; const val R = 1; const val F = 2; const val D = 3; const val L = 4; const val B = 5

    private fun idx(face: Int, n: Int) = face * 9 + n - 1

    val cornerFacelet = arrayOf(
        intArrayOf(idx(U, 9), idx(R, 1), idx(F, 3)),
        intArrayOf(idx(U, 7), idx(F, 1), idx(L, 3)),
        intArrayOf(idx(U, 1), idx(L, 1), idx(B, 3)),
        intArrayOf(idx(U, 3), idx(B, 1), idx(R, 3)),
        intArrayOf(idx(D, 3), idx(F, 9), idx(R, 7)),
        intArrayOf(idx(D, 1), idx(L, 9), idx(F, 7)),
        intArrayOf(idx(D, 7), idx(B, 9), idx(L, 7)),
        intArrayOf(idx(D, 9), idx(R, 9), idx(B, 7)),
    )

    val edgeFacelet = arrayOf(
        intArrayOf(idx(U, 6), idx(R, 2)),
        intArrayOf(idx(U, 8), idx(F, 2)),
        intArrayOf(idx(U, 4), idx(L, 2)),
        intArrayOf(idx(U, 2), idx(B, 2)),
        intArrayOf(idx(D, 6), idx(R, 8)),
        intArrayOf(idx(D, 2), idx(F, 8)),
        intArrayOf(idx(D, 4), idx(L, 8)),
        intArrayOf(idx(D, 8), idx(B, 8)),
        intArrayOf(idx(F, 6), idx(R, 4)),
        intArrayOf(idx(F, 4), idx(L, 6)),
        intArrayOf(idx(B, 6), idx(L, 4)),
        intArrayOf(idx(B, 4), idx(R, 6)),
    )

    val cornerColor = arrayOf(
        intArrayOf(U, R, F), intArrayOf(U, F, L), intArrayOf(U, L, B), intArrayOf(U, B, R),
        intArrayOf(D, F, R), intArrayOf(D, L, F), intArrayOf(D, B, L), intArrayOf(D, R, B),
    )

    val edgeColor = arrayOf(
        intArrayOf(U, R), intArrayOf(U, F), intArrayOf(U, L), intArrayOf(U, B),
        intArrayOf(D, R), intArrayOf(D, F), intArrayOf(D, L), intArrayOf(D, B),
        intArrayOf(F, R), intArrayOf(F, L), intArrayOf(B, L), intArrayOf(B, R),
    )

    fun solved(): IntArray = IntArray(54) { it / 9 }

    fun fromCubie(c: CubieCube): IntArray {
        val f = solved()
        for (i in 0 until 8) {
            val j = c.cp[i]; val ori = c.co[i]
            for (n in 0 until 3) f[cornerFacelet[i][(n + ori) % 3]] = cornerColor[j][n]
        }
        for (i in 0 until 12) {
            val j = c.ep[i]; val ori = c.eo[i]
            for (n in 0 until 2) f[edgeFacelet[i][(n + ori) % 2]] = edgeColor[j][n]
        }
        return f
    }

    class InvalidCubeException(message: String) : Exception(message)

    /** Converts facelets into a cubie cube, validating that the cube is physically solvable. */
    fun toCubie(f: IntArray): CubieCube {
        require(f.size == 54)
        val count = IntArray(6)
        for (v in f) {
            if (v !in 0..5) throw InvalidCubeException("Có ô chưa được gán màu.")
            count[v]++
        }
        for (k in 0 until 6) if (f[k * 9 + 4] != k) throw InvalidCubeException("Ô tâm không hợp lệ.")
        if (count.any { it != 9 }) throw InvalidCubeException("Mỗi màu phải xuất hiện đúng 9 ô (hiện tại: ${count.joinToString("/")}).")

        val c = CubieCube()
        val cornerUsed = BooleanArray(8)
        for (i in 0 until 8) {
            var ori = 0
            while (ori < 3) {
                val col = f[cornerFacelet[i][ori]]
                if (col == U || col == D) break
                ori++
            }
            if (ori == 3) throw InvalidCubeException("Góc thứ ${i + 1} không có màu của mặt trên/dưới — kiểm tra lại màu.")
            val col1 = f[cornerFacelet[i][(ori + 1) % 3]]
            val col2 = f[cornerFacelet[i][(ori + 2) % 3]]
            var found = -1
            for (j in 0 until 8) {
                if (col1 == cornerColor[j][1] && col2 == cornerColor[j][2] && f[cornerFacelet[i][ori]] == cornerColor[j][0]) {
                    found = j; break
                }
            }
            if (found < 0 || cornerUsed[found]) throw InvalidCubeException("Có khối góc không tồn tại hoặc bị trùng — kiểm tra lại màu.")
            cornerUsed[found] = true
            c.cp[i] = found; c.co[i] = ori
        }
        val edgeUsed = BooleanArray(12)
        for (i in 0 until 12) {
            var found = -1
            for (j in 0 until 12) {
                if (f[edgeFacelet[i][0]] == edgeColor[j][0] && f[edgeFacelet[i][1]] == edgeColor[j][1]) {
                    found = j; c.eo[i] = 0; break
                }
                if (f[edgeFacelet[i][0]] == edgeColor[j][1] && f[edgeFacelet[i][1]] == edgeColor[j][0]) {
                    found = j; c.eo[i] = 1; break
                }
            }
            if (found < 0 || edgeUsed[found]) throw InvalidCubeException("Có khối cạnh không tồn tại hoặc bị trùng — kiểm tra lại màu.")
            edgeUsed[found] = true
            c.ep[i] = found
        }
        if (c.co.sum() % 3 != 0) throw InvalidCubeException("Một khối góc bị xoay sai (không thể giải). Kiểm tra lại màu.")
        if (c.eo.sum() % 2 != 0) throw InvalidCubeException("Một khối cạnh bị lật ngược (không thể giải). Kiểm tra lại màu.")
        if (c.cornerParity() != c.edgeParity()) throw InvalidCubeException("Hai khối bị tráo đổi (không thể giải). Kiểm tra lại màu.")
        return c
    }
}
