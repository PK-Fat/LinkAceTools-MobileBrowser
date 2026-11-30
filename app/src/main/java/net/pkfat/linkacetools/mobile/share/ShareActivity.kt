/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.share

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import net.pkfat.linkacetools.mobile.data.ApiException
import net.pkfat.linkacetools.mobile.data.NewLink
import net.pkfat.linkacetools.mobile.data.SettingsStore
import net.pkfat.linkacetools.mobile.data.Suggestions
import net.pkfat.linkacetools.mobile.data.friendlyMessage
import net.pkfat.linkacetools.mobile.ui.MainActivity
import net.pkfat.linkacetools.mobile.ui.NameField
import net.pkfat.linkacetools.mobile.ui.mergeNames
import net.pkfat.linkacetools.mobile.ui.theme.LinkAceBlue
import net.pkfat.linkacetools.mobile.ui.theme.LinkAceToolsTheme
import java.io.IOException

/** The "Save to LinkAce" popup that opens from the Share menu or selected text. */
class ShareActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val shared = if (intent?.action == Intent.ACTION_PROCESS_TEXT) {
            SharedText.parse(intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString(), null)
        } else {
            SharedText.parse(
                intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString(),
                intent?.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString(),
            )
        }
        val store = SettingsStore(applicationContext)

        setContent {
            LinkAceToolsTheme {
                QuickAddDialog(
                    shared = shared,
                    store = store,
                    onClose = { finish() },
                    onOpenSettings = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                        )
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickAddDialog(
    shared: SharedText.Parsed,
    store: SettingsStore,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by store.config.collectAsStateWithLifecycle(initialValue = null)
    val suggestions by store.suggestions.collectAsStateWithLifecycle(initialValue = Suggestions())

    var url by rememberSaveable { mutableStateOf(shared.url) }
    var title by rememberSaveable { mutableStateOf(shared.title) }
    var lists by remember { mutableStateOf(listOf<String>()) }
    var listsDraft by rememberSaveable { mutableStateOf("") }
    var tags by remember { mutableStateOf(listOf<String>()) }
    var tagsDraft by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Show the cached names right away, then refresh them quietly.
    LaunchedEffect(config) {
        val c = config ?: return@LaunchedEffect
        if (!c.isComplete) return@LaunchedEffect
        try {
            val api = c.api()
            store.saveSuggestions(api.lists().map { it.name }, api.tags().map { it.name })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or similar: the cached names are good enough.
        }
    }

    fun save() {
        val c = config ?: return
        val link = NewLink(
            url = url.trim(),
            title = title.trim().ifBlank { null },
            // Anything typed but not yet turned into a chip still counts.
            lists = mergeNames(lists, listOf(listsDraft)),
            tags = mergeNames(tags, listOf(tagsDraft)),
        )
        saving = true
        error = null
        scope.launch {
            try {
                c.api().createLink(link)
                toast(context, "Saved to LinkAce")
                onClose()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.retryable) {
                    SaveLinkWorker.enqueue(context, link)
                    toast(context, "LinkAce is busy. Queued — it'll retry on its own.")
                    onClose()
                } else {
                    error = e.friendlyMessage()
                    saving = false
                }
            } catch (e: IOException) {
                SaveLinkWorker.enqueue(context, link)
                toast(context, "Couldn't reach LinkAce. Queued — it'll save once you're back online.")
                onClose()
            } catch (e: Exception) {
                error = e.friendlyMessage()
                saving = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!saving) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .imePadding(),
        ) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(LinkAceBlue)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text("Save to LinkAce", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }

                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val c = config
                    if (c != null && !c.isComplete) {
                        Text("Connect LinkAce Tools to your LinkAce server first.")
                        Button(onClick = onOpenSettings) { Text("Open Settings") }
                    } else {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text("URL") },
                            singleLine = true,
                            isError = url.isBlank(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title") },
                            placeholder = { Text("Leave blank and LinkAce fetches it") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        NameField(
                            label = "Lists",
                            values = lists,
                            onValuesChange = { lists = it },
                            draft = listsDraft,
                            onDraftChange = { listsDraft = it },
                            suggestions = suggestions.lists,
                        )
                        NameField(
                            label = "Tags",
                            values = tags,
                            onValuesChange = { tags = it },
                            draft = tagsDraft,
                            onDraftChange = { tagsDraft = it },
                            suggestions = suggestions.tags,
                        )

                        error?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onClose, enabled = !saving) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { save() }, enabled = !saving && c != null && url.isNotBlank()) {
                                if (saving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = LocalContentColor.current,
                                    )
                                } else {
                                    Text("Save")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun toast(context: Context, message: String) {
    Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
}
