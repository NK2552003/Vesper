package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Track
import com.example.data.TrimAudioResult
import com.example.data.VesperAudioTrimmer
import com.example.data.WifiTransferState
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

/**
 * Full Tag & Cover Art Editor with 5-star rating, custom tags, pin toggle,
 * and zero-permission Android Photo Picker for custom cover artwork.
 */
@Composable
fun TagEditorDialog(
    track: Track,
    onPickArtworkUri: suspend (Uri) -> String?,
    onSave: (
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        rating: Int,
        customTags: List<String>,
        isPinned: Boolean,
        artworkPath: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val scope = rememberCoroutineScope()

    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artistName) }
    var album by remember(track.id) { mutableStateOf(track.albumName) }
    var genre by remember(track.id) { mutableStateOf(track.genreName) }
    var yearText by remember(track.id) { mutableStateOf(if (track.year > 0) track.year.toString() else "") }
    var customTagsText by remember(track.id) { mutableStateOf(track.customTags.joinToString(", ")) }
    var rating by remember(track.id) { mutableIntStateOf(track.rating.coerceIn(0, 5)) }
    var isPinned by remember(track.id) { mutableStateOf(track.isPinned) }
    var artworkPath by remember(track.id) { mutableStateOf(track.artworkPath) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val localPath = onPickArtworkUri(uri)
                if (!localPath.isNullOrBlank()) {
                    artworkPath = localPath
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        modifier = Modifier.testTag("tag_editor_dialog"),
        title = {
            Text(
                text = stringResource(R.string.tag_editor_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tag_editor_pick_art")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.tag_pick_cover), maxLines = 1)
                    }
                    if (!artworkPath.isNullOrBlank()) {
                        TextButton(
                            onClick = { artworkPath = null },
                            modifier = Modifier.testTag("tag_editor_clear_art")
                        ) {
                            Text(text = stringResource(R.string.tag_clear_cover), color = colors.textSecondary)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.tag_field_title)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_title")
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(stringResource(R.string.tag_field_artist)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_artist")
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text(stringResource(R.string.tag_field_album)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_album")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = { Text(stringResource(R.string.tag_field_genre)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("tag_editor_genre")
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { next ->
                            if (next.length <= 4 && next.all { it.isDigit() }) {
                                yearText = next
                            }
                        },
                        label = { Text(stringResource(R.string.tag_field_year)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("tag_editor_year")
                    )
                }

                OutlinedTextField(
                    value = customTagsText,
                    onValueChange = { customTagsText = it },
                    label = { Text(stringResource(R.string.tag_field_custom_tags)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_custom_tags")
                )

                // Star rating selector (1..5 stars, tap active star to clear)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.tag_field_rating),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { rating = if (rating == star) 0 else star },
                                modifier = Modifier.testTag("tag_editor_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) colors.accent else colors.textSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.tag_field_pinned),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.panelElevated,
                            uncheckedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.testTag("tag_editor_pin_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedTags = customTagsText.split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    onSave(
                        title.trim().ifBlank { track.title },
                        artist.trim(),
                        album.trim(),
                        genre.trim(),
                        yearText.toIntOrNull() ?: 0,
                        rating,
                        parsedTags,
                        isPinned,
                        artworkPath
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier.testTag("tag_editor_save")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("tag_editor_cancel")
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

/**
 * Song Trimmer & Play-Policy-compliant Ringtone Setter dialog.
 */
@Composable
fun RingtoneTrimmerDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val totalMs = track.durationMs.coerceAtLeast(30_000L)
    var startMs by remember(track.id) { mutableFloatStateOf(0f) }
    var endMs by remember(track.id) {
        mutableFloatStateOf(minOf(totalMs, 30_000L).toFloat())
    }
    var isWorking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var exportedUri by remember { mutableStateOf<Uri?>(null) }

    val clipLengthMs = (endMs - startMs).roundToLong().coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        modifier = Modifier.testTag("ringtone_trimmer_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCut,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.trimmer_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.trimmer_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                Surface(
                    color = colors.panelElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${stringResource(R.string.trimmer_start_label)}: ${formatTimecode(startMs.roundToLong())}",
                                style = VesperTheme.timecodeStyle,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Clip: ${formatTimecode(clipLengthMs)}",
                                style = VesperTheme.timecodeStyle,
                                color = colors.accent
                            )
                        }
                        Slider(
                            value = startMs,
                            onValueChange = { next ->
                                val maxStart = (totalMs - VesperAudioTrimmer.MIN_TRIM_MS).coerceAtLeast(0L).toFloat()
                                startMs = next.coerceIn(0f, maxStart)
                                val minEnd = (startMs + VesperAudioTrimmer.MIN_TRIM_MS).coerceAtMost(totalMs.toFloat())
                                val maxEnd = (startMs + VesperAudioTrimmer.MAX_RINGTONE_MS).coerceAtMost(totalMs.toFloat())
                                endMs = endMs.coerceIn(minEnd, maxEnd)
                            },
                            valueRange = 0f..totalMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = colors.background
                            ),
                            modifier = Modifier.testTag("trimmer_start_slider")
                        )

                        Text(
                            text = "${stringResource(R.string.trimmer_end_label)}: ${formatTimecode(endMs.roundToLong())}",
                            style = VesperTheme.timecodeStyle,
                            color = colors.textPrimary
                        )
                        Slider(
                            value = endMs,
                            onValueChange = { next ->
                                val minEnd = (startMs + VesperAudioTrimmer.MIN_TRIM_MS).coerceAtMost(totalMs.toFloat())
                                val maxEnd = (startMs + VesperAudioTrimmer.MAX_RINGTONE_MS).coerceAtMost(totalMs.toFloat())
                                endMs = next.coerceIn(minEnd, maxEnd)
                            },
                            valueRange = 0f..totalMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = colors.background
                            ),
                            modifier = Modifier.testTag("trimmer_end_slider")
                        )
                    }
                }

                statusText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accent,
                        modifier = Modifier.testTag("trimmer_status_text")
                    )
                }

                if (exportedUri != null) {
                    val canWrite = VesperAudioTrimmer.canWriteSystemSettings(context)
                    OutlinedButton(
                        onClick = {
                            if (canWrite) {
                                val applied = VesperAudioTrimmer.setDefaultRingtone(context, exportedUri!!)
                                statusText = if (applied) {
                                    "Set as default device ringtone"
                                } else {
                                    "Could not apply ringtone on this device"
                                }
                            } else {
                                runCatching {
                                    context.startActivity(VesperAudioTrimmer.createWriteSettingsIntent(context))
                                }
                                statusText = "Enable Modify System Settings, then tap Set as Default Ringtone again."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trimmer_set_ringtone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (canWrite) {
                                stringResource(R.string.trimmer_set_ringtone_button)
                            } else {
                                stringResource(R.string.trimmer_grant_write_settings)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isWorking,
                onClick = {
                    isWorking = true
                    statusText = "Trimming audio…"
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            VesperAudioTrimmer.trimAudioSegment(
                                context = context,
                                sourceUri = Uri.parse(track.uriString),
                                startMs = startMs.roundToLong(),
                                endMs = endMs.roundToLong(),
                                outputTitle = track.title
                            )
                        }
                        isWorking = false
                        when (res) {
                            is TrimAudioResult.Success -> {
                                exportedUri = res.outputUri
                                statusText = "Saved ${res.displayName} (${formatTimecode(res.durationMs)}) to Ringtones."
                            }
                            is TrimAudioResult.Error -> {
                                statusText = res.message
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier.testTag("trimmer_export_button")
            ) {
                Text(stringResource(R.string.trimmer_export_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("trimmer_close_button")
            ) {
                Text(stringResource(R.string.action_done), color = colors.textSecondary)
            }
        }
    )
}

/**
 * Local Wi-Fi PIN File Transfer dialog. Starts/stops the lightweight local LAN HTTP server
 * cleanly and displays the local IP address and 4-digit session PIN.
 */
@Composable
fun WifiTransferDialog(
    state: WifiTransferState,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors

    DisposableEffect(Unit) {
        onStartServer()
        onDispose { onStopServer() }
    }

    AlertDialog(
        onDismissRequest = {
            onStopServer()
            onDismiss()
        },
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        modifier = Modifier.testTag("wifi_transfer_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.wifi_transfer_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.wifi_transfer_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                if (state.isRunning) {
                    Surface(
                        color = colors.panelElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.url,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.accent,
                                modifier = Modifier.testTag("wifi_transfer_url")
                            )
                            Text(
                                text = stringResource(R.string.wifi_transfer_pin_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accentContainer)
                                    .padding(horizontal = 24.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = state.pin,
                                    fontSize = 28.sp,
                                    letterSpacing = 6.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onAccentContainer,
                                    modifier = Modifier.testTag("wifi_transfer_pin")
                                )
                            }
                            Text(
                                text = stringResource(R.string.wifi_transfer_received_format, state.receivedCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            state.lastStatus?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                } else {
                    state.lastStatus?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        },
        confirmButton = {
            if (state.isRunning) {
                Button(
                    onClick = {
                        onStopServer()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.testTag("wifi_transfer_stop_button")
                ) {
                    Text(stringResource(R.string.wifi_transfer_stop))
                }
            } else {
                Button(
                    onClick = onStartServer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.testTag("wifi_transfer_start_button")
                ) {
                    Text(stringResource(R.string.wifi_transfer_start))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onStopServer()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}
