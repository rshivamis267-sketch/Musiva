package org.spotube.spotube.core.zipline.plugin_apis.applemusic

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.spotube.plugin_interfaces.plugin_apis.metadata.album.MetadataAlbum
import org.spotube.plugin_interfaces.plugin_apis.metadata.album.MetadataAlbumType
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationStrategy
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail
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

    private fun parseThumbnails(attributes: JsonObject?): List<Thumbnail> {
        val artwork = attributes?.get("artwork")?.jsonObject ?: return emptyList()
        val template = artwork["url"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
        val sizes = listOf(640, 300, 64)
        return sizes.map { size ->
            val url = template
                .replace("{w}", size.toString())
                .replace("{h}", size.toString())
                .replace("{f}", "jpg")
                .replace("{c}", "bb")
            Thumbnail(url = url, width = size, height = size)
        }
    }

    private fun parseTrack(item: JsonObject): MetadataTrack? {
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val attr = item["attributes"]?.jsonObject ?: return null
        val title = attr["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val artistName = attr["artistName"]?.jsonPrimitive?.contentOrNull ?: "Unknown Artist"
        val albumName = attr["albumName"]?.jsonPrimitive?.contentOrNull ?: ""
        val durationMs = attr["durationInMillis"]?.jsonPrimitive?.longOrNull ?: 0L
        val isrcCode = attr["isrc"]?.jsonPrimitive?.contentOrNull
        val url = attr["url"]?.jsonPrimitive?.contentOrNull ?: "https://music.apple.com/song/$id"
        val explicit = attr["contentRating"]?.jsonPrimitive?.contentOrNull == "explicit"
        val releaseDate = attr["releaseDate"]?.jsonPrimitive?.contentOrNull
        val thumbnails = parseThumbnails(attr)

        val artist = MetadataArtist.Basic(
            id = id,
            name = artistName,
            thumbnails = emptyList(),
            externalUri = url
        )

        val album = MetadataAlbum.Detailed(
            releaseDate = releaseDate,
            genres = emptyList(),
            trackCount = 0,
            id = id,
            title = albumName,
            description = null,
            thumbnails = thumbnails,
            albumType = MetadataAlbumType.Album,
            artists = listOf(artist),
            externalUri = url
        )

        return MetadataTrack(
            id = id,
            title = title,
            durationMs = durationMs,
            trackNumber = null,
            discNumber = null,
            artists = listOf(artist),
            album = album,
            thumbnails = thumbnails,
            explicit = explicit,
            popularity = null,
            isrcCode = isrcCode,
            externalUri = url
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
            thumbnails = parseThumbnails(attr),
            externalUri = url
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
            thumbnails = emptyList(),
            externalUri = url
        )
        return MetadataAlbum.Basic(
            id = id,
            title = title,
            description = null,
            thumbnails = parseThumbnails(attr),
            albumType = MetadataAlbumType.Album,
            artists = listOf(artist),
            externalUri = url
        )
    }

    private fun parsePlaylist(item: JsonObject): MetadataPlaylist? {
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val attr = item["attributes"]?.jsonObject ?: return null
        val title = attr["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val url = attr["url"]?.jsonPrimitive?.contentOrNull ?: "https://music.apple.com/playlist/$id"
        val descObj = attr["description"]?.jsonObject
        val description = descObj?.get("standard")?.jsonPrimitive?.contentOrNull
            ?: descObj?.get("short")?.jsonPrimitive?.contentOrNull
        val curatorName = attr["curatorName"]?.jsonPrimitive?.contentOrNull ?: "Apple Music"
        val owner = MetadataUser(
            id = "apple_music",
            username = "apple_music",
            displayName = curatorName,
            thumbnails = emptyList(),
            externalUri = "https://music.apple.com"
        )
        return MetadataPlaylist(
            id = id,
            title = title,
            description = description,
            thumbnails = parseThumbnails(attr),
            trackCount = 0,
            externalUri = url,
            owner = owner
        )
    }

    private fun extractSectionData(results: JsonObject?, key: String): JsonArray {
        return results?.get(key)?.jsonObject?.get("data")?.jsonArray ?: JsonArray(emptyList())
    }

    private fun resolveOffsetAndLimit(pagination: PaginationStrategy?): Pair<Int, Int> {
        return when (pagination) {
            is PaginationStrategy.Offset -> pagination.offset to pagination.limit
            is PaginationStrategy.Page -> ((pagination.page - 1).coerceAtLeast(0) * pagination.pageSize) to pagination.pageSize
            is PaginationStrategy.Cursor -> 0 to pagination.limit
            else -> 0 to 20
        }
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
        val (offset, limit) = resolveOffsetAndLimit(pagination)
        val results = client.search(query, types = "songs", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "songs").mapNotNull { el ->
            parseTrack(el.jsonObject)?.let { MetadataSearchResult.Track(it) }
        }
        val hasMore = results?.get("songs")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            totalCount = offset + items.size + (if (hasMore) limit else 0),
            nextPagination = if (hasMore) PaginationStrategy.Offset(offset + limit, limit) else null
        )
    }

    override suspend fun searchArtists(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Artist> {
        val (offset, limit) = resolveOffsetAndLimit(pagination)
        val results = client.search(query, types = "artists", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "artists").mapNotNull { el ->
            parseArtist(el.jsonObject)?.let { MetadataSearchResult.Artist(it) }
        }
        val hasMore = results?.get("artists")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            totalCount = offset + items.size + (if (hasMore) limit else 0),
            nextPagination = if (hasMore) PaginationStrategy.Offset(offset + limit, limit) else null
        )
    }

    override suspend fun searchAlbums(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Album> {
        val (offset, limit) = resolveOffsetAndLimit(pagination)
        val results = client.search(query, types = "albums", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "albums").mapNotNull { el ->
            parseAlbum(el.jsonObject)?.let { MetadataSearchResult.Album(it) }
        }
        val hasMore = results?.get("albums")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            totalCount = offset + items.size + (if (hasMore) limit else 0),
            nextPagination = if (hasMore) PaginationStrategy.Offset(offset + limit, limit) else null
        )
    }

    override suspend fun searchPlaylists(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.Playlist> {
        val (offset, limit) = resolveOffsetAndLimit(pagination)
        val results = client.search(query, types = "playlists", limit = limit, offset = offset)?.jsonObject
        val items = extractSectionData(results, "playlists").mapNotNull { el ->
            parsePlaylist(el.jsonObject)?.let { MetadataSearchResult.Playlist(it) }
        }
        val hasMore = results?.get("playlists")?.jsonObject?.get("next") != null
        return PaginationResult(
            items = items,
            totalCount = offset + items.size + (if (hasMore) limit else 0),
            nextPagination = if (hasMore) PaginationStrategy.Offset(offset + limit, limit) else null
        )
    }

    override suspend fun searchUsers(
        query: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataSearchResult.User> {
        return PaginationResult(
            items = emptyList(),
            totalCount = 0,
            nextPagination = null
        )
    }
}
