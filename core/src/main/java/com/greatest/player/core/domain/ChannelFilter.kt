package com.greatest.player.core.domain

import com.greatest.player.core.data.db.ChannelEntity

/**
 * Pure channel filtering (S3 v0.2): free-text query over name/group/current programme,
 * exact group chip and quality buckets detected from the channel name or group.
 */
object ChannelFilter {

    /** Quality buckets offered as chips. "UHD" folds into the 4K bucket. */
    val QUALITY_BUCKETS = listOf("4K", "FHD", "HD", "SD")

    private val SD_REGEX = Regex("\\bSD\\b", RegexOption.IGNORE_CASE)
    // HD must not be part of FHD/UHD: reject a preceding F or U word char.
    private val HD_REGEX = Regex("(?<![FUW])\\bHD\\b", RegexOption.IGNORE_CASE)
    private val FHD_REGEX = Regex("\\bFHD\\b", RegexOption.IGNORE_CASE)
    private val UHD_REGEX = Regex("\\b(4K|UHD)\\b", RegexOption.IGNORE_CASE)

    /** Quality bucket for a channel, detected in its name or group, or null. */
    fun qualityOf(name: String, group: String?): String? {
        val haystack = "${name.take(64)} ${group ?: ""}"
        return when {
            UHD_REGEX.containsMatchIn(haystack) -> "4K"
            FHD_REGEX.containsMatchIn(haystack) -> "FHD"
            HD_REGEX.containsMatchIn(haystack) -> "HD"
            SD_REGEX.containsMatchIn(haystack) -> "SD"
            else -> null
        }
    }

    data class Criteria(
        val query: String = "",
        val group: String? = null,
        val quality: String? = null,
    )

    fun apply(
        channels: List<ChannelEntity>,
        epgNow: Map<String, String>,
        criteria: Criteria,
    ): List<ChannelEntity> {
        val query = criteria.query.trim()
        return channels.filter { channel ->
            val groupOk = criteria.group == null ||
                channel.groupName.equals(criteria.group, ignoreCase = true)
            val qualityOk = criteria.quality == null ||
                qualityOf(channel.name, channel.groupName) == criteria.quality
            val queryOk = query.isEmpty() || matchesQuery(channel, epgNow[channel.tvgId], query)
            groupOk && qualityOk && queryOk
        }
    }

    private fun matchesQuery(channel: ChannelEntity, programmeTitle: String?, query: String) =
        channel.name.contains(query, ignoreCase = true) ||
            channel.groupName?.contains(query, ignoreCase = true) == true ||
            programmeTitle?.contains(query, ignoreCase = true) == true
}
