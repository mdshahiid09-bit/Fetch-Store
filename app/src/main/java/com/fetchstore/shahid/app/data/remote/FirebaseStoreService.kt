package com.fetchstore.shahid.app.data.remote

import com.fetchstore.shahid.app.BuildConfig
import com.fetchstore.shahid.app.domain.AnnouncementConfig
import com.fetchstore.shahid.app.domain.AppReview
import com.fetchstore.shahid.app.domain.AppSubmissionRequest
import com.fetchstore.shahid.app.domain.MaintenanceConfig
import com.fetchstore.shahid.app.domain.RemoteForceUpdateConfig
import com.fetchstore.shahid.app.domain.StoreRemoteConfig
import com.fetchstore.shahid.app.domain.UserSubmissionRecord
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseStoreService @Inject constructor() {

    private val database: FirebaseDatabase by lazy {
        FirebaseDatabase.getInstance(BuildConfig.FIREBASE_RTDB_URL).apply {
            runCatching { setPersistenceEnabled(true) }
        }
    }

    /**
     * Real-time listener for /config (Maintenance, Forced Update, Announcements, Submissions toggle).
     */
    fun observeRemoteConfig(): Flow<StoreRemoteConfig> = callbackFlow {
        val ref = database.getReference("config")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val maintSnap = snapshot.child("maintenance")
                val annSnap = snapshot.child("announcement")
                val updSnap = snapshot.child("forceUpdate")

                val config = StoreRemoteConfig(
                    maintenance = MaintenanceConfig(
                        enabled = maintSnap.child("enabled").getValue(Boolean::class.java) ?: false,
                        title = maintSnap.child("title").getValue(String::class.java)
                            ?.takeIf { it.isNotBlank() } ?: "Store Under Maintenance",
                        message = maintSnap.child("message").getValue(String::class.java)
                            ?.takeIf { it.isNotBlank() }
                            ?: "Fetch Store is currently undergoing maintenance. Please check back shortly.",
                        eta = maintSnap.child("eta").getValue(String::class.java).orEmpty()
                    ),
                    announcement = AnnouncementConfig(
                        enabled = annSnap.child("enabled").getValue(Boolean::class.java) ?: false,
                        title = annSnap.child("title").getValue(String::class.java).orEmpty(),
                        message = annSnap.child("message").getValue(String::class.java).orEmpty(),
                        actionUrl = annSnap.child("actionUrl").getValue(String::class.java).orEmpty()
                    ),
                    forceUpdate = RemoteForceUpdateConfig(
                        enabled = updSnap.child("enabled").getValue(Boolean::class.java) ?: false,
                        minVersion = updSnap.child("minVersion").getValue(String::class.java).orEmpty(),
                        apkUrl = updSnap.child("apkUrl").getValue(String::class.java).orEmpty(),
                        changelog = updSnap.child("changelog").getValue(String::class.java).orEmpty()
                    ),
                    allowSubmissions = snapshot.child("allowSubmissions").getValue(Boolean::class.java) ?: true
                )
                trySend(config)
            }

            override fun onCancelled(error: DatabaseError) {
                // Keep last known config silently on offline/cancel
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Real-time listener for /apps added & managed from the Admin Panel.
     */
    fun observeFirebaseApps(): Flow<List<RemoteAppItem>> = callbackFlow {
        val ref = database.getReference("apps")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<RemoteAppItem>()
                for (child in snapshot.children) {
                    val enabled = child.child("enabled").getValue(Boolean::class.java) ?: true
                    if (!enabled) continue

                    val id = child.child("id").getValue(String::class.java)
                        ?.takeIf { it.isNotBlank() } ?: child.key ?: continue
                    val name = child.child("name").getValue(String::class.java)
                        ?.takeIf { it.isNotBlank() } ?: continue
                    val pkg = child.child("packageName").getValue(String::class.java)
                        ?.takeIf { it.isNotBlank() } ?: continue

                    val screenshots = child.child("screenshots").children
                        .mapNotNull { it.getValue(String::class.java) }
                        .filter { it.isNotBlank() }
                    val tags = child.child("tags").children
                        .mapNotNull { it.getValue(String::class.java) }
                        .filter { it.isNotBlank() }

                    items += RemoteAppItem(
                        id = id,
                        name = name,
                        packageName = pkg,
                        developer = child.child("developer").getValue(String::class.java).orEmpty().ifBlank { "Developer" },
                        category = child.child("category").getValue(String::class.java).orEmpty().ifBlank { "Utilities" },
                        tagline = child.child("tagline").getValue(String::class.java).orEmpty(),
                        description = child.child("description").getValue(String::class.java).orEmpty(),
                        iconUrl = child.child("iconUrl").getValue(String::class.java).orEmpty(),
                        screenshots = screenshots,
                        githubRepo = child.child("githubRepo").getValue(String::class.java)?.takeIf { it.isNotBlank() },
                        apkAssetMatch = child.child("apkAssetMatch").getValue(String::class.java).orEmpty().ifBlank { ".apk" },
                        directApkUrl = child.child("directApkUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() },
                        versionName = child.child("versionName").getValue(String::class.java).orEmpty().ifBlank { "1.0.0" },
                        versionCode = child.child("versionCode").getValue(Long::class.java) ?: 1L,
                        changelog = child.child("changelog").getValue(String::class.java).orEmpty(),
                        tags = tags,
                        featured = child.child("featured").getValue(Boolean::class.java) ?: false
                    )
                }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Real-time listener for /repositories added by Admin (extra catalog.json feeds).
     */
    fun observeAdminRepositories(): Flow<List<String>> = callbackFlow {
        val ref = database.getReference("repositories")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val urls = mutableListOf<String>()
                for (child in snapshot.children) {
                    val enabled = child.child("enabled").getValue(Boolean::class.java) ?: true
                    val url = child.child("url").getValue(String::class.java)?.trim().orEmpty()
                    if (enabled && url.startsWith("https://")) {
                        urls += url
                    }
                }
                trySend(urls)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Submits a user's open-source GitHub app into /submissions for Admin review.
     */
    suspend fun submitUserApp(
        request: AppSubmissionRequest,
        submittedByUid: String = ""
    ): Result<String> = runCatching {
        val ref = database.getReference("submissions").push()
        val key = ref.key ?: throw IllegalStateException("Could not create submission key")
        val payload = mapOf(
            "id" to key,
            "appName" to request.appName.trim(),
            "packageName" to request.packageName.trim(),
            "developer" to request.developer.trim(),
            "githubRepo" to request.githubRepo.trim(),
            "category" to request.category.trim(),
            "tagline" to request.tagline.trim(),
            "description" to request.description.trim(),
            "iconUrl" to request.iconUrl.trim(),
            "screenshots" to request.screenshots,
            "apkAssetMatch" to request.apkAssetMatch.trim().ifBlank { ".apk" },
            "contactEmail" to request.contactEmail.trim(),
            "submittedByUid" to submittedByUid.trim(),
            "status" to "pending",
            "adminReason" to "",
            "reviewedAt" to 0L,
            "submittedAt" to ServerValue.TIMESTAMP
        )
        ref.setValue(payload).await()
        key
    }

    suspend fun updateUserSubmission(
        submissionId: String,
        request: AppSubmissionRequest,
        resetToPending: Boolean = true
    ): Result<Unit> = runCatching {
        val updates = mutableMapOf<String, Any>(
            "appName" to request.appName.trim(),
            "packageName" to request.packageName.trim(),
            "developer" to request.developer.trim(),
            "githubRepo" to request.githubRepo.trim(),
            "category" to request.category.trim(),
            "tagline" to request.tagline.trim(),
            "description" to request.description.trim(),
            "iconUrl" to request.iconUrl.trim(),
            "screenshots" to request.screenshots,
            "apkAssetMatch" to request.apkAssetMatch.trim().ifBlank { ".apk" },
            "contactEmail" to request.contactEmail.trim(),
            "submittedAt" to ServerValue.TIMESTAMP
        )
        if (resetToPending) {
            updates["status"] = "pending"
            updates["adminReason"] = ""
        }
        database.getReference("submissions").child(submissionId).updateChildren(updates).await()
    }

    suspend fun withdrawSubmission(submissionId: String): Result<Unit> = runCatching {
        database.getReference("submissions").child(submissionId).removeValue().await()
    }

    private fun parseSubmissionSnapshot(subId: String, snapshot: DataSnapshot): UserSubmissionRecord {
        val shots = snapshot.child("screenshots").children
            .mapNotNull { it.getValue(String::class.java) }
            .filter { it.isNotBlank() }
        return UserSubmissionRecord(
            id = subId,
            appName = snapshot.child("appName").getValue(String::class.java).orEmpty(),
            packageName = snapshot.child("packageName").getValue(String::class.java).orEmpty(),
            githubRepo = snapshot.child("githubRepo").getValue(String::class.java).orEmpty(),
            category = snapshot.child("category").getValue(String::class.java).orEmpty().ifBlank { "Utilities" },
            status = snapshot.child("status").getValue(String::class.java).orEmpty().ifBlank { "pending" },
            adminReason = snapshot.child("adminReason").getValue(String::class.java).orEmpty(),
            submittedAt = snapshot.child("submittedAt").getValue(Long::class.java) ?: 0L,
            developer = snapshot.child("developer").getValue(String::class.java).orEmpty(),
            tagline = snapshot.child("tagline").getValue(String::class.java).orEmpty(),
            description = snapshot.child("description").getValue(String::class.java).orEmpty(),
            iconUrl = snapshot.child("iconUrl").getValue(String::class.java).orEmpty(),
            screenshots = shots,
            apkAssetMatch = snapshot.child("apkAssetMatch").getValue(String::class.java).orEmpty().ifBlank { ".apk" },
            contactEmail = snapshot.child("contactEmail").getValue(String::class.java).orEmpty(),
            submittedByUid = snapshot.child("submittedByUid").getValue(String::class.java).orEmpty(),
            reviewedAt = snapshot.child("reviewedAt").getValue(Long::class.java) ?: 0L
        )
    }

    fun observeUserSubmissionsByUid(uid: String): Flow<List<UserSubmissionRecord>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val query = database.getReference("submissions").orderByChild("submittedByUid").equalTo(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val key = child.key ?: return@mapNotNull null
                    parseSubmissionSnapshot(key, child)
                }.sortedByDescending { it.submittedAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    /**
     * Real-time listener for user's own submitted apps (shows pending / approved / rejected + optional adminReason).
     */
    fun observeUserSubmissions(submissionIds: List<String>): Flow<List<UserSubmissionRecord>> = callbackFlow {
        if (submissionIds.isEmpty()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val records = LinkedHashMap<String, UserSubmissionRecord>()
        val listeners = mutableListOf<Pair<com.google.firebase.database.DatabaseReference, ValueEventListener>>()

        submissionIds.forEach { subId ->
            val ref = database.getReference("submissions").child(subId)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        records.remove(subId)
                    } else {
                        records[subId] = parseSubmissionSnapshot(subId, snapshot)
                    }
                    trySend(records.values.sortedByDescending { it.submittedAt })
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            listeners += ref to listener
        }

        awaitClose {
            listeners.forEach { (ref, listener) -> ref.removeEventListener(listener) }
        }
    }

    /**
     * One-shot live fetch of /apps for Pull-to-Refresh.
     */
    suspend fun fetchFirebaseAppsOnce(): List<RemoteAppItem> = runCatching {
        val snapshot = database.getReference("apps").get().await()
        val items = mutableListOf<RemoteAppItem>()
        for (child in snapshot.children) {
            val enabled = child.child("enabled").getValue(Boolean::class.java) ?: true
            if (!enabled) continue
            val id = child.child("id").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: child.key ?: continue
            val name = child.child("name").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: continue
            val pkg = child.child("packageName").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: continue
            val screenshots = child.child("screenshots").children.mapNotNull { it.getValue(String::class.java) }.filter { it.isNotBlank() }
            val tags = child.child("tags").children.mapNotNull { it.getValue(String::class.java) }.filter { it.isNotBlank() }
            items += RemoteAppItem(
                id = id,
                name = name,
                packageName = pkg,
                developer = child.child("developer").getValue(String::class.java).orEmpty().ifBlank { "Developer" },
                category = child.child("category").getValue(String::class.java).orEmpty().ifBlank { "Utilities" },
                tagline = child.child("tagline").getValue(String::class.java).orEmpty(),
                description = child.child("description").getValue(String::class.java).orEmpty(),
                iconUrl = child.child("iconUrl").getValue(String::class.java).orEmpty(),
                screenshots = screenshots,
                githubRepo = child.child("githubRepo").getValue(String::class.java)?.takeIf { it.isNotBlank() },
                apkAssetMatch = child.child("apkAssetMatch").getValue(String::class.java).orEmpty().ifBlank { ".apk" },
                directApkUrl = child.child("directApkUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() },
                versionName = child.child("versionName").getValue(String::class.java).orEmpty().ifBlank { "1.0.0" },
                versionCode = child.child("versionCode").getValue(Long::class.java) ?: 1L,
                changelog = child.child("changelog").getValue(String::class.java).orEmpty(),
                tags = tags,
                featured = child.child("featured").getValue(Boolean::class.java) ?: false
            )
        }
        items
    }.getOrDefault(emptyList())

    /**
     * One-shot live fetch of /repositories for Pull-to-Refresh.
     */
    suspend fun fetchAdminRepositoriesOnce(): List<String> = runCatching {
        val snapshot = database.getReference("repositories").get().await()
        snapshot.children.mapNotNull { child ->
            val enabled = child.child("enabled").getValue(Boolean::class.java) ?: true
            val url = child.child("url").getValue(String::class.java)?.trim().orEmpty()
            if (enabled && url.startsWith("https://")) url else null
        }
    }.getOrDefault(emptyList())

    /**
     * Real-time listener for user ratings & reviews under /reviews/{appId}.
     */
    fun observeAppReviews(appId: String): Flow<List<AppReview>> = callbackFlow {
        val ref = database.getReference("reviews").child(appId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val uid = child.key ?: return@mapNotNull null
                    val rating = (child.child("rating").getValue(Long::class.java) ?: 0L).toInt().coerceIn(1, 5)
                    val comment = child.child("comment").getValue(String::class.java).orEmpty()
                    AppReview(
                        uid = uid,
                        authorName = child.child("authorName").getValue(String::class.java).orEmpty().ifBlank { "Fetch User" },
                        authorPhoto = child.child("authorPhoto").getValue(String::class.java).orEmpty(),
                        rating = rating,
                        comment = comment,
                        createdAt = child.child("createdAt").getValue(Long::class.java) ?: 0L
                    )
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun submitAppReview(appId: String, review: AppReview): Result<Unit> = runCatching {
        val payload = mapOf(
            "uid" to review.uid,
            "authorName" to review.authorName,
            "authorPhoto" to review.authorPhoto,
            "rating" to review.rating.coerceIn(1, 5),
            "comment" to review.comment.trim(),
            "createdAt" to ServerValue.TIMESTAMP
        )
        database.getReference("reviews").child(appId).child(review.uid).setValue(payload).await()
    }

    suspend fun deleteAppReview(appId: String, uid: String): Result<Unit> = runCatching {
        database.getReference("reviews").child(appId).child(uid).removeValue().await()
    }
}
