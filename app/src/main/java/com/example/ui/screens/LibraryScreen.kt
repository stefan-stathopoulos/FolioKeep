package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.data.model.ReadingStatus
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.QuickPageChip
import com.example.ui.components.ReadingEntryCard
import com.example.ui.state.LibraryDashboardData
import com.example.ui.state.LibraryFilter
import com.example.ui.theme.parseHexColorOrDefault

@Composable
fun LibraryScreen(
    data: LibraryDashboardData,
    searchQuery: String,
    activeFilter: LibraryFilter,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (LibraryFilter) -> Unit,
    onOpenEntry: (FolioEntry) -> Unit,
    onToggleFavorite: (FolioEntry) -> Unit,
    onQuickAdvancePage: (FolioEntry, Long) -> Unit,
    onAddEntryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val foliosById = remember(data.folios) { data.folios.associateBy { it.id } }

    val filteredEntries = remember(data.entries, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        data.entries.filter { entry ->
            val matchesFilter = when (activeFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.READING -> entry.statusEnum == ReadingStatus.READING
                LibraryFilter.QUEUED -> entry.statusEnum == ReadingStatus.QUEUED
                LibraryFilter.FINISHED -> entry.statusEnum == ReadingStatus.FINISHED
                LibraryFilter.STARRED -> entry.favorite
            }
            val matchesQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.author.lowercase().contains(q) ||
                entry.tags.any { it.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
        ) {
            item(key = "stats_strip") {
                ReadingMetricsStrip(
                    activeCount = data.activeEntries.size,
                    finishedCount = data.finishedCount,
                    pagesRead = data.totalPagesRead,
                    excerptCount = data.excerpts.size,
                )
            }

            if (data.activeEntries.isNotEmpty() && searchQuery.isBlank() && activeFilter == LibraryFilter.ALL) {
                item(key = "active_spotlight_header") {
                    Text(
                        text = "On Your Reading Desk",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                item(key = "active_spotlight_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(data.activeEntries, key = { "spot_${it.id}" }) { entry ->
                            CurrentlyReadingSpotlightCard(
                                entry = entry,
                                folio = foliosById[entry.folioId],
                                onClick = { onOpenEntry(entry) },
                                onPlusOne = { onQuickAdvancePage(entry, entry.currentPage + 1L) },
                                onPlusTen = { onQuickAdvancePage(entry, entry.currentPage + 10L) },
                            )
                        }
                    }
                }
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.search_library_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input"),
                )
            }

            item(key = "filter_chips") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    LibraryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (data.entries.isEmpty()) {
                item(key = "empty_library") {
                    EmptyVaultCard(
                        title = stringResource(R.string.empty_library_title),
                        body = stringResource(R.string.empty_library_body),
                        actionLabel = stringResource(R.string.add_entry),
                        onAction = onAddEntryClick,
                    )
                }
            } else if (filteredEntries.isEmpty()) {
                item(key = "no_matches") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                text = "No matching works",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Try adjusting your search or filter selection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "catalog_header") {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Catalog (${filteredEntries.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                items(filteredEntries, key = { it.id }) { entry ->
                    ReadingEntryCard(
                        entry = entry,
                        folio = foliosById[entry.folioId],
                        onClick = { onOpenEntry(entry) },
                        onToggleFavorite = { onToggleFavorite(entry) },
                        onQuickAdvancePage = { newPage -> onQuickAdvancePage(entry, newPage) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingMetricsStrip(
    activeCount: Int,
    finishedCount: Int,
    pagesRead: Long,
    excerptCount: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        MetricPill(label = "Reading", value = activeCount.toString(), modifier = Modifier.weight(1f))
        MetricPill(label = "Finished", value = finishedCount.toString(), modifier = Modifier.weight(1f))
        MetricPill(label = "Pages", value = pagesRead.toString(), modifier = Modifier.weight(1f))
        MetricPill(label = "Quotes", value = excerptCount.toString(), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CurrentlyReadingSpotlightCard(
    entry: FolioEntry,
    folio: Folio?,
    onClick: () -> Unit,
    onPlusOne: () -> Unit,
    onPlusTen: () -> Unit,
) {
    val accent = folio?.let { parseHexColorOrDefault(it.accentColorHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.primary

    Surface(
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .width(268.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surfaceContainerLowest,
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = folio?.name ?: entry.formatEnum.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val progressText = if (entry.totalPages > 0L) {
                        "p. ${entry.currentPage} / ${entry.totalPages} • ${entry.progressPercent()}%"
                    } else {
                        "Page ${entry.currentPage}"
                    }
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (entry.totalPages > 0L) {
                        LinearProgressIndicator(
                            progress = { entry.progressFraction() },
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickPageChip(label = "+1p", onClick = onPlusOne)
                    QuickPageChip(label = "+10p", onClick = onPlusTen)
                }
            }
        }
    }
}
