package org.spotube.spotube.core.zipline.plugin_apis.applemusic

import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.core.network.HttpJson

class AppleMusicClient : KoinComponent {
    private val httpClientFactory: HttpClientFactory by inject()
    private val tokenMutex = Mutex()
    private var cachedDeveloperToken: String? = null

    val storefront: String = "in" // India storefront by default (change to "us" if needed)

    private val httpClient by lazy {
        httpClientFactory.create {
            install(ContentNegotiation) {
                json(HttpJson)
            }
        }
    }

    private suspend fun getDeveloperToken(): String? = tokenMutex.withLock {
        if (cachedDeveloperToken != null) return@withLock cachedDeveloperToken

        withContext(Dispatchers.IO) {
            try {
                val jwtRegex = Regex("""eyJ[\w-]+\.[\w-]+\.[\w-]+""")
                val html = httpClient.get("https://music.apple.com/us/browse") {
                    header(
                        HttpHeaders.UserAgent,
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"
                    )
                }.bodyAsText()

                // 1. Check inline JWT
                val inlineToken = jwtRegex.find(html)?.value
                if (inlineToken != null) {
                    cachedDeveloperToken = inlineToken
                    return@withContext inlineToken
                }

                // 2. Scrape JS bundle
                val bundlePath = Regex("""/assets/index[^"']*\.js""").find(html)?.value
                    ?: Regex("""/assets/[^"']*\.js""").find(html)?.value
                    ?: return@withContext null

                val jsContent = httpClient.get("https://music.apple.com$bundlePath") {
                    header(
                        HttpHeaders.UserAgent,
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"
                    )
                }.bodyAsText()

                val bundleToken = jwtRegex.find(jsContent)?.value
                cachedDeveloperToken = bundleToken
                bundleToken
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun search(
        term: String,
        types: String = "songs,albums,artists,playlists",
        limit: Int = 20,
        offset: Int = 0
    ): JsonElement? = withContext(Dispatchers.IO) {
        val token = getDeveloperToken() ?: return@withContext null
        try {
            val responseText = httpClient.get("https://amp-api.music.apple.com/v1/catalog/$storefront/search") {
                header(HttpHeaders.Authorization, "Bearer $token")
                header(HttpHeaders.Origin, "https://music.apple.com")
                parameter("term", term)
                parameter("types", types)
                parameter("limit", limit)
                if (offset > 0) parameter("offset", offset)
            }.bodyAsText()

            HttpJson.parseToJsonElement(responseText).jsonObject["results"]
        } catch (e: Exception) {
            null
        }
    }

    suspend fun charts(
        types: String = "songs,albums,playlists",
        limit: Int = 20
    ): JsonElement? = withContext(Dispatchers.IO) {
        val token = getDeveloperToken() ?: return@withContext null
        try {
            val responseText = httpClient.get("https://amp-api.music.apple.com/v1/catalog/$storefront/charts") {
                header(HttpHeaders.Authorization, "Bearer $token")
                header(HttpHeaders.Origin, "https://music.apple.com")
                parameter("types", types)
                parameter("limit", limit)
            }.bodyAsText()

            HttpJson.parseToJsonElement(responseText).jsonObject["results"]
        } catch (e: Exception) {
            null
        }
    }
}
