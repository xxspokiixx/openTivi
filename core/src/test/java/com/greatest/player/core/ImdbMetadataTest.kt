package com.greatest.player.core

import com.greatest.player.core.vod.ImdbMetadata
import com.greatest.player.core.vod.MetadataParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** IMDb metadata parsing (S3 v0.4-vod): public suggestion endpoint + optional OMDb. */
class ImdbMetadataTest {

    private val suggestion = """
        {"d":[
          {"id":"tt33009027","l":"Turbulence","y":2025,
           "i":{"imageUrl":"https://m.media-amazon.com/images/M/poster1.jpg"},
           "s":"Hera Hilmar, Jeremy Irvine","q":"feature","qid":"movie","rank":10346},
          {"id":"tt0120390","l":"Turbulence","y":1997,
           "i":{"imageUrl":"https://m.media-amazon.com/images/M/poster2.jpg"},
           "s":"Ray Liotta, Lauren Holly","q":"feature","qid":"movie","rank":17210},
          {"id":"tt14477608","l":"Turbulence","y":2021,"qid":"tvSeries"}
        ],"q":"turbulence","v":1}
    """.trimIndent()

    @Test
    fun `suggestion picks the year matching entry and maps poster and cast`() {
        val found = MetadataParsers.suggestion(suggestion, "Turbulence", "1997", "movie")
        assertEquals("tt0120390", found?.imdbId)
        assertEquals("https://m.media-amazon.com/images/M/poster2.jpg", found?.poster)
        assertEquals("Ray Liotta, Lauren Holly", found?.cast)
    }

    @Test
    fun `suggestion prefers series kind for series titles`() {
        val found = MetadataParsers.suggestion(suggestion, "Turbulence", "2021", "series")
        assertEquals("tt14477608", found?.imdbId)
    }

    @Test
    fun `suggestion with no year match falls back to first result`() {
        val found = MetadataParsers.suggestion(suggestion, "Turbulence", "1980", "movie")
        assertEquals("tt33009027", found?.imdbId)
    }

    @Test
    fun `malformed suggestion never throws`() {
        assertNull(MetadataParsers.suggestion("not json", "x", null, "movie"))
        assertNull(MetadataParsers.suggestion("""{"d":[]}""", "x", null, "movie"))
    }

    @Test
    fun `omdb details map plot director rating and poster`() {
        val json = """
            {"Title":"Turbulence","Year":"1997","Plot":"A plot.","Director":"Robert Butler",
             "Actors":"Ray Liotta","imdbRating":"5.1","imdbID":"tt0120390",
             "Poster":"https://m.media-amazon.com/images/M/p.jpg","Response":"True"}
        """.trimIndent()
        val found = MetadataParsers.omdb(json)
        assertEquals(ImdbMetadata(
            imdbId = "tt0120390",
            poster = "https://m.media-amazon.com/images/M/p.jpg",
            cast = "Ray Liotta",
            plot = "A plot.",
            director = "Robert Butler",
            rating = 5.1f,
            year = "1997",
        ), found)
    }

    @Test
    fun `omdb false response yields null`() {
        assertNull(MetadataParsers.omdb("""{"Response":"False","Error":"Movie not found!"}"""))
    }
}
