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
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseAPI
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseGenre
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseItem
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseSection
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationStrategy
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail
import org.spotube.plugin_interfaces.plugin_apis.metadata.playlist.MetadataPlaylist
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.plugin_interfaces.plugin_apis.metadata.user.MetadataUser

class RealAppleMusicBrowseAPI(
    private val client: AppleMusicClient = AppleMusicClient()
) : MetadataBrowseAPI {

    private fun parseThumbnails(attributes: JsonObject?): List<Thumbnail> {
        val artwork = attributes?.get("artwork")?.jsonObject ?: return emptyList()
        val template = artwork["url"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
        return listOf(640, 300, 64).map { size ->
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

    private fun extractChartData(results: JsonObject?, key: String): JsonArray {
        return results?.get(key)
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("data")
            ?.jsonArray
            ?: JsonArray(emptyList())
    }

    override suspend fun featured(): List<MetadataBrowseItem> {
        val results = client.charts(types = "playlists,albums", limit = 15)?.jsonObject
            ?: return emptyList()

        val items = mutableListOf<MetadataBrowseItem>()
        extractChartData(results, "playlists").forEach { el ->
            parsePlaylist(el.jsonObject)?.let { items.add(MetadataBrowseItem.Playlist(it)) }
        }
        extractChartData(results, "albums").forEach { el ->
            parseAlbum(el.jsonObject)?.let { items.add(MetadataBrowseItem.Album(it)) }
        }
        return items
    }

    override suspend fun genres(): List<MetadataBrowseGenre> {
        return listOf(
            MetadataBrowseGenre(id = "all", name = "Top Charts")
        )
    }

    override suspend fun list(
        genreId: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataBrowseSection> {
        val results = client.charts(types = "songs,albums,playlists", limit = 20)?.jsonObject
            ?: return PaginationResult(items = emptyList(), totalCount = 0, nextPagination = null)

        val sections = mutableListOf<MetadataBrowseSection>()

        val playlistItems = extractChartData(results, "playlists").mapNotNull { el ->
            parsePlaylist(el.jsonObject)?.let { MetadataBrowseItem.Playlist(it) }
        }
        if (playlistItems.isNotEmpty()) {
            sections.add(
                MetadataBrowseSection(
                    title = "Top Playlists",
                    description = "Trending playlists on Apple Music",
                    items = playlistItems,
                    moreLink = "playlists"
                )
            )
        }

        val albumItems = extractChartData(results, "albums").mapNotNull { el ->
            parseAlbum(el.jsonObject)?.let { MetadataBrowseItem.Album(it) }
        }
        if (albumItems.isNotEmpty()) {
            sections.add(
                MetadataBrowseSection(
                    title = "Top Albums",
                    description = "Popular albums on Apple Music",
                    items = albumItems,
                    moreLink = "albums"
                )
            )
        }

        val trackItems = extractChartData(results, "songs").mapNotNull { el ->
            parseTrack(el.jsonObject)?.let { MetadataBrowseItem.Track(it) }
        }
        if (trackItems.isNotEmpty()) {
            sections.add(
                MetadataBrowseSection(
                    title = "Top Songs",
                    description = "Most played songs right now",
                    items = trackItems,
                    moreLink = "songs"
                )
            )
        }

        return PaginationResult(
            items = sections,
            totalCount = sections.size,
            nextPagination = null
        )
    }

    override suspend fun sublist(
        genreId: String,
        sectionId: String,
        pagination: PaginationStrategy?
    ): PaginationResult<MetadataBrowseItem> {
        val results = client.charts(types = "songs,albums,playlists", limit = 20)?.jsonObject
            ?: return PaginationResult(items = emptyList(), totalCount = 0, nextPagination = null)

        val items = when (sectionId) {
            "playlists" -> extractChartData(results, "playlists").mapNotNull {
                parsePlaylist(it.jsonObject)?.let { p -> MetadataBrowseItem.Playlist(p) }
            }
            "albums" -> extractChartData(results, "albums").mapNotNull {
                parseAlbum(it.jsonObject)?.let { a -> MetadataBrowseItem.Album(a) }
            }
            "songs" -> extractChartData(results, "songs").mapNotNull {
                parseTrack(it.jsonObject)?.let { t -> MetadataBrowseItem.Track(t) }
            }
            else -> emptyList()
        }

        return PaginationResult(
            items = items,
            totalCount = items.size,
            nextPagination = null
        )
    }
}
