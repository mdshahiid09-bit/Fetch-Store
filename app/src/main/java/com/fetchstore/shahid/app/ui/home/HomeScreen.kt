package com.fetchstore.shahid.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.SortMode
import com.fetchstore.shahid.app.domain.UserSettings
import com.fetchstore.shahid.app.ui.MainUiState
import com.fetchstore.shahid.app.ui.components.AppSwimlaneTile
import com.fetchstore.shahid.app.ui.components.CategoryBentoTile
import com.fetchstore.shahid.app.ui.components.FeaturedHeroCard
import com.fetchstore.shahid.app.ui.components.PlayStoreAppRow
import com.fetchstore.shahid.app.ui.components.ShimmerBox
import com.fetchstore.shahid.app.ui.components.TopChartRow
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    settings: UserSettings,
    downloads: Map<String, DownloadTask>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onSortSelect: (SortMode) -> Unit,
    onTrackGithubRepo: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDetail: (AppCatalogItem) -> Unit,
    onPrimaryAction: (AppCatalogItem) -> Unit,
    onCancelDownload: (String) -> Unit
) {
    var selectedPlayTab by remember { mutableIntStateOf(0) }
    val playTabs = listOf("For you", "Top charts", "Categories", "Saved")
    BackHandler(enabled = selectedPlayTab != 0) {
        selectedPlayTab = 0
        onCategorySelect("All")
    }
    var showSortMenu by remember { mutableStateOf(false) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var repoInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Exact Google Play Store Search Bar Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                    TextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search apps & repos") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    } else {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    }
                }
            }

            FilledTonalIconButton(
                onClick = { showTrackDialog = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Track GitHub Repo")
            }
        }

        // Exact Google Play Store Sub-Tabs Bar
        if (uiState.searchQuery.isBlank()) {
            ScrollableTabRow(
                selectedTabIndex = selectedPlayTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.background,
                divider = {}
            ) {
                playTabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedPlayTab == idx,
                        onClick = {
                            selectedPlayTab = idx
                            if (idx == 0) onCategorySelect("All")
                            if (idx == 3) onCategorySelect("Saved")
                        },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedPlayTab == idx) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                uiState.isLoading && uiState.apps.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ShimmerBox(modifier = Modifier.fillMaxWidth().height(185.dp), cornerRadius = 24.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) {
                                ShimmerBox(modifier = Modifier.weight(1f).height(110.dp), cornerRadius = 20.dp)
                            }
                        }
                        repeat(4) {
                            ShimmerBox(modifier = Modifier.fillMaxWidth().height(72.dp), cornerRadius = 18.dp)
                        }
                    }
                }
                uiState.apps.isEmpty() && uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Could not load catalog", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
                uiState.searchQuery.isNotBlank() -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "search_count") {
                            Text(
                                text = "Results (${uiState.filteredApps.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        items(uiState.filteredApps, key = { it.id }) { app ->
                            PlayStoreAppRow(
                                app = app,
                                installed = uiState.installedApps[app.packageName],
                                download = downloads[app.id],
                                compactMode = settings.compactMode,
                                smoothAnimations = settings.smoothAnimations,
                                hapticsEnabled = settings.hapticFeedback,
                                onOpenDetail = { onOpenDetail(app) },
                                onPrimaryAction = { onPrimaryAction(app) },
                                onCancelDownload = { onCancelDownload(app.id) }
                            )
                        }
                    }
                }
                selectedPlayTab == 1 -> {
                    // Play Store "Top charts" Tab
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "top_charts_title") {
                            Text("Top free open-source", style = MaterialTheme.typography.titleMedium)
                        }
                        items(uiState.apps.size, key = { "rank_${uiState.apps[it].id}" }) { idx ->
                            val app = uiState.apps[idx]
                            TopChartRow(
                                rank = idx + 1,
                                app = app,
                                installed = uiState.installedApps[app.packageName],
                                download = downloads[app.id],
                                smoothAnimations = settings.smoothAnimations,
                                hapticsEnabled = settings.hapticFeedback,
                                onOpenDetail = { onOpenDetail(app) },
                                onPrimaryAction = { onPrimaryAction(app) }
                            )
                        }
                    }
                }
                selectedPlayTab == 2 -> {
                    // Play Store "Categories" Tab
                    val catGroups = uiState.apps.groupBy { it.category }.entries.toList()
                    val palette = listOf(
                        Color(0xFF01875F),
                        Color(0xFF0B57D0),
                        Color(0xFF7C3AED),
                        Color(0xFFD97706),
                        Color(0xFFDB2777)
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "cat_grid") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                catGroups.chunked(2).forEachIndexed { rIdx, pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEachIndexed { cIdx, (catName, list) ->
                                            CategoryBentoTile(
                                                category = catName,
                                                count = list.size,
                                                color = palette[(rIdx * 2 + cIdx) % palette.size],
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    onCategorySelect(catName)
                                                    selectedPlayTab = 0
                                                }
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                selectedPlayTab == 3 -> {
                    // Play Store "Saved / Wishlist" Tab
                    val savedApps = uiState.apps.filter { it.isBookmarked }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (savedApps.isEmpty()) {
                            item(key = "empty_saved") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tap the bookmark icon on any app to save it here.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(savedApps, key = { "saved_${it.id}" }) { app ->
                                PlayStoreAppRow(
                                    app = app,
                                    installed = uiState.installedApps[app.packageName],
                                    download = downloads[app.id],
                                    compactMode = settings.compactMode,
                                    smoothAnimations = settings.smoothAnimations,
                                    hapticsEnabled = settings.hapticFeedback,
                                    onOpenDetail = { onOpenDetail(app) },
                                    onPrimaryAction = { onPrimaryAction(app) },
                                    onCancelDownload = { onCancelDownload(app.id) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    // Play Store "For you" Main Feed
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Optional active category filter pill if user clicked a category
                        if (uiState.selectedCategory != "All" && uiState.selectedCategory != "Saved") {
                            item(key = "active_cat_chip") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onCategorySelect("All") },
                                        label = { Text("${uiState.selectedCategory} ✕") }
                                    )
                                }
                            }
                        } else if (uiState.featuredApps.isNotEmpty()) {
                            item(key = "hero_carousel") {
                                val featured = uiState.featuredApps
                                val pagerState = rememberPagerState(pageCount = { featured.size })

                                LaunchedEffect(featured.size, settings.smoothAnimations) {
                                    if (featured.size > 1 && settings.smoothAnimations) {
                                        while (true) {
                                            delay(4500L)
                                            val next = (pagerState.currentPage + 1) % featured.size
                                            pagerState.animateScrollToPage(next)
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    HorizontalPager(
                                        state = pagerState,
                                        pageSpacing = 12.dp
                                    ) { page ->
                                        val app = featured[page]
                                        FeaturedHeroCard(
                                            app = app,
                                            installed = uiState.installedApps[app.packageName],
                                            download = downloads[app.id],
                                            smoothAnimations = settings.smoothAnimations,
                                            hapticsEnabled = settings.hapticFeedback,
                                            onOpenDetail = { onOpenDetail(app) },
                                            onPrimaryAction = { onPrimaryAction(app) }
                                        )
                                    }
                                    if (featured.size > 1) {
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.animateContentSize()
                                        ) {
                                            repeat(featured.size) { index ->
                                                val active = pagerState.currentPage == index
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = if (active) 22.dp else 7.dp, height = 7.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (active) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.outlineVariant
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "suggested_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Suggested for you",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(onClick = { selectedPlayTab = 1 }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "See top charts",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            item(key = "swimlane_row") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(uiState.apps.take(8), key = { "tile_${it.id}" }) { app ->
                                        AppSwimlaneTile(
                                            app = app,
                                            installed = uiState.installedApps[app.packageName],
                                            download = downloads[app.id],
                                            smoothAnimations = settings.smoothAnimations,
                                            hapticsEnabled = settings.hapticFeedback,
                                            onClick = { onOpenDetail(app) }
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "all_apps_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (uiState.selectedCategory == "All") "All open-source apps" else uiState.selectedCategory,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box {
                                    TextButton(onClick = { showSortMenu = true }) {
                                        Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(uiState.sortMode.label)
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        SortMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = { Text(mode.label) },
                                                onClick = {
                                                    onSortSelect(mode)
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(uiState.filteredApps, key = { it.id }) { app ->
                            PlayStoreAppRow(
                                app = app,
                                installed = uiState.installedApps[app.packageName],
                                download = downloads[app.id],
                                compactMode = settings.compactMode,
                                smoothAnimations = settings.smoothAnimations,
                                hapticsEnabled = settings.hapticFeedback,
                                onOpenDetail = { onOpenDetail(app) },
                                onPrimaryAction = { onPrimaryAction(app) },
                                onCancelDownload = { onCancelDownload(app.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTrackDialog) {
        AlertDialog(
            onDismissRequest = { showTrackDialog = false },
            title = { Text("Track Any GitHub App") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste any open-source Android GitHub repository (owner/repo or URL) to fetch its latest APK release directly.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it },
                        label = { Text("GitHub Repo") },
                        placeholder = { Text("e.g. localsend/localsend") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (repoInput.isNotBlank()) {
                            onTrackGithubRepo(repoInput)
                            repoInput = ""
                            showTrackDialog = false
                        }
                    }
                ) { Text("Track") }
            },
            dismissButton = {
                TextButton(onClick = { showTrackDialog = false }) { Text("Cancel") }
            }
        )
    }
}
