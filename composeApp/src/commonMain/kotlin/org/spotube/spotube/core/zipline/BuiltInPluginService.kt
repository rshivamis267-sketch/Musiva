package org.spotube.spotube.core.zipline

import app.cash.zipline.ZiplineService
import org.spotube.plugin_interfaces.plugin_apis.audio.AudioAPI
import org.spotube.plugin_interfaces.plugin_apis.core.CoreAPI
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsAPI
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseAPI
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSearchAPI
import org.spotube.spotube.core.zipline.plugin_apis.applemusic.AppleMusicClient
import org.spotube.spotube.core.zipline.plugin_apis.applemusic.RealAppleMusicBrowseAPI
import org.spotube.spotube.core.zipline.plugin_apis.applemusic.RealAppleMusicSearchAPI
import org.spotube.spotube.core.zipline.plugin_apis.common.RealCoreAPI
import org.spotube.spotube.core.zipline.plugin_apis.lrclib.RealLRCLibLyricsAPI
import org.spotube.spotube.core.zipline.plugin_apis.newpipe_yt.RealNewPipeAudioAPI
import org.spotube.spotube.modules.plugin.APPLE_MUSIC_BUILT_IN_PLUGIN
import org.spotube.spotube.modules.plugin.LRCLIB_BUILT_IN_PLUGIN
import org.spotube.spotube.modules.plugin.NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN
import org.spotube.spotube.modules.plugin.PluginEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import kotlin.reflect.KClass

class BuiltInPluginService(
    private val pluginInfo: PluginEntry
) : PluginService, KoinComponent {

    override val pluginId: String = pluginInfo.id
    private val loggedInStateFlow = MutableStateFlow(false)
    override val loggedInFlow = loggedInStateFlow.asStateFlow()
    val servicesRegistry = mutableMapOf<KClass<*>, ZiplineService>()

    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private fun runLogInFlowObservers() = scope.launch {
        val coreAPI = servicesRegistry[CoreAPI::class] as CoreAPI?
        coreAPI?.loggedInFlow?.collect { isLoggedIn ->
            loggedInStateFlow.value = isLoggedIn
        }
    }

    override suspend fun start() {
        when (pluginInfo) {
            NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN -> {
                servicesRegistry[CoreAPI::class] = RealCoreAPI()
                servicesRegistry[AudioAPI::class] = RealNewPipeAudioAPI()
            }

            LRCLIB_BUILT_IN_PLUGIN -> {
                servicesRegistry[CoreAPI::class] = RealCoreAPI()
                servicesRegistry[LyricsAPI::class] = RealLRCLibLyricsAPI()
            }

            APPLE_MUSIC_BUILT_IN_PLUGIN -> {
                val appleMusicClient = AppleMusicClient()
                servicesRegistry[CoreAPI::class] = RealCoreAPI()
                servicesRegistry[MetadataSearchAPI::class] = RealAppleMusicSearchAPI(appleMusicClient)
                servicesRegistry[MetadataBrowseAPI::class] = RealAppleMusicBrowseAPI(appleMusicClient)
            }
        }
        runLogInFlowObservers()
    }

    override suspend fun stop() {
        for (service in servicesRegistry.values) {
            service.close()
        }
        servicesRegistry.clear()
    }

    override suspend fun <T> use(block: suspend PluginServiceScope.() -> T): T {
        return block(PluginServiceScope(servicesRegistry))
    }
}
