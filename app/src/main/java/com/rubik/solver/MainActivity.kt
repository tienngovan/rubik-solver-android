package com.rubik.solver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rubik.solver.scan.ReviewScreen
import com.rubik.solver.scan.ScanScreen
import com.rubik.solver.ui.AppViewModel
import com.rubik.solver.ui.GuideContent
import com.rubik.solver.ui.HomeScreen
import com.rubik.solver.ui.ResultScreen
import com.rubik.solver.ui.Screen

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7AA2FF),
                    background = Color(0xFF101318),
                    surface = Color(0xFF101318),
                )
            ) {
                val vm: AppViewModel = viewModel()
                BackHandler(enabled = vm.screen != Screen.Home) { vm.back() }
                Scaffold(
                    topBar = {
                        if (vm.screen != Screen.Home) {
                            TopAppBar(
                                title = {
                                    Text(
                                        when (vm.screen) {
                                            Screen.Scan -> "Quét Rubik"
                                            Screen.Review -> "Kiểm tra màu"
                                            Screen.Result -> "Lời giải"
                                            Screen.Guide -> "Hướng dẫn"
                                            Screen.Home -> ""
                                        }
                                    )
                                },
                                navigationIcon = { TextButton(onClick = { vm.back() }) { Text("←  Quay lại") } }
                            )
                        }
                    }
                ) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        when (vm.screen) {
                            Screen.Home -> HomeScreen(vm)
                            Screen.Scan -> ScanScreen(vm)
                            Screen.Review -> ReviewScreen(vm)
                            Screen.Result -> ResultScreen(vm)
                            Screen.Guide -> GuideContent()
                        }
                    }
                }
            }
        }
    }
}
