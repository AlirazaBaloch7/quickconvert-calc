package com.quickconvert.calc.data.history

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

/** Stores the last [MAX_ENTRIES] calculations as JSON in Preferences DataStore (offline, no Room/kapt). */
class HistoryRepository(private val dataStore: DataStore<Preferences>) {

    private val key = stringPreferencesKey("history_json")
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(HistoryEntry.serializer())
    private val idSeed = AtomicLong(System.currentTimeMillis())

    val entries: Flow<List<HistoryEntry>> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { decode(it[key]) }
        .distinctUntilChanged()

    fun newId(): Long = idSeed.incrementAndGet()

    suspend fun add(entry: HistoryEntry) {
        dataStore.edit { prefs ->
            val updated = (listOf(entry) + decode(prefs[key])).take(MAX_ENTRIES)
            prefs[key] = json.encodeToString(serializer, updated)
        }
    }

    suspend fun delete(id: Long) {
        dataStore.edit { prefs ->
            prefs[key] = json.encodeToString(serializer, decode(prefs[key]).filterNot { it.id == id })
        }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(key) }
    }

    private fun decode(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrEmpty()) return emptyList()
        return try {
            json.decodeFromString(serializer, raw)
        } catch (e: SerializationException) {
            emptyList()
        } catch (e: IllegalArgumentException) {
            emptyList()
        }
    }

    companion object {
        const val MAX_ENTRIES = 20
    }
}

/** One-shot hand-off from History to the screen that can reload an entry. */
class HistoryReloadBus {
    private val _pending = MutableStateFlow<HistoryEntry?>(null)
    val pending: StateFlow<HistoryEntry?> = _pending.asStateFlow()

    fun request(entry: HistoryEntry) {
        _pending.value = entry
    }

    fun consume(kinds: Set<HistoryKind>): HistoryEntry? {
        val entry = _pending.value ?: return null
        if (entry.kind !in kinds) return null
        _pending.value = null
        return entry
    }
}
