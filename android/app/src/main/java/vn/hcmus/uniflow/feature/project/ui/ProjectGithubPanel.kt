package vn.hcmus.uniflow.feature.project.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import com.google.firebase.auth.OAuthProvider
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.auth.awaitResult
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons

private data class GithubRepository(val id: Long, val fullName: String, val url: String)
private data class GithubItem(val number: Long, val title: String, val url: String, val state: String, val merged: Boolean)
private data class GithubPanelState(
    val repository: GithubRepository? = null,
    val issues: List<GithubItem> = emptyList(),
    val pullRequests: List<GithubItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: Int? = null,
)

private fun githubRepository(raw: Any?): GithubRepository? {
    val value = raw as? Map<*, *> ?: return null
    val id = (value["repoId"] as? Number)?.toLong() ?: return null
    val fullName = value["fullName"] as? String ?: return null
    val url = value["htmlUrl"] as? String ?: return null
    return GithubRepository(id, fullName, url)
}

private fun githubItems(raw: Any?): List<GithubItem> = (raw as? List<*>).orEmpty().mapNotNull { item ->
    val value = item as? Map<*, *> ?: return@mapNotNull null
    val number = (value["number"] as? Number)?.toLong() ?: return@mapNotNull null
    val title = value["title"] as? String ?: return@mapNotNull null
    val url = value["htmlUrl"] as? String ?: return@mapNotNull null
    val state = value["state"] as? String ?: return@mapNotNull null
    GithubItem(number, title, url, state, value["merged"] == true)
}

private fun githubError(error: Throwable): Int = when ((error as? FirebaseFunctionsException)?.code) {
    FirebaseFunctionsException.Code.PERMISSION_DENIED -> R.string.project_github_error_permission
    FirebaseFunctionsException.Code.UNAUTHENTICATED -> R.string.project_github_error_auth
    FirebaseFunctionsException.Code.NOT_FOUND -> R.string.project_github_error_unavailable
    FirebaseFunctionsException.Code.FAILED_PRECONDITION -> R.string.project_github_error_private
    FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> R.string.project_github_error_rate_limit
    FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> R.string.project_github_error_network
    else -> R.string.project_github_error_generic
}

@Composable
internal fun ProjectGithubPanel(
    projectId: String,
    manager: Boolean,
    runCommand: suspend (String, Map<String, Any?>) -> Map<String, Any?>,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var selectedRepo by remember(projectId) { mutableStateOf<GithubRepository?>(null) }
    var repositoryMenu by remember(projectId) { mutableStateOf(false) }
    var choices by remember(projectId) { mutableStateOf(emptyList<GithubRepository>()) }
    var choicePage by remember(projectId) { mutableStateOf(0) }
    var moreChoices by remember(projectId) { mutableStateOf(false) }
    var loadingChoices by remember(projectId) { mutableStateOf(false) }
    var choicesError by remember(projectId) { mutableStateOf<Int?>(null) }
    var showActivity by rememberSaveable(projectId) { mutableStateOf(false) }
    var confirmUnlink by rememberSaveable(projectId) { mutableStateOf(false) }
    var state by remember(projectId) { mutableStateOf(GithubPanelState()) }

    var linking by remember { mutableStateOf(false) }
    var linkError by remember { mutableStateOf(false) }
    var linkedAccount by remember {
        mutableStateOf(BuildConfig.ENABLE_GITHUB_AUTH && !FirebaseServices.usesEmulator && FirebaseServices.auth.currentUser?.providerData?.any { it.providerId == "github.com" } == true)
    }

    fun refresh() {
        scope.launch {
            state = state.copy(loading = true, error = null)
            try {
                val link = runCommand("readLink", emptyMap())
                val repository = githubRepository(link["repository"])
                state = state.copy(repository = repository, issues = emptyList(), pullRequests = emptyList(), page = 1, hasMore = false)
                if (repository != null && showActivity) {
                    val activity = runCommand("readActivity", mapOf("page" to 1))
                    state = state.copy(
                        repository = githubRepository(activity["repository"]) ?: repository,
                        issues = githubItems(activity["issues"]),
                        pullRequests = githubItems(activity["pullRequests"]),
                        page = 1,
                        hasMore = activity["hasMoreIssues"] == true || activity["hasMorePullRequests"] == true,
                    )
                }
                state = state.copy(loading = false)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                state = state.copy(loading = false, error = githubError(error))
            }
        }
    }

    fun loadMore() {
        val nextPage = state.page + 1
        scope.launch {
            state = state.copy(loading = true, error = null)
            try {
                val activity = runCommand("readActivity", mapOf("page" to nextPage))
                state = state.copy(
                    issues = state.issues + githubItems(activity["issues"]),
                    pullRequests = state.pullRequests + githubItems(activity["pullRequests"]),
                    page = nextPage,
                    hasMore = activity["hasMoreIssues"] == true || activity["hasMorePullRequests"] == true,
                    loading = false,
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                state = state.copy(loading = false, error = githubError(error))
            }
        }
    }

    fun loadChoices() {
        if (loadingChoices) return
        val page = choicePage + 1
        loadingChoices = true
        choicesError = null
        scope.launch {
            try {
                val response = runCommand("listMyRepos", mapOf("page" to page))
                val repos = (response["repositories"] as? List<*>).orEmpty().mapNotNull(::githubRepository)
                choices = (choices + repos).distinctBy { it.id }
                moreChoices = response["hasMore"] == true
                choicePage = page
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                choicesError = githubError(error)
            } finally {
                loadingChoices = false
            }
        }
    }

    LaunchedEffect(projectId, showActivity) { refresh() }

    if (confirmUnlink) AlertDialog(
        onDismissRequest = { confirmUnlink = false },
        title = { Text(stringResource(R.string.project_github_unlink_title)) },
        text = { Text(stringResource(R.string.project_github_unlink_confirm)) },
        confirmButton = {
            TextButton(onClick = {
                confirmUnlink = false
                scope.launch {
                    state = state.copy(saving = true, error = null)
                    try {
                        runCommand("unlinkRepo", emptyMap())
                        selectedRepo = null
                        state = GithubPanelState(loading = false)
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        state = state.copy(saving = false, error = githubError(error))
                    }
                }
            }) { Text(stringResource(R.string.project_github_unlink)) }
        },
        dismissButton = {
            TextButton(onClick = { confirmUnlink = false }) { Text(stringResource(R.string.common_cancel)) }
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (BuildConfig.ENABLE_GITHUB_AUTH && !FirebaseServices.usesEmulator && activity != null) {
            if (linkedAccount) Text(stringResource(R.string.auth_github_linked), style = MaterialTheme.typography.bodySmall)
            else OutlinedButton(enabled = !linking, onClick = {
                val user = FirebaseServices.auth.currentUser ?: return@OutlinedButton
                linking = true
                linkError = false
                scope.launch {
                    try {
                        user.startActivityForLinkWithProvider(activity, OAuthProvider.newBuilder("github.com").build()).awaitResult()
                        linkedAccount = FirebaseServices.auth.currentUser?.uid == user.uid
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        linkError = true
                    } finally {
                        linking = false
                    }
                }
            }) { Text(stringResource(R.string.auth_github_link)) }
            if (linkError) Text(stringResource(R.string.auth_github_link_error), color = MaterialTheme.colorScheme.error)
        }
        state.repository?.let { repository ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(repository.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repository.url))) } }) {
                    Text(stringResource(R.string.project_github_open))
                }
                if (manager) TextButton(onClick = { confirmUnlink = true }, enabled = !state.saving) {
                    Text(stringResource(R.string.project_github_unlink))
                }
            }
        }

        if (manager && linkedAccount) {
            Box {
                OutlinedButton(
                    onClick = {
                        repositoryMenu = true
                        if (choicePage == 0) loadChoices()
                    },
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(selectedRepo?.fullName ?: stringResource(R.string.project_github_choose_repo))
                    Icon(UniFlowIcons.ChevronDown,
                        contentDescription = null)
                }
                ProjectMenu(repositoryMenu, { repositoryMenu = false }) {
                    choices.forEach { repository ->
                        ProjectMenuItem(repository.fullName, onClick = {
                            selectedRepo = repository
                            repositoryMenu = false
                        }, selected = selectedRepo?.id == repository.id)
                    }
                    if (loadingChoices) CircularProgressIndicator()
                    val error = choicesError
                    when {
                        error != null -> {
                            ProjectMenuItem(stringResource(error), onClick = {}, enabled = false)
                            ProjectMenuItem(stringResource(R.string.common_retry), onClick = ::loadChoices)
                        }
                        moreChoices && !loadingChoices -> ProjectMenuItem(
                            stringResource(R.string.project_github_load_more), onClick = ::loadChoices
                        )
                        choices.isEmpty() && !loadingChoices -> ProjectMenuItem(
                            stringResource(R.string.project_github_no_repos), onClick = {}, enabled = false
                        )
                    }
                }
            }
            Button(
                onClick = {
                    val repository = selectedRepo ?: return@Button
                    scope.launch {
                        state = state.copy(saving = true, error = null)
                        try {
                            val result = runCommand("linkPublicRepo", mapOf("url" to repository.url))
                            state = state.copy(repository = githubRepository(result["repository"]), saving = false)
                            selectedRepo = null
                            refresh()
                        } catch (error: Exception) {
                            if (error is CancellationException) throw error
                            state = state.copy(saving = false, error = githubError(error))
                        }
                    }
                },
                enabled = selectedRepo != null && !state.saving,
            ) { Text(stringResource(R.string.project_github_link)) }
        }

        if (state.loading && state.repository == null && state.error == null) {
            CircularProgressIndicator()
        }
        state.error?.let { error ->
            Text(stringResource(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = ::refresh, enabled = !state.loading) { Text(stringResource(R.string.common_retry)) }
        }
        if (state.repository != null) {
            TextButton(onClick = { showActivity = !showActivity }, contentPadding = ProjectButtonPadding) {
                Text(stringResource(if (showActivity) R.string.project_github_hide_activity else R.string.project_github_show_activity))
                Icon(UniFlowIcons.ChevronDown, null, Modifier.height(16.dp))
            }
        }
        if (showActivity && state.repository != null && state.error == null) {
            HorizontalDivider()
            Text(stringResource(R.string.project_github_issues), style = MaterialTheme.typography.titleSmall)
            if (state.issues.isEmpty() && !state.loading) Text(stringResource(R.string.project_github_no_issues), style = MaterialTheme.typography.bodySmall)
            state.issues.forEach { item -> GithubActivityRow(item, false) }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.project_github_pull_requests), style = MaterialTheme.typography.titleSmall)
            if (state.pullRequests.isEmpty() && !state.loading) Text(stringResource(R.string.project_github_no_pull_requests), style = MaterialTheme.typography.bodySmall)
            state.pullRequests.forEach { item -> GithubActivityRow(item, true) }
            if (state.loading) CircularProgressIndicator()
            if (state.hasMore) OutlinedButton(onClick = ::loadMore, enabled = !state.loading) {
                Text(stringResource(R.string.project_github_load_more))
            }
            if (state.issues.isEmpty() && state.pullRequests.isEmpty() && !state.loading) {
                Text(stringResource(R.string.project_github_no_activity), style = MaterialTheme.typography.bodySmall)
            }
        } else if (state.repository == null && !state.loading && state.error == null) {
            Text(stringResource(R.string.project_github_not_linked), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun GithubActivityRow(item: GithubItem, pullRequest: Boolean) {
    val context = LocalContext.current
    val status = when {
        pullRequest && item.merged -> stringResource(R.string.project_github_merged)
        item.state == "open" -> stringResource(R.string.project_github_open_state)
        else -> stringResource(R.string.project_github_closed_state)
    }
    ListItem(
        modifier = Modifier.clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url))) } },
        headlineContent = { Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(stringResource(R.string.project_github_item_status, item.number, status)) },
    )
    HorizontalDivider()
}