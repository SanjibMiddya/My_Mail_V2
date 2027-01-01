package com.mail.my.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors

/**
 * Rolling vertical drum digit counter (`8704.mp4` `GlassCounter`).
 */
@Composable
fun GlassCounter(
    value: Int,
    modifier: Modifier = Modifier,
    color: Color = LocalAppColors.current.secondaryLabel,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Normal
) {
    var prev by remember { mutableIntStateOf(value) }
    val goingUp = value >= prev
    SideEffect { prev = value }

    val digits = value.toString()
    Row(modifier = modifier) {
        digits.forEachIndexed { idx, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    if (goingUp) {
                        (slideInVertically(tween(240)) { it } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(220)) { -it } + fadeOut(tween(150)))
                    } else {
                        (slideInVertically(tween(240)) { -it } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(220)) { it } + fadeOut(tween(150)))
                    }
                },
                label = "digit_$idx"
            ) { d ->
                Text(
                    text = d.toString(),
                    fontFamily = IosFontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    color = color
                )
            }
        }
    }
}
