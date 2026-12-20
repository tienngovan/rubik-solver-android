package com.rubik.solver.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rubik.solver.ui.AppViewModel

@Composable
fun ReviewScreen(vm: AppViewModel) {
    var selected by remember { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "So sánh với khối thật. Nếu sai, chọn màu bên dưới rồi chạm vào ô cần sửa.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        CubeNet(
            facelets = vm.facelets,
            colorOf = { vm.classColor(it) },
            onTap = { vm.paint(it, selected) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (k in 0 until 6) {
                val count = vm.facelets.count { it == k }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(40.dp)
                            .border(BorderStroke(if (k == selected) 3.dp else 1.dp, if (k == selected) MaterialTheme.colorScheme.primary else Color.Gray), CircleShape)
                            .padding(4.dp)
                            .background(Color(vm.classColor(k)), CircleShape)
                            .clickable { selected = k }
                    )
                    Text("$count/9", style = MaterialTheme.typography.labelSmall, color = if (count == 9) Color.Unspecified else Color(0xFFFF6B6B))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        vm.error?.let {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0x33FF5252)), modifier = Modifier.fillMaxWidth()) {
                Text(it, Modifier.padding(12.dp), color = Color(0xFFFF8A80))
            }
            Spacer(Modifier.height(12.dp))
        }
        Button(onClick = { vm.solve() }, enabled = !vm.solving, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (vm.solving) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.size(8.dp))
                Text("Đang tính lời giải…")
            } else Text("Giải Rubik ▶")
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.startScan() }, modifier = Modifier.weight(1f)) { Text("Quét lại") }
            OutlinedButton(onClick = { vm.randomCube() }, modifier = Modifier.weight(1f)) { Text("Ngẫu nhiên") }
        }
    }
}

/** Unfolded cube:      U
 *                    L F R B
 *                      D       */
@Composable
fun CubeNet(facelets: IntArray, colorOf: (Int) -> Int, onTap: ((Int) -> Unit)?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val cell: Dp = maxWidth / 12
        val faceSize = cell * 3
        // face index -> (col, row) in the net
        val layout = mapOf(0 to (1 to 0), 4 to (0 to 1), 2 to (1 to 1), 1 to (2 to 1), 5 to (3 to 1), 3 to (1 to 2))
        Box(Modifier.size(maxWidth, faceSize * 3)) {
            for ((face, pos) in layout) {
                Column(Modifier.offset(faceSize * pos.first, faceSize * pos.second).padding(2.dp)) {
                    for (r in 0 until 3) Row {
                        for (c in 0 until 3) {
                            val i = face * 9 + r * 3 + c
                            val mod = Modifier.size(cell - 4.dp / 3).padding(1.dp)
                                .background(Color(colorOf(facelets[i])), RoundedCornerShape(3.dp))
                                .let { m -> if (i % 9 == 4) m.border(1.5.dp, Color.Black.copy(alpha = 0.5f), RoundedCornerShape(3.dp)) else m }
                            Box(if (onTap != null && i % 9 != 4) mod.clickable { onTap(i) } else mod)
                        }
                    }
                }
            }
        }
    }
}
