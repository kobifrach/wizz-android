package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.screens.FlightSearchScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.FlightSearchViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: FlightSearchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                FlightSearchScreen(viewModel = viewModel)
            }
        }
    }
}
