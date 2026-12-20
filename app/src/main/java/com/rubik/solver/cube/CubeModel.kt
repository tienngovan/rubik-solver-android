package com.rubik.solver.cube

/** Integer 3D vector. x → R, y → U, z → F. */
data class V3(val x: Int, val y: Int, val z: Int) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun unaryMinus() = V3(-x, -y, -z)
    operator fun times(k: Int) = V3(x * k, y * k, z * k)
    infix fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
}

/** One coloured sticker: cubie position (each coord in -1..1), outward normal and colour class (face index of its centre). */
data class Sticker(val pos: V3, val normal: V3, val color: Int)

/** Sticker-level cube used for the 3D simulation. */
class CubeModel(val stickers: List<Sticker>) {

    fun apply(move: Int): CubeModel {
        val axis = FACE_NORMAL[move / 3]
        val quarter = when (move % 3) { 0 -> 1; 1 -> 2; else -> 3 } // clockwise quarter turns
        return CubeModel(stickers.map { s ->
            if (s.pos dot axis == 1) {
                var p = s.pos; var n = s.normal
                repeat(quarter) { p = rotCw(p, axis); n = rotCw(n, axis) }
                Sticker(p, n, s.color)
            } else s
        })
    }

    fun applyAll(moves: List<Int>): CubeModel = moves.fold(this) { c, m -> c.apply(m) }

    /** Back to the 54-facelet representation (Kociemba order). */
    fun toFacelets(): IntArray {
        val out = IntArray(54) { -1 }
        val lookup = stickers.associateBy { it.pos to it.normal }
        for (i in 0 until 54) {
            val (p, n) = faceletGeometry(i)
            out[i] = lookup[p to n]?.color ?: -1
        }
        return out
    }

    fun isSolved(): Boolean {
        val f = toFacelets()
        return (0 until 6).all { face -> (0 until 9).all { f[face * 9 + it] == f[face * 9 + 4] } }
    }

    companion object {
        val FACE_NORMAL = arrayOf(V3(0, 1, 0), V3(1, 0, 0), V3(0, 0, 1), V3(0, -1, 0), V3(-1, 0, 0), V3(0, 0, -1))

        /** 90° clockwise rotation (looking at the face from outside) around unit axis [n]. */
        fun rotCw(v: V3, n: V3): V3 = -(n cross v) + n * (n dot v)

        /** Cubie position and outward normal of facelet [i] (0..53, Kociemba layout). */
        fun faceletGeometry(i: Int): Pair<V3, V3> {
            val face = i / 9
            val r = (i % 9) / 3
            val c = i % 3
            val pos = when (face) {
                0 -> V3(c - 1, 1, r - 1)        // U: back row on top
                1 -> V3(1, 1 - r, 1 - c)        // R
                2 -> V3(c - 1, 1 - r, 1)        // F
                3 -> V3(c - 1, -1, 1 - r)       // D: front row on top
                4 -> V3(-1, 1 - r, c - 1)       // L
                else -> V3(1 - c, 1 - r, -1)    // B
            }
            return pos to FACE_NORMAL[face]
        }

        fun fromFacelets(f: IntArray): CubeModel = CubeModel((0 until 54).map { i ->
            val (p, n) = faceletGeometry(i)
            Sticker(p, n, f[i])
        })
    }
}
