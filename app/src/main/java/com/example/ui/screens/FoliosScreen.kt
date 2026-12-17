package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.data.model.ReadingStatus
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.ReadingEntryCard
import com.example.ui.components.folioIconVector
import com.example.ui.state.LibraryDashboardData
import com.example.ui.theme.parseHexColorOrDefault

@Composable
fun FoliosScreen(
    data: LibraryDashboardData,
    selectedFolioId: String?,
    onSelectFolio: (String?) -> Unit,
    onCreateFolioClick: () -> Unit,
    onEditFolioClick: (Folio) -> Unit,
    onDeleteFolio: (Folio) -> Unit,
    onAddEntryToFolio: (String) -> Unit,
    onOpenEntry: (FolioEntry) -> Unit,
    onToggleFavorite: (FolioEntry) -> Unit,
    onQuickAdvancePage: (FolioEntry, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unfiledEntries = remember(data.entries) { data.entries.filter { it.folioId.isBlank() } }
    val entriesByFolio = remember(data.entries) { data.entries.groupBy { it.folioId } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        val columns = if (maxWidth >= 600.dp && !isWide) 2 else 1

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(0.45f)) {
                    FoliosGridContent(
                        folios = data.folios,
                        entriesByFolio = entriesByFolio,
                        unfiledCount = unfiledEntries.size,
                        selectedFolioId = selectedFolioId,
                        columns = 1,
                        onSelectFolio = { id -> onSelectFolio(id) },
                        onCreateFolioClick = onCreateFolioClick,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    val activeFolio = data.folios.firstOrNull { it.id == selectedFolioId }
                    if (selectedFolioId == UNFILED_FOLIO_KEY) {
                        FolioDetailPane(
                            folio = null,
                            entries = unfiledEntries,
                            showBackButton = false,
                            onBack = { onSelectFolio(null) },
                            onEditFolio = {},
                            onDeleteFolio = {},
                            onAddEntry = { onAddEntryToFolio("") },
                            onOpenEntry = onOpenEntry,
                            onToggleFavorite = onToggleFavorite,
                            onQuickAdvancePage = onQuickAdvancePage,
                        )
                    } else if (activeFolio != null) {
                        FolioDetailPane(
                            folio = activeFolio,
                            entries = entriesByFolio[activeFolio.id].orEmpty(),
                            showBackButton = false,
                            onBack = { onSelectFolio(null) },
                            onEditFolio = { onEditFolioClick(activeFolio) },
                            onDeleteFolio = { onDeleteFolio(activeFolio) },
                            onAddEntry = { onAddEntryToFolio(activeFolio.id) },
                            onOpenEntry = onOpenEntry,
                            onToggleFavorite = onToggleFavorite,
                            onQuickAdvancePage = onQuickAdvancePage,
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                        ) {
                            EmptyVaultCard(
                                title = "Select a Folio",
                                body = "Choose any curated folio on the left to inspect its works, reading progress, and notes.",
                            )
                        }
                    }
                }
            }
        } else {
            val activeFolio = data.folios.firstOrNull { it.id == selectedFolioId }
            if (selectedFolioId == UNFILED_FOLIO_KEY || activeFolio != null) {
                BackHandler { onSelectFolio(null) }
                FolioDetailPane(
                    folio = activeFolio,
                    entries = if (selectedFolioId == UNFILED_FOLIO_KEY) {
                        unfiledEntries
                    } else {
                        entriesByFolio[activeFolio?.id.orEmpty()].orEmpty()
                    },
                    showBackButton = true,
                    onBack = { onSelectFolio(null) },
                    onEditFolio = { if (activeFolio != null) onEditFolioClick(activeFolio) },
                    onDeleteFolio = { if (activeFolio != null) onDeleteFolio(activeFolio) },
                    onAddEntry = { onAddEntryToFolio(activeFolio?.id.orEmpty()) },
                    onOpenEntry = onOpenEntry,
                    onToggleFavorite = onToggleFavorite,
                    onQuickAdvancePage = onQuickAdvancePage,
                )
            } else {
                FoliosGridContent(
                    folios = data.folios,
                    entriesByFolio = entriesByFolio,
                    unfiledCount = unfiledEntries.size,
                    selectedFolioId = selectedFolioId,
                    columns = columns,
                    onSelectFolio = onSelectFolio,
                    onCreateFolioClick = onCreateFolioClick,
                )
            }
        }
    }
}

@Composable
private fun FoliosGridContent(
    folios: List<Folio>,
    entriesByFolio: Map<String, List<FolioEntry>>,
    unfiledCount: Int,
    selectedFolioId: String?,
    columns: Int,
    onSelectFolio: (String) -> Unit,
    onCreateFolioClick: () -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "folios_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Curated Folios",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${folios.size} shelves • organize your archive",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onCreateFolioClick,
                    modifier = Modifier.testTag("create_folio_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.new_folio))
                }
            }
        }

        if (folios.isEmpty() && unfiledCount == 0) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "empty_folios") {
                EmptyVaultCard(
                    title = stringResource(R.string.empty_folios_title),
                    body = stringResource(R.string.empty_folios_body),
                    actionLabel = stringResource(R.string.new_folio),
                    onAction = onCreateFolioClick,
                )
            }
        } else {
            items(folios, key = { it.id }) { folio ->
                val list = entriesByFolio[folio.id].orEmpty()
                val finished = list.count { it.statusEnum == ReadingStatus.FINISHED }
                FolioShelfCard(
                    name = folio.name,
                    description = folio.description,
                    accentColor = parseHexColorOrDefault(folio.accentColorHex, MaterialTheme.colorScheme.primary),
                    icon = folioIconVector(folio.iconKey),
                    entryCount = list.size,
                    finishedCount = finished,
                    selected = selectedFolioId == folio.id,
                    onClick = { onSelectFolio(folio.id) },
                    modifier = Modifier.testTag("folio_card_${folio.id}"),
                )
            }

            if (unfiledCount > 0) {
                item(key = UNFILED_FOLIO_KEY) {
                    FolioShelfCard(
                        name = stringResource(R.string.unfiled_folio_name),
                        description = stringResource(R.string.unfiled_folio_desc),
                        accentColor = MaterialTheme.colorScheme.outline,
                        icon = Icons.Filled.FolderOpen,
                        entryCount = unfiledCount,
                        finishedCount = 0,
                        selected = selectedFolioId == UNFILED_FOLIO_KEY,
                        onClick = { onSelectFolio(UNFILED_FOLIO_KEY) },
                        modifier = Modifier.testTag("folio_card_unfiled"),
                    )
                }
            }
        }
    }
}

@Composable
private fun FolioShelfCard(
    name: String,
    description: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    entryCount: Int,
    finishedCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) accentColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        text = if (entryCount == 1) "1 work" else "$entryCount works",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (finishedCount > 0) {
                Text(
                    text = "$finishedCount finished",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                )
            }
        }
    }
}

@Composable
private fun FolioDetailPane(
    folio: Folio?,
    entries: List<FolioEntry>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditFolio: () -> Unit,
    onDeleteFolio: () -> Unit,
    onAddEntry: () -> Unit,
    onOpenEntry: (FolioEntry) -> Unit,
    onToggleFavorite: (FolioEntry) -> Unit,
    onQuickAdvancePage: (FolioEntry, Long) -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val accent = folio?.let { parseHexColorOrDefault(it.accentColorHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.secondary

    if (showDeleteDialog && folio != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete \"${folio.name}\"?") },
            text = {
                Text("Entries inside this folio will stay safe in your library under Unfiled Works.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteFolio()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
    ) {
        item(key = "folio_detail_header") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = accent.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (showBackButton) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                    )
                                }
                            }
                            Icon(
                                imageVector = folio?.let { folioIconVector(it.iconKey) } ?: Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = folio?.name ?: stringResource(R.string.unfiled_folio_name),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }

                        if (folio != null) {
                            Row {
                                IconButton(onClick = onEditFolio) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.edit_folio),
                                    )
                                }
                                IconButton(onClick = { showDeleteDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    val desc = folio?.description?.takeIf { it.isNotBlank() }
                        ?: if (folio == null) stringResource(R.string.unfiled_folio_desc) else ""
                    if (desc.isNotBlank()) {
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(onClick = onAddEntry) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.add_entry))
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item(key = "folio_empty") {
                EmptyVaultCard(
                    title = "This folio is empty",
                    body = "Add a book, essay, or paper directly into this folio.",
                    actionLabel = stringResource(R.string.add_entry),
                    onAction = onAddEntry,
                )
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                ReadingEntryCard(
                    entry = entry,
                    folio = folio,
                    onClick = { onOpenEntry(entry) },
                    onToggleFavorite = { onToggleFavorite(entry) },
                    onQuickAdvancePage = { newPage -> onQuickAdvancePage(entry, newPage) },
                )
            }
        }
    }
}

const val UNFILED_FOLIO_KEY = "__unfiled__"
