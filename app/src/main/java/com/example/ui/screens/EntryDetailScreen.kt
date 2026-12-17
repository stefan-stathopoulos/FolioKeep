package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Excerpt
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.data.model.ReadingStatus
import com.example.ui.components.ExcerptQuoteCard
import com.example.ui.components.QuickPageChip
import com.example.ui.components.StatusPill
import com.example.ui.theme.parseHexColorOrDefault

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryDetailScreen(
    entry: FolioEntry,
    folio: Folio?,
    linkedExcerpts: List<Excerpt>,
    onBack: () -> Unit,
    onEditEntry: () -> Unit,
    onDeleteEntry: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUpdateProgress: (Long, ReadingStatus?) -> Unit,
    onUpdateRating: (Long) -> Unit,
    onAddExcerpt: () -> Unit,
    onEditExcerpt: (Excerpt) -> Unit,
    onPinExcerpt: (Excerpt) -> Unit,
    onDeleteExcerpt: (Excerpt) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val spineColor = folio?.let { parseHexColorOrDefault(it.accentColorHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.primary

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${entry.title}\"?") },
            text = { Text("This also removes ${linkedExcerpts.size} linked passage(s) from your vault.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteEntry()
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
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
        ) {
            item(key = "detail_top_bar") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("entry_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Row {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (entry.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (entry.favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onEditEntry,
                            modifier = Modifier.testTag("edit_entry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.edit_entry),
                            )
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_entry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            item(key = "dossier_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, spineColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        spineColor.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.surfaceContainerLowest,
                                    )
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatusPill(status = entry.statusEnum)
                            Text(
                                text = entry.formatEnum.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (folio != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = spineColor.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = folio.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = spineColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "by ${entry.author}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (entry.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                entry.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "progress_card") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Reading Progress",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = if (entry.totalPages > 0L) {
                                    "${entry.currentPage} / ${entry.totalPages} (${entry.progressPercent()}%)"
                                } else {
                                    "Page ${entry.currentPage}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = spineColor,
                            )
                        }

                        if (entry.totalPages > 0L) {
                            LinearProgressIndicator(
                                progress = { entry.progressFraction() },
                                color = spineColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            QuickPageChip(
                                label = "-5p",
                                onClick = { onUpdateProgress((entry.currentPage - 5L).coerceAtLeast(0L), null) },
                            )
                            QuickPageChip(
                                label = "-1p",
                                onClick = { onUpdateProgress((entry.currentPage - 1L).coerceAtLeast(0L), null) },
                            )
                            QuickPageChip(
                                label = "+1p",
                                onClick = { onUpdateProgress(entry.currentPage + 1L, null) },
                            )
                            QuickPageChip(
                                label = "+10p",
                                onClick = { onUpdateProgress(entry.currentPage + 10L, null) },
                            )
                        }

                        if (entry.statusEnum != ReadingStatus.FINISHED) {
                            FilledTonalButton(
                                onClick = {
                                    val finalPage = if (entry.totalPages > 0L) entry.totalPages else entry.currentPage
                                    onUpdateProgress(finalPage, ReadingStatus.FINISHED)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mark_finished_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.mark_finished))
                            }
                        }
                    }
                }
            }

            item(key = "rating_and_notes") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text("Rating", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (star in 1L..5L) {
                                val filled = star <= entry.rating
                                IconButton(
                                    onClick = {
                                        val nextRating = if (entry.rating == star) 0L else star
                                        onUpdateRating(nextRating)
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Rate $star stars",
                                        tint = if (filled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }

                        Text("Margin Notes", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = entry.notes.ifBlank { "No margin notes yet. Tap Edit to record thoughts, context, or chapter summaries." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (entry.notes.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }

            item(key = "excerpts_section_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Passages (${linkedExcerpts.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    OutlinedButton(
                        onClick = onAddExcerpt,
                        modifier = Modifier.testTag("capture_excerpt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.capture_excerpt))
                    }
                }
            }

            if (linkedExcerpts.isEmpty()) {
                item(key = "no_linked_excerpts") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Save memorable lines or reflections from \"${entry.title}\" to build your commonplace book.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(linkedExcerpts, key = { it.id }) { excerpt ->
                    ExcerptQuoteCard(
                        excerpt = excerpt,
                        showSourceTitle = false,
                        onPinToggle = { onPinExcerpt(excerpt) },
                        onEdit = { onEditExcerpt(excerpt) },
                        onDelete = { onDeleteExcerpt(excerpt) },
                        onShare = {
                            val shareBody = buildString {
                                append("“${excerpt.quoteText}”\n— ${entry.title}, ${entry.author}")
                                if (excerpt.pageNumber > 0L) append(" (p. ${excerpt.pageNumber})")
                                if (excerpt.reflection.isNotBlank()) append("\n\nNote: ${excerpt.reflection}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareBody)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Passage"))
                        },
                    )
                }
            }
        }
    }
}
