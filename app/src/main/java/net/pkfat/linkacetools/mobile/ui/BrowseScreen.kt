/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 *
 * Browse screen, laid out like the Sidebar Browser: pick Lists or Tags, tap
 * one to see its links in the app, then tap a link to open it in your browser.
 * "No List" / "No Tag" at the bottom collects everything not filed anywhere.
 */
package net.pkfat.linkacetools.mobile.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import net.pkfat.linkacetools.mobile.data.Config
import net.pkfat.linkacetools.mobile.data.LinkAceLink
import net.pkfat.linkacetools.mobile.data.friendlyMessage

private enum class Mode(val label: String, val noneLabel: String) {
    Lists("Lists", "No List"),
    Tags("Tags", "No Tag"),
}

/** A list or tag. A null id is the "No List" / "No Tag" group. */
private data class Group(val id: Long?, val name: String)

@Composable
fun BrowseScreen(config: Config, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(Mode.Lists) }

    // The group list
    var groups by remember { mutableStateOf<List<Group>?>(null) }
    var groupsError by remember { mutableStateOf<String?>(null) }
    var groupsReload by remember { mutableIntStateOf(0) }
    val groupsScroll = rememberLazyListState()

    // The open group, if any (name == null means none is open)
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var links by remember { mutableStateOf<List<LinkAceLink>?>(null) }
    var linksError by remember { mutableStateOf<String?>(null) }
    var linksReload by remember { mutableIntStateOf(0) }

    fun closeGroup() {
        openName = null
        openId = null
        links = null
        linksError = null
    }

    BackHandler(enabled = openName != null) { closeGroup() }

    LaunchedEffect(config, mode, groupsReload) {
        if (!config.isComplete) return@LaunchedEffect
        groups = null
        groupsError = null
        try {
            val api = config.api()
            val named = when (mode) {
                Mode.Lists -> api.lists().map { Group(it.id, it.name) }
                Mode.Tags -> api.tags().map { Group(it.id, it.name) }
            }
            groups = named + Group(null, mode.noneLabel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            groupsError = e.friendlyMessage()
        }
    }

    LaunchedEffect(config, mode, openName, openId, linksReload) {
        if (openName == null || !config.isComplete) return@LaunchedEffect
        links = null
        linksError = null
        try {
            val api = config.api()
            links = when (mode) {
                Mode.Lists -> api.linksInList(openId)
                Mode.Tags -> api.linksWithTag(openId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            linksError = e.friendlyMessage()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val currentOpen = openName
        val backButton: @Composable () -> Unit = {
            IconButton(onClick = { closeGroup() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }
        BrandHeader(
            title = currentOpen, // no group open: show the LinkAce logo
            navigation = if (currentOpen != null) backButton else null,
            onLogoClick = if (config.isComplete) {
                { openInBrowser(context, config.serverUrl) }
            } else {
                null
            },
            actions = {
                if (config.isComplete) {
                    IconButton(onClick = { if (openName != null) linksReload++ else groupsReload++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }
            },
        )

        when {
            !config.isComplete -> CenteredMessage(
                text = "Connect to your LinkAce server to get started.",
                buttonLabel = "Open Settings",
                onButton = onOpenSettings,
            )

            currentOpen != null -> LinksPane(
                mode = mode,
                links = links,
                error = linksError,
                isUncategorized = openId == null,
                onRetry = { linksReload++ },
                onOpen = { openInBrowser(context, it.url) },
            )

            else -> {
                TabRow(selectedTabIndex = mode.ordinal) {
                    Mode.entries.forEach { m ->
                        Tab(selected = mode == m, onClick = { mode = m }, text = { Text(m.label) })
                    }
                }
                val currentError = groupsError
                val currentGroups = groups
                when {
                    currentError != null -> CenteredMessage(currentError, "Try again") { groupsReload++ }
                    currentGroups == null -> Loading()
                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        state = groupsScroll,
                        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                    ) {
                        items(currentGroups, key = { it.id ?: -1L }) { group ->
                            ListItem(
                                headlineContent = {
                                    Text(
                                        group.name,
                                        fontStyle = if (group.id == null) FontStyle.Italic else FontStyle.Normal,
                                    )
                                },
                                modifier = Modifier.clickable {
                                    openId = group.id
                                    openName = group.name
                                },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinksPane(
    mode: Mode,
    links: List<LinkAceLink>?,
    error: String?,
    isUncategorized: Boolean,
    onRetry: () -> Unit,
    onOpen: (LinkAceLink) -> Unit,
) {
    when {
        error != null -> CenteredMessage(error, "Try again", onRetry)
        links == null -> Loading()
        links.isEmpty() -> CenteredMessage(
            when {
                isUncategorized && mode == Mode.Lists -> "Every link is in a list. Nice."
                isUncategorized -> "Every link has a tag. Nice."
                mode == Mode.Lists -> "No links in this list yet."
                else -> "No links with this tag yet."
            },
        )
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        ) {
            items(links, key = { it.id }) { link ->
                ListItem(
                    headlineContent = {
                        Text(
                            link.title?.takeIf { it.isNotBlank() } ?: link.url,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    supportingContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(hostnameOf(link.url), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // In the Lists tab, show each link's tags (like the sidebar's chips).
                            if (mode == Mode.Lists && link.tags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    link.tags.forEach { TagChip(it.name) }
                                }
                            }
                        }
                    },
                    modifier = Modifier.clickable { onOpen(link) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun TagChip(name: String) {
    Text(
        name,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun CenteredMessage(text: String, buttonLabel: String? = null, onButton: () -> Unit = {}) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (buttonLabel == "Try again") {
            TextButton(onClick = onButton) { Text(buttonLabel) }
        } else if (buttonLabel != null) {
            Button(onClick = onButton) { Text(buttonLabel) }
        }
    }
}

private fun hostnameOf(url: String): String =
    Uri.parse(url).host?.removePrefix("www.") ?: url

private fun openInBrowser(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No browser found to open $url", Toast.LENGTH_SHORT).show()
    }
}
