package com.ilham.app.ui.mushaf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.ilham.app.quran.AudioError
import com.ilham.app.quran.MushafViewModel
import com.ilham.app.quran.PlaybackStatus
import com.ilham.app.quran.QuranParser
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafSurahScreen(
    viewModel: MushafViewModel,
    surahNumber: Int,
    onBack: () -> Unit,
    onOpenSurah: (Int) -> Unit,
) {
    val quran by viewModel.quran.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val text = quran
    if (text == null) {
        CenteredLoading(stringResource(R.string.loading_quran))
        return
    }
    val surah = text.surah(surahNumber)
    if (surah == null) {
        CenteredMessage(stringResource(R.string.quran_load_error))
        return
    }
    val ayahs = text.ayahsOf(surahNumber)
    val listState = rememberLazyListState()
    var showSurahList by remember { mutableStateOf(false) }
    val isCurrent = playback.surah == surahNumber

    // Restore the saved ayah for this surah, then keep the saved position in sync while scrolling.
    LaunchedEffect(surahNumber) {
        val saved = viewModel.lastRead.value?.takeIf { it.surah == surahNumber }?.ayah ?: 1
        val ayah = saved.coerceIn(1, ayahs.size)
        if (ayah > 1) listState.scrollToItem(ayah)
        viewModel.markRead(surahNumber, ayah)
        snapshotFlow { listState.firstVisibleItemIndex }
            .filter { it > 0 }
            .distinctUntilChanged()
            .collect { index -> viewModel.markRead(surahNumber, index.coerceIn(1, ayahs.size)) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(surah.nameAr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                val page = ayahs.firstOrNull()?.page ?: 0
                val juz = ayahs.firstOrNull()?.juz ?: 0
                Text(
                    stringResource(R.string.juz_page, juz, page) + " · " + stringResource(R.string.surah_ayah_count, surah.ayahCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showSurahList = true }) {
                Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.surah_list))
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.recitation_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(viewModel.reciterName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            statusText(playback.status.takeIf { isCurrent }, playback.error.takeIf { isCurrent }),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Slider(
                            value = if (isCurrent) playback.progress else 0f,
                            onValueChange = { if (isCurrent) viewModel.seekRecitation(it) },
                            enabled = isCurrent && playback.durationMs > 0,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatMillis(if (isCurrent) playback.positionMs else 0), style = MaterialTheme.typography.labelSmall)
                            Text(formatMillis(if (isCurrent) playback.durationMs else 0), style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = { viewModel.togglePlayPause(surahNumber) }) {
                                if (playback.status == PlaybackStatus.DOWNLOADING && isCurrent) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        if (isCurrent && playback.status == PlaybackStatus.PLAYING) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(
                                        when {
                                            isCurrent && playback.status == PlaybackStatus.PLAYING -> R.string.recitation_pause
                                            isCurrent && playback.status == PlaybackStatus.PAUSED -> R.string.recitation_resume
                                            else -> R.string.recitation_play
                                        },
                                    ),
                                )
                            }
                            OutlinedButton(onClick = viewModel::stopRecitation, enabled = isCurrent) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.recitation_stop))
                            }
                        }
                    }
                }
            }
            items(ayahs, key = { it.number }) { ayah ->
                Text(
                    text = "${ayah.text} ${formatAyahMarker(ayah.number)}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 24.sp,
                    lineHeight = 46.sp,
                    textAlign = TextAlign.Justify,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { onOpenSurah(surahNumber - 1) }, enabled = surahNumber > 1) {
                        Text(stringResource(R.string.previous_surah))
                    }
                    OutlinedButton(onClick = { onOpenSurah(surahNumber + 1) }, enabled = surahNumber < QuranParser.EXPECTED_SURAHS) {
                        Text(stringResource(R.string.next_surah))
                    }
                }
            }
        }
    }

    if (showSurahList) {
        ModalBottomSheet(
            onDismissRequest = { showSurahList = false },
            sheetState = rememberModalBottomSheetState(),
        ) {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(text.surahs, key = { it.number }) { item ->
                    SurahRow(surah = item, onClick = {
                        showSurahList = false
                        onOpenSurah(item.number)
                    })
                }
            }
        }
    }
}

@Composable
private fun statusText(status: PlaybackStatus?, error: AudioError?): String = when {
    error == AudioError.NO_INTERNET -> stringResource(R.string.no_internet_audio)
    error == AudioError.SERVER -> stringResource(R.string.recitation_error_server)
    error == AudioError.PLAYBACK -> stringResource(R.string.recitation_error_playback)
    status == PlaybackStatus.DOWNLOADING -> stringResource(R.string.recitation_downloading)
    status == PlaybackStatus.PLAYING -> stringResource(R.string.recitation_playing)
    status == PlaybackStatus.PAUSED -> stringResource(R.string.recitation_paused)
    else -> stringResource(R.string.recitation_hint)
}
