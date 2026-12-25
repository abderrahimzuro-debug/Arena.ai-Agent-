package com.ilham.app.ui.mushaf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ilham.app.R

/** Ornate ayah-end marker, e.g. ﴿7﴾ . */
internal fun formatAyahMarker(number: Int): String = "\uFD3F$number\uFD3E"

internal fun formatMillis(millis: Int): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

@Composable
internal fun CenteredMessage(text: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun CenteredLoading(text: String) {
    CenteredMessage(text)
}

/** Source attribution (Tanzil, CC BY 3.0) and the offline-cache controls for recitations. */
@Composable
internal fun QuranAttributionCard(reciterName: String, downloadedCount: Int, onClearCache: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.about_sources_title), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text(stringResource(R.string.quran_attribution), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.recitation_attribution, reciterName), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.downloaded_count, downloadedCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.clear_cache))
            }
        }
    }
}
