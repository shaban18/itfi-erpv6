package com.example.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight persisted history for Global Search queries.
 */
class RecentSearchStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _recentQueries = MutableStateFlow(loadQueries())
    val recentQueries: StateFlow<List<String>> = _recentQueries.asStateFlow()

    fun recordQuery(raw: String) {
        val clean = raw.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + _recentQueries.value.filterNot { it.equals(clean, ignoreCase = true) })
            .take(MAX_ITEMS)
        save(updated)
    }

    fun removeQuery(query: String) {
        save(_recentQueries.value.filterNot { it.equals(query, ignoreCase = true) })
    }

    fun clearAll() {
        save(emptyList())
    }

    private fun loadQueries(): List<String> {
        val raw = prefs.getString(KEY_RECENT, "").orEmpty()
        return if (raw.isBlank()) emptyList()
        else raw.split(DELIMITER).filter { it.isNotBlank() }
    }

    private fun save(items: List<String>) {
        prefs.edit().putString(KEY_RECENT, items.joinToString(DELIMITER)).apply()
        _recentQueries.value = items
    }

    companion object {
        private const val PREFS_NAME = "itfi_search_prefs"
        private const val KEY_RECENT = "recent_queries"
        private const val DELIMITER = "\u001F"
        private const val MAX_ITEMS = 8
    }
}
