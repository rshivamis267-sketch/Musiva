package org.spotube.spotube.core.zipline.plugin_apis.applemusic

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.spotube.plugin_interfaces.plugin_apis.metadata.album.MetadataAlbum
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.MetadataImage
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationStrategy
import org.spotube.plugin_interfaces.plugin_apis.metadata.playlist.MetadataPlaylist
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSearchAPI
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSearchResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSupportedSearchType
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.plugin_interfaces.plugin_apis.metadata.user.MetadataUser

class RealAppleMusicSearchAPI(
    private val client: AppleMusicClient = AppleMusicClient()
) : MetadataSearchAPI {

    override val supportedSearchTypes: List<MetadataSupportedSearchType> = listOf(
        MetadataSupportedSearchType.ALL,
        MetadataSupportedSearchType.TRACK,
        MetadataSupportedSearchType.ALBUM,
        MetadataSupportedSearchType.ARTIST,
        MetadataSupportedSearchType.PLAYLIST
    )

    private fun parseImages(attributes: JsonObject?): List<MetadataImage> {
        val artwork = attributes?.get("artwork")?.jsonObject ?: return emptyList()
        val template = artwork["url"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
        val sizes = listOf(640, 300, 64)
        return sizes.map { size ->
            val url = template
                .replace("{w}", size.toString())
                .replace("{h}", size.toString())
                .replace("{f}", "jpg")
                .replace("{c}", "bb")
            MetadataImage(url = url, width = size, height = size)
        }
    }

    private fun parseTrack(item: JsonObject): MetadataTrack? {
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val attr = item["attributes"]?.jsonObject ?: return null
        val title = attr["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val artistName = attr["artistName"]?.jsonPrimitive?.contentOrNull ?: "Unknown Artist"
        val albumName = attr["albumName"]?.jsonPrimitive?.contentOrNull ?: ""
        val durationMs = attr["durationInMillis"]?.jsonPrimitive?.longOrNull ?: 0L
        val isrc = attr["isrc"]?.jsonPrimitive?.contentOrNull ?: ""
        val url = attr["url"]?.jsonPrimitive?.contentOrNull ?: "https://music.apple.com/song/$id"
        val explicit = attr["contentRating"]?.jsonPrimitive?.contentOrNull == "explicit"
        val images = parseImages(attr)

        val artist = MetadataArtist.Basic(
            id = id,
            name = artistName,
            externalUri = url,
            images = emptyList()
        )
        val album = MetadataAlbum.Basic(
            id = id,
            title = albumName,
            externalUri = url,
            images = images,
            artists = listOf(artist)
        )

        return MetadataTrack(
            id = id,
            title = title,
            externalUri = url,
            explicit = explicit,
            durationMs = durationMs,
            isrc = isrc,
            artists = listOf(artist),
            album = album
        )
    }

    private fun parseArtist(item: JsonObject): MetadataArtist.Basic? {
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val attr = item["attributes"]?.jsonObject ?: return null
        val name = attr["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val url = attr["url"]?.jsonPrimitive?.contentOrNull ?: "https://music.apple.com/artist/$id"
        return MetadataArtist.Basic(
            id = id,
            name = name,
            externalUri = url,
            images = parseImages(attr)
        )
    }

    private fun parseAlbum(item: JsonObject): MetadataAlbum.Basic? {
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val attr = item["attributes"]?.jsonObject ?: return null
        val title = attr["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val artistName = attr["artistName"]?.jsonPrimitive?.contentOrNull ?: "Unknown Artist"
        val url = attr["url"]?.jsonPrimitive?.contentOrNull ?: "https://music.apple.com/album/$id"
        val artist = MetadataArtist.Basic(
            id = id,
            name = artistName,
            externalUri = url,
            images = emptyList()
        )
        return MetadataAlbum.Basic(
            id = id,
            title = title,
            externalUri = url,
            images = parseImages(attr),
            artists = listOf(artist)
        )
    }

    private fun parsePlaylist(item: JsonObject): MetadataPlaylist? {
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val attr = item["attributes"]?.jsonObject ?: return null
        val name = attr["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val url = attr["url"]?.jsonPrimitive?.contentOrNull ?: "https://music.apple.com/playlist/$id"
        val descObj = attr["description"]?.jsonObject
        val description = descObj?.get("standard")?.jsonPrimitive?.contentOrNull
            ?: descObj?.get("short")?.jsonPrimitive?.contentOrNull
            ?: ""
        val curatorName = attr["curatorName"]?.jsonPrimitive?.contentOrNull ?: "Apple Music"
        val owner = MetadataUser(
            id = "apple_music",
            name = curatorName,
            externalUri = "https://music.apple.com",
            images = emptyList()
        )
        return MetadataPlaylist(
            id = id,
            name = name,
            description = description,
            externalUri = url,
            images = parseImages(attr),
            owner = owner
        )
    }

    private fun extractSectionData(results: JsonObject?, key: String): JsonArray {
        return results?.get(key)?.jsonObject?.get("data")?.jsonArray ?: JsonArray(emptyList())
    }

    override suspend fun search(query: String): List<MetadataSearchResult> {
        val results = client.search(query, types = "songs,albums,artists,playlists", limit = 15)?.jsonObject
            ?: return emptyList()

        val output = mutableListOf<MetadataSearchResult>()
        extractSectionData(results, "songs").forEach { el ->
            parseTrack(el.jsonObject)?.let { output.add(MetadataSearchResult.Track(it)) }
        }
        extractSectionData(results, "artists").forEach { el ->
            parseArtist(el.jsonObject)?.let { output.add(MetadataSearchResult.Artist(it)) }
        }
        extractSectionData(results, "albums").forEach { el ->
            parseAlbum(el.jsonObject)?.let { output.add(MetadataSearchResult.Album(it)) }
        }
        extractSectionData(results, "playlists").forEach { el ->
            parsePlaylist(el.jsonObject)?.let { output.add(MetadataSearchResult.Playlist(it)) }
        }
        return output
    }

    override suspend fun searchTracks(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Track> {
        val limit = pagination?.limit ?: 20
        val offset = pagination?.offset ?: 0
        val results = client.search(query, types = "songs", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "songs").mapNotNull { el ->
            parseTrack(el.jsonObject)?.let { MetadataSearchResult.Track(it) }
        }
        val hasMore = results?.get("songs")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            hasMore = hasMore,
            limit = limit,
            nextOffset = if (hasMore) offset + limit else null,
            total = offset + items.size + (if (hasMore) limit else 0)
        )
    }

    override suspend fun searchArtists(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Artist> {
        val limit = pagination?.limit ?: 20
        val offset = pagination?.offset ?: 0
        val results = client.search(query, types = "artists", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "artists").mapNotNull { el ->
            parseArtist(el.jsonObject)?.let { MetadataSearchResult.Artist(it) }
        }
        val hasMore = results?.get("artists")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            hasMore = hasMore,
            limit = limit,
            nextOffset = if (hasMore) offset + limit else null,
            total = offset + items.size + (if (hasMore) limit else 0)
        )
    }

    override suspend fun searchAlbums(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Album> {
        val limit = pagination?.limit ?: 20
        val offset = pagination?.offset ?: 0
        val results = client.search(query, types = "albums", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "albums").mapNotNull { el ->
            parseAlbum(el.jsonObject)?.let { MetadataSearchResult.Album(it) }
        }
        val hasMore = results?.get("albums")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            hasMore = hasMore,
            limit = limit,
            nextOffset = if (hasMore) offset + limit else null,
            total = offset + items.size + (if (hasMore) limit else 0)
        )
    }

    override suspend fun searchPlaylists(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Playlist> {
        val limit = pagination?.limit ?: 20
        val offset = pagination?.offset ?: 0
        val results = client.search(query, types = "playlists", limit = limit, offset
