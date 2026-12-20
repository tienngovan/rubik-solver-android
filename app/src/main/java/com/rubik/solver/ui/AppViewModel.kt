package com.rubik.solver.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rubik.solver.cube.CubeModel
import com.rubik.solver.scan.ColorUtils
import com.rubik.solver.solver.CoordTables
import com.rubik.solver.solver.CubieCube
import com.rubik.solver.solver.FaceCube
import com.rubik.solver.solver.Search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class Screen { Home, Scan, Review, Result, Guide }

class AppViewModel : ViewModel() {

    var screen by mutableStateOf(Screen.Home)

    /** Raw scanned colours per face (index = face U R F D L B), 9 ARGB values each. */
    val captured = mutableStateListOf<IntArray?>(null, null, null, null, null, null)

    /** Facelet colour classes (class k = colour of centre of face k). */
    var facelets by mutableStateOf(FaceCube.solved())

    /** Index into [ColorUtils.REFS] for each class (display colour + name). */
    var scheme by mutableStateOf(ColorUtils.DEFAULT_SCHEME.copyOf())

    var solving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var solution by mutableStateOf<List<Int>>(emptyList())
    var states by mutableStateOf<List<CubeModel>>(emptyList())
    var step by mutableIntStateOf(0)
    var tab by mutableIntStateOf(0)

    init {
        // Build the solver tables in the background while the user scans.
        viewModelScope.launch(Dispatchers.Default) { CoordTables.get() }
    }

    fun classColor(k: Int): Int = ColorUtils.REFS[scheme[k]].argb
    fun className(k: Int): String = ColorUtils.REFS[scheme[k]].name

    fun startScan() {
        for (i in 0 until 6) captured[i] = null
        error = null
        screen = Screen.Scan
    }

    fun capture(face: Int, colors: IntArray) {
        captured[face] = colors.copyOf()
    }

    fun finishScan() {
        val samples = IntArray(54)
        for (f in 0 until 6) {
            val c = captured[f] ?: return
            c.copyInto(samples, f * 9)
        }
        scheme = ColorUtils.assignCenters(IntArray(6) { samples[it * 9 + 4] })
        facelets = ColorUtils.cluster(samples)
        error = null
        screen = Screen.Review
    }

    fun manualInput() {
        scheme = ColorUtils.DEFAULT_SCHEME.copyOf()
        facelets = FaceCube.solved()
        error = null
        screen = Screen.Review
    }

    fun randomCube() {
        val c = CubieCube()
        val rnd = Random(System.nanoTime())
        repeat(40) { c.move(rnd.nextInt(18)) }
        scheme = ColorUtils.DEFAULT_SCHEME.copyOf()
        facelets = FaceCube.fromCubie(c)
        error = null
        screen = Screen.Review
    }

    fun paint(index: Int, cls: Int) {
        if (index % 9 == 4) return
        facelets = facelets.copyOf().also { it[index] = cls }
        error = null
    }

    fun solve() {
        if (solving) return
        val f = facelets.copyOf()
        viewModelScope.launch {
            solving = true
            error = null
            try {
                val moves = withContext(Dispatchers.Default) {
                    val cube = FaceCube.toCubie(f)
                    Search().solve(cube, targetLength = 20, timeoutMs = 4000).toList()
                }
                val start = CubeModel.fromFacelets(f)
                val list = ArrayList<CubeModel>(moves.size + 1)
                list.add(start)
                for (m in moves) list.add(list.last().apply(m))
                solution = moves
                states = list
                step = 0
                tab = 0 // open the simulation tab first
                screen = Screen.Result
            } catch (e: FaceCube.InvalidCubeException) {
                error = e.message
            } catch (e: Exception) {
                error = "Lỗi: ${e.message}"
            } finally {
                solving = false
            }
        }
    }

    fun back() {
        screen = when (screen) {
            Screen.Result -> Screen.Review
            Screen.Review -> Screen.Home
            Screen.Scan -> Screen.Home
            Screen.Guide -> Screen.Home
            Screen.Home -> Screen.Home
        }
    }
}
