package com.example.cardsworkout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cardsworkout.ui.DrawScreen
import com.example.cardsworkout.ui.Screen
import com.example.cardsworkout.ui.SetupScreen
import com.example.cardsworkout.ui.StatsScreen
import com.example.cardsworkout.ui.WorkoutViewModel
import com.example.cardsworkout.ui.theme.CardsWorkoutTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CardsWorkoutTheme {
                val vm: WorkoutViewModel = viewModel()
                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(vm.message) {
                    vm.message?.let {
                        snackbarHostState.showSnackbar(it)
                        vm.messageShown()
                    }
                }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { innerPadding ->
                    val contentModifier = Modifier.padding(innerPadding)
                    when (vm.screen) {
                        Screen.Setup -> SetupScreen(vm, contentModifier)
                        Screen.Draw -> DrawScreen(vm, contentModifier)
                        Screen.Stats -> StatsScreen(vm, contentModifier)
                    }
                }
            }
        }
    }
}
