package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.firebase.FolioKeepRepository
import com.example.data.model.Excerpt
import com.example.data.model.Folio
import com.example.data.model.FolioEntry
import com.example.ui.components.EntryEditorSheet
import com.example.ui.components.ExcerptEditorDialog
import com.example.ui.components.FolioEditorDialog
import com.example.ui.components.ProfileSheet
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.ExcerptsScreen
import com.example.ui.screens.FoliosScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.state.FolioKeepViewModel
import com.example.ui.state.LibraryDashboardData
import com.example.ui.state.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class FolioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DESK(
        labelRes = R.string.nav_desk,
        selectedIcon = Icons.AutoMirrored.Filled.LibraryBooks,
        unselectedIcon = Icons.AutoMirrored.Outlined.LibraryBooks,
        testTag = "nav_desk",
    ),
    FOLIOS(
        labelRes = R.string.nav_folios,
        selectedIcon = Icons.Filled.CollectionsBookmark,
        unselectedIcon = Icons.Outlined.CollectionsBookmark,
        testTag = "nav_folios",
    ),
    EXCERPTS(
        labelRes = R.string.nav_excerpts,
        selectedIcon = Icons.Filled.FormatQuote,
        unselectedIcon = Icons.Outlined.FormatQuote,
        testTag = "nav_excerpts",
    ),
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
    } else {
        key(user.uid) {
            FolioKeepAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun FolioKeepAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
) {
    val viewModel: FolioKeepViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FolioKeepViewModel(FolioKeepRepository(db), currentUserId)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val excerptQuery by viewModel.excerptQuery.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(FolioTab.DESK) }
    var selectedFolioId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedEntryId by rememberSaveable { mutableStateOf<String?>(null) }

    var showProfileSheet by remember { mutableStateOf(false) }
    var showEntryEditor by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<FolioEntry?>(null) }
    var preselectedFolioForEntry by remember { mutableStateOf("") }

    var showFolioEditor by remember { mutableStateOf(false) }
    var editingFolio by remember { mutableStateOf<Folio?>(null) }

    var showExcerptEditor by remember { mutableStateOf(false) }
    var editingExcerpt by remember { mutableStateOf<Excerpt?>(null) }
    var targetEntryForExcerpt by remember { mutableStateOf<FolioEntry?>(null) }

    val successData = (dashboardState as? UiState.Success)?.data
    val activeEntry = successData?.entries?.firstOrNull { it.id == selectedEntryId }

    if (showProfileSheet) {
        ProfileSheet(
            userName = userDisplayName,
            userEmail = userEmail,
            folioCount = successData?.folios?.size ?: 0,
            entryCount = successData?.entries?.size ?: 0,
            excerptCount = successData?.excerpts?.size ?: 0,
            onDismiss = { showProfileSheet = false },
            onSignOut = {
                showProfileSheet = false
                signOut(credentialManager = credentialManager, scope = scope)
            },
        )
    }

    if (showEntryEditor && successData != null) {
        EntryEditorSheet(
            initialEntry = editingEntry,
            folios = successData.folios,
            preselectedFolioId = preselectedFolioForEntry,
            isSubmitting = isMutating,
            onDismiss = {
                showEntryEditor = false
                editingEntry = null
            },
            onSave = { folioId, title, author, format, status, currentPage, totalPages, rating, favorite, notes, tags ->
                viewModel.saveEntry(
                    entryId = editingEntry?.id,
                    folioId = folioId,
                    title = title,
                    author = author,
                    format = format,
                    status = status,
                    currentPage = currentPage,
                    totalPages = totalPages,
                    rating = rating,
                    favorite = favorite,
                    notes = notes,
                    tags = tags,
                    onComplete = {
                        showEntryEditor = false
                        editingEntry = null
                    },
                )
            },
        )
    }

    if (showFolioEditor) {
        FolioEditorDialog(
            initialFolio = editingFolio,
            isSubmitting = isMutating,
            onDismiss = {
                showFolioEditor = false
                editingFolio = null
            },
            onSave = { name, description, colorHex, iconKey ->
                viewModel.saveFolio(
                    folioId = editingFolio?.id,
                    name = name,
                    description = description,
                    accentColorHex = colorHex,
                    iconKey = iconKey,
                    onComplete = {
                        showFolioEditor = false
                        editingFolio = null
                    },
                )
            },
        )
    }

    val excerptEntry = targetEntryForExcerpt
    if (showExcerptEditor && excerptEntry != null) {
        ExcerptEditorDialog(
            initialExcerpt = editingExcerpt,
            entryTitle = excerptEntry.title,
            defaultPage = excerptEntry.currentPage,
            isSubmitting = isMutating,
            onDismiss = {
                showExcerptEditor = false
                editingExcerpt = null
                targetEntryForExcerpt = null
            },
            onSave = { quoteText, reflection, pageNumber, pinned ->
                viewModel.saveExcerpt(
                    excerptId = editingExcerpt?.id,
                    entryId = excerptEntry.id,
                    entryTitle = excerptEntry.title,
                    quoteText = quoteText,
                    reflection = reflection,
                    pageNumber = pageNumber,
                    pinned = pinned,
                    onComplete = {
                        showExcerptEditor = false
                        editingExcerpt = null
                        targetEntryForExcerpt = null
                    },
                )
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (activeEntry == null) {
                    FolioTopBar(
                        userDisplayName = userDisplayName,
                        userEmail = userEmail,
                        onProfileClick = { showProfileSheet = true },
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && activeEntry == null) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        FolioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    activeTab = tab
                                    selectedEntryId = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (activeEntry == null && successData != null) {
                    when (activeTab) {
                        FolioTab.DESK -> {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    editingEntry = null
                                    preselectedFolioForEntry = ""
                                    showEntryEditor = true
                                },
                                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                text = { Text(stringResource(R.string.add_entry)) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_entry"),
                            )
                        }
                        FolioTab.FOLIOS -> {
                            if (selectedFolioId == null) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        editingFolio = null
                                        showFolioEditor = true
                                    },
                                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                    text = { Text(stringResource(R.string.new_folio)) },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("fab_new_folio"),
                                )
                            }
                        }
                        FolioTab.EXCERPTS -> Unit
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && activeEntry == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        header = {
                            FloatingActionButton(
                                onClick = {
                                    editingEntry = null
                                    preselectedFolioForEntry = ""
                                    showEntryEditor = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_entry))
                            }
                        },
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        FolioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    activeTab = tab
                                    selectedEntryId = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("${tab.testTag}_rail"),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = dashboardState) {
                        UiState.Loading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Opening your FolioKeep archive…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    modifier = Modifier.widthIn(max = 460.dp),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(20.dp),
                                    ) {
                                        Text(
                                            text = "Could not load your archive",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data: LibraryDashboardData = state.data
                            if (activeEntry != null) {
                                val linkedFolio = data.folios.firstOrNull { it.id == activeEntry.folioId }
                                val linkedExcerpts = data.excerpts.filter { it.entryId == activeEntry.id }
                                EntryDetailScreen(
                                    entry = activeEntry,
                                    folio = linkedFolio,
                                    linkedExcerpts = linkedExcerpts,
                                    onBack = { selectedEntryId = null },
                                    onEditEntry = {
                                        editingEntry = activeEntry
                                        preselectedFolioForEntry = activeEntry.folioId
                                        showEntryEditor = true
                                    },
                                    onDeleteEntry = {
                                        viewModel.deleteEntry(
                                            entryId = activeEntry.id,
                                            allExcerpts = data.excerpts,
                                            onComplete = { selectedEntryId = null },
                                        )
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(activeEntry) },
                                    onUpdateProgress = { newPage, newStatus ->
                                        viewModel.updateEntryProgress(activeEntry, newPage, newStatus)
                                    },
                                    onUpdateRating = { rating ->
                                        viewModel.updateRating(activeEntry, rating)
                                    },
                                    onAddExcerpt = {
                                        editingExcerpt = null
                                        targetEntryForExcerpt = activeEntry
                                        showExcerptEditor = true
                                    },
                                    onEditExcerpt = { excerpt ->
                                        editingExcerpt = excerpt
                                        targetEntryForExcerpt = activeEntry
                                        showExcerptEditor = true
                                    },
                                    onPinExcerpt = { excerpt -> viewModel.toggleExcerptPinned(excerpt) },
                                    onDeleteExcerpt = { excerpt -> viewModel.deleteExcerpt(excerpt.id) },
                                )
                            } else {
                                when (activeTab) {
                                    FolioTab.DESK -> LibraryScreen(
                                        data = data,
                                        searchQuery = searchQuery,
                                        activeFilter = activeFilter,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSelectFilter = viewModel::selectFilter,
                                        onOpenEntry = { entry -> selectedEntryId = entry.id },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onQuickAdvancePage = { entry, newPage ->
                                            viewModel.updateEntryProgress(entry, newPage)
                                        },
                                        onAddEntryClick = {
                                            editingEntry = null
                                            preselectedFolioForEntry = ""
                                            showEntryEditor = true
                                        },
                                    )

                                    FolioTab.FOLIOS -> FoliosScreen(
                                        data = data,
                                        selectedFolioId = selectedFolioId,
                                        onSelectFolio = { id -> selectedFolioId = id },
                                        onCreateFolioClick = {
                                            editingFolio = null
                                            showFolioEditor = true
                                        },
                                        onEditFolioClick = { folio ->
                                            editingFolio = folio
                                            showFolioEditor = true
                                        },
                                        onDeleteFolio = { folio ->
                                            viewModel.deleteFolio(
                                                folioId = folio.id,
                                                allEntries = data.entries,
                                                onComplete = { selectedFolioId = null },
                                            )
                                        },
                                        onAddEntryToFolio = { folioId ->
                                            editingEntry = null
                                            preselectedFolioForEntry = folioId
                                            showEntryEditor = true
                                        },
                                        onOpenEntry = { entry -> selectedEntryId = entry.id },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onQuickAdvancePage = { entry, newPage ->
                                            viewModel.updateEntryProgress(entry, newPage)
                                        },
                                    )

                                    FolioTab.EXCERPTS -> ExcerptsScreen(
                                        excerpts = data.excerpts,
                                        searchQuery = excerptQuery,
                                        onSearchQueryChange = viewModel::updateExcerptQuery,
                                        onPinToggle = viewModel::toggleExcerptPinned,
                                        onEditExcerpt = { excerpt ->
                                            val linked = data.entries.firstOrNull { it.id == excerpt.entryId }
                                            if (linked != null) {
                                                editingExcerpt = excerpt
                                                targetEntryForExcerpt = linked
                                                showExcerptEditor = true
                                            }
                                        },
                                        onDeleteExcerpt = { excerpt -> viewModel.deleteExcerpt(excerpt.id) },
                                        onOpenEntryById = { entryId ->
                                            if (data.entries.any { it.id == entryId }) {
                                                selectedEntryId = entryId
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioTopBar(
    userDisplayName: String?,
    userEmail: String?,
    onProfileClick: () -> Unit,
) {
    val initial = (userDisplayName?.takeIf { it.isNotBlank() } ?: userEmail ?: "F")
        .firstOrNull()?.uppercaseChar()?.toString() ?: "F"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(
            onClick = onProfileClick,
            modifier = Modifier.testTag("profile_button"),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}
