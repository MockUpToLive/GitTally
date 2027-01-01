package dev.gitally.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.gitally.app.data.AccountStat
import dev.gitally.app.data.GitHubApi
import dev.gitally.app.data.GitHubRateLimitException
import dev.gitally.app.data.ReleaseStat
import dev.gitally.app.data.RepoStat
import dev.gitally.app.data.SortMode
import dev.gitally.app.data.TrackerStore
import dev.gitally.app.ui.theme.AppSettings
import dev.gitally.app.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackerUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val accounts: List<AccountStat> = emptyList(),
    val repos: List<RepoStat> = emptyList(),
    val error: String? = null,
    val lastUpdated: Long? = null,
    val selectedRepo: RepoStat? = null,
    val releases: List<ReleaseStat> = emptyList(),
    val detailLoading: Boolean = false,
    val detailError: String? = null,
    val query: String = "",
    val sort: SortMode = SortMode.Downloads,
    val addInProgress: Boolean = false,
    val addError: String? = null,
)

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val store = TrackerStore(application)

    private val _token = MutableStateFlow(store.loadToken())
    val token: StateFlow<String> = _token.asStateFlow()

    private val api = GitHubApi { _token.value }

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _state = MutableStateFlow(TrackerUiState())
    val state: StateFlow<TrackerUiState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        val logins = store.loadAccounts()
        if (logins.isEmpty()) {
            _state.update { it.copy(loading = false, refreshing = false, accounts = emptyList(), repos = emptyList(), error = null) }
            return
        }
        refreshJob?.cancel()
        refreshJob =
            viewModelScope.launch {
                _state.update { it.copy(loading = it.repos.isEmpty(), refreshing = true, error = null) }
                try {
                    val accounts = mutableListOf<AccountStat>()
                    val repos = mutableListOf<RepoStat>()
                    for (login in logins) {
                        val account = api.fetchUser(login)
                        accounts += account
                        val list = api.fetchRepos(login)
                        repos += api.fetchDownloadTally(list)
                    }
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            accounts = accounts,
                            repos = repos,
                            error = null,
                            lastUpdated = System.currentTimeMillis(),
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: GitHubRateLimitException) {
                    _state.update { it.copy(loading = false, refreshing = false, error = e.message) }
                } catch (e: Exception) {
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = e.message ?: "Could not reach GitHub. Check your connection.",
                        )
                    }
                }
            }
    }

    fun addAccount(raw: String) {
        val login = normalizeLogin(raw)
        if (login.isBlank()) {
            _state.update { it.copy(addError = "Enter a GitHub username.") }
            return
        }
        if (store.loadAccounts().any { it.equals(login, ignoreCase = true) }) {
            _state.update { it.copy(addError = "$login is already tracked.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(addInProgress = true, addError = null) }
            try {
                api.fetchUser(login)
                store.saveAccounts(store.loadAccounts() + login)
                _state.update { it.copy(addInProgress = false, addError = null) }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(addInProgress = false, addError = e.message ?: "Could not find that GitHub account.")
                }
            }
        }
    }

    fun clearAddError() {
        _state.update { it.copy(addError = null) }
    }

    fun removeAccount(login: String) {
        store.saveAccounts(store.loadAccounts().filterNot { it.equals(login, ignoreCase = true) })
        _state.update { current ->
            current.copy(
                accounts = current.accounts.filterNot { it.login.equals(login, ignoreCase = true) },
                repos = current.repos.filterNot { it.owner.equals(login, ignoreCase = true) },
            )
        }
    }

    fun selectRepo(repo: RepoStat) {
        _state.update {
            it.copy(selectedRepo = repo, releases = emptyList(), detailLoading = true, detailError = null)
        }
        viewModelScope.launch {
            try {
                val releases = api.fetchReleases(repo.owner, repo.name)
                _state.update {
                    if (it.selectedRepo?.fullName == repo.fullName) {
                        it.copy(releases = releases, detailLoading = false, detailError = null)
                    } else {
                        it
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    if (it.selectedRepo?.fullName == repo.fullName) {
                        it.copy(detailLoading = false, detailError = e.message ?: "Could not load releases.")
                    } else {
                        it
                    }
                }
            }
        }
    }

    fun closeRepo() {
        _state.update { it.copy(selectedRepo = null, releases = emptyList(), detailLoading = false, detailError = null) }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun setSort(sort: SortMode) {
        _state.update { it.copy(sort = sort) }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }

    fun setDynamicColor(enabled: Boolean) = updateSettings { it.copy(dynamicColor = enabled) }

    fun setAmoled(enabled: Boolean) = updateSettings { it.copy(amoled = enabled) }

    fun setToken(token: String) {
        store.saveToken(token)
        _token.value = token.trim()
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        store.saveSettings(next)
    }

    private fun normalizeLogin(raw: String): String =
        raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removePrefix("@")
            .trim('/')
            .substringBefore('/')
            .trim()
}
