package com.ilham.app.ui.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilham.app.R
import com.ilham.app.adhkar.AdhkarTime
import com.ilham.app.adhkar.AdhkarViewModel
import com.ilham.app.adhkar.Dhikr
import com.ilham.app.ui.mushaf.CenteredLoading
import com.ilham.app.ui.mushaf.CenteredMessage

private val GROUP_ORDER = listOf(AdhkarTime.MORNING, AdhkarTime.EVENING, AdhkarTime.DAY, AdhkarTime.BOTH)

@Composable
fun AdhkarListScreen(viewModel: AdhkarViewModel, onOpen: (String) -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val data = collection

    if (data == null) {
        if (loadFailed) CenteredMessage(stringResource(R.string.adhkar_load_error))
        else CenteredLoading(stringResource(R.string.loading_adhkar))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GROUP_ORDER.forEach { time ->
            val group = data.ofTime(time)
            if (group.isNotEmpty()) {
                item(key = "header-${time.key}") {
                    Text(
                        stringResource(groupTitle(time)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
                items(group, key = { it.id }) { dhikr ->
                    DhikrCard(
                        dhikr = dhikr,
                        count = counts[dhikr.id] ?: 0,
                        onOpen = { onOpen(dhikr.id) },
                        onIncrement = { viewModel.increment(dhikr.id) },
                    )
                }
            }
        }
        item {
            AdhkarAttributionCard()
        }
    }
}

internal fun groupTitle(time: AdhkarTime): Int = when (time) {
    AdhkarTime.MORNING -> R.string.adhkar_group_morning
    AdhkarTime.EVENING -> R.string.adhkar_group_evening
    AdhkarTime.DAY -> R.string.adhkar_group_day
    AdhkarTime.BOTH -> R.string.adhkar_group_both
}

@Composable
private fun DhikrCard(dhikr: Dhikr, count: Int, onOpen: () -> Unit, onIncrement: () -> Unit) {
    val done = count >= dhikr.count
    Card(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(dhikr.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            dhikr.primaryArabic?.let { arabic ->
                Text(
                    arabic,
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    lineHeight = 36.sp,
                    textAlign = TextAlign.Justify,
                    maxLines = 4,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.counter_progress, count, dhikr.count),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onIncrement) { Text(stringResource(R.string.counter_increment)) }
            }
        }
    }
}

@Composable
private fun AdhkarAttributionCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.about_sources_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.adhkar_attribution), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.adhkar_counter_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
