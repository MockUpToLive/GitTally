package dev.gitally.app.data

import java.text.NumberFormat
import java.util.Locale

/** A tracked GitHub account and its public profile facts. */
data class AccountStat(
    val login: String,
    val name: String?,
    val bio: String?,
    val followers: Int,
    val publicRepos: Int,
    val htmlUrl: String,
)

/** One public repository with its download tally. */
data class RepoStat(
    val owner: String,
    val name: String,
    val description: String?,
    val htmlUrl: String,
    val stars: Int,
    val forks: Int,
    val language: String?,
    val archived: Boolean,
    val openIssues: Int,
    val updatedAt: String?,
    val downloads: Long = 0L,
    val releaseCount: Int = 0,
) {
    val fullName: String get() = "$owner/$name"
}

/** One downloadable release asset. */
data class AssetStat(
    val name: String,
    val downloads: Long,
    val size: Long,
    val contentType: String?,
)

/** One GitHub release. */
data class ReleaseStat(
    val tag: String,
    val name: String,
    val publishedAt: String?,
    val prerelease: Boolean,
    val assets: List<AssetStat>,
) {
    val downloads: Long get() = assets.sumOf { it.downloads }
}

enum class SortMode(val label: String) {
    Downloads("Downloads"),
    Stars("Stars"),
    Updated("Updated"),
    Name("Name"),
}

fun formatCompact(value: Long): String =
    when {
        value >= 1_000_000_000L -> String.format(Locale.US, "%.2fB", value / 1_000_000_000.0)
        value >= 1_000_000L -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
        value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> value.toString()
    }

fun formatNumber(value: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatSize(bytes: Long): String =
    when {
        bytes >= 1_000_000_000L -> String.format(Locale.US, "%.1f GB", bytes / 1_000_000_000.0)
        bytes >= 1_000_000L -> String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000L -> String.format(Locale.US, "%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }

fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val date = iso.substringBefore('T')
    return date
}
