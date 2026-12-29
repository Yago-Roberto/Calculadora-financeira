// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fincalc.yrrc.engine.EngineSnapshot
import com.fincalc.yrrc.engine.HistoryEntry
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "calculadora")

/** Guarda pilha, registradores, TVM, modos e histórico com Jetpack DataStore. */
class Storage(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val engineKey = stringPreferencesKey("engine_v1")
    private val historyKey = stringPreferencesKey("history_v1")

    suspend fun load(): Pair<EngineSnapshot, List<HistoryEntry>> {
        val prefs = context.dataStore.data.first()
        val snap = prefs[engineKey]?.let { runCatching { json.decodeFromString(EngineSnapshot.serializer(), it) }.getOrNull() }
            ?: EngineSnapshot()
        val hist = prefs[historyKey]?.let { runCatching { json.decodeFromString(ListSerializer(HistoryEntry.serializer()), it) }.getOrNull() }
            ?: emptyList()
        return snap to hist
    }

    suspend fun save(snapshot: EngineSnapshot, history: List<HistoryEntry>) {
        val s = json.encodeToString(EngineSnapshot.serializer(), snapshot)
        val h = json.encodeToString(ListSerializer(HistoryEntry.serializer()), history)
        context.dataStore.edit {
            it[engineKey] = s
            it[historyKey] = h
        }
    }
}
