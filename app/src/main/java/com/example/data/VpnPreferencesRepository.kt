package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PersistedVpnSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.omniTunnelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "omnitunnel_ultra_store"
)

class VpnPreferencesRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val snapshotAdapter = moshi.adapter(PersistedVpnSnapshot::class.java)

    private val storageKey = stringPreferencesKey("omnitunnel_ultra_v1")

    val persistedSnapshotFlow: Flow<PersistedVpnSnapshot?> =
        context.omniTunnelDataStore.data
            .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
            .map { prefs ->
                val rawJson = prefs[storageKey]
                if (rawJson.isNullOrBlank()) {
                    null
                } else {
                    runCatching { snapshotAdapter.fromJson(rawJson) }.getOrNull()
                }
            }

    suspend fun saveSnapshot(snapshot: PersistedVpnSnapshot) {
        val json = runCatching { snapshotAdapter.toJson(snapshot) }.getOrNull() ?: return
        context.omniTunnelDataStore.edit { prefs ->
            prefs[storageKey] = json
        }
    }

    suspend fun clearAll() {
        context.omniTunnelDataStore.edit { prefs ->
            prefs.remove(storageKey)
        }
    }

    fun exportToJson(snapshot: PersistedVpnSnapshot): String {
        return runCatching { snapshotAdapter.indent("  ").toJson(snapshot) }
            .getOrElse { "{}" }
    }

    fun importFromJson(rawJson: String): Result<PersistedVpnSnapshot> {
        return runCatching {
            val parsed = snapshotAdapter.fromJson(rawJson.trim())
                ?: error("Invalid OmniTunnel JSON backup format")
            parsed
        }
    }
}
