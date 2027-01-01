package com.mail.my.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.MailItem
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState

@Composable
fun ThreadReaderScreen(
    message: MailItem,
    headerPadding: PaddingValues,
    bottomBarHeight: Dp,
    onCollapseChanged: (Float) -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Fixed)

    SideEffect { onCollapseChanged(1f) }

    val canvasBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val bodyPadding = PaddingValues(
        top = headerPadding.calculateTopPadding() + 8.dp,
        bottom = bottomBarHeight + 28.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = canvasBg
    ) { padding ->
        LazyColumn(
            state = listState,
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding
        ) {
            item(key = "reader_subject") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
                                text = "To: ${message.toEmails}",
                                style = IosTypography.footnote,
                                color = colors.secondaryContent
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    thickness = 0.5.dp,
                    color = colors.separator
                )
            }

            if (message.hasAttachments && !message.attachmentName.isNullOrBlank()) {
                item(key = "reader_attachment") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .clip(ContinuousRoundedRectangle(16.dp))
                            .background(colors.systemGray5)
                            .clickable {}
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SfIcon("doc.text", null, size = 22.dp, tint = colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = message.attachmentName,
                                style = IosTypography.subheadline,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.content
                            )
                            Text(
                                text = "PDF Document",
                                style = IosTypography.caption1,
                                color = colors.secondaryContent
                            )
                        }
                        SfIcon("chevron.right", null, size = 12.dp, tint = colors.tertiaryContent)
                    }
                }
            }

            item(key = "reader_body") {
                Text(
                    text = message.body,
                    style = IosTypography.body,
                    color = colors.content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                )
            }
        }
    }
}
