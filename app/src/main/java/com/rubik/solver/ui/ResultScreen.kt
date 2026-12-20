package com.rubik.solver.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rubik.solver.cube.Cube3DView
import com.rubik.solver.cube.CubeModel
import com.rubik.solver.cube.TurnAnim
import com.rubik.solver.scan.ColorUtils
import com.rubik.solver.solver.Moves
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

@Composable
fun ResultScreen(vm: AppViewModel) {
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = vm.tab) {
            Tab(selected = vm.tab == 0, onClick = { vm.tab = 0 }, text = { Text("Mô phỏng") })
            Tab(selected = vm.tab == 1, onClick = { vm.tab = 1 }, text = { Text("Các bước (${vm.solution.size})") })
            Tab(selected = vm.tab == 2, onClick = { vm.tab = 2 }, text = { Text("Hướng dẫn") })
        }
        when (vm.tab) {
            0 -> SimulationTab(vm)
            1 -> StepsTab(vm)
            else -> GuideContent()
        }
    }
}

@Composable
private fun ColorChip(argb: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(14.dp).background(Color(argb), RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HoldHint(vm: AppViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Cầm khối: ", style = MaterialTheme.typography.bodySmall)
            ColorChip(vm.classColor(2), "${vm.className(2)} hướng về bạn")
            Text(",  ", style = MaterialTheme.typography.bodySmall)
            ColorChip(vm.classColor(0), "${vm.className(0)} ở trên")
        }
    }
}

@Composable
private fun SimulationTab(vm: AppViewModel) {
    val moves = vm.solution
    val states = vm.states
    val n = moves.size
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var animMove by remember { mutableStateOf<Int?>(null) }
    var animBase by remember { mutableStateOf<CubeModel?>(null) }
    var playing by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    val mutex = remember { Mutex() }
    val colors = IntArray(6) { vm.classColor(it) }

    fun duration(m: Int) = ((if (m % 3 == 1) 650 else 450) / speed).toInt()

    suspend fun forward() {
        if (vm.step >= n) return
        val m = moves[vm.step]
        animBase = states[vm.step]; animMove = m
        progress.snapTo(0f)
        progress.animateTo(1f, tween(duration(m), easing = FastOutSlowInEasing))
        vm.step = vm.step + 1
        animMove = null; animBase = null
    }

    suspend fun backward() {
        if (vm.step <= 0) return
        val s = vm.step - 1
        val m = moves[s]
        animBase = states[s]; animMove = m
        progress.snapTo(1f)
        vm.step = s
        progress.animateTo(0f, tween(duration(m), easing = FastOutSlowInEasing))
        animMove = null; animBase = null
    }

    fun launchLocked(block: suspend () -> Unit) {
        scope.launch {
            if (!mutex.tryLock()) return@launch
            try { block() } finally { mutex.unlock() }
        }
    }

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        if (vm.step >= n) vm.step = 0
        while (playing && vm.step < n) {
            mutex.lock()
            try { forward() } finally { mutex.unlock() }
            delay((180 / speed).toLong())
        }
        playing = false
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        HoldHint(vm)
        val model = animBase ?: states.getOrNull(vm.step) ?: states.first()
        val anim = animMove?.let { TurnAnim(it, progress.value) }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Cube3DView(model, colors, Modifier.fillMaxSize(), anim)
            Text(
                "Kéo để xoay góc nhìn",
                Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Current move
        val nextMove = moves.getOrNull(vm.step)
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            if (nextMove != null) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    MoveBadge(nextMove, vm, big = true)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Bước tiếp theo (${vm.step + 1}/$n)", style = MaterialTheme.typography.labelMedium)
                        Text(Moves.faceName(nextMove), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(Moves.description(nextMove), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                Text(
                    if (n == 0) "Khối Rubik đã được giải sẵn!" else "🎉 Hoàn thành! Khối Rubik đã được giải.",
                    Modifier.fillMaxWidth().padding(18.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { if (n == 0) 1f else vm.step / n.toFloat() }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = { playing = false; launchLocked { vm.step = 0 } }) { Text("⏮", fontSize = 18.sp) }
            FilledTonalButton(onClick = { playing = false; launchLocked { backward() } }, enabled = vm.step > 0) { Text("◀", fontSize = 18.sp) }
            Button(onClick = { playing = !playing }, enabled = n > 0) { Text(if (playing) "⏸" else "▶", fontSize = 20.sp) }
            FilledTonalButton(onClick = { playing = false; launchLocked { forward() } }, enabled = vm.step < n) { Text("▶", fontSize = 18.sp) }
            FilledTonalButton(onClick = { playing = false; launchLocked { vm.step = n } }) { Text("⏭", fontSize = 18.sp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tốc độ ${"%.1f".format(speed)}x", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(90.dp))
            Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.5f..3f, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MoveBadge(m: Int, vm: AppViewModel, big: Boolean = false) {
    val col = vm.classColor(m / 3)
    Box(
        Modifier.size(if (big) 56.dp else 42.dp).background(Color(col), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            Moves.notation(m),
            color = if (ColorUtils.isLight(col)) Color.Black else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (big) 24.sp else 18.sp
        )
    }
}

@Composable
private fun StepsTab(vm: AppViewModel) {
    val moves = vm.solution
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            HoldHint(vm)
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Tổng cộng ${moves.size} bước", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    SelectionContainer {
                        Text(
                            moves.joinToString(" ") { Moves.notation(it) }.ifEmpty { "(không cần xoay)" },
                            fontFamily = FontFamily.Monospace, fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Ký hiệu: chữ cái = mặt (U trên, D dưới, R phải, L trái, F trước, B sau). " +
                            "Không dấu = xoay 90° theo chiều kim đồng hồ khi nhìn thẳng vào mặt đó; ' = ngược chiều; 2 = xoay 180°.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Chạm vào một bước để xem mô phỏng tại bước đó.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        itemsIndexed(moves) { i, m ->
            val done = i < vm.step
            val current = i == vm.step
            Card(
                Modifier.fillMaxWidth().clickable { vm.step = i; vm.tab = 0 },
                colors = CardDefaults.cardColors(
                    containerColor = if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(30.dp).background(
                            if (done) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surface, CircleShape
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (done) "✓" else "${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    MoveBadge(m, vm)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${Moves.faceName(m)} (${vm.className(m / 3)})", fontWeight = FontWeight.SemiBold)
                        Text(Moves.description(m), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
