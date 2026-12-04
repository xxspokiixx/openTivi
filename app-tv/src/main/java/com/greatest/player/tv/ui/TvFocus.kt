package com.greatest.player.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** DPad focus indicator shared by every navigable TV row and card. */
@Composable
fun Modifier.tvFocusable(onFocused: () -> Unit = {}): Modifier {
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val shape = RoundedCornerShape(8.dp)
    return this
        .focusRequester(focusRequester)
        .focusProperties { canFocus = true }
        .onFocusChanged { state ->
            focused = state.isFocused
            if (focused) onFocused()
        }
        .focusable()
        .background(
            color = if (focused) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            } else {
                Color.Transparent
            },
            shape = shape,
        )
        .border(
            width = if (focused) 2.dp else 0.dp,
            color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
            shape = shape,
        )
}

/** Keeps DPad traversal inside a panel before moving to the next one. */
@Composable
fun Modifier.tvFocusGroup(): Modifier = this.focusGroup()
