package com.fetchstore.shahid.app.ui.home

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.UserSettings
import com.fetchstore.shahid.app.ui.MainUiState
import com.fetchstore.shahid.app.ui.components.AppSwimlaneTile
import com.fetchstore.shahid.app.ui.components.FeaturedHeroCard
import com.fetchstore.shahid.app.ui.components.PlayStoreAppRow
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    settings: UserSettings,
    downloads: Map<String, DownloadTask>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDetail: (AppCatalogItem) -> Unit,
    onPrimaryAction: (AppCatalogItem) -> Unit,
    onCancelDownload: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Play Store-style clean pill search bar header
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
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
                    placeholder = { Text("Search Fetch Store apps...") },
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

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(uiState.categories, key = { it }) { category ->
                FilterChip(
                    selected = uiState.selectedCategory == category,
                    onClick = { onCategorySelect(category) },
                    label = { Text(category) },
                    shape = RoundedCornerShape(50)
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                uiState.isLoading && uiState.apps.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Syncing open-source catalog...")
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
                            Text(
                                text = "Could not load catalog",
                                style = MaterialTheme.typography.titleMedium
                            )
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
                else -> {
                    val showHero = uiState.searchQuery.isBlank() &&
                        uiState.selectedCategory == "All" &&
                        uiState.featuredApps.isNotEmpty()

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showHero) {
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
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            repeat(featured.size) { index ->
                                                val active = pagerState.currentPage == index
                                                Box(
                                                    modifier = Modifier
                                                        .height(6.dp)
                                                        .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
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

                            item(key = "swimlane_header") {
                                Text(
                                    text = "Top Open-Source Picks",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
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
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) {
                                    "Search Results (${uiState.filteredApps.size})"
                                } else if (uiState.selectedCategory == "All") {
                                    "Explore All Apps"
                                } else {
                                    uiState.selectedCategory
                                },
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (uiState.filteredApps.isEmpty()) {
                            item(key = "empty_filter") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No matching apps found.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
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
    }
}
