package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperLogoMark
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

data class OpenSourceNotice(
    val id: String,
    val libraryName: String,
    val licenseName: String,
    val copyrightLine: String,
    val licenseText: String
)

private val APACHE_2_SUMMARY = """
Licensed under the Apache License, Version 2.0 (the "License"); you may not use this software except in compliance with the License. You may obtain a copy of the License at:

https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License.
""".trimIndent()

private val SIL_OFL_SUMMARY = """
This Font Software is licensed under the SIL Open Font License, Version 1.1. The license is available with a FAQ at:

https://openfontlicense.org

Permission is hereby granted, free of charge, to any person obtaining a copy of the Font Software, to use, study, copy, merge, embed, modify, redistribute, and sell modified and unmodified copies of the Font Software, subject to the conditions of the SIL Open Font License 1.1.
""".trimIndent()

val VesperOpenSourceNotices: List<OpenSourceNotice> = listOf(
    OpenSourceNotice(
        id = "media3",
        libraryName = "AndroidX Jetpack Media3 (ExoPlayer, HLS, RTSP, Session, UI Compose)",
        licenseName = "Apache License 2.0",
        copyrightLine = "Copyright © The Android Open Source Project",
        licenseText = APACHE_2_SUMMARY
    ),
    OpenSourceNotice(
        id = "compose",
        libraryName = "AndroidX Jetpack Compose & Material 3",
        licenseName = "Apache License 2.0",
        copyrightLine = "Copyright © The Android Open Source Project",
        licenseText = APACHE_2_SUMMARY
    ),
    OpenSourceNotice(
        id = "room_datastore",
        libraryName = "AndroidX Room, DataStore, Lifecycle & DocumentFile",
        licenseName = "Apache License 2.0",
        copyrightLine = "Copyright © The Android Open Source Project",
        licenseText = APACHE_2_SUMMARY
    ),
    OpenSourceNotice(
        id = "kotlin",
        libraryName = "Kotlin Standard Library & Kotlinx Coroutines",
        licenseName = "Apache License 2.0",
        copyrightLine = "Copyright © JetBrains s.r.o. and Kotlin Programming Language contributors",
        licenseText = APACHE_2_SUMMARY
    ),
    OpenSourceNotice(
        id = "fonts",
        libraryName = "Space Grotesk, Plus Jakarta Sans & JetBrains Mono",
        licenseName = "SIL Open Font License 1.1",
        copyrightLine = "Copyright © Florian Karsten, Tokotype & JetBrains s.r.o.",
        licenseText = SIL_OFL_SUMMARY
    )
)

/**
 * Minimal borderless About screen showing app version, privacy guarantee,
 * and expandable open-source software license attributions.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    var expandedLicenseId by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
    val backdropState = rememberVesperBackdropState()
    val isHeaderScrolled by remember {
        derivedStateOf { scrollState.value > 12 }
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("about_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .vesperBackdropSource(backdropState)
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(72.dp)
            )

            // Brand & version hero card
            Surface(
                color = colors.panel,
                shape = RoundedCornerShape(spacing.panelRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VesperLogoMark(size = 72.dp)

                    Spacer(modifier = Modifier.height(spacing.md))

                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(spacing.xxs))

                    Text(
                        text = stringResource(
                            R.string.about_version_format,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE
                        ),
                        style = VesperTheme.timecodeStyle,
                        color = colors.accent,
                        modifier = Modifier.testTag("about_version_label")
                    )

                    Spacer(modifier = Modifier.height(spacing.sm))

                    Text(
                        text = stringResource(R.string.about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Privacy commitment card
            Surface(
                color = colors.panel,
                shape = RoundedCornerShape(spacing.panelRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.cardPadding),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                        Text(
                            text = stringResource(R.string.about_privacy_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.about_privacy_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Open-source licenses section
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = stringResource(R.string.about_licenses_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                    modifier = Modifier
                        .padding(horizontal = spacing.xs)
                        .semantics { heading() }
                )

                Surface(
                    color = colors.panel,
                    shape = RoundedCornerShape(spacing.panelRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_licenses_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        VesperOpenSourceNotices.forEach { notice ->
                            val isExpanded = expandedLicenseId == notice.id
                            LicenseNoticeRow(
                                notice = notice,
                                expanded = isExpanded,
                                onToggle = {
                                    expandedLicenseId = if (isExpanded) null else notice.id
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.xxl))
        }

        VesperFloatingGlassHeader(
            title = stringResource(R.string.about_title),
            isScrolled = isHeaderScrolled,
            backdropState = backdropState,
            maxWidth = 760.dp,
            leadingIsIconButton = true,
            leading = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            headerTestTag = "about_floating_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun LicenseNoticeRow(
    notice: OpenSourceNotice,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.itemRadius))
            .background(colors.panelElevated)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(spacing.md)
            .testTag("license_item_${notice.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = spacing.sm)
            ) {
                Text(
                    text = notice.libraryName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notice.licenseName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.cd_collapse_license else R.string.cd_expand_license
                ),
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(VesperMotion.FastDurationMs)) + fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = shrinkVertically(tween(VesperMotion.FastDurationMs)) + fadeOut(tween(VesperMotion.FastDurationMs))
        ) {
            Column(modifier = Modifier.padding(top = spacing.sm)) {
                Text(
                    text = notice.copyrightLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = notice.licenseText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}
