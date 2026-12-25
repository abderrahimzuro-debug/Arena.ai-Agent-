package com.ilham.app.ui.duas

import androidx.annotation.StringRes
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
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilham.app.R
import com.ilham.app.duas.DuaCategory
import com.ilham.app.duas.DuaSegment
import com.ilham.app.duas.DuaViewModel
import com.ilham.app.ui.mushaf.CenteredLoading
import com.ilham.app.ui.mushaf.CenteredMessage

@StringRes
internal fun segmentLabelRes(id: Int): Int? = when (id) {
    1 -> R.string.duas_segment_1
    2 -> R.string.duas_segment_2
    3 -> R.string.duas_segment_3
    4 -> R.string.duas_segment_4
    5 -> R.string.duas_segment_5
    6 -> R.string.duas_segment_6
    7 -> R.string.duas_segment_7
    else -> null
}

@Composable
private fun segmentLabel(segment: DuaSegment): String =
    segmentLabelRes(segment.id)?.let { stringResource(it) } ?: segment.name

@Composable
fun DuasSegmentsScreen(viewModel: DuaViewModel, onOpenSegment: (Int) -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val data = collection
    if (data == null) {
        if (loadFailed) CenteredMessage(stringResource(R.string.duas_load_error))
        else CenteredLoading(stringResource(R.string.loading_duas))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(data.segments, key = { it.id }) { segment ->
            Card(modifier = Modifier.fillMaxWidth(), onClick = { onOpenSegment(segment.id) }) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(segmentLabel(segment), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.duas_counts_segment, segment.categories.size, segment.duaCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_sources_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.duas_attribution), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun DuasSegmentScreen(viewModel: DuaViewModel, segmentId: Int, onBack: () -> Unit, onOpenCategory: (Int) -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val data = collection
    if (data == null) {
        CenteredLoading(stringResource(R.string.loading_duas))
        return
    }
    val segment = data.segment(segmentId)
    if (segment == null) {
        CenteredMessage(stringResource(R.string.duas_load_error))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(segmentLabel(segment), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        items(segment.categories, key = { it.id }) { category: DuaCategory ->
            Card(modifier = Modifier.fillMaxWidth(), onClick = { onOpenCategory(category.id) }) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LtrContent {
                        Text(category.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        stringResource(R.string.duas_counts_category, category.titles.size, category.duaCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
