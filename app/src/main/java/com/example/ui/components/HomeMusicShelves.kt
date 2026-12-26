package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Artist
import com.example.data.GeneratedMix
import com.example.data.HomeSectionId
import com.example.data.SmartPlaylistEngine
import com.example.data.Track
import com.example.ui.theme.VesperTheme

/**
 * Editorial shelf for generated mixes (used where mixes belong; card has sharp bottom corners
 * while preserving the inner artwork's corner radius and borders).
 */
@Composable
fun HomeMadeForYouSection(
    tracks: List<Track>,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val mixes = remember(tracks) {
        buildList {
            SmartPlaylistEngine.buildDailyMix(tracks)?.let { add(it) }
            addAll(SmartPlaylistEngine.buildMoodMixes(tracks))
        }
    }
    if (mixes.isEmpty()) return

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.testTag("home_made_for_you_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.home_made_for_you),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
            }
            TextButton(
                onClick = {
                    val surprise = SmartPlaylistEngine.surpriseMeQueue(tracks)
                    if (surprise.isNotEmpty()) onPlayTracks(surprise, 0, false)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_surprise_me_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.browse_surprise_me),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(end = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_made_for_you_row")
        ) {
            items(mixes, key = { it.id }) { mix ->
                HomeMixCard(
                    mix = mix,
                    onClick = { onPlayTracks(mix.tracks, 0, false) }
                )
            }
        }
    }
}

@Composable
private fun HomeMixCard(
    mix: GeneratedMix,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    // Only top corners rounded; bottom corners sharp (0.dp) so title & subtitle never clip.
    val cardShape = vesperMediaCardShape(18.dp)
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(cardShape)
            .background(colors.panel)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), cardShape)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)
            .testTag("home_mix_${mix.id}")
    ) {
        PlaylistCollageArtwork(
            coverPath = null,
            collagePaths = mix.artworkPaths,
            contentDescription = mix.title,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(140.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mix.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = mix.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Editorial Home shelf: Favorite Artists circular avatars.
 * Prioritizes followed artists, then fills with the user's top artists by track count.
 */
@Composable
fun HomeFavoriteArtistsSection(
    artists: List<Artist>,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val featured = remember(artists) {
        artists.sortedWith(
            compareByDescending<Artist> { if (it.isFollowed) 1 else 0 }
                .thenByDescending { it.trackCount }
                .thenBy { it.name.lowercase() }
        ).take(12)
    }
    if (featured.isEmpty()) return

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.testTag("home_favorite_artists_section")
    ) {
        Text(
            text = stringResource(R.string.home_favorite_artists),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(end = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_favorite_artists_row")
        ) {
            items(featured, key = { it.id }) { artist ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(92.dp)
                        .clip(vesperMediaCardShape(12.dp))
                        .clickable { onOpenArtist(artist.id) }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("home_favorite_artist_${artist.id}")
                ) {
                    ArtistAvatarBox(
                        artworkPath = artist.primaryArtworkPath,
                        artistName = artist.name,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (artist.isFollowed) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Following",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean solid button to customize section ordering.
 */
@Composable
fun CustomizeHomeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        color = colors.panel,
        shape = shape,
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .testTag("home_customize_sections_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.home_customize_sections),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Bottom sheet allowing users to reorder the active non-duplicated Home sections
 * with accessible >= 48.dp move controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeHomeSectionsDialog(
    currentOrder: List<HomeSectionId>,
    onDismiss: () -> Unit,
    onSaveOrder: (List<HomeSectionId>) -> Unit
) {
    val colors = VesperTheme.colors
    val activeSections = remember {
        listOf(
            HomeSectionId.CONTINUE_WATCHING,
            HomeSectionId.FAVORITE_ARTISTS,
            HomeSectionId.FOLDERS
        )
    }
    var workingOrder by remember(currentOrder) {
        val base = if (currentOrder.isEmpty()) HomeSectionId.DEFAULT_ORDER else currentOrder
        val filtered = base.filter { it in activeSections }
        val missing = activeSections.filterNot { it in filtered }
        mutableStateOf(filtered + missing)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("customize_home_dialog")
        ) {
            Text(
                text = stringResource(R.string.home_customize_sections),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Arrange sections in the order you prefer on Home.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            workingOrder.forEachIndexed { index, section ->
                val rowShape = RoundedCornerShape(14.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(colors.panelElevated)
                        .border(0.6.dp, colors.divider.copy(alpha = 0.3f), rowShape)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        .testTag("home_section_order_item_${section.name}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val mutable = workingOrder.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index - 1, item)
                                workingOrder = mutable
                            }
                        },
                        enabled = index > 0,
                        modifier = Modifier.testTag("home_section_up_${section.name}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Move ${section.label} up",
                            tint = if (index > 0) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (index < workingOrder.lastIndex) {
                                val mutable = workingOrder.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index + 1, item)
                                workingOrder = mutable
                            }
                        },
                        enabled = index < workingOrder.lastIndex,
                        modifier = Modifier.testTag("home_section_down_${section.name}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Move ${section.label} down",
                            tint = if (index < workingOrder.lastIndex) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { workingOrder = activeSections },
                    modifier = Modifier.testTag("home_sections_reset")
                ) {
                    Text("Reset to default", color = colors.textSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            val remaining = HomeSectionId.DEFAULT_ORDER.filterNot { it in workingOrder }
                            onSaveOrder(workingOrder + remaining)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.testTag("home_sections_save")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
