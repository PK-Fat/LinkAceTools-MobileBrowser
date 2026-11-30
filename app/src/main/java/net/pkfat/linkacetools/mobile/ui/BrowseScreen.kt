/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 *
 * v0.1 browse screen: your Lists and Tags, each opening in LinkAce itself.
 * Browsing the links inside them (like the Sidebar Browser does) comes next.
 */
package net.pkfat.linkacetools.mobile.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import net.pkfat.linkacetools.mobile.data.Config
import net.pkfat.linkacetools.mobile.data.friendlyMessage

private enum class Mode(val label: String, val webPath: String) {
    Lists("Lists", "lists"),
    Tags("Tags", "tags"),
}

private data class Group(val id: Long, val name: String)

@Composable
fun BrowseScreen(config: Config, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(Mode.Lists) }
    var groups by remember { mutableStateOf<List<Group>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(config, mode, reloadKey) {
        if (!config.isComplete) return@LaunchedEffect
        groups = null
        error = null
        try {
            val api = config.api()
            groups = when (mode) {
                Mode.Lists -> api.lists().map { Group(it.id, it.name) }
                Mode.Tags -> api.tags().map { Group(it.id, it.name) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.friendlyMessage()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        BrandHeader(
            title = "LinkAce Tools",
            actions = {
                if (config.isComplete) {
                    IconButton(onClick = { reloadKey++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }
            },
        )

        if (!config.isComplete) {
            CenteredMessage(
                text = "Connect to your LinkAce server to get started.",
                buttonLabel = "Open Settings",
                onButton = onOpenSettings,
            )
        } else {
            TabRow(selectedTabIndex = mode.ordinal) {
                Mode.entries.forEach { m ->
                    Tab(selected = mode == m, onClick = { mode = m }, text = { Text(m.label) })
                }
            }

            val currentError = error
            val currentGroups = groups
            when {
                currentError != null -> CenteredMessage(
                    text = currentError,
                    buttonLabel = "Try again",
                    onButton = { reloadKey++ },
                )
                currentGroups == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                currentGroups.isEmpty() -> CenteredMessage(text = "No ${mode.label.lowercase()} yet in LinkAce.")
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                ) {
                    items(currentGroups, key = { it.id }) { group ->
                        ListItem(
                            headlineContent = { Text(group.name) },
                            modifier = Modifier.clickable {
                                openInBrowser(context, "${config.serverUrl}/${mode.webPath}/${group.id}")
                            },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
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
        if (buttonLabel != null) {
            if (buttonLabel == "Try again") {
                TextButton(onClick = onButton) { Text(buttonLabel) }
            } else {
                Button(onClick = onButton) { Text(buttonLabel) }
            }
        }
    }
}

private fun openInBrowser(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No browser found to open $url", Toast.LENGTH_SHORT).show()
    }
}
