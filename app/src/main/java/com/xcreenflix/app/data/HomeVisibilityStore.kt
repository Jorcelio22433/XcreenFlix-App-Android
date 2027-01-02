package com.xcreenflix.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomeVisibilityPrefs(
    val showHero: Boolean = true,
    val showContinueWatching: Boolean = true,
    val hiddenSections: Set<String> = emptySet()
)

object HomeVisibilityStore {
    private const val PREFS = "xcreen_home_visibility"
    private const val KEY_HERO = "show_hero"
    private const val KEY_CONTINUE = "show_continue"
    private const val KEY_HIDDEN = "hidden_sections"

    private val _prefs = MutableStateFlow(HomeVisibilityPrefs())
    val prefs: StateFlow<HomeVisibilityPrefs> = _prefs.asStateFlow()

    @Volatile
    private var loaded = false

    @Synchronized
    fun state(context: Context): StateFlow<HomeVisibilityPrefs> {
        ensureLoaded(context)
        return _prefs
    }

    @Synchronized
    private fun ensureLoaded(context: Context) {
        if (loaded) return
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _prefs.value = HomeVisibilityPrefs(
            showHero = prefs.getBoolean(KEY_HERO, true),
            showContinueWatching = prefs.getBoolean(KEY_CONTINUE, true),
            hiddenSections = prefs.getStringSet(KEY_HIDDEN, emptySet())
                ?.toSet()
                .orEmpty()
        )
        loaded = true
    }

    @Synchronized
    private fun update(
        context: Context,
        transform: (HomeVisibilityPrefs) -> HomeVisibilityPrefs
    ) {
        ensureLoaded(context)
        val next = transform(_prefs.value)
        _prefs.value = next
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HERO, next.showHero)
            .putBoolean(KEY_CONTINUE, next.showContinueWatching)
            .putStringSet(KEY_HIDDEN, next.hiddenSections)
            .apply()
    }

    fun setHeroVisible(context: Context, visible: Boolean) {
        update(context) { it.copy(showHero = visible) }
    }

    fun setContinueWatchingVisible(context: Context, visible: Boolean) {
        update(context) { it.copy(showContinueWatching = visible) }
    }

    fun setSectionVisible(context: Context, id: String, visible: Boolean) {
        update(context) { current ->
            val hidden = current.hiddenSections.toMutableSet()
            if (visible) hidden.remove(id) else hidden.add(id)
            current.copy(hiddenSections = hidden)
        }
    }

    fun setAllSectionsVisible(context: Context, visible: Boolean) {
        update(context) { current ->
            current.copy(
                hiddenSections = if (visible) {
                    emptySet()
                } else {
                    homeSectionSpecs.map { it.id }.toSet()
                }
            )
        }
    }

    fun showAll(context: Context) {
        update(context) {
            HomeVisibilityPrefs(
                showHero = true,
                showContinueWatching = true,
                hiddenSections = emptySet()
            )
        }
    }

    fun hideAll(context: Context) {
        update(context) { current ->
            current.copy(
                showHero = false,
                showContinueWatching = false,
                hiddenSections = homeSectionSpecs.map { it.id }.toSet()
            )
        }
    }
}
