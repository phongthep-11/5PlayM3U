package com.j5play.m3u

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.j5play.m3u.ui.J5AppScreen
import com.j5play.m3u.ui.MainViewModel
import com.j5play.m3u.ui.theme.J5PlayTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val m3uFilePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importM3uFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            J5PlayTheme {
                J5AppScreen(
                    viewModel = viewModel,
                    onPickM3uFile = {
                        m3uFilePicker.launch(
                            arrayOf(
                                "audio/x-mpegurl",
                                "application/vnd.apple.mpegurl",
                                "application/x-mpegurl",
                                "text/plain",
                                "*/*"
                            )
                        )
                    }
                )
            }
        }
    }
}
