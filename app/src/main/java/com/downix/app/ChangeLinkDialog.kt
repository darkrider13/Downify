package com.downix.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * "Change link" popup (Details > Change link) for a paused or failed download whose link expired (HTTP 403 / 404 / 410).
 * The new link continues the same file from where it stopped. If it serves a different file, the download starts again
 * from the beginning (the engine checks size and version before it writes a single byte).
 */
@Composable
internal fun ChangeLinkDialog(
    item: DownloadItem,
    onDismiss: () -> Unit,
    onSubmit: (link: String) -> Unit
) {
    val c = Downix.colors
    val focus = remember { FocusRequester() }
    var text by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val valid = DownloadEngine.isValidUrl(text)

    LaunchedEffect(Unit) {
        delay(300) // after the popup has finished opening, so the keyboard does not make it jump
        runCatching { focus.requestFocus() }
    }

    fun submit() {
        if (valid) onSubmit(text.trim()) else showError = true
    }

    GlassCenterDialog(onDismiss = onDismiss, title = "Change link") {
        Text(
            "Paste a new link for ${item.fileName.ifBlank { "this file" }}. The download continues from where it stopped.",
            color = c.textSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))
        GlassField(
            value = text,
            onValueChange = {
                text = it
                showError = false
            },
            placeholder = "New link",
            isError = showError,
            focusRequester = focus,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { submit() })
        )
        if (showError) {
            Spacer(Modifier.height(6.dp))
            Text("That doesn't look like a valid link.", color = c.red, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "If the new link is a different file, it starts again from the beginning.",
            color = c.textSecondary,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Cancel", onClick = onDismiss, outlineRed = true, modifier = Modifier.weight(1f))
            PillButton("Continue", onClick = { submit() }, enabled = valid, modifier = Modifier.weight(1f))
        }
    }
}
