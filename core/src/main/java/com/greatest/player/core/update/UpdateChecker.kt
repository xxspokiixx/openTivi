package com.greatest.player.core.update

import com.greatest.player.core.data.network.PlaylistFetcher
import javax.inject.Inject
import javax.inject.Singleton

/** Reads a remote version string; it never downloads or installs an APK. */
@Singleton
class UpdateChecker @Inject constructor(private val fetcher: PlaylistFetcher) {

    suspend fun check(url: String): Result<String?> = runCatching {
        parseRemoteVersion(fetcher.fetchText(url.trim()))
    }

    companion object {
        private val VERSION_TOKEN = Regex("""\d+(?:\.\d+)*""")

        /** Compares dotted numeric versions segment by segment (1.2.10 > 1.2.9). */
        fun isNewer(remote: String, current: String): Boolean {
            val left = parts(remote) ?: return false
            val right = parts(current) ?: return false
            for (index in 0 until maxOf(left.size, right.size)) {
                val a = left.getOrElse(index) { 0 }
                val b = right.getOrElse(index) { 0 }
                if (a != b) return a > b
            }
            return false
        }

        /** Picks the first dotted number out of plain text, JSON or XML version endpoints. */
        fun parseRemoteVersion(text: String): String? = VERSION_TOKEN.find(text)?.value

        private fun parts(value: String): List<Long>? {
            if (value.isBlank()) return null
            return value.trim().split('.').map { it.toLongOrNull() ?: return null }
        }
    }
}
