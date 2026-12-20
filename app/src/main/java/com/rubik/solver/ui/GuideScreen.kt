package com.rubik.solver.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rubik.solver.cube.Cube3DView
import com.rubik.solver.cube.CubeModel
import com.rubik.solver.cube.TurnAnim
import com.rubik.solver.scan.ColorUtils
import com.rubik.solver.solver.FaceCube
import com.rubik.solver.solver.Moves
import kotlinx.coroutines.delay

/** Colour schemes for the demos (class order U R F D L B → index into ColorUtils.REFS). */
private val WHITE_TOP = intArrayOf(0, 2, 5, 1, 3, 4)  // trắng trên, xanh lá trước, đỏ phải
private val YELLOW_TOP = intArrayOf(1, 3, 5, 0, 2, 4) // vàng trên, xanh lá trước, cam phải

private fun colorsOf(scheme: IntArray) = IntArray(6) { ColorUtils.REFS[scheme[it]].argb }

private class Alg(val title: String, val moves: String, val repeat: Int = 1, val whiteTop: Boolean)

private class Section(
    val number: String,
    val title: String,
    val goal: String,
    val steps: List<String>,
    val tip: String? = null,
    val algs: List<Alg> = emptyList(),
)

private val SECTIONS = listOf(
    Section(
        "A", "Nhận diện khối Rubik",
        "Hiểu cấu tạo khối trước khi giải.",
        listOf(
            "6 ô TÂM không bao giờ đổi chỗ với nhau. Màu ô tâm chính là màu của cả mặt đó khi đã giải xong. Trắng đối diện vàng, đỏ đối diện cam, xanh lá đối diện xanh dương.",
            "12 khối CẠNH, mỗi khối có 2 màu. Ví dụ cạnh trắng–đỏ phải nằm giữa tâm trắng và tâm đỏ.",
            "8 khối GÓC, mỗi khối có 3 màu. Ví dụ góc trắng–đỏ–xanh lá nằm ở chỗ giao của ba tâm đó.",
            "Giải Rubik là đưa từng khối cạnh và góc về ĐÚNG CHỖ, và ĐÚNG HƯỚNG (màu khớp với tâm).",
            "Không có khối \"trắng–vàng\" hay \"đỏ–cam\", vì hai màu đối diện không bao giờ nằm chung một khối. Dùng điều này để kiểm tra kết quả quét.",
        ),
        "Muốn biết một khối thuộc về đâu, hãy nhìn các màu của nó và tìm những ô tâm có màu tương ứng."
    ),
    Section(
        "B", "Ký hiệu các bước xoay",
        "Cầm khối sao cho một mặt hướng thẳng về bạn: đó là mặt TRƯỚC (F).",
        listOf(
            "U = mặt Trên, D = mặt Dưới, R = mặt Phải, L = mặt Trái, F = mặt Trước, B = mặt Sau.",
            "Chữ cái đứng một mình (ví dụ R): xoay mặt đó 90° theo chiều kim đồng hồ, khi nhìn thẳng vào mặt đó.",
            "Có dấu phẩy (R'): xoay 90° ngược chiều kim đồng hồ.",
            "Có số 2 (R2): xoay 180°, chiều nào cũng được.",
            "Mẹo nhớ: R thì đẩy mặt trước đi LÊN, R' thì kéo XUỐNG. U thì mặt trước chạy sang TRÁI.",
        ),
        "Trong suốt một công thức, giữ nguyên cách cầm khối. Chỉ xoay mặt, không xoay cả khối."
    ),
    Section(
        "C", "Quét khối bằng app",
        "App giải trực tiếp cho bạn, thường trong khoảng 20 bước.",
        listOf(
            "Chọn \"Quét bằng camera\". Đặt khối vừa khít khung lưới 3×3, ở nơi đủ sáng và không bị lóa.",
            "Quét theo thứ tự: Trước → Phải → Sau → Trái (mỗi lần xoay cả khối sang trái 90°, giữ nguyên mặt trên).",
            "Quay lại mặt Trước rồi lật để quét mặt Trên (mặt trước nằm ở cạnh dưới khung), sau đó lật để quét mặt Dưới (mặt trước nằm ở cạnh trên khung).",
            "Ở màn hình Kiểm tra màu, so sánh với khối thật. Chạm để sửa ô sai. Mỗi màu phải có đúng 9 ô.",
            "Bấm Giải, rồi làm theo tab Mô phỏng. Nhớ cầm khối đúng như dòng \"Cầm khối\" ghi.",
        )
    ),
    Section(
        "1", "Dấu cộng trắng",
        "Tạo dấu cộng trắng trên mặt trên, các cạnh khớp màu với tâm bên cạnh.",
        listOf(
            "Cầm khối với tâm TRẮNG ở trên.",
            "Tìm một cạnh có màu trắng. Xoay mặt dưới (D) cho đến khi màu còn lại của cạnh nằm ngay dưới tâm cùng màu.",
            "Nếu ô trắng của cạnh hướng xuống dưới: xoay mặt đó 2 lần (F2) để đưa cạnh lên trên.",
            "Nếu cạnh đã lên trên đúng chỗ nhưng bị ngược màu (ô trắng nằm ở mặt trước): dùng F U' R U.",
            "Lặp lại cho cả 4 cạnh trắng.",
        ),
        "Đây là bước trực giác: thử, quan sát và tự tìm cách. Đừng lo nếu lúc đầu chậm.",
        listOf(
            Alg("Đưa cạnh từ dưới lên", "F2", whiteTop = true),
            Alg("Sửa cạnh bị ngược màu", "F U' R U", whiteTop = true),
        )
    ),
    Section(
        "2", "Các góc trắng (hoàn thành tầng 1)",
        "Mặt trắng hoàn chỉnh, các ô viền tầng 1 khớp màu với tâm.",
        listOf(
            "Vẫn giữ trắng ở trên. Tìm một góc có màu trắng nằm ở tầng dưới.",
            "Xoay D để đưa góc đó xuống ngay dưới vị trí đích của nó (vị trí giữa 3 tâm cùng màu với góc).",
            "Cầm khối sao cho vị trí đích nằm ở góc trên-phải-trước.",
            "Lặp lại R' D' R D cho đến khi góc vào đúng chỗ với màu trắng hướng lên (2, 4 hoặc 6 lần).",
            "Làm tương tự với 4 góc trắng.",
        ),
        "Nếu góc trắng bị kẹt ở tầng trên nhưng sai chỗ: làm R' D' R D một lần để đẩy nó xuống dưới, rồi làm lại.",
        listOf(Alg("Xoay góc vào chỗ (R' D' R D × 2)", "R' D' R D", repeat = 2, whiteTop = true))
    ),
    Section(
        "3", "Tầng giữa",
        "Đặt 4 cạnh của tầng giữa (các cạnh không có màu vàng).",
        listOf(
            "LẬT khối: từ giờ mặt VÀNG ở trên, mặt trắng đã xong nằm dưới.",
            "Tìm một cạnh ở tầng trên KHÔNG có màu vàng. Xoay U cho đến khi màu mặt trước của cạnh khớp với tâm trước, tạo thành hình chữ \"T\" ngược.",
            "Nếu màu trên của cạnh trùng với tâm bên PHẢI: dùng công thức sang phải.",
            "Nếu trùng với tâm bên TRÁI: dùng công thức sang trái.",
            "Nếu một cạnh bị kẹt sai ở tầng giữa: dùng một công thức bất kỳ để đẩy nó lên tầng trên, rồi làm lại.",
        ),
        null,
        listOf(
            Alg("Đưa cạnh sang phải", "U R U' R' U' F' U F", whiteTop = false),
            Alg("Đưa cạnh sang trái", "U' L' U L U F U' F'", whiteTop = false),
        )
    ),
    Section(
        "4", "Dấu cộng vàng",
        "Tạo dấu cộng vàng ở mặt trên (chưa cần quan tâm các góc).",
        listOf(
            "Nhìn mặt trên, chỉ để ý 4 ô cạnh màu vàng. Có 4 trường hợp: chỉ một chấm, hình chữ L, đường thẳng, hoặc đã có dấu cộng.",
            "Chỉ một chấm: làm công thức 1 lần để có chữ L, rồi tiếp tục.",
            "Chữ L: xoay U để chữ L nằm ở góc TRÊN-TRÁI (hai ô vàng ở phía sau và bên trái), rồi làm công thức.",
            "Đường thẳng: xoay U cho đường nằm NGANG, rồi làm công thức.",
        ),
        null,
        listOf(Alg("Dấu cộng vàng", "F R U R' U' F'", whiteTop = false))
    ),
    Section(
        "5", "Khớp các cạnh vàng",
        "Màu bên của 4 cạnh vàng khớp với các tâm bên cạnh.",
        listOf(
            "Xoay U cho đến khi ít nhất 2 cạnh khớp màu với tâm của nó.",
            "Nếu 2 cạnh khớp nằm kề nhau: cầm khối sao cho chúng ở phía SAU và bên PHẢI, rồi làm công thức (đổi chỗ cạnh trước và cạnh trái).",
            "Nếu 2 cạnh khớp nằm đối diện nhau: làm công thức 1 lần, rồi quay lại trường hợp kề nhau.",
        ),
        null,
        listOf(Alg("Đổi cạnh trước và trái", "R U R' U R U2 R' U", whiteTop = false))
    ),
    Section(
        "6", "Đặt các góc vàng vào đúng chỗ",
        "Mỗi góc vàng nằm đúng vị trí (giữa 3 tâm cùng màu), có thể chưa đúng hướng.",
        listOf(
            "Tìm một góc đã nằm đúng chỗ, dù bị xoay cũng được. Cầm khối sao cho góc đó ở TRÊN-PHẢI-TRƯỚC.",
            "Làm công thức: 3 góc còn lại đổi chỗ vòng tròn. Lặp lại cho đến khi cả 4 góc đúng chỗ.",
            "Nếu chưa có góc nào đúng chỗ: làm công thức 1 lần từ vị trí bất kỳ, sẽ có một góc đúng.",
        ),
        null,
        listOf(Alg("Hoán vị 3 góc (giữ góc trên-phải-trước)", "U R U' L' U R' U' L", whiteTop = false))
    ),
    Section(
        "7", "Xoay các góc vàng (hoàn thành!)",
        "Lật mặt vàng của từng góc lên trên.",
        listOf(
            "Cầm khối với vàng ở trên. Đưa một góc chưa đúng hướng về vị trí TRÊN-PHẢI-TRƯỚC.",
            "Lặp lại R' D' R D cho đến khi ô vàng của góc này hướng lên (2 hoặc 4 lần).",
            "KHÔNG xoay cả khối. Chỉ xoay mặt U để đưa góc chưa đúng tiếp theo vào vị trí trên-phải-trước, rồi lặp lại.",
            "Giữa chừng hai tầng dưới trông như bị xáo trộn. Đó là bình thường, chúng sẽ tự trở về khi mọi góc đã đúng.",
            "Cuối cùng xoay U để khớp tầng trên. Xong! 🎉",
        ),
        "Sai lầm phổ biến nhất ở bước này: xoay cả khối hoặc dừng giữa chừng. Hãy tin công thức!",
        listOf(Alg("Xoay góc (R' D' R D × 2)", "R' D' R D", repeat = 2, whiteTop = false))
    ),
)

@Composable
fun GuideContent(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Hướng dẫn giải Rubik 3×3", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Phương pháp cho người mới bắt đầu: giải theo từng tầng, gồm 7 bước và chỉ cần nhớ vài công thức ngắn. " +
                    "Bấm ▶ dưới mỗi công thức để xem mô phỏng 3D.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(SECTIONS) { SectionCard(it) }
    }
}

@Composable
private fun SectionCard(s: Section) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(s.number, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text("🎯 ${s.goal}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            s.steps.forEach {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•  ", style = MaterialTheme.typography.bodyMedium)
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
            s.tip?.let {
                Spacer(Modifier.height(6.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text("💡 $it", Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            s.algs.forEach {
                Spacer(Modifier.height(10.dp))
                AlgorithmDemo(it)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlgorithmDemo(alg: Alg) {
    val base = remember(alg) { Moves.parse(alg.moves) }
    val moves = remember(alg) { List(alg.repeat) { base }.flatten() }
    val start = remember(alg) {
        CubeModel.fromFacelets(FaceCube.solved()).applyAll(moves.reversed().map { Moves.inverse(it) })
    }
    val colors = remember(alg) { colorsOf(if (alg.whiteTop) WHITE_TOP else YELLOW_TOP) }
    var model by remember(alg) { mutableStateOf(start) }
    var current by remember(alg) { mutableIntStateOf(-1) }
    var playing by remember(alg) { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        model = start
        delay(350)
        for (i in moves.indices) {
            current = i
            progress.snapTo(0f)
            progress.animateTo(1f, tween(if (moves[i] % 3 == 1) 650 else 480, easing = FastOutSlowInEasing))
            model = model.apply(moves[i])
            current = -1
            delay(140)
        }
        playing = false
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(alg.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                moves.forEachIndexed { i, m ->
                    val active = i == current
                    Box(
                        Modifier
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            Moves.notation(m), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else Color.Unspecified
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Cube3DView(
                    model, colors, Modifier.weight(1f).height(190.dp),
                    anim = if (current >= 0) TurnAnim(moves[current], progress.value) else null,
                    interactive = false,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalButton(onClick = { if (!playing) playing = true }, enabled = !playing) {
                        Text(if (playing) "Đang chạy…" else "▶ Xem")
                    }
                    Text(
                        if (alg.whiteTop) "Trắng ở trên" else "Vàng ở trên",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
