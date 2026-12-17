package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Excerpt
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.ExcerptQuoteCard

@Composable
fun ExcerptsScreen(
    excerpts: List<Excerpt>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPinToggle: (Excerpt) -> Unit,
    onEditExcerpt: (Excerpt) -> Unit,
    onDeleteExcerpt: (Excerpt) -> Unit,
    onOpenEntryById: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pinnedOnly by remember { mutableStateOf(false) }

    val filtered = remember(excerpts, searchQuery, pinnedOnly) {
        val q = searchQuery.trim().lowercase()
        excerpts.filter { item ->
            val matchesPin = !pinnedOnly || item.pinned
            val matchesQuery = q.isEmpty() ||
                item.quoteText.lowercase().contains(q) ||
                item.entryTitle.lowercase().contains(q) ||
                item.reflection.lowercase().contains(q)
            matchesPin && matchesQuery
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
        ) {
            item(key = "excerpts_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Commonplace Vault",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${excerpts.size} saved passages & margin reflections",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (excerpts.isNotEmpty()) {
                item(key = "excerpt_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.search_excerpts_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("excerpts_search_input"),
                    )
                }

                item(key = "excerpt_filter") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !pinnedOnly,
                            onClick = { pinnedOnly = false },
                            label = { Text("All (${excerpts.size})") },
                        )
                        FilterChip(
                            selected = pinnedOnly,
                            onClick = { pinnedOnly = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = null,
                                )
                            },
                            label = { Text("Pinned (${excerpts.count { it.pinned }})") },
                        )
                    }
                }
            }

            if (excerpts.isEmpty()) {
                item(key = "empty_excerpts") {
                    EmptyVaultCard(
                        title = stringResource(R.string.empty_excerpts_title),
                        body = stringResource(R.string.empty_excerpts_body),
                    )
                }
            } else {
                items(filtered, key = { it.id }) { excerpt ->
                    ExcerptQuoteCard(
                        excerpt = excerpt,
                        showSourceTitle = true,
                        onPinToggle = { onPinToggle(excerpt) },
                        onEdit = { onEditExcerpt(excerpt) },
                        onDelete = { onDeleteExcerpt(excerpt) },
                        onShare = {
                            val shareBody = buildString {
                                append("“${excerpt.quoteText}”\n— ${excerpt.entryTitle}")
                                if (excerpt.pageNumber > 0L) append(" (p. ${excerpt.pageNumber})")
                                if (excerpt.reflection.isNotBlank()) append("\n\nNote: ${excerpt.reflection}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareBody)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Passage"))
                        },
                        onOpenEntry = { onOpenEntryById(excerpt.entryId) },
                    )
                }
            }
        }
    }
}
