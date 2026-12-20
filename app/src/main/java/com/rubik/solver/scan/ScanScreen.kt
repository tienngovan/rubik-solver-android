package com.rubik.solver.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rubik.solver.ui.AppViewModel
import java.util.concurrent.Executors

/** Scan order: F, R, B, L, U, D (face indices U=0 R=1 F=2 D=3 L=4 B=5). */
val SCAN_ORDER = intArrayOf(2, 1, 5, 4, 0, 3)
private val FACE_TITLE = arrayOf("TRÊN (U)", "PHẢI (R)", "TRƯỚC (F)", "DƯỚI (D)", "TRÁI (L)", "SAU (B)")
private val FACE_SHORT = arrayOf("U", "R", "F", "D", "L", "B")

private fun instruction(face: Int): String = when (face) {
    2 -> "Hướng một mặt bất kỳ về camera — đây là mặt TRƯỚC. Ghi nhớ mặt đang hướng lên trên (mặt TRÊN) và giữ nguyên trong suốt quá trình."
    1 -> "Xoay cả khối sang TRÁI 90° (mặt bên phải quay về camera). Mặt trên vẫn ở trên."
    5 -> "Tiếp tục xoay cả khối sang TRÁI 90°. Mặt trên vẫn ở trên."
    4 -> "Tiếp tục xoay cả khối sang TRÁI 90°. Mặt trên vẫn ở trên."
    0 -> "Xoay về mặt TRƯỚC ban đầu, rồi lật khối để mặt TRÊN hướng về camera (mặt trước nằm ở cạnh dưới khung)."
    else -> "Xoay về mặt TRƯỚC ban đầu, rồi lật khối để mặt DƯỚI hướng về camera (mặt trước nằm ở cạnh trên khung)."
}

@Composable
fun ScanScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    if (!granted) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Ứng dụng cần quyền camera để quét màu các mặt Rubik.", textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Cấp quyền camera") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.manualInput() }) { Text("Nhập màu thủ công") }
        }
        return
    }

    var current by remember { mutableStateOf(SCAN_ORDER[0]) }
    var live by remember { mutableStateOf<IntArray?>(null) }
    var torch by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val allDone = (0 until 6).all { vm.captured[it] != null }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val idx = SCAN_ORDER.indexOf(current)
        Text("Mặt ${idx + 1}/6: ${FACE_TITLE[current]}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Card(Modifier.fillMaxWidth()) {
            Text(instruction(current), Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(10.dp))

        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color.Black)
        ) {
            CameraPreview(
                onColors = { live = it },
                onCamera = { camera = it },
                modifier = Modifier.fillMaxSize()
            )
            GridOverlay(live, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                torch = !torch
                camera?.cameraControl?.enableTorch(torch)
            }) { Text(if (torch) "Tắt đèn" else "Bật đèn") }
            Button(
                onClick = {
                    val c = live ?: return@Button
                    vm.capture(current, c)
                    val next = SCAN_ORDER.firstOrNull { vm.captured[it] == null }
                    if (next != null) current = next
                },
                enabled = live != null,
                modifier = Modifier.weight(1f)
            ) { Text("Chụp mặt ${FACE_SHORT[current]}", fontSize = 16.sp) }
        }
        Spacer(Modifier.height(12.dp))

        Text("Đã quét (chạm để quét lại):", style = MaterialTheme.typography.labelLarge, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (f in SCAN_ORDER) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { current = f }) {
                    MiniFace(vm.captured[f], selected = f == current)
                    Text(FACE_SHORT[f], style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = { vm.finishScan() }, enabled = allDone, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (allDone) "Tiếp tục: kiểm tra màu ▶" else "Quét đủ 6 mặt để tiếp tục")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Mẹo: quét ở nơi đủ sáng, tránh bóng loá; đặt khối vừa khít khung lưới.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniFace(colors: IntArray?, selected: Boolean) {
    val border = if (selected) MaterialTheme.colorScheme.primary else Color.Gray
    Column(
        Modifier.border(BorderStroke(if (selected) 2.dp else 1.dp, border), RoundedCornerShape(4.dp)).padding(3.dp)
    ) {
        for (r in 0 until 3) Row {
            for (c in 0 until 3) {
                val col = colors?.get(r * 3 + c)?.let { Color(it) } ?: Color(0xFF333333)
                Box(Modifier.padding(1.dp).size(11.dp).background(col, RoundedCornerShape(2.dp)))
            }
        }
    }
}

@Composable
private fun GridOverlay(live: IntArray?, modifier: Modifier) {
    Canvas(modifier) {
        val side = size.minDimension * ColorAnalyzer.GRID_FRACTION
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val cell = side / 3f
        for (r in 0 until 3) for (c in 0 until 3) {
            val x = left + c * cell
            val y = top + r * cell
            drawRoundRect(
                Color.White, Offset(x + 3, y + 3), Size(cell - 6, cell - 6),
                CornerRadius(12f, 12f), style = Stroke(width = 3f)
            )
            live?.let {
                val ref = ColorUtils.REFS[ColorUtils.liveClassify(it[r * 3 + c])]
                drawCircle(Color.Black.copy(alpha = 0.6f), cell * 0.17f, Offset(x + cell / 2, y + cell / 2))
                drawCircle(Color(ref.argb), cell * 0.14f, Offset(x + cell / 2, y + cell / 2))
            }
        }
    }
}

@Composable
private fun CameraPreview(onColors: (IntArray) -> Unit, onCamera: (Camera) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            val p = future.get()
            provider = p
            val selector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build()
            val preview = Preview.Builder().setResolutionSelector(selector).build()
            preview.setSurfaceProvider(previewView.surfaceProvider)
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(selector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
            analysis.setAnalyzer(executor, ColorAnalyzer { colors -> mainExecutor.execute { onColors(colors) } })
            try {
                p.unbindAll()
                onCamera(p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis))
            } catch (_: Exception) {
            }
        }, mainExecutor)
        onDispose {
            provider?.unbindAll()
            executor.shutdown()
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}
