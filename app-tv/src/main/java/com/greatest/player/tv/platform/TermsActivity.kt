package com.greatest.player.tv.platform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.greatest.player.core.theme.ThemePrefs
import com.greatest.player.core.terms.TermsText
import com.greatest.player.tv.R
import com.greatest.player.tv.ui.GreatestTvTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Shows the neutral in-app terms copy without accounts or payments. */
@AndroidEntryPoint
class TermsActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: ThemePrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GreatestTvTheme(themePrefs) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.terms_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = TermsText.SUMMARY,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }
    }
}
