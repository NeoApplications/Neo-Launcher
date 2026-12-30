package com.neoapps.neolauncher.data.models

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.android.launcher3.R
import com.neoapps.neolauncher.util.openURLinBrowser
import com.neoapps.neolauncher.util.toArrayList
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

@Entity
data class SearchProvider(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Long = 0,
    val name: String,
    @DrawableRes val iconId: Int,
    val searchUrl: String, // first %s for search term, second %s for language
    val suggestionUrl: String?, // first %s for search term, second %s for language
    val enabled: Boolean,
    val order: Int,
) {

    val displayIconId: Int
        get() = defaultProviders.firstOrNull { it.name == name }?.iconId ?: iconId

    open fun openResults(context: Context, query: String) {
        if (searchUrl.isNotEmpty()) {
            openURLinBrowser(context, searchUrl.format(Uri.encode(query)))
        }
    }

    suspend fun fetchSuggestions(query: String): ArrayList<String> {
        val request = getSuggestionsRequest(query) ?: return arrayListOf()
        return suspendCancellableCoroutine { continuation ->
            val call = httpClient.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!call.isCanceled()) {
                        Log.e("WebSearchProvider", e.message ?: "", e)
                    }
                    if (continuation.isActive) {
                        continuation.resume(arrayListOf())
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        val result = try {
                            parseSuggestions(it, query)
                        } catch (ex: Exception) {
                            Log.e("WebSearchProvider", ex.message ?: "", ex)
                            arrayListOf()
                        }
                        if (continuation.isActive) {
                            continuation.resume(result)
                        }
                    }
                }
            })
        }
    }

    private fun getSuggestionsRequest(query: String): Request? {
        if (suggestionUrl.isNullOrEmpty() || query.isEmpty()) return null
        return Request.Builder()
            .url(suggestionUrl.format(Uri.encode(query)))
            .build()
    }

    private fun parseSuggestions(response: Response, query: String): ArrayList<String> {
        val body = response.body.string()
        val result = JSONArray(body)
            .getJSONArray(1)
            .toArrayList<String>()
            .take(MAX_SUGGESTIONS)
        Log.d("WebSearchProvider", "Websearch Query: $query")
        return result as ArrayList
    }

    companion object {
        const val MAX_SUGGESTIONS = 5

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .build()
        }

        fun offlineSearchProvider(context: Context) = SearchProvider(
            id = 1,
            name = context.getString(R.string.search_provider_appsearch),
            iconId = R.drawable.ic_search,
            searchUrl = "",
            suggestionUrl = "",
            enabled = true,
            order = -1,
        )

        private fun defaultProvider(
            name: String,
            iconId: Int,
            searchUrl: String,
            suggestionUrl: String?,
        ) = SearchProvider(
            id = 0,
            name = name,
            iconId = iconId,
            searchUrl = searchUrl,
            suggestionUrl = suggestionUrl,
            enabled = false,
            order = -1,
        )

        private val ALTERNATIVE_TO = defaultProvider(
            name = "AlternativeTo",
            iconId = R.drawable.ic_alternative_to,
            searchUrl = "https://alternativeto.net/browse/search/?q=%s",
            suggestionUrl = null,
        )

        private val BAIDU = defaultProvider(
            name = "Baidu",
            iconId = R.drawable.ic_baidu,
            searchUrl = "https://www.baidu.com/s?wd=%s",
            suggestionUrl = "https://m.baidu.com/su?action=opensearch&ie=UTF-8&wd=%s",
        )

        private val BING = defaultProvider(
            name = "Bing",
            iconId = R.drawable.ic_bing,
            searchUrl = "https://www.bing.com/search?q=%s",
            suggestionUrl = "https://www.bing.com/osjson.aspx?query=%s",
        )

        private val BRAVE = defaultProvider(
            name = "Brave",
            iconId = R.drawable.ic_brave,
            searchUrl = "https://search.brave.com/search?q=%s",
            suggestionUrl = "https://search.brave.com/api/suggest?q=%s&rich=false",
        )

        private val DUCKDUCKGO = defaultProvider(
            name = "DuckDuckGo",
            iconId = R.drawable.ic_ddg,
            searchUrl = "https://duckduckgo.com/?q=%s",
            suggestionUrl = "https://ac.duckduckgo.com/ac/?q=%s&type=list",
        )

        private val ECOSIA = defaultProvider(
            name = "Ecosia",
            iconId = R.drawable.ic_ecosia,
            searchUrl = "https://www.ecosia.org/search?q=%s",
            suggestionUrl = "https://ac.ecosia.org/autocomplete?q=%s&type=list",
        )

        private val GOOGLE = defaultProvider(
            name = "Google",
            iconId = R.drawable.ic_super_g_color,
            searchUrl = "https://www.google.com/search?q=%s",
            suggestionUrl = "https://www.google.com/complete/search?client=chrome&q=%s",
        )

        private val METAGER_ORG = defaultProvider(
            name = "Metager (English)",
            iconId = R.drawable.ic_metager_search,
            searchUrl = "https://metager.org/meta/meta.ger3?eingabe=%s",
            suggestionUrl = null,
        )

        private val METAGER_DE = defaultProvider(
            name = "Metager (German)",
            iconId = R.drawable.ic_metager_search,
            searchUrl = "https://metager.de/meta/meta.ger3?eingabe=%s",
            suggestionUrl = null,
        )

        private val METAGER_ES = defaultProvider(
            name = "Metager (Spanish)",
            iconId = R.drawable.ic_metager_search,
            searchUrl = "https://metager.es/meta/meta.ger3?eingabe=%s",
            suggestionUrl = null,
        )

        private val OPENVERSE = defaultProvider(
            name = "Openverse",
            iconId = R.drawable.ic_openverse,
            searchUrl = "https://openverse.org/search/?q=%s",
            suggestionUrl = null,
        )

        private val PERPLEXITY = defaultProvider(
            name = "Perplexity",
            iconId = R.drawable.ic_perplexity,
            searchUrl = "https://www.perplexity.ai/search?q=%s",
            suggestionUrl = null,
        )

        private val QWANT = defaultProvider(
            name = "Qwant",
            iconId = R.drawable.ic_qwant,
            searchUrl = "https://www.qwant.com/?q=%s",
            suggestionUrl = "https://api.qwant.com/api/suggest/?q=%s&client=opensearch&lang=en"
        )

        private val REDDIT = defaultProvider(
            name = "Reddit",
            iconId = R.drawable.ic_reddit,
            searchUrl = "https://www.reddit.com/search/?q=%s",
            suggestionUrl = null,
        )

        private val SEARX_INFO = defaultProvider(
            name = "Searx.info",
            iconId = R.drawable.ic_searx_search,
            searchUrl = "https://searxng.site/search?q=%s",
            suggestionUrl = "https://searxng.site/autocompleter?q=%s",
        )

        private val STARTPAGE = defaultProvider(
            name = "Startpage",
            iconId = R.drawable.ic_startpage_search,
            searchUrl = "https://www.startpage.com/search?q=%s",
            suggestionUrl = "https://www.startpage.com/suggestions?q=%s&limit=$MAX_SUGGESTIONS&format=json",
        )

        private val SWISSCOWS = defaultProvider(
            name = "Swisscows",
            iconId = R.drawable.ic_swisscows,
            searchUrl = "https://swisscows.com/en/web?query=%s",
            suggestionUrl = "https://swisscows.com/api/suggest?query=%s&itemsCount=$MAX_SUGGESTIONS",
        )

        private val WOLFRAM_ALPHA = defaultProvider(
            name = "Wolfram Alpha",
            iconId = R.drawable.ic_wolfram_alpha,
            searchUrl = "https://www.wolframalpha.com/input?i==%s",
            suggestionUrl = null,
        )

        private val YAHOO = defaultProvider(
            name = "Yahoo",
            iconId = R.drawable.ic_yahoo,
            searchUrl = "https://search.yahoo.com/search?q=%s",
            suggestionUrl = "https://ff.search.yahoo.com/gossip?output=fxjson&command=%s",
        )

        private val YANDEX = defaultProvider(
            name = "Yandex",
            iconId = R.drawable.ic_yandex,
            searchUrl = "https://yandex.ru/search/?text=%s",
            suggestionUrl = "https://suggest.yandex.com/suggest-ff.cgi?part=%s",
        )

        private val YOU = defaultProvider(
            name = "You",
            iconId = R.drawable.ic_you_com,
            searchUrl = "https://you.com/search?q=%s",
            suggestionUrl = null,
        )

        private val MOJEEK = defaultProvider(
            name = "Mojeek",
            iconId = R.drawable.ic_mojeek,
            searchUrl = "https://www.mojeek.com/search?q=%s",
            suggestionUrl = null,
        )

        private val KAGI = defaultProvider(
            name = "Kagi",
            iconId = R.drawable.ic_kagi,
            searchUrl = "https://kagi.com/search?q=%s",
            suggestionUrl = "https://kagi.com/api/autosuggest?q=%s",
        )

        private val MARGINALIA = defaultProvider(
            name = "Marginalia",
            iconId = R.drawable.ic_search,
            searchUrl = "https://search.marginalia.nu/search?query=%s",
            suggestionUrl = null,
        )

        private val SCIRA = defaultProvider(
            name = "Scira",
            iconId = R.drawable.ic_scira,
            searchUrl = "https://scira.ai/?q=%s",
            suggestionUrl = null,
        )

        private val XPRIVO = defaultProvider(
            name = "xPrivo",
            iconId = R.drawable.ic_xprivo_search,
            searchUrl = "https://www.xprivo.com/search/?q=%s",
            suggestionUrl = null,
        )

        private val OPENALTERNATIVE = defaultProvider(
            name = "OpenAlternative",
            iconId = R.drawable.ic_openalternative,
            searchUrl = "https://openalternative.co/?q=%s",
            suggestionUrl = null,
        )

        private val TOGETHER_AI = defaultProvider(
            name = "together.ai",
            iconId = R.drawable.ic_togetherai_chat,
            searchUrl = "https://chat.together.ai/?q=%s",
            suggestionUrl = null,
        )

        private val SEZNAM = defaultProvider(
            name = "Seznam.cz",
            iconId = R.drawable.ic_seznam,
            searchUrl = "https://search.seznam.cz/?q=%s",
            suggestionUrl = null,
        )

        val defaultProviders = listOf(
            ALTERNATIVE_TO, BAIDU, BING, BRAVE, DUCKDUCKGO,
            ECOSIA, GOOGLE, METAGER_ORG, METAGER_DE, METAGER_ES,
            OPENVERSE, PERPLEXITY, QWANT, REDDIT, SEARX_INFO,
            STARTPAGE, SWISSCOWS, WOLFRAM_ALPHA, YAHOO, YANDEX, YOU,
            MOJEEK, KAGI, MARGINALIA, SCIRA, XPRIVO, OPENALTERNATIVE,
            TOGETHER_AI, SEZNAM,
        )

        val addedProvidersV6 = listOf(
            ALTERNATIVE_TO, OPENVERSE, REDDIT, SWISSCOWS
        )

        val addedProvidersV9 = listOf(
            MOJEEK, KAGI, MARGINALIA, SCIRA, XPRIVO, OPENALTERNATIVE,
            TOGETHER_AI, SEZNAM,
        )
    }
}