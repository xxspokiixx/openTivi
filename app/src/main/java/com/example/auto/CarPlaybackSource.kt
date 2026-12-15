package com.example.auto

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object CarPlaybackSource {
  private val _url = MutableStateFlow<String?>(null)
  val url: StateFlow<String?> = _url.asStateFlow()

  fun set(url: String) {
    _url.value = url
  }

  fun clear() {
    _url.value = null
  }
}
