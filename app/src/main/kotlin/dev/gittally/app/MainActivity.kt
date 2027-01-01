package dev.gitally.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.gitally.app.data.RepoStat
import dev.gitally.app.data.SortMode
import dev.gitally.app.ui.AccountsScreen
import dev.gitally.app.ui.AddAccountDialog
import dev.gitally.app.ui.FloatingNavBar
import dev.gitally.app.ui.OverviewScreen
import dev.gitally.app.ui.RepoDetailScreen
import dev.gitally.app.ui.ReposScreen
import dev.gitally.app.ui.SettingsScreen
import dev.gitally.app.ui.Tab
import dev.gitally.app.ui.theme.AppSettings
import dev.gitally.app.ui.theme.GitTallyTheme
import dev.gitally.app.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TrackerViewModel = viewModel()
            val state by viewModel.state.collectAsState()
            val settings by viewModel.settings.collectAsState()
            val token by viewModel.token.collectAsState()
            GitTallyTheme(settings) {
                AppContent(
                    state = state,
                    settings = settings,
                    token = token,
                    onRefresh = viewModel::refresh,
                    onAddAccount = viewModel::addAccount,
                    onClearAddError = viewModel::clearAddError,
                    onRemoveAccount = viewModel::removeAccount,
                    onOpenRepo = viewModel::selectRepo,
                    onCloseRepo = viewModel::closeRepo,
                    onQueryChange = viewModel::setQuery,
                    onSortChange = viewModel::setSort,
                    onThemeMode = viewModel::setThemeMode,
                    onDynamicColor = viewModel::setDynamicColor,
                    onAmoled = viewModel::setAmoled,
                    onTokenChange = viewModel::setToken,
                )
            }
        }
    }
}

@Composable
private fun AppContent(
    state: TrackerUiState,
    settings: AppSettings,
    token: String,
    onRefresh: () -> Unit,
    onAddAccount: (String) -> Unit,
    onClearAddError: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onOpenRepo: (RepoStat) -> Unit,
    onCloseRepo: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSortChange: (SortMode) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onTokenChange: (String) -> Unit,
) {
    var tab by remember { mutableStateOf(Tab.Overview) }
    var showAdd by remember { mutableStateOf(false) }
    var sawAddLoading by remember { mutableStateOf(false) }

    LaunchedEffect(state.addInProgress) {
        if (state.addInProgress) {
            sawAddLoading = true
        } else if (sawAddLoading) {
            if (state.addError == null) showAdd = false
            sawAddLoading = false
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding(),
    ) {
        if (state.selectedRepo != null) {
            RepoDetailScreen(state = state, onBack = onCloseRepo)
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        Tab.Overview ->
                            OverviewScreen(
                                state = state,
                                onRefresh = onRefresh,
                                onAddAccount = { showAdd = true },
                                onOpenRepo = onOpenRepo,
                                onOpenAccounts = { tab = Tab.Accounts },
                                onRemoveAccount = onRemoveAccount,
                            )
                        Tab.Repos ->
                            ReposScreen(
                                state = state,
                                onRefresh = onRefresh,
                                onAddAccount = { showAdd = true },
                                onOpenRepo = onOpenRepo,
                                onQueryChange = onQueryChange,
                                onSortChange = onSortChange,
                            )
                        Tab.Accounts ->
                            AccountsScreen(
                                state = state,
                                onRefresh = onRefresh,
                                onAddAccount = { showAdd = true },
                                onRemoveAccount = onRemoveAccount,
                            )
                        Tab.Settings ->
                            SettingsScreen(
                                state = state,
                                settings = settings,
                                token = token,
                                onThemeMode = onThemeMode,
                                onDynamicColor = onDynamicColor,
                                onAmoled = onAmoled,
                                onTokenChange = onTokenChange,
                                onRefresh = onRefresh,
                            )
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingNavBar(current = tab, onSelect = { tab = it })
                }
            }
        }
    }

    if (showAdd) {
        AddAccountDialog(
            loading = state.addInProgress,
            error = state.addError,
            onDismiss = {
                showAdd = false
                onClearAddError()
            },
            onAdd = onAddAccount,
        )
    }
}
