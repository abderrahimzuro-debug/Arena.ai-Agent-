package com.ilham.app.ui.hadith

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilham.app.R
import com.ilham.app.hadith.Hadith
import com.ilham.app.hadith.HadithViewModel
import com.ilham.app.ui.duas.LtrContent
import com.ilham.app.ui.mushaf.CenteredLoading
import com.ilham.app.ui.mushaf.CenteredMessage

@Composable
fun HadithListScreen(viewModel: HadithViewModel, onOpen: (String) -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val data = collection
    if (data == null) {
        if (loadFailed) CenteredMessage(stringResource(R.string.hadith_load_error))
        else CenteredLoading(stringResource(R.string.loading_hadith))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(15, 16).forEach { book ->
            item(key = "book-$book") {
                Text(
                    stringResource(bookTitle(book)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }
            items(data.ofBook(book), key = { it.srNo }) { hadith ->
                HadithCard(hadith, onClick = { onOpen(hadith.srNo) })
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_sources_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.hadith_attribution), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun HadithDetailScreen(viewModel: HadithViewModel, srNo: String, onBack: () -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val data = collection
    if (data == null) {
        CenteredLoading(stringResource(R.string.loading_hadith))
        return
    }
    val hadith = data.byId(srNo)
    if (hadith == null) {
        CenteredMessage(stringResource(R.string.hadith_load_error))
        return
    }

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
                Text(stringResource(bookTitle(hadith.bookNum)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        hadith.arabic,
                        fontFamily = FontFamily.Serif,
                        fontSize = 21.sp,
                        lineHeight = 42.sp,
                        textAlign = TextAlign.Justify,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                LtrContent {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(hadith.english, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.hadith_narrator), style = MaterialTheme.typography.labelLarge)
                    LtrContent { Text(hadith.narrator, style = MaterialTheme.typography.bodyMedium) }
                    Text(stringResource(R.string.hadith_chapter), style = MaterialTheme.typography.labelLarge)
                    LtrContent { Text(hadith.title, style = MaterialTheme.typography.bodyMedium) }
                    Text(stringResource(R.string.hadith_reference), style = MaterialTheme.typography.labelLarge)
                    LtrContent { Text(hadith.localNum, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.about_sources_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.hadith_attribution), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun HadithCard(hadith: Hadith, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LtrContent {
                Text(hadith.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                hadith.arabic,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                lineHeight = 32.sp,
                maxLines = 3,
                textAlign = TextAlign.Justify,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LtrContent {
                Text(hadith.localNum, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun bookTitle(book: Int): Int = when (book) {
    15 -> R.string.hadith_book_15
    else -> R.string.hadith_book_16
}
