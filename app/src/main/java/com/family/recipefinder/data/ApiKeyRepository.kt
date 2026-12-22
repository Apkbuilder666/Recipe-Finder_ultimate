package com.family.recipefinder.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The Gemini key typed in Settings, or else the one built into the app, if any.
 *
 * [prefs] is a file of its own because backups leave it out (see res/xml/backup_rules.xml).
 */
class ApiKeyRepository(private val prefs: SharedPreferences, private val builtIn: String) {

    private val _own = MutableStateFlow(prefs.getString(KEY, null).orEmpty())

    /** The key typed on this phone; empty when there is none. */
    val own: StateFlow<String> = _own.asStateFlow()

    val hasBuiltIn: Boolean get() = builtIn.isNotBlank()

    fun current(): String = own.value.ifEmpty { builtIn }

    /** Returns false, and keeps the old key, when [typed] can't be a key. */
    fun save(typed: String): Boolean {
        val key = typed.filterNot { it.isWhitespace() }
        // Anything else can't go in a request header.
        if (key.length < MIN_LENGTH || key.any { it !in '!'..'~' }) return false
        prefs.edit { putString(KEY, key) }
        _own.value = key
        return true
    }

    fun remove() {
        prefs.edit { remove(KEY) }
        _own.value = ""
    }

    companion object {
        const val PREFS_NAME = "gemini_key"
        private const val KEY = "key"
        private const val MIN_LENGTH = 20
    }
}
