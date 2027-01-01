@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.gitally.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.gitally.app.TrackerUiState
import dev.gitally.app.data.AccountStat
import dev.gitally.app.data.ReleaseStat
import dev.gitally.app.data.RepoStat
import dev.gitally.app.data.SortMode
import dev.gitally.app.data.formatCompact
import dev.gitally.app.data.formatDate
import dev.gitally.app.data.formatNumber
import dev.gitally.app.data.formatSize
import dev.gitally.app.ui.theme.AppSettings
import dev.gitally.app.ui.theme.ThemeMode
import dev.gitally.app.ui.theme.sizes
import dev.gitally.app.ui.theme.spacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun filteredAndSorted(
    repos: List<RepoStat>,
    query: String,
    sort: SortMode,
): List<RepoStat> {
    val q = query.trim().lowercase(Locale.US)
    val filtered =
        if (q.isEmpty()) {
            repos
        } else {
            repos.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.owner.lowercase(Locale.US).contains(q) ||
                    (it.description ?: "").lowercase(Locale.US).contains(q) ||
                    (it.language ?: "").lowercase(Locale.US).contains(q)
            }
        }
    return when (sort) {
        SortMode.Downloads -> filtered.sortedByDescending { it.downloads }
        SortMode.Stars -> filtered.sortedByDescending { it.stars }
        SortMode.Updated -> filtered.sortedByDescending { it.updatedAt ?: "" }
        SortMode.Name -> filtered.sortedBy { it.name.lowercase(Locale.US) }
    }
}

private fun updatedLabel(lastUpdated: Long?): String {
    if (lastUpdated == null) return "GitHub download tracker"
    val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(lastUpdated))
    return "Updated at $time"
}

@Composable
fun AddAccountDialog(
    loading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val supporting: (@Composable () -> Unit)? =
        if (error != null) {
            { Text(error) }
        } else {
            null
        }
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        icon = { Icon(Icons.Rounded.People, contentDescription = null) },
        title = { Text("Add GitHub account") },
        text = {
            Column {
                Text(
                    text = "Enter a GitHub username. GitTally reads its public repositories and the download count of every release.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.medium))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("GitHub username") },
                    placeholder = { Text("e.g. torvalds") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = supporting,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(input) },
                enabled = !loading && input.isNotBlank(),
            ) {
                if (loading) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Track")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) { Text("Cancel") }
        },
    )
}

@Composable
fun OverviewScreen(
    state: TrackerUiState,
    onRefresh: () -> Unit,
    onAddAccount: () -> Unit,
    onOpenRepo: (RepoStat) -> Unit,
    onOpenAccounts: () -> Unit,
    onRemoveAccount: (String) -> Unit,
) {
    val repos = filteredAndSorted(state.repos, "", state.sort)
    val totalDownloads = state.repos.sumOf { it.downloads }
    val totalStars = state.repos.sumOf { it.stars.toLong() }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "GitTally",
            subtitle = updatedLabel(state.lastUpdated),
            actions = {
                TonalIconButton(Icons.Rounded.Refresh, "Refresh data", onRefresh)
                TonalIconButton(Icons.Rounded.Add, "Add GitHub account", onAddAccount)
            },
        )
        if (state.refreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = MaterialTheme.spacing.windowMarginCompact))
        }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = MaterialTheme.spacing.windowMarginCompact,
                        vertical = MaterialTheme.spacing.small,
                    ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
            if (state.error != null) ErrorBanner(message = state.error, onRetry = onRefresh)
            if (state.loading && state.repos.isEmpty()) {
                LoadingBlock("Loading public repositories and downloads…")
            } else if (state.accounts.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Track your GitHub downloads",
                    body = "Add a GitHub username to see all its public repositories and the download count of every release.",
                    actionLabel = "Add GitHub account",
                    onAction = onAddAccount,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium)) {
                    StatTile(
                        icon = Icons.Rounded.Download,
                        value = formatCompact(totalDownloads),
                        label = "Total downloads",
                        category = 0,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = Icons.Rounded.Star,
                        value = formatCompact(totalStars),
                        label = "Total stars",
                        category = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium)) {
                    StatTile(
                        icon = Icons.Rounded.Folder,
                        value = state.repos.size.toString(),
                        label = "Repositories",
                        category = 2,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = Icons.Rounded.People,
                        value = state.accounts.size.toString(),
                        label = "Accounts",
                        category = 3,
                        modifier = Modifier.weight(1f),
                    )
                }
                SectionTitle("Tracked accounts")
                state.accounts.forEach { account ->
                    val accountRepos = state.repos.filter { it.owner.equals(account.login, ignoreCase = true) }
                    AccountRow(
                        account = account,
                        repoCount = accountRepos.size,
                        downloads = accountRepos.sumOf { it.downloads },
                        onClick = onOpenAccounts,
                        onRemove = { onRemoveAccount(account.login) },
                    )
                }
                val top = repos.sortedByDescending { it.downloads }.take(5)
                if (top.isNotEmpty()) {
                    SectionTitle("Top repositories by downloads")
                    top.forEach { repo -> RepoRow(repo = repo, onClick = { onOpenRepo(repo) }) }
                }
                Spacer(Modifier.height(MaterialTheme.spacing.extraLarge))
            }
        }
    }
}

@Composable
fun ReposScreen(
    state: TrackerUiState,
    onRefresh: () -> Unit,
    onAddAccount: () -> Unit,
    onOpenRepo: (RepoStat) -> Unit,
    onQueryChange: (String) -> Unit,
    onSortChange: (SortMode) -> Unit,
) {
    val repos = filteredAndSorted(state.repos, state.query, state.sort)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Repositories",
            subtitle = "${state.repos.size} public repositories",
            actions = {
                TonalIconButton(Icons.Rounded.Refresh, "Refresh data", onRefresh)
            },
        )
        Column(Modifier.padding(horizontal = MaterialTheme.spacing.windowMarginCompact)) {
            SearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = "Search repositories, owners, languages",
            )
            Spacer(Modifier.height(MaterialTheme.spacing.small))
            SortRow(sort = state.sort, onSort = onSortChange)
            if (state.error != null) {
                Spacer(Modifier.height(MaterialTheme.spacing.medium))
                ErrorBanner(message = state.error, onRetry = onRefresh)
            }
        }
        if (state.loading && state.repos.isEmpty()) {
            LoadingBlock("Loading public repositories and downloads…")
        } else if (state.accounts.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Folder,
                title = "No repositories yet",
                body = "Add a GitHub account to list its public repositories here.",
                actionLabel = "Add GitHub account",
                onAction = onAddAccount,
            )
        } else if (repos.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "Nothing found",
                body = "No repository matches \"${state.query}\". Try another word.",
            )
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = MaterialTheme.spacing.windowMarginCompact),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    top = MaterialTheme.spacing.small,
                    bottom = MaterialTheme.spacing.extraLarge,
                ),
            ) {
                items(repos, key = { it.fullName }) { repo ->
                    RepoRow(repo = repo, onClick = { onOpenRepo(repo) })
                }
            }
        }
    }
}

@Composable
fun RepoDetailScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
) {
    val repo = state.selectedRepo ?: return
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = MaterialTheme.spacing.small,
                        end = MaterialTheme.spacing.windowMarginCompact,
                        top = MaterialTheme.spacing.medium,
                        bottom = MaterialTheme.spacing.small,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TonalIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(MaterialTheme.spacing.medium))
            Column(Modifier.weight(1f)) {
                Text(
                    text = repo.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = repo.owner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = MaterialTheme.spacing.windowMarginCompact,
                        vertical = MaterialTheme.spacing.small,
                    ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                StatTile(
                    icon = Icons.Rounded.Download,
                    value = formatCompact(repo.downloads),
                    label = "Downloads",
                    category = 0,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = Icons.Rounded.Star,
                    value = formatCompact(repo.stars.toLong()),
                    label = "Stars",
                    category = 1,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                StatTile(
                    icon = Icons.Rounded.Share,
                    value = formatCompact(repo.forks.toLong()),
                    label = "Forks",
                    category = 2,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    icon = Icons.Rounded.Description,
                    value = repo.releaseCount.toString(),
                    label = "Releases",
                    category = 3,
                    modifier = Modifier.weight(1f),
                )
            }
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "About",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (repo.archived) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = "Archived",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(MaterialTheme.spacing.small))
                Text(
                    text = repo.description ?: "No description",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.small))
                DetailLine("Owner", repo.owner)
                if (repo.language != null) DetailLine("Language", repo.language)
                DetailLine("Updated", formatDate(repo.updatedAt))
                DetailLine("Open issues", repo.openIssues.toString())
                DetailLine("Repository", repo.htmlUrl)
            }
            SectionTitle("Releases (${state.releases.size})")
            if (state.detailLoading) {
                LoadingBlock("Loading releases…")
            } else if (state.detailError != null) {
                ErrorBanner(message = state.detailError, onRetry = onBack)
            } else if (state.releases.isEmpty()) {
                Text(
                    text = "This repository has no published releases, so it has no release downloads yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.releases.forEach { release -> ReleaseCard(release) }
            }
            Spacer(Modifier.height(MaterialTheme.spacing.extraLarge))
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            text = label,
            modifier = Modifier.width(104.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReleaseCard(release: ReleaseStat) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = release.name.ifBlank { release.tag },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = release.tag + if (release.prerelease) " · pre-release" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCompact(release.downloads),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "downloads",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (release.assets.isNotEmpty()) {
            Spacer(Modifier.height(MaterialTheme.spacing.small))
            release.assets.forEach { asset ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = asset.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatSize(asset.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "${formatNumber(asset.downloads)} ↓",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun AccountsScreen(
    state: TrackerUiState,
    onRefresh: () -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Accounts",
            subtitle = "${state.accounts.size} tracked GitHub accounts",
            actions = {
                TonalIconButton(Icons.Rounded.Add, "Add GitHub account", onAddAccount)
            },
        )
        if (state.error != null) {
            Box(Modifier.padding(horizontal = MaterialTheme.spacing.windowMarginCompact)) {
                ErrorBanner(message = state.error, onRetry = onRefresh)
            }
        }
        if (state.accounts.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.People,
                title = "No tracked accounts",
                body = "Track a GitHub account to keep all its public repositories and download counts in one place.",
                actionLabel = "Add GitHub account",
                onAction = onAddAccount,
            )
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = MaterialTheme.spacing.windowMarginCompact),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    top = MaterialTheme.spacing.small,
                    bottom = MaterialTheme.spacing.extraLarge,
                ),
            ) {
                items(state.accounts, key = { it.login }) { account ->
                    val accountRepos = state.repos.filter { it.owner.equals(account.login, ignoreCase = true) }
                    AccountRow(
                        account = account,
                        repoCount = accountRepos.size,
                        downloads = accountRepos.sumOf { it.downloads },
                        onClick = {},
                        onRemove = { onRemoveAccount(account.login) },
                    )
                }
                item {
                    Spacer(Modifier.height(MaterialTheme.spacing.small))
                    Button(
                        onClick = onAddAccount,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(MaterialTheme.spacing.small))
                        Text("Add GitHub account")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: TrackerUiState,
    settings: AppSettings,
    token: String,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onTokenChange: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    var tokenInput by remember { mutableStateOf(token) }
    LaunchedEffect(token) { tokenInput = token }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Settings",
            subtitle = "Appearance and GitHub access",
        )
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = MaterialTheme.spacing.windowMarginCompact,
                        vertical = MaterialTheme.spacing.small,
                    ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
            SectionTitle("Appearance")
            SectionCard {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.small))
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                    ThemeMode.entries.forEach { mode ->
                        ChoiceChip(
                            label = mode.name,
                            selected = settings.themeMode == mode,
                            onClick = { onThemeMode(mode) },
                        )
                    }
                }
                Spacer(Modifier.height(MaterialTheme.spacing.medium))
                SettingsRow(
                    icon = Icons.Rounded.Public,
                    title = "Dynamic color",
                    subtitle = "Use your wallpaper colors on Android 12+",
                    category = 0,
                    trailing = { CheckSwitch(checked = settings.dynamicColor, onCheckedChange = onDynamicColor) },
                )
                Spacer(Modifier.height(MaterialTheme.spacing.small))
                SettingsRow(
                    icon = Icons.Rounded.DarkMode,
                    title = "AMOLED black",
                    subtitle = "True black surfaces in dark theme",
                    category = 1,
                    trailing = { CheckSwitch(checked = settings.amoled, onCheckedChange = onAmoled) },
                )
            }
            SectionTitle("GitHub access")
            SectionCard {
                Text(
                    text = "Without a token GitHub allows 60 requests an hour. A personal access token raises this to 5,000. The token stays on this phone and is only sent to api.github.com.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.medium))
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Personal access token (optional)") },
                    singleLine = true,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.small))
                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                    Button(onClick = { onTokenChange(tokenInput) }) { Text("Save token") }
                    Button(onClick = onRefresh) { Text("Refresh now") }
                }
            }
            SectionTitle("About")
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(
                        icon = Icons.Rounded.Info,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.width(MaterialTheme.spacing.medium))
                    Column {
                        Text(
                            text = "GitTally 0.1.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "GitHub download tracker",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(MaterialTheme.spacing.medium))
                Text(
                    text = "Tracks ${state.accounts.size} accounts and ${state.repos.size} public repositories. Downloads are the sum of release asset download counts from the public GitHub REST API.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(MaterialTheme.spacing.small))
                Text(
                    text = "UI, colors, typography, shapes, spacing and components reused from BonkiGram (GPL-3.0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(MaterialTheme.spacing.extraLarge))
        }
    }
}
