package com.ilham.app.ui.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilham.app.R
import com.ilham.app.quran.Surah
import com.ilham.app.quran.MushafViewModel

@Composable
fun MushafListScreen(viewModel: MushafViewModel, onOpenSurah: (Int) -> Unit) {
    val quran by viewModel.quran.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val lastRead by viewModel.lastRead.collectAsStateWithLifecycle()
    val downloadedCount by viewModel.downloadedCount.collectAsStateWithLifecycle()
    val text = quran

    if (text == null) {
        if (loadFailed) CenteredMessage(stringResource(R.string.quran_load_error))
        else CenteredLoading(stringResource(R.string.loading_quran))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        lastRead?.let { position ->
            val name = text.surah(position.surah)?.nameAr
            if (name != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), onClick = { onOpenSurah(position.surah) }) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.last_read), style = MaterialTheme.typography.labelLarge)
                                Text(
                                    stringResource(R.string.last_read_position, name, position.ayah),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            OutlinedButton(onClick = { onOpenSurah(position.surah) }) {
                                Text(stringResource(R.string.continue_reading))
                            }
                        }
                    }
                }
            }
        }
        items(text.surahs, key = { it.number }) { surah ->
            SurahRow(surah = surah, onClick = { onOpenSurah(surah.number) })
        }
        item {
            QuranAttributionCard(
                reciterName = viewModel.reciterName,
                downloadedCount = downloadedCount,
                onClearCache = viewModel::clearRecitationCache,
            )
        }
    }
}

@Composable
internal fun SurahRow(surah: Surah, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text("${surah.number}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(surah.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${surah.nameEn} · " + stringResource(if (surah.revelation == "M") R.string.revelation_makki else R.string.revelation_madani),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.surah_ayah_count, surah.ayahCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
