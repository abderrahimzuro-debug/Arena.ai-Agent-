package com.ilham.app.ui.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilham.app.R
import com.ilham.app.adhkar.AdhkarViewModel
import com.ilham.app.adhkar.Dhikr
import com.ilham.app.ui.mushaf.CenteredLoading
import com.ilham.app.ui.mushaf.CenteredMessage

@Composable
fun AdhkarDetailScreen(viewModel: AdhkarViewModel, dhikrId: String, onBack: () -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val data = collection
    if (data == null) {
        CenteredLoading(stringResource(R.string.loading_adhkar))
        return
    }
    val dhikr = data.byId(dhikrId)
    if (dhikr == null) {
        CenteredMessage(stringResource(R.string.adhkar_load_error))
        return
    }
    val count = counts[dhikr.id] ?: 0
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(dhikr.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        dhikr.pre?.let { pre ->
            item { ArabicBlock(pre) }
        }
        if (dhikr.sections.isNotEmpty()) {
            items(dhikr.sections) { section ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        section.title?.let { Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                        section.pre?.let { ArabicBlock(it, size = 17) }
                        ArabicBlock(section.ar)
                        section.en?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        } else {
            dhikr.ar?.let { arabic -> item { ArabicBlock(arabic) } }
            dhikr.en?.let { en -> item { Text(en, style = MaterialTheme.typography.bodyLarge) } }
        }
        dhikr.arExtended?.let { extra ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.adhkar_extended_text), style = MaterialTheme.typography.labelLarge)
                        ArabicBlock(extra)
                        dhikr.enExtended?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
        item { VirtueCard(dhikr) }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dhikr.grade.isNotBlank()) {
                        Text(stringResource(R.string.adhkar_grade, dhikr.grade), style = MaterialTheme.typography.bodyMedium)
                    }
                    dhikr.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    if (dhikr.refs.isNotEmpty()) {
                        Text(stringResource(R.string.adhkar_sources), style = MaterialTheme.typography.labelLarge)
                        dhikr.refs.forEach { ref ->
                            val url = ref.url
                            if (url != null && url.startsWith("https://")) {
                                OutlinedButton(onClick = { uriHandler.openUri(url) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(ref.label)
                                }
                            } else {
                                Text(ref.label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        item {
            CounterCard(
                dhikr = dhikr,
                count = count,
                onIncrement = { viewModel.increment(dhikr.id) },
                onDecrement = { viewModel.decrement(dhikr.id) },
                onReset = { viewModel.reset(dhikr.id) },
            )
        }
    }
}

@Composable
private fun ArabicBlock(text: String, size: Int = 21) {
    Text(
        text,
        fontFamily = FontFamily.Serif,
        fontSize = size.sp,
        lineHeight = (size * 2).sp,
        textAlign = TextAlign.Justify,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun VirtueCard(dhikr: Dhikr) {
    if (dhikr.virtue == null && dhikr.virtues.isEmpty()) return
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.adhkar_virtue), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            dhikr.virtue?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            dhikr.virtues.forEach { item ->
                Text(item.label, style = MaterialTheme.typography.labelLarge)
                Text(item.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CounterCard(dhikr: Dhikr, count: Int, onIncrement: () -> Unit, onDecrement: () -> Unit, onReset: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.counter_progress, count, dhikr.count),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDecrement, enabled = count > 0, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.counter_decrement))
                }
                Button(onClick = onIncrement, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.counter_increment))
                }
            }
            OutlinedButton(onClick = onReset, enabled = count > 0, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.counter_reset))
            }
        }
    }
}
