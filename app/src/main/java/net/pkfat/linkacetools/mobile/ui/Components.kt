/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.pkfat.linkacetools.mobile.R
import net.pkfat.linkacetools.mobile.ui.theme.LinkAceBlue

/**
 * The blue bar across the top of every screen, like the Sidebar Browser's header.
 * With no [title], it shows the LinkAce logo instead; [onLogoClick] makes the
 * logo open LinkAce, just like clicking it in the sidebar does.
 */
@Composable
fun BrandHeader(
    title: String?,
    navigation: (@Composable () -> Unit)? = null,
    onLogoClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(LinkAceBlue)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            if (navigation != null) navigation() else Spacer(Modifier.width(12.dp))
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Row(Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(R.drawable.linkace_header),
                        contentDescription = "LinkAce",
                        modifier = Modifier
                            .height(32.dp)
                            .aspectRatio(528f / 154f)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(enabled = onLogoClick != null) { onLogoClick?.invoke() },
                    )
                }
            }
            actions()
        }
    }
}

/**
 * Combines names, trimming them, dropping blanks and splitting on commas,
 * and skipping any already present (ignoring case).
 */
fun mergeNames(existing: List<String>, added: List<String>): List<String> {
    val result = existing.toMutableList()
    added.flatMap { it.split(',') }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { name ->
            if (result.none { it.equals(name, ignoreCase = true) }) result += name
        }
    return result
}

/**
 * A predictive Lists or Tags field, like Bookmark Button's: type and pick a
 * suggestion, or finish a new name with a comma or the keyboard's Done key.
 * Picked names show as chips; tap a chip to remove it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NameField(
    label: String,
    values: List<String>,
    onValuesChange: (List<String>) -> Unit,
    draft: String,
    onDraftChange: (String) -> Unit,
    suggestions: List<String>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = { text ->
                if (',' in text) {
                    val parts = text.split(',')
                    onValuesChange(mergeNames(values, parts.dropLast(1)))
                    onDraftChange(parts.last().trimStart())
                } else {
                    onDraftChange(text)
                }
            },
            label = { Text(label) },
            placeholder = { Text("Type a name, comma to add") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                if (draft.isNotBlank()) {
                    onValuesChange(mergeNames(values, listOf(draft)))
                    onDraftChange("")
                }
            }),
            modifier = Modifier.fillMaxWidth(),
        )

        if (values.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                values.forEach { name ->
                    InputChip(
                        selected = true,
                        onClick = { onValuesChange(values - name) },
                        label = { Text(name) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, contentDescription = "Remove $name", modifier = Modifier.size(16.dp))
                        },
                    )
                }
            }
        }

        val query = draft.trim()
        val matches = remember(query, values, suggestions) {
            if (query.isEmpty()) {
                emptyList()
            } else {
                suggestions
                    .filter { s -> s.contains(query, ignoreCase = true) && values.none { it.equals(s, ignoreCase = true) } }
                    .sortedBy { !it.startsWith(query, ignoreCase = true) } // prefix matches first
                    .take(8)
            }
        }
        if (matches.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                matches.forEach { name ->
                    SuggestionChip(
                        onClick = {
                            onValuesChange(mergeNames(values, listOf(name)))
                            onDraftChange("")
                        },
                        label = { Text(name) },
                    )
                }
            }
        }
    }
}
