package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EntryFormat
import com.example.data.model.Excerpt
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.data.model.FolioIcon
import com.example.data.model.ReadingStatus
import com.example.ui.theme.FolioSwatchPalette
import com.example.ui.theme.parseHexColorOrDefault

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryEditorSheet(
    initialEntry: FolioEntry?,
    folios: List<Folio>,
    preselectedFolioId: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        folioId: String,
        title: String,
        author: String,
        format: EntryFormat,
        status: ReadingStatus,
        currentPage: Long,
        totalPages: Long,
        rating: Long,
        favorite: Boolean,
        notes: String,
        tags: List<String>,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialEntry?.title ?: "") }
    var author by remember { mutableStateOf(initialEntry?.author ?: "") }
    var selectedFormat by remember { mutableStateOf(initialEntry?.formatEnum ?: EntryFormat.BOOK) }
    var selectedStatus by remember { mutableStateOf(initialEntry?.statusEnum ?: ReadingStatus.READING) }
    var selectedFolioId by remember { mutableStateOf(initialEntry?.folioId ?: preselectedFolioId) }
    var currentPageText by remember { mutableStateOf(initialEntry?.currentPage?.takeIf { it > 0L }?.toString() ?: "") }
    var totalPagesText by remember { mutableStateOf(initialEntry?.totalPages?.takeIf { it > 0L }?.toString() ?: "") }
    var tagsText by remember { mutableStateOf(initialEntry?.tags?.joinToString(", ") ?: "") }
    var notes by remember { mutableStateOf(initialEntry?.notes ?: "") }
    var rating by remember { mutableLongStateOf(initialEntry?.rating ?: 0L) }
    var favorite by remember { mutableStateOf(initialEntry?.favorite ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(if (initialEntry == null) R.string.add_entry else R.string.edit_entry),
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cancel),
                    )
                }
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it; validationError = null },
                label = { Text("Title *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_title_input"),
            )

            OutlinedTextField(
                value = author,
                onValueChange = { if (it.length <= 100) author = it; validationError = null },
                label = { Text("Author or Creator *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_author_input"),
            )

            Text("Format", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EntryFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text(fmt.label) },
                    )
                }
            }

            Text("Reading Status", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ReadingStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = st },
                        label = { Text(st.label) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = currentPageText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 5) {
                            currentPageText = input
                            validationError = null
                        }
                    },
                    label = { Text("Current Page") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = totalPagesText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 5) {
                            totalPagesText = input
                            validationError = null
                        }
                    },
                    label = { Text("Total Pages") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Text("Curated Folio", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = selectedFolioId.isEmpty(),
                    onClick = { selectedFolioId = "" },
                    label = { Text("Unfiled") },
                )
                folios.forEach { folio ->
                    FilterChip(
                        selected = selectedFolioId == folio.id,
                        onClick = { selectedFolioId = folio.id },
                        label = { Text(folio.name) },
                    )
                }
            }

            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Tags (comma separated, max 8)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 4000) notes = it },
                label = { Text("Margin Notes") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanAuthor = author.trim()
                    val cur = currentPageText.toLongOrNull() ?: 0L
                    val tot = totalPagesText.toLongOrNull() ?: 0L
                    when {
                        cleanTitle.isEmpty() -> validationError = "Please enter a title."
                        cleanAuthor.isEmpty() -> validationError = "Please enter an author or creator."
                        cur > 50000L || tot > 50000L -> validationError = "Page count cannot exceed 50,000."
                        tot > 0L && cur > tot -> validationError = "Current page cannot exceed total pages."
                        else -> {
                            val tags = tagsText.split(",")
                                .map { it.trim().take(32) }
                                .filter { it.isNotEmpty() }
                                .distinct()
                                .take(8)
                            onSave(
                                selectedFolioId,
                                cleanTitle,
                                cleanAuthor,
                                selectedFormat,
                                selectedStatus,
                                cur,
                                tot,
                                rating,
                                favorite,
                                notes.trim(),
                                tags,
                            )
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_entry_button"),
            ) {
                Text(if (isSubmitting) "Saving…" else stringResource(R.string.save))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolioEditorDialog(
    initialFolio: Folio?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, accentColorHex: String, iconKey: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialFolio?.name ?: "") }
    var description by remember { mutableStateOf(initialFolio?.description ?: "") }
    var selectedColor by remember { mutableStateOf(initialFolio?.accentColorHex ?: FolioSwatchPalette.first()) }
    var selectedIconKey by remember { mutableStateOf(initialFolio?.iconKey ?: FolioIcon.BOOK.key) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (initialFolio == null) R.string.new_folio else R.string.edit_folio),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it; error = null },
                    label = { Text("Folio Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folio_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 240) description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Spine Color", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FolioSwatchPalette.forEach { hex ->
                        val swatchColor = parseHexColorOrDefault(hex)
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = hex },
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Text("Emblem", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FolioIcon.entries.forEach { icon ->
                        FilterChip(
                            selected = selectedIconKey == icon.key,
                            onClick = { selectedIconKey = icon.key },
                            leadingIcon = {
                                Icon(
                                    imageVector = folioIconVector(icon.key),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(icon.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        error = "Please enter a folio name."
                    } else {
                        onSave(cleanName, description.trim(), selectedColor, selectedIconKey)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_folio_button"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
fun ExcerptEditorDialog(
    initialExcerpt: Excerpt?,
    entryTitle: String,
    defaultPage: Long,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (quoteText: String, reflection: String, pageNumber: Long, pinned: Boolean) -> Unit,
) {
    var quoteText by remember { mutableStateOf(initialExcerpt?.quoteText ?: "") }
    var reflection by remember { mutableStateOf(initialExcerpt?.reflection ?: "") }
    var pageText by remember {
        mutableStateOf(
            (initialExcerpt?.pageNumber ?: defaultPage).takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var pinned by remember { mutableStateOf(initialExcerpt?.pinned ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = stringResource(if (initialExcerpt == null) R.string.capture_excerpt else R.string.edit_excerpt),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = entryTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { if (it.length <= 2000) quoteText = it; error = null },
                    label = { Text("Quoted Passage *") },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("excerpt_quote_input"),
                )
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 5) {
                            pageText = input
                        }
                    },
                    label = { Text("Page Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { if (it.length <= 1000) reflection = it },
                    label = { Text("Margin Reflection") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Pin to top of highlights", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanQuote = quoteText.trim()
                    val page = pageText.toLongOrNull() ?: 0L
                    when {
                        cleanQuote.isEmpty() -> error = "Please enter the passage or quote."
                        page > 50000L -> error = "Page number cannot exceed 50,000."
                        else -> onSave(cleanQuote, reflection.trim(), page, pinned)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_excerpt_button"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    userName: String?,
    userEmail: String?,
    folioCount: Int,
    entryCount: Int,
    excerptCount: Int,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayLabel = userName?.takeIf { it.isNotBlank() } ?: userEmail ?: "Reader"
    val initial = displayLabel.firstOrNull()?.uppercaseChar()?.toString() ?: "F"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.account_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Column {
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.padding(vertical = 14.dp),
                ) {
                    AccountStatItem(label = "Folios", value = folioCount.toString())
                    AccountStatItem(label = "Entries", value = entryCount.toString())
                    AccountStatItem(label = "Excerpts", value = excerptCount.toString())
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.sign_out))
            }
        }
    }
}

@Composable
private fun AccountStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
