/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.pkfat.linkacetools.mobile.data.SettingsStore
import net.pkfat.linkacetools.mobile.ui.theme.LinkAceToolsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = SettingsStore(applicationContext)
        val openSettings = intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) ?: false

        setContent {
            LinkAceToolsTheme {
                AppRoot(store, openSettings)
            }
        }
    }

    companion object {
        /** Set by the share popup when LinkAce isn't connected yet. */
        const val EXTRA_OPEN_SETTINGS = "open_settings"
    }
}

@Composable
private fun AppRoot(store: SettingsStore, openSettingsFirst: Boolean) {
    val config by store.config.collectAsStateWithLifecycle(initialValue = null)
    var showSettings by rememberSaveable { mutableStateOf(openSettingsFirst) }

    BackHandler(enabled = showSettings) { showSettings = false }

    val current = config ?: return // still loading settings (a few milliseconds)
    if (showSettings) {
        SettingsScreen(store = store, initial = current, onBack = { showSettings = false })
    } else {
        BrowseScreen(config = current, onOpenSettings = { showSettings = true })
    }
}
