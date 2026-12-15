package io.github.turhe123.easypercentcalc

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore("percent_calc")

/** Saves the last chosen mode and the history list. */
class Store(private val context: Context) {
    private val modeKey = stringPreferencesKey("mode")
    private val historyKey = stringPreferencesKey("history")

    suspend fun loadMode(): Mode = Logic.modeFromName(context.dataStore.data.first()[modeKey])
    suspend fun loadHistory(): List<String> = Logic.decodeHistory(context.dataStore.data.first()[historyKey])
    suspend fun saveMode(mode: Mode) { context.dataStore.edit { it[modeKey] = mode.name } }
    suspend fun saveHistory(history: List<String>) {
        context.dataStore.edit { it[historyKey] = Logic.encodeHistory(history) }
    }
}
