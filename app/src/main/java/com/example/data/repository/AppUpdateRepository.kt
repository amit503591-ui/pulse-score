package com.example.data.repository

import androidx.compose.runtime.Immutable
import com.example.data.remote.GitHubReleaseApiService
import com.example.data.remote.GitHubReleaseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
sealed interface AppUpdateCheckResult {
    val currentVersion: String

    @Immutable
    data class UpdateAvailable(
        override val currentVersion: String,
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val publishedDate: String,
        val apkAssetName: String?,
        val apkSizeBytes: Long?,
        val downloadUrl: String,
        val releasePageUrl: String
    ) : AppUpdateCheckResult

    @Immutable
    data class UpToDate(
        override val currentVersion: String,
        val latestVersion: String,
        val releasePageUrl: String,
        val checkedAt: String
    ) : AppUpdateCheckResult

    @Immutable
    data class NoReleasesYet(
        override val currentVersion: String,
        val releasesPageUrl: String,
        val checkedAt: String
    ) : AppUpdateCheckResult

    @Immutable
    data class Error(
        override val currentVersion: String,
        val message: String
    ) : AppUpdateCheckResult
}

class AppUpdateRepository(
    private val gitHubApi: GitHubReleaseApiService = GitHubReleaseApiService.create()
) {
    suspend fun checkForUpdate(currentVersion: String): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val checkedAt = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        val release: GitHubReleaseDto? = try {
            gitHubApi.getLatestRelease(REPO_OWNER, REPO_NAME)
        } catch (http: HttpException) {
            if (http.code() == 404) {
                // Fallback to listing releases (e.g., if only pre-releases exist)
                runCatching {
                    gitHubApi.getReleases(REPO_OWNER, REPO_NAME)
                        .firstOrNull { it.draft != true }
                }.getOrNull()
            } else {
                return@withContext AppUpdateCheckResult.Error(
                    currentVersion = currentVersion,
                    message = "GitHub returned HTTP ${http.code()}. Please try again shortly."
                )
            }
        } catch (e: Exception) {
            return@withContext AppUpdateCheckResult.Error(
                currentVersion = currentVersion,
                message = "Could not reach GitHub ($REPO_SLUG). Check your internet connection."
            )
        }

        if (release == null) {
            return@withContext AppUpdateCheckResult.NoReleasesYet(
                currentVersion = currentVersion,
                releasesPageUrl = REPO_RELEASES_URL,
                checkedAt = checkedAt
            )
        }

        val latestTag = release.tag_name?.trim().orEmpty().ifBlank { currentVersion }
        val releasePageUrl = release.html_url?.takeIf { isTrustedGitHubUrl(it) } ?: REPO_RELEASES_URL

        if (!isNewerVersion(currentVersion, latestTag)) {
            return@withContext AppUpdateCheckResult.UpToDate(
                currentVersion = currentVersion,
                latestVersion = latestTag,
                releasePageUrl = releasePageUrl,
                checkedAt = checkedAt
            )
        }

        val apkAsset = release.assets.orEmpty()
            .firstOrNull { asset ->
                val name = asset.name.orEmpty().lowercase(Locale.US)
                name.endsWith(".apk") && !name.contains("debug")
            }
            ?: release.assets.orEmpty().firstOrNull { asset ->
                asset.name.orEmpty().lowercase(Locale.US).endsWith(".apk")
            }

        val apkDownloadUrl = apkAsset?.browser_download_url
            ?.takeIf { isTrustedGitHubUrl(it) }
            ?: releasePageUrl

        val cleanNotes = release.body?.trim().orEmpty()
            .ifBlank { "Includes latest improvements, fixes, and compatibility updates for PulseScore." }

        val dateShort = release.published_at?.take(10).orEmpty()

        AppUpdateCheckResult.UpdateAvailable(
            currentVersion = currentVersion,
            latestVersion = latestTag,
            releaseTitle = release.name?.takeIf { it.isNotBlank() } ?: "PulseScore $latestTag",
            releaseNotes = cleanNotes,
            publishedDate = dateShort,
            apkAssetName = apkAsset?.name,
            apkSizeBytes = apkAsset?.size,
            downloadUrl = apkDownloadUrl,
            releasePageUrl = releasePageUrl
        )
    }

    companion object {
        const val REPO_OWNER = "amit503591-ui"
        const val REPO_NAME = "pulse-score"
        const val REPO_SLUG = "$REPO_OWNER/$REPO_NAME"
        const val REPO_RELEASES_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

        fun parseVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .substringBefore("+")
            return cleaned.split(".")
                .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
                .ifEmpty { listOf(0) }
        }

        fun isNewerVersion(currentVersion: String, candidateVersion: String): Boolean {
            val currentParts = parseVersionParts(currentVersion)
            val candidateParts = parseVersionParts(candidateVersion)
            val maxLen = maxOf(currentParts.size, candidateParts.size)
            for (i in 0 until maxLen) {
                val cur = currentParts.getOrElse(i) { 0 }
                val cand = candidateParts.getOrElse(i) { 0 }
                if (cand > cur) return true
                if (cand < cur) return false
            }
            return false
        }

        fun isTrustedGitHubUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            return url.startsWith("https://github.com/$REPO_OWNER/$REPO_NAME/") ||
                url.startsWith("https://objects.githubusercontent.com/") ||
                url.startsWith("https://release-assets.githubusercontent.com/")
        }

        fun formatFileSize(bytes: Long?): String? {
            if (bytes == null || bytes <= 0L) return null
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            return String.format(Locale.US, "%.1f MB", mb)
        }
    }
}
