package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged

/** Tracks whether any Compose text field currently holds focus, so remote bindings never swallow typing keys. */
object TextInputTracker {
  private val focusedIds = HashSet<Any>()
  private val _active = mutableStateOf(false)
  val isActive: Boolean get() = _active.value

  fun onChange(id: Any, focused: Boolean) {
    if (focused) focusedIds.add(id) else focusedIds.remove(id)
    _active.value = focusedIds.isNotEmpty()
  }

  fun release(id: Any) {
    focusedIds.remove(id)
    _active.value = focusedIds.isNotEmpty()
  }
}

@Composable
fun Modifier.trackTextInput(): Modifier {
  val id = remember { Any() }
  DisposableEffect(id) {
    onDispose { TextInputTracker.release(id) }
  }
  return onFocusChanged { state -> TextInputTracker.onChange(id, state.hasFocus) }
}
