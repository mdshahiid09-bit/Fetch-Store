package com.fetchstore.shahid.app.ui.publish

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fetchstore.shahid.app.domain.AppSubmissionRequest
import com.fetchstore.shahid.app.domain.UserSubmissionRecord

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishAppScreen(
    mySubmissions: List<UserSubmissionRecord>,
    isVerifyingRepo: Boolean,
    repoVerifyMessage: String?,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onVerifyRepo: (String) -> Unit,
    onSubmit: (AppSubmissionRequest) -> Unit
) {
    BackHandler { onBack() }

    var appName by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var developer by remember { mutableStateOf("") }
    var githubRepo by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Utilities") }
    var tagline by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var iconUrl by remember { mutableStateOf("") }
    var screenshotsInput by remember { mutableStateOf("") }
    var apkAssetMatch by remember { mutableStateOf(".apk") }
    var contactEmail by remember { mutableStateOf("") }

    val categories = listOf("Utilities", "Media", "Privacy", "Tools", "Weather", "Developer", "Games")
    val isFormValid = appName.isNotBlank() &&
        packageName.contains(".") &&
        developer.isNotBlank() &&
        githubRepo.contains("/") &&
        tagline.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Publish Your App", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Submit your open-source Android app hosted on GitHub Releases. Once approved by the Fetch Store Admin, it goes live in real time for all users.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }

            OutlinedTextField(
                value = appName,
                onValueChange = { appName = it },
                label = { Text("App Name *") },
                placeholder = { Text("e.g. Vortex AI") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = packageName,
                onValueChange = { packageName = it },
                label = { Text("Android Package ID *") },
                placeholder = { Text("e.g. com.developer.myapp") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = developer,
                onValueChange = { developer = it },
                label = { Text("Developer / Team Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // GitHub Repo + Real Live Verification Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = githubRepo,
                    onValueChange = { githubRepo = it },
                    label = { Text("GitHub Repo (owner/repo) *") },
                    placeholder = { Text("owner/repo") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { onVerifyRepo(githubRepo) },
                    enabled = githubRepo.contains("/") && !isVerifyingRepo,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isVerifyingRepo) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Verify")
                    }
                }
            }

            if (!repoVerifyMessage.isNullOrBlank()) {
                val isErr = repoVerifyMessage.startsWith("Error:")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isErr) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = repoVerifyMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category *", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it },
                label = { Text("Short Tagline *") },
                placeholder = { Text("One-line summary of your app") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Full Description") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = iconUrl,
                    onValueChange = { iconUrl = it },
                    label = { Text("App Icon URL (PNG/WebP)") },
                    placeholder = { Text("https://raw.githubusercontent.com/...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (iconUrl.startsWith("https://")) {
                    AsyncImage(
                        model = iconUrl,
                        contentDescription = "Icon preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }

            OutlinedTextField(
                value = screenshotsInput,
                onValueChange = { screenshotsInput = it },
                label = { Text("Screenshot URLs (optional, one per line)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = apkAssetMatch,
                onValueChange = { apkAssetMatch = it },
                label = { Text("APK Filename Filter (optional)") },
                placeholder = { Text(".apk") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = contactEmail,
                onValueChange = { contactEmail = it },
                label = { Text("Developer Email (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = {
                    val shots = screenshotsInput
                        .lines()
                        .flatMap { it.split(",") }
                        .map { it.trim() }
                        .filter { it.startsWith("https://") }
                    onSubmit(
                        AppSubmissionRequest(
                            appName = appName,
                            packageName = packageName,
                            developer = developer,
                            githubRepo = githubRepo,
                            category = selectedCategory,
                            tagline = tagline,
                            description = description.ifBlank { tagline },
                            iconUrl = iconUrl,
                            screenshots = shots,
                            apkAssetMatch = apkAssetMatch.ifBlank { ".apk" },
                            contactEmail = contactEmail
                        )
                    )
                },
                enabled = isFormValid && !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(50)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Submit for Review", style = MaterialTheme.typography.labelLarge)
                }
            }


            if (mySubmissions.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("My Submissions (Live Status)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                mySubmissions.forEach { sub ->
                    val statusColor = when (sub.status.lowercase()) {
                        "approved" -> MaterialTheme.colorScheme.primary
                        "rejected" -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.tertiary
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sub.appName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = sub.status.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${sub.githubRepo} • ${sub.category}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sub.adminReason.isNotBlank()) {
                                Text(
                                    text = "Admin note: ${sub.adminReason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = statusColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
