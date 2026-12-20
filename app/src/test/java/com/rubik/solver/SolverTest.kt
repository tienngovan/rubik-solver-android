package com.rubik.solver

import com.rubik.solver.cube.CubeModel
import com.rubik.solver.solver.CoordTables
import com.rubik.solver.solver.CubieCube
import com.rubik.solver.solver.FaceCube
import com.rubik.solver.solver.Moves
import com.rubik.solver.solver.Search
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SolverTest {

    @Test
    fun simulationMatchesCubieMoves() {
        val rnd = Random(1)
        repeat(200) {
            val moves = List(30) { rnd.nextInt(18) }
            val c = CubieCube()
            moves.forEach { c.move(it) }
            val sim = CubeModel.fromFacelets(FaceCube.solved()).applyAll(moves)
            assertArrayEquals(FaceCube.fromCubie(c), sim.toFacelets())
        }
    }

    @Test
    fun faceletRoundTrip() {
        val rnd = Random(2)
        repeat(100) {
            val c = CubieCube()
            repeat(40) { c.move(rnd.nextInt(18)) }
            val back = FaceCube.toCubie(FaceCube.fromCubie(c))
            assertArrayEquals(FaceCube.fromCubie(c), FaceCube.fromCubie(back))
        }
    }

    @Test
    fun solvesRandomCubes() {
        val t0 = System.currentTimeMillis()
        CoordTables.get()
        println("tables: ${System.currentTimeMillis() - t0} ms")
        val rnd = Random(3)
        var total = 0
        var maxMs = 0L
        val n = 100
        repeat(n) {
            // random state via random coordinates with matching parity
            val c = CubieCube()
            repeat(60) { c.move(rnd.nextInt(18)) }
            val f = FaceCube.fromCubie(c)
            val s0 = System.currentTimeMillis()
            val sol = Search().solve(FaceCube.toCubie(f), 21, 3000)
            maxMs = maxOf(maxMs, System.currentTimeMillis() - s0)
            total += sol.size
            val sim = CubeModel.fromFacelets(f).applyAll(sol.toList())
            assertTrue("not solved: " + sol.joinToString(" ") { Moves.notation(it) }, sim.isSolved())
            assertTrue(sol.size <= 24)
        }
        println("avg length ${total.toDouble() / n}, max time $maxMs ms")
    }

    @Test
    fun knownScramble() {
        val scramble = Moves.parse("R U R' U' F2 D L' B2 U2 R")
        val f = CubeModel.fromFacelets(FaceCube.solved()).applyAll(scramble).toFacelets()
        val sol = Search().solve(FaceCube.toCubie(f))
        assertTrue(CubeModel.fromFacelets(f).applyAll(sol.toList()).isSolved())
        assertEquals(0, Search().solve(CubieCube()).size)
    }
}
