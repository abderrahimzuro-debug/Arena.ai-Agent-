package com.ilham.app.ui.duas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.ilham.app.duas.DuaViewModel
import com.ilham.app.ui.mushaf.CenteredLoading
import com.ilham.app.ui.mushaf.CenteredMessage

@Composable
fun DuaCategoryScreen(viewModel: DuaViewModel, segmentId: Int, categoryId: Int, onBack: () -> Unit) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val data = collection
    if (data == null) {
        CenteredLoading(stringResource(R.string.loading_duas))
        return
    }
    val category = data.category(segmentId, categoryId)
    if (category == null) {
        CenteredMessage(stringResource(R.string.duas_load_error))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "category-header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                LtrContent {
                    Text(category.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
        category.titles.forEach { title ->
            item(key = "title-${title.id}") {
                LtrContent {
                    Text(
                        title.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            items(title.duas) { dua ->
                DuaCard(dua)
            }
        }
    }
}
