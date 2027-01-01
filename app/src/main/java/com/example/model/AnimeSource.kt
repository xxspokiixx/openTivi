package com.example.model

enum class AnimeSource(val label: String, val baseUrl: String) {
    ANIMEFLV("AnimeFLV", "https://animeflv.or.at"),
    TIOANIME("TioAnime", "https://tioanime.com"),
    JKANIME("JKAnime", "https://jkanime.net"),
    MANGADEX("MangaDex", "https://api.mangadex.org"),
    MANHWAWEB("ManhwaWeb", "https://manhwaweb.com"),
    LECTORMANGAS("LectorMangas", "https://lector-mangas.lat"),
    KYUDENZONE("Kyudenzone", "https://kyudenzone.com"),
    MANGAKATANA("MangaKatana", "https://mangakatana.com"),
    EXPERIMENTAL("Experimental", ""),
    LOCAL("Offline Vault", "");

    companion object {
        val animeSources = listOf(ANIMEFLV, TIOANIME, JKANIME)

        fun fromRaw(raw: String): AnimeSource =
            entries.firstOrNull { it.name == raw } ?: ANIMEFLV

        fun fromManhwaId(raw: String): AnimeSource =
            entries.firstOrNull { raw.startsWith("${it.name}|") } ?: MANGADEX

        val manhwaSources = listOf(MANGADEX, MANHWAWEB, LECTORMANGAS, KYUDENZONE, MANGAKATANA)
    }
}

data class AnimeXtreamCredentials(
    val url: String,
    val user: String,
    val password: String,
    val name: String,
)

/** Credentials of the openTivi Xtream playlist used by the Experimental anime source. */
object AnimeXtreamRuntime {
    @Volatile
    var credentials: AnimeXtreamCredentials? = null
}
