/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One page of a LinkAce index response (/lists, /tags, /links...). */
@Serializable
data class Page<T>(
    val data: List<T> = emptyList(),
    @SerialName("current_page") val currentPage: Int = 1,
    @SerialName("last_page") val lastPage: Int = 1,
)

@Serializable
data class LinkAceList(val id: Long, val name: String)

@Serializable
data class LinkAceTag(val id: Long, val name: String)

/** A saved link, as returned by /api/v2/search/links (which includes its tags). */
@Serializable
data class LinkAceLink(
    val id: Long,
    val url: String,
    val title: String? = null,
    val tags: List<LinkAceTag> = emptyList(),
)

/**
 * Body for POST /api/v2/links. LinkAce accepts list and tag *names* here and
 * creates any that don't exist yet, so the app never has to look up IDs.
 * A null title is left out, which lets LinkAce fetch the page title itself.
 */
@Serializable
data class NewLink(
    val url: String,
    val title: String? = null,
    val description: String? = null,
    val lists: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
)
