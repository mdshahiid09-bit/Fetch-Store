package com.fetchstore.shahid.app.ui.studio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.AppSubmissionRequest
import com.fetchstore.shahid.app.domain.UserAccount
import com.fetchstore.shahid.app.domain.UserSubmissionRecord

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MyAppsStudioScreen(
    currentUser: UserAccount?,
    submissions: List<UserSubmissionRecord>,
    liveCatalog: List<AppCatalogItem>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onPublishNewApp: () -> Unit,
    onOpenLiveApp: (AppCatalogItem) -> Unit,
    onUpdateSubmission: (String, AppSubmissionRequest, Boolean) -> Unit,
    onWithdrawSubmission: (String, String) -> Unit,
    onSignInClick: () -> Unit
) {
    BackHandler { onBack() }

    var selectedFilter by remember { mutableStateOf("All") }
    var editingRecord by remember { mutableStateOf<UserSubmissionRecord?>(null) }
    var pendingWithdraw by remember { mutableStateOf<UserSubmissionRecord?>(null) }

    val publishedCount = remember(submissions) { submissions.count { it.status.equals("approved", true) } }
    val pendingCount = remember(submissions) { submissions.count { it.status.equals("pending", true) } }
    val rejectedCount = remember(submissions) { submissions.count { it.status.equals("rejected", true) } }

    val filtered = remember(submissions, selectedFilter) {
        when (selectedFilter) {
            "In Review" -> submissions.filter { it.status.equals("pending", true) }
            "Published" -> submissions.filter { it.status.equals("approved", true) }
            "Rejected" -> submissions.filter { it.status.equals("rejected", true) }
            else -> submissions
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Apps Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = onPublishNewApp,
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 12.dp).height(36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Publish", maxLines = 1, softWrap = false)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentUser == null) {
                item(key = "guest_sync_note") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sign in to sync across devices", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Link your submissions to your Google/Email account so they never disappear.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            TextButton(onClick = onSignInClick) {
                                Text("Sign In", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Overview KPI Row
            item(key = "kpi_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioKpiCard("Published", "$publishedCount", Modifier.weight(1f))
                    StudioKpiCard("In Review", "$pendingCount", Modifier.weight(1f))
                    StudioKpiCard("Rejected", "$rejectedCount", Modifier.weight(1f))
                    StudioKpiCard("Total", "${submissions.size}", Modifier.weight(1f))
                }
            }

            // Status Filter Chips
            item(key = "status_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "In Review", "Published", "Rejected")) { label ->
                        FilterChip(
                            selected = selectedFilter == label,
                            onClick = { selectedFilter = label },
                            label = { Text(label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_studio") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (submissions.isEmpty()) "No apps submitted yet" else "No apps in \"$selectedFilter\"",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Submit your open-source GitHub Android app and track live review status, admin feedback, and updates right here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onPublishNewApp, shape = CircleShape) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Publish Your First App", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { sub ->
                    val statusLower = sub.status.lowercase()
                    val matchedLiveApp = remember(sub.packageName, sub.githubRepo, liveCatalog) {
                        liveCatalog.firstOrNull {
                            it.packageName.equals(sub.packageName, ignoreCase = true) ||
                                (sub.githubRepo.isNotBlank() && it.githubRepo.equals(sub.githubRepo, ignoreCase = true))
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = sub.iconUrl.ifBlank { matchedLiveApp?.iconUrl },
                                    contentDescription = sub.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sub.appName.ifBlank { "Untitled App" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sub.category} • ${sub.githubRepo.ifBlank { sub.packageName }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(statusLower)
                            }

                            if (sub.adminReason.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (statusLower == "rejected") {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Admin Feedback: ${sub.adminReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (statusLower == "rejected") {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (statusLower) {
                                    "approved" -> {
                                        if (matchedLiveApp != null) {
                                            Button(
                                                onClick = { onOpenLiveApp(matchedLiveApp) },
                                                shape = CircleShape,
                                                modifier = Modifier.weight(1f).height(38.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                            ) {
                                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("View Live", maxLines = 1, softWrap = false)
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = { editingRecord = sub },
                                            enabled = !isBusy,
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f).height(38.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Push Update", maxLines = 1, softWrap = false)
                                        }
                                    }

                                    "rejected" -> {
                                        Button(
                                            onClick = { editingRecord = sub },
                                            enabled = !isBusy,
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f).height(38.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Fix & Resubmit", maxLines = 1, softWrap = false)
                                        }
                                        IconButton(onClick = { pendingWithdraw = sub }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }

                                    else -> {
                                        FilledTonalButton(
                                            onClick = { editingRecord = sub },
                                            enabled = !isBusy,
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f).height(38.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Edit Request", maxLines = 1, softWrap = false)
                                        }
                                        OutlinedButton(
                                            onClick = { pendingWithdraw = sub },
                                            enabled = !isBusy,
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f).height(38.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Withdraw", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit / Resubmit / Push Update Dialog
    editingRecord?.let { rec ->
        var appName by remember(rec) { mutableStateOf(rec.appName) }
        var packageName by remember(rec) { mutableStateOf(rec.packageName) }
        var developer by remember(rec) { mutableStateOf(rec.developer.ifBlank { currentUser?.name.orEmpty() }) }
        var githubRepo by remember(rec) { mutableStateOf(rec.githubRepo) }
        var category by remember(rec) { mutableStateOf(rec.category) }
        var tagline by remember(rec) { mutableStateOf(rec.tagline) }
        var description by remember(rec) { mutableStateOf(rec.description) }
        var iconUrl by remember(rec) { mutableStateOf(rec.iconUrl) }

        val dialogTitle = when (rec.status.lowercase()) {
            "approved" -> "Submit App Update"
            "rejected" -> "Fix & Resubmit App"
            else -> "Edit Pending Request"
        }

        AlertDialog(
            onDismissRequest = { editingRecord = null },
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = githubRepo, onValueChange = { githubRepo = it }, label = { Text("GitHub Repo (owner/repo) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = packageName, onValueChange = { packageName = it }, label = { Text("Package ID *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = developer, onValueChange = { developer = it }, label = { Text("Developer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Short Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description / Update Notes") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = iconUrl, onValueChange = { iconUrl = it }, label = { Text("Icon URL (HTTPS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Utilities", "Media", "Privacy", "Tools", "Weather", "Developer", "Games").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val req = AppSubmissionRequest(
                            appName = appName,
                            packageName = packageName,
                            developer = developer.ifBlank { "Developer" },
                            githubRepo = githubRepo,
                            category = category,
                            tagline = tagline,
                            description = description,
                            iconUrl = iconUrl,
                            screenshots = rec.screenshots,
                            apkAssetMatch = rec.apkAssetMatch,
                            contactEmail = rec.contactEmail.ifBlank { currentUser?.email.orEmpty() }
                        )
                        onUpdateSubmission(rec.id, req, true)
                        editingRecord = null
                    },
                    enabled = appName.isNotBlank() && packageName.contains(".") && githubRepo.contains("/")
                ) {
                    Text(if (rec.status.equals("approved", true)) "Submit Update" else "Save & Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRecord = null }) { Text("Cancel") }
            }
        )
    }

    pendingWithdraw?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingWithdraw = null },
            title = { Text("Withdraw ${rec.appName}?") },
            text = { Text("This removes your submission request from the review queue.") },
            confirmButton = {
                Button(
                    onClick = {
                        onWithdrawSubmission(rec.id, rec.appName)
                        pendingWithdraw = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Withdraw") }
            },
            dismissButton = {
                TextButton(onClick = { pendingWithdraw = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudioKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StatusPill(statusLower: String) {
    val (bg, fg, icon, text) = when (statusLower) {
        "approved" -> Quad(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CheckCircle,
            "Live"
        )
        "rejected" -> Quad(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            Icons.Rounded.ErrorOutline,
            "Rejected"
        )
        else -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.tertiary,
            Icons.Rounded.HourglassTop,
            "In Review"
        )
    }
    Surface(shape = CircleShape, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
