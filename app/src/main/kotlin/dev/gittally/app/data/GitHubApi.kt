package dev.gitally.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class GitHubRateLimitException(message: String) : Exception(message)
class GitHubApiException(val code: Int, message: String) : Exception(message)

/**
 * Small GitHub REST client for public data. Uses the platform JSON parser and HttpURLConnection,
 * so the app has no networking library to download.
 */
class GitHubApi(private val tokenProvider: () -> String?) {

    suspend fun fetchUser(login: String): AccountStat =
        withContext(Dispatchers.IO) {
            val json = JSONObject(get("https://api.github.com/users/${encode(login)}"))
            AccountStat(
                login = json.optString("login", login),
                name = json.stringOrNull("name"),
                bio = json.stringOrNull("bio"),
                followers = json.optInt("followers", 0),
                publicRepos = json.optInt("public_repos", 0),
                htmlUrl = json.optString("html_url", "https://github.com/$login"),
            )
        }

    suspend fun fetchRepos(login: String): List<RepoStat> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<RepoStat>()
            for (page in 1..3) {
                val array = JSONArray(get("https://api.github.com/users/${encode(login)}/repos?per_page=100&page=$page&sort=updated"))
                for (i in 0 until array.length()) {
                    val repo = array.getJSONObject(i)
                    result += repo.toRepoStat()
                }
                if (array.length() < 100) break
            }
            result
        }

    /** Fetches each repository's releases and sums every asset's download count. */
    suspend fun fetchDownloadTally(repos: List<RepoStat>): List<RepoStat> =
        coroutineScope {
            val semaphore = Semaphore(4)
            repos.map { repo ->
                async {
                    semaphore.withPermit {
                        try {
                            val releases = fetchReleases(repo.owner, repo.name)
                            repo.copy(
                                downloads = releases.sumOf { it.downloads },
                                releaseCount = releases.size,
                            )
                        } catch (e: GitHubRateLimitException) {
                            throw e
                        } catch (e: Exception) {
                            // A repository without readable releases still shows its other facts.
                            repo
                        }
                    }
                }
            }.awaitAll()
        }

    suspend fun fetchReleases(owner: String, name: String): List<ReleaseStat> =
        withContext(Dispatchers.IO) {
            val array = JSONArray(get("https://api.github.com/repos/${encode(owner)}/${encode(name)}/releases?per_page=100"))
            (0 until array.length()).map { i -> array.getJSONObject(i).toReleaseStat() }
        }

    private fun JSONObject.toRepoStat(): RepoStat {
        val owner = optJSONObject("owner")?.optString("login", "") ?: ""
        return RepoStat(
            owner = owner,
            name = optString("name", ""),
            description = stringOrNull("description"),
            htmlUrl = optString("html_url", ""),
            stars = optInt("stargazers_count", 0),
            forks = optInt("forks_count", 0),
            language = stringOrNull("language"),
            archived = optBoolean("archived", false),
            openIssues = optInt("open_issues_count", 0),
            updatedAt = stringOrNull("updated_at"),
        )
    }

    private fun JSONObject.toReleaseStat(): ReleaseStat {
        val assetsArray = optJSONArray("assets") ?: JSONArray()
        val assets =
            (0 until assetsArray.length()).map { i ->
                val asset = assetsArray.getJSONObject(i)
                AssetStat(
                    name = asset.optString("name", ""),
                    downloads = asset.optLong("download_count", 0L),
                    size = asset.optLong("size", 0L),
                    contentType = asset.stringOrNull("content_type"),
                )
            }
        return ReleaseStat(
            tag = optString("tag_name", ""),
            name = optString("name", ""),
            publishedAt = stringOrNull("published_at"),
            prerelease = optBoolean("prerelease", false),
            assets = assets,
        )
    }

    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun get(url: String): String {
        val connection =
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "GitTally-Android")
                tokenProvider()?.takeIf { it.isNotBlank() }?.let {
                    setRequestProperty("Authorization", "Bearer ${it.trim()}")
                }
            }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                if (code == 403 || code == 429) {
                    val remaining = connection.getHeaderField("X-RateLimit-Remaining")
                    val reset = connection.getHeaderField("X-RateLimit-Reset")
                    if (remaining == "0" || body.contains("rate limit", ignoreCase = true)) {
                        throw GitHubRateLimitException(
                            "GitHub rate limit reached. Add a GitHub token in Settings to raise the limit." +
                                if (!reset.isNullOrBlank()) " (resets at epoch $reset)" else "",
                        )
                    }
                }
                if (code == 404) throw GitHubApiException(code, "Not found on GitHub.")
                throw GitHubApiException(code, "GitHub returned HTTP $code.")
            }
            return body
        } finally {
            connection.disconnect()
        }
    }
}
