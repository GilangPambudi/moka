package dev.pambudi.moka.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.pambudi.moka.R
import dev.pambudi.moka.ui.EmptyState
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.TabInsets

/** Iteration 1: only the empty state. Saved clips arrive with the download job. */
@Composable
fun HistoryScreen(onStart: () -> Unit) {
    Scaffold(contentWindowInsets = TabInsets) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(stringResource(R.string.history_title))
            EmptyState(Icons.Filled.History, stringResource(R.string.empty_history_title), stringResource(R.string.empty_history_body))
            Button(onClick = onStart, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.ContentCut, null)
                Text(stringResource(R.string.make_clip), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
