package com.xcreenflix.app.ui.home

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xcreenflix.app.data.HomeRepository
import com.xcreenflix.app.data.HomeSectionSpec
import com.xcreenflix.app.data.MediaItem
import com.xcreenflix.app.data.homeSectionSpecs
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class HomeSectionUi(
    val spec: HomeSectionSpec,
    val items: List<MediaItem> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false
)

data class HomeUiState(
    val hero: List<MediaItem> = emptyList(),
    val heroLoading: Boolean = true,
    val heroError: Boolean = false,
    val sections: List<HomeSectionUi> = homeSectionSpecs.map { HomeSectionUi(it) },
    val fatalError: String? = null,
    val fatalOffline: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HomeRepository()
    private val cachePrefs = application.getSharedPreferences("xcreen_home_cache", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val sectionListType = object : TypeToken<List<MediaItem>>() {}.type

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun load(force: Boolean = false) {
        if (!force && loadJob?.isActive == true) return
        loadJob?.cancel()

        if (!repository.hasApiKey) {
            _state.value = HomeUiState(
                heroLoading = false,
                sections = homeSectionSpecs.map { HomeSectionUi(it, loading = false, error = true) },
                fatalError = "Configure a chave do TMDB em local.properties: TMDB_API_KEY=sua_chave_v3"
            )
            return
        }

        val previous = _state.value
        val previousSections = previous.sections.associateBy { it.spec.id }
        val sections = homeSectionSpecs.map { spec ->
            val previousItems = previousSections[spec.id]?.items?.takeIf { it.isNotEmpty() }
            val items = previousItems ?: if (!force) cachedSection(spec.id) else null
            if (items != null) {
                HomeSectionUi(spec = spec, items = items, loading = false, error = false)
            } else {
                HomeSectionUi(spec = spec, loading = true)
            }
        }
        val keptHero = previous.hero
        _state.value = HomeUiState(
            hero = keptHero,
            heroLoading = keptHero.isEmpty(),
            sections = sections
        )

        loadJob = viewModelScope.launch {
            launch { loadHero() }
            homeSectionSpecs.forEach { spec ->
                launch { loadSection(spec) }
            }
        }
    }

    private fun cachedSection(id: String): List<MediaItem>? {
        val raw = cachePrefs.getString("section_$id", null) ?: return null
        return runCatching {
            gson.fromJson<List<MediaItem>>(raw, sectionListType)
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun cacheSection(id: String, items: List<MediaItem>) {
        runCatching {
            cachePrefs.edit().putString("section_$id", gson.toJson(items)).apply()
        }
    }

    private suspend fun loadHero() {
        try {
            val hero = repository.loadHero()
            _state.update {
                it.copy(
                    hero = hero,
                    heroLoading = false,
                    heroError = hero.isEmpty()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFailure(e)
            _state.update { it.copy(heroLoading = false, heroError = true) }
        }
    }

    private suspend fun loadSection(spec: HomeSectionSpec) {
        try {
            val items = repository.loadSection(spec)
            if (items.isNotEmpty()) cacheSection(spec.id, items)
            updateSection(spec.id) {
                it.copy(items = items, loading = false, error = items.isEmpty())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFailure(e)
            updateSection(spec.id) { section ->
                if (section.items.isNotEmpty()) {
                    section.copy(loading = false, error = false)
                } else {
                    section.copy(loading = false, error = true)
                }
            }
        }
    }

    private fun updateSection(id: String, transform: (HomeSectionUi) -> HomeSectionUi) {
        _state.update { state ->
            state.copy(
                sections = state.sections.map { section ->
                    if (section.spec.id == id) transform(section) else section
                }
            )
        }
    }

    private fun handleFailure(error: Exception) {
        val message = friendlyMessage(error)
        when {
            error is HttpException && error.code() == 401 -> {
                _state.update { it.copy(fatalError = message, fatalOffline = false) }
            }
            isOfflineError(error) -> {
                _state.update { it.copy(fatalError = message, fatalOffline = true) }
            }
        }
    }

    private fun isOfflineError(error: Exception): Boolean =
        error is UnknownHostException ||
            error is ConnectException ||
            error is SocketTimeoutException ||
            (error is IOException && error !is HttpException)

    private val offlineMessage =
        "Verifique sua conexão com a internet e tente novamente. " +
            "Se você acabou de trocar entre Wi-Fi e dados móveis, aguarde alguns segundos."

    private fun friendlyMessage(error: Exception): String = when (error) {
        is HttpException -> when (error.code()) {
            401 -> "Chave do TMDB inválida. Confirma a TMDB_API_KEY no local.properties."
            429 -> "Muitos pedidos ao TMDB. Tenta novamente em alguns segundos."
            else -> "O TMDB respondeu com erro ${error.code()}."
        }
        is UnknownHostException, is ConnectException, is SocketTimeoutException, is IOException -> offlineMessage
        else -> error.message?.takeIf { it.isNotBlank() }
            ?: "Não foi possível carregar os títulos."
    }
}
