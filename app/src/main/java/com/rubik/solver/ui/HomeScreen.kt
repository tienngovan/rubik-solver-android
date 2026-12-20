package com.rubik.solver.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rubik.solver.cube.Cube3DView
import com.rubik.solver.cube.CubeModel
import com.rubik.solver.scan.ColorUtils
import com.rubik.solver.solver.FaceCube
import com.rubik.solver.solver.Moves

@Composable
fun HomeScreen(vm: AppViewModel) {
    val model = remember { CubeModel.fromFacelets(FaceCube.solved()).applyAll(Moves.parse("R U R' U'")) }
    val colors = remember { IntArray(6) { ColorUtils.REFS[ColorUtils.DEFAULT_SCHEME[it]].argb } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Rubik Solver", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(
            "Quét 6 mặt bằng camera, nhận lời giải ~20 bước và xem mô phỏng 3D",
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Cube3DView(model, colors, Modifier.fillMaxWidth(0.7f).aspectRatio(1f))
        Button(onClick = { vm.startScan() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("📷  Quét bằng camera")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { vm.manualInput() }, modifier = Modifier.fillMaxWidth()) { Text("Nhập màu thủ công") }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { vm.randomCube() }, modifier = Modifier.fillMaxWidth()) { Text("Thử với khối xáo trộn ngẫu nhiên") }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { vm.screen = Screen.Guide }, modifier = Modifier.fillMaxWidth()) { Text("📖  Hướng dẫn giải Rubik") }
    }
}
