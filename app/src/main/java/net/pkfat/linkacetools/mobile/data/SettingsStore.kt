/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Where your LinkAce lives and how to sign in to it. */
data class Config(val serverUrl: String, val apiToken: String) {
    val isComplete: Boolean get() = serverUrl.isNotBlank() && apiToken.isNotBlank()
    fun api(): LinkAceApi = LinkAceApi(serverUrl, apiToken)
}

/** Known list and tag names, for the predictive fields in the share popup. */
data class Suggestions(
    val lists: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
)

/** Settings and the suggestion cache, stored on the device with DataStore. */
class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.dataStore

    val config: Flow<Config> = dataStore.data.map {
        Config(it[KEY_URL].orEmpty(), it[KEY_TOKEN].orEmpty())
    }

    val suggestions: Flow<Suggestions> = dataStore.data.map {
        Suggestions(it[KEY_LISTS].toNames(), it[KEY_TAGS].toNames())
    }

    suspend fun current(): Config = config.first()

    suspend fun save(serverUrl: String, apiToken: String) {
        dataStore.edit {
            it[KEY_URL] = serverUrl
            it[KEY_TOKEN] = apiToken
        }
    }

    suspend fun saveSuggestions(lists: List<String>, tags: List<String>) {
        dataStore.edit {
            it[KEY_LISTS] = lists.joinToString("\n")
            it[KEY_TAGS] = tags.joinToString("\n")
        }
    }

    private fun String?.toNames(): List<String> =
        this?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    private companion object {
        val KEY_URL = stringPreferencesKey("server_url")
        val KEY_TOKEN = stringPreferencesKey("api_token")
        val KEY_LISTS = stringPreferencesKey("cached_lists")
        val KEY_TAGS = stringPreferencesKey("cached_tags")
    }
}
