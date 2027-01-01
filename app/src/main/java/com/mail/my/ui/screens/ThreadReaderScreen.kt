package com.mail.my.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow

@Composable
fun ThreadReaderScreen(
    message: MailItem,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onCollapseChanged: (Float) -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Fixed)

    DisposableEffect(listState) {
        onBindPageScroll(listState)
        onDispose { onBindPageScroll(null) }
    }
    SideEffect { onCollapseChanged(1f) }

    val bodyPadding = PaddingValues(
        start = IosPageHorizontalPadding,
        top = headerPadding.calculateTopPadding() + 8.dp,
        end = IosPageHorizontalPadding,
        bottom = bottomPadding + 28.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = colors.groupedBackground
    ) { padding ->
        LazyColumn(
            state = listState,
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing)
        ) {
            item(key = "reader_header") {
                GlasmioGroupedList {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = message.subject,
                            style = IosTypography.title2,
                            fontWeight = FontWeight.Bold,
                            color = colors.content
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(message.avatarColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = message.initials,
                                    style = IosTypography.subheadline,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = message.senderName,
                                        style = IosTypography.headline,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.content
                                    )
                                    Text(
                                        text = message.timestampLabel,
                                        style = IosTypography.footnote,
                                        color = colors.secondaryContent
                                    )
                                }
                                Text(
                                    text = "${message.senderEmail}  →  ${message.toEmails}",
                                    style = IosTypography.footnote,
                                    color = colors.secondaryContent
                                )
                            }
                        }
                    }
                }
            }

            if (message.hasAttachments && !message.attachmentName.isNullOrBlank()) {
                item(key = "reader_attachment") {
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = message.attachmentName,
                            subtitle = "PDF Document · Tap to preview",
                            systemName = "doc.text",
                            showTopSeparator = false,
                            onClick = {}
                        )
                    }
                }
            }

            item(key = "reader_body") {
                GlasmioGroupedList {
                    // Powered by GlasmioTextSelectionHost -> long-press any word for real iOS 27 magnifier loupe + liquid glass Copy toolbar!
                    SelectionContainer {
                        Text(
                            text = message.body,
                            style = IosTypography.body,
                            color = colors.content,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}
