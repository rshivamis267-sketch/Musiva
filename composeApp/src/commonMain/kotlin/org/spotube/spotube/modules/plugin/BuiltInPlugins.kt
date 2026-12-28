package org.spotube.spotube.modules.plugin

import org.jetbrains.compose.resources.DrawableResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.plugin_logo_lrclib
import spotube.composeapp.generated.resources.plugin_logo_newpipe

val NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN = PluginEntry(
    name = "NewPipe YouTube",
    version = "0.1.0",
    apiVersion = PLUGIN_API_VERSION,
    description = "NewPipe's YouTube plugin for fetching audio streams.",
    author = "Spotube Team",
    capabilities = listOf(
        PluginCapability.NETWORK_REQUESTS,
        PluginCapability.PERSISTENT_STORAGE
    ),
    abilities = listOf(PluginAbility.AUDIO),
    contact = "",
    repository = "",
    bugs = "",
    license = ""
)

val LRCLIB_BUILT_IN_PLUGIN = PluginEntry(
    name = "LRCLib Lyrics",
    version = "0.1.0",
    apiVersion = PLUGIN_API_VERSION,
    description = "LRCLib Lyrics plugin for fetching lyrics.",
    author = "Spotube Team",
    capabilities = listOf(
        PluginCapability.NETWORK_REQUESTS
    ),
    abilities = listOf(PluginAbility.LYRICS),
    contact = "",
    repository = "",
    bugs = "",
    license = ""
)

val APPLE_MUSIC_BUILT_IN_PLUGIN = PluginEntry(
    name = "Apple Music",
    version = "0.1.0",
    apiVersion = PLUGIN_API_VERSION,
    description = "Native Apple Music metadata provider for Musiva.",
    author = "Musiva",
    capabilities = listOf(
        PluginCapability.NETWORK_REQUESTS,
        PluginCapability.PERSISTENT_STORAGE
    ),
    abilities = listOf(PluginAbility.METADATA),
    contact = "",
    repository = "",
    bugs = "",
    license = ""
)

val BUILT_IN_PLUGINS = listOf(
    NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN,
    LRCLIB_BUILT_IN_PLUGIN,
    APPLE_MUSIC_BUILT_IN_PLUGIN
)

fun builtInPluginLogo(plugin: PluginEntry): DrawableResource? = when (plugin.id) {
    NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN.id -> Res.drawable.plugin_logo_newpipe
    LRCLIB_BUILT_IN_PLUGIN.id -> Res.drawable.plugin_logo_lrclib
    else -> null
}

private val BUILT_IN_PLUGIN_IDS = BUILT_IN_PLUGINS.mapTo(HashSet()) { it.id }

val PluginEntry.isBuiltIn: Boolean
    get() = id in BUILT_IN_PLUGIN_IDS
