package com.example.strorrent

import android.content.Context
import java.io.IOException
import java.util.Locale

/** Installs, toggles and removes Stremio addons for the Strorrent section. */
class AddonManager(context: Context) {
  private val prefs = StrorrentPrefs(context)

  fun load(): List<StremioAddon> = prefs.addons()

  fun enabled(): List<StremioAddon> = prefs.addons().filter { it.enabled }

  fun save(addons: List<StremioAddon>) = prefs.saveAddons(addons)

  fun setEnabled(id: String, enabled: Boolean) {
    save(load().map { if (it.id == id) it.copy(enabled = enabled) else it })
  }

  /** Built-in tabs can be toggled but not removed; custom addons can be removed. */
  fun remove(id: String): Boolean {
    val current = load()
    val target = current.firstOrNull { it.id == id } ?: return false
    if (target.builtin) return false
    save(current.filterNot { it.id == id })
    return true
  }

  /**
   * Fetches the manifest of `rawUrl` (https URL, `stremio://` URL or bare host/path) and
   * persists the addon. Returns a typed failure when the URL or manifest is invalid.
   */
  suspend fun install(rawUrl: String): Result<StremioAddon> {
    val transport = AddonCodec.normalizeInput(rawUrl)
      ?: return Result.failure(IllegalArgumentException("Invalid addon URL"))
    val current = load()
    if (current.any { !it.builtin && it.transportUrl.equals(transport, ignoreCase = true) }) {
      return Result.failure(IllegalStateException("Addon already installed"))
    }
    val manifest = StremioClient.fetchManifest(transport)
      ?: return Result.failure(IOException("Manifest unavailable"))
    val base = transport.removeSuffix("/manifest.json").trimEnd('/')
    val id = "custom_" + Integer.toHexString((base + manifest.name).lowercase(Locale.US).hashCode())
    if (current.any { it.id == id }) {
      return Result.failure(IllegalStateException("Addon already installed"))
    }
    val addon = StremioAddon(
      id = id,
      label = manifest.name.ifBlank { AddonCodec.labelFromUrl(transport) },
      baseUrl = base,
      transportUrl = transport,
      builtin = false,
      enabled = true,
      manifestName = manifest.name,
      manifestLogo = manifest.logo,
      resources = manifest.resources,
      types = manifest.types,
    )
    save(current + addon)
    return Result.success(addon)
  }
}
