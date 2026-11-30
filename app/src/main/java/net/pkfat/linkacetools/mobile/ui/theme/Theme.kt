/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The same blue as the Sidebar Browser's header. */
val LinkAceBlue = Color(0xFF44679F)

private val LightColors = lightColorScheme(
    primary = LinkAceBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E2F7),
    onPrimaryContainer = Color(0xFF0E2547),
    secondaryContainer = Color(0xFFDDE3F0),
    onSecondaryContainer = Color(0xFF151C2A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C3EE),
    onPrimary = Color(0xFF0E2A55),
    primaryContainer = Color(0xFF2C4C80),
    onPrimaryContainer = Color(0xFFD7E2F7),
    secondaryContainer = Color(0xFF3A4459),
    onSecondaryContainer = Color(0xFFDDE3F0),
)

@Composable
fun LinkAceToolsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
