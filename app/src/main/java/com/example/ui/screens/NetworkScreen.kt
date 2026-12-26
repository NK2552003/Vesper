package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StreamUrlEntity
import com.example.playback.PlaylistQueueLogic
import com.example.ui.components.VesperEmptyStateCard
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.components.VesperIllustrationKind
import com.example.ui.components.VesperStaggeredReveal
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Screen 4 — Network:
 * - URL field with clear button, live protocol detection (HTTP/HTTPS, HLS .m3u8, RTSP)
 * - Native Clipboard Paste button
 * - "Open Stream" primary CTA
 * - Offline awareness banner & auto-reconnect note
 * - Saved stream history list with protocol badges, remove, clear, and empty illustration
 */
@Composable
fun NetworkScreen(
    streamHistory: List<StreamUrlEntity>,
    onPlayUrl: (String) -> Unit,
    onRemoveUrl: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
    isOffline: Boolean = false,
    hasLeftSidebar: Boolean = false,
    hasMiniPlayer: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current

    var urlText by remember { mutableStateOf("") }
    var showValidationError by remember { mutableStateOf(false) }

    val trimmedUrl = urlText.trim()
    val isValidUrl = remember(trimmedUrl) {
        PlaylistQueueLogic.isValidNetworkStreamUrl(trimmedUrl)
    }
    val detectedProtocol = remember(trimmedUrl, isValidUrl) {
        if (isValidUrl) PlaylistQueueLogic.detectStreamProtocol(trimmedUrl) else null
    }

    fun submitUrl() {
        if (PlaylistQueueLogic.isValidNetworkStreamUrl(trimmedUrl)) {
            showValidationError = false
            onPlayUrl(trimmedUrl)
        } else {
            showValidationError = true
        }
    }

    fun pasteFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val pasted = clipboard?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            ?.trim()
        if (!pasted.isNullOrEmpty()) {
            urlText = pasted
            showValidationError = false
        }
    }

    val networkScrollState = rememberScrollState()
    val backdropState = rememberVesperBackdropState()
    val isHeaderScrolled by remember {
        derivedStateOf { networkScrollState.value > 12 }
    }

    val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = when {
        hasLeftSidebar && hasMiniPlayer -> 112.dp + navBarsBottom
        hasLeftSidebar -> spacing.lg + navBarsBottom
        hasMiniPlayer -> 184.dp + navBarsBottom
        else -> 104.dp + navBarsBottom
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("network_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val offlineReserve = if (isOffline) 68.dp else 0.dp
        val emptyHistoryMinHeight = (
            maxHeight - statusBarsTop - 80.dp - 270.dp - offlineReserve - bottomClearance
        ).coerceAtLeast(220.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .vesperBackdropSource(backdropState)
                .verticalScroll(networkScrollState)
                .animateContentSize(tween(VesperMotion.StandardDurationMs))
                .padding(horizontal = spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(80.dp)
            )

            // Offline status banner when connectivity drops
            AnimatedVisibility(visible = isOffline, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = colors.errorContainer,
                    shape = RoundedCornerShape(spacing.cardRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("network_offline_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.cardPadding, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.network_offline_banner),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            // Main URL input & Open Stream launch surface
            Surface(
                color = colors.panel,
                shape = RoundedCornerShape(spacing.panelRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    TextField(
                        value = urlText,
                        onValueChange = {
                            urlText = it
                            if (showValidationError) showValidationError = false
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.stream_url_placeholder),
                                color = colors.textMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (urlText.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            urlText = ""
                                            showValidationError = false
                                        },
                                        modifier = Modifier.testTag("network_clear_url_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                VesperIconButtonWithTooltip(
                                    icon = Icons.Rounded.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_paste_url),
                                    tooltipText = stringResource(R.string.action_paste),
                                    tint = colors.accent,
                                    onClick = ::pasteFromClipboard,
                                    testTag = "network_paste_button"
                                )
                            }
                        },
                        singleLine = true,
                        isError = showValidationError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = { submitUrl() }),
                        shape = RoundedCornerShape(spacing.itemRadius),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.panelElevated,
                            unfocusedContainerColor = colors.panelElevated,
                            errorContainerColor = colors.errorContainer,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            errorIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("network_url_input")
                    )

                    if (showValidationError) {
                        Text(
                            text = stringResource(R.string.stream_url_invalid),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.error,
                            modifier = Modifier.testTag("network_validation_error")
                        )
                    } else if (detectedProtocol != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("network_detected_protocol")
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accentContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = detectedProtocol,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                            }
                            Text(
                                text = stringResource(R.string.network_detected_protocol_format, detectedProtocol),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Button(
                        onClick = { submitUrl() },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("network_open_stream_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_open_stream),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // Supported protocol pills + auto-reconnect note (single-line horizontal scroll)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("network_protocol_tags_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("HTTP / HTTPS", "HLS (.m3u8)", "RTSP").forEach { proto ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.panelElevated)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = proto,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.accentContainer)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.network_auto_reconnect_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onAccentContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Recent stream history header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.stream_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                if (streamHistory.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("network_clear_history_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_clear_all),
                            color = colors.accent
                        )
                    }
                }
            }

            if (streamHistory.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    VesperEmptyStateCard(
                        illustration = VesperIllustrationKind.EMPTY_NETWORK,
                        title = stringResource(R.string.stream_history_title),
                        body = stringResource(R.string.stream_history_empty),
                        fillFullHeight = true,
                        modifier = Modifier.heightIn(min = emptyHistoryMinHeight)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier.animateContentSize(tween(VesperMotion.StandardDurationMs))
                ) {
                    streamHistory.forEachIndexed { idx, entry ->
                        VesperStaggeredReveal(index = idx) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.panel)
                                    .clickable(role = Role.Button) { onPlayUrl(entry.url) }
                                    .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                    .testTag("network_history_row"),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Podcasts,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.panelElevated)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = entry.protocol,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accent
                                        )
                                    }
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onRemoveUrl(entry.url) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_remove_item),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(bottomClearance))
        }

        // Compact top header (clean with sub-heading at top, proper leading back button when nested)
        VesperFloatingGlassHeader(
            title = stringResource(R.string.dock_network),
            subtitle = stringResource(R.string.stream_url_label),
            isScrolled = isHeaderScrolled,
            backdropState = backdropState,
            leadingIsIconButton = onBack != null,
            leading = onBack?.let { backAction ->
                {
                    IconButton(
                        onClick = backAction,
                        modifier = Modifier.testTag("browse_network_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            },
            maxWidth = 920.dp,
            headerTestTag = "network_floating_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
