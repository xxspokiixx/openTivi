package com.greatest.player.guide

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.greatest.player.core.guide.GuideViewModel
import com.greatest.player.ui.GreatestTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GuideActivity : ComponentActivity() {

    @javax.inject.Inject
    lateinit var themePrefs: com.greatest.player.core.theme.ThemePrefs

    private val viewModel: GuideViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GreatestTheme(themePrefs) {
                val state by viewModel.state.collectAsState()
                GuideScreenContent(state)
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, GuideActivity::class.java))
        }
    }
}
