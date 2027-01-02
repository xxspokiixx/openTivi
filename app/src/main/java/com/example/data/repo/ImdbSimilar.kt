package com.example.data.repo

import android.content.Context
import com.example.strorrent.StremioClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** One IMDb "More like this" suggestion (title, title type id and release year). */
data class SimilarTitle(
  val title: String,
  val type: String = "",
  val year: String = "",
)

/**
 * IMDb "More like this" recommendations through IMDb's GraphQL endpoint, plus IMDb id lookup for
 * playlist titles through Cinemeta search. Suggestions are cached per IMDb id.
 */
object ImdbSimilar {
  private val IMDB_ID = Regex("^tt\\d{4,}$")
  private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }
  private val http by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .build()
  }
  private val cache = ConcurrentHashMap<String, List<SimilarTitle>>()

  suspend fun suggestionsFor(
    context: Context,
    titles: List<String>,
    year: String,
    type: String,
    limit: Int = 40,
  ): List<SimilarTitle> = withContext(Dispatchers.IO) {
    val imdbId = resolveImdbId(context, titles, year, type) ?: return@withContext emptyList()
    byImdbId(imdbId, limit)
  }

  suspend fun resolveImdbId(context: Context, titles: List<String>, year: String, type: String): String? {
    val candidates = titles.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (candidates.isEmpty()) return null
    StremioClient.init(context.applicationContext)
    return runCatching { StremioClient.resolveImdbId(candidates, year, type) }.getOrNull()
  }

  suspend fun byImdbId(imdbId: String, limit: Int = 40): List<SimilarTitle> = withContext(Dispatchers.IO) {
    val id = imdbId.trim()
    if (!IMDB_ID.matches(id)) return@withContext emptyList()
    cache[id]?.let { return@withContext it }
    val result = runCatching { request(id, limit.coerceIn(1, 50)) }.getOrDefault(emptyList())
    if (result.isNotEmpty()) cache[id] = result
    result
  }

  private fun request(imdbId: String, limit: Int): List<SimilarTitle> {
    val query =
      """query { title(id: "$imdbId") { id moreLikeThisTitles(first: $limit) { edges { node { titleText { text } titleType { id } releaseYear { year } } } } } }"""
    val payload = buildJsonObject { put("query", JsonPrimitive(query)) }.toString()
    val request = Request.Builder()
      .url("https://api.graphql.imdb.com/")
      .header("content-type", "application/json")
      .header("x-imdb-client-name", "imdb-web-next")
      .header("origin", "https://www.imdb.com")
      .header("referer", "https://www.imdb.com/")
      .post(payload.toRequestBody(JSON_MEDIA))
      .build()
    http.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return emptyList()
      return parseSimilarTitles(response.body?.string().orEmpty())
    }
  }

  internal fun parseSimilarTitles(body: String): List<SimilarTitle> {
    val edges = runCatching {
      json.parseToJsonElement(body).jsonObject["data"]?.jsonObject
        ?.get("title")?.jsonObject
        ?.get("moreLikeThisTitles")?.jsonObject
        ?.get("edges")?.jsonArray
    }.getOrNull() ?: return emptyList()
    return edges.mapNotNull { edge ->
      val node = edge.jsonObject["node"]?.jsonObject ?: return@mapNotNull null
      val title = node["titleText"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
      if (title.isEmpty()) return@mapNotNull null
      SimilarTitle(
        title = title,
        type = node["titleType"]?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull.orEmpty(),
        year = node["releaseYear"]?.jsonObject?.get("year")?.jsonPrimitive?.intOrNull
          ?.takeIf { it > 0 }?.toString().orEmpty(),
      )
    }
  }
}
