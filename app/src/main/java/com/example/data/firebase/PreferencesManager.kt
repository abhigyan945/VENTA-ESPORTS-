package com.example.data.firebase

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ventaDataStore by preferencesDataStore(name = "venta_esports_prefs")

class PreferencesManager(private val context: Context) {
    private val readNotificationsKey = stringSetPreferencesKey("read_notification_ids")

    val readNotificationIds: Flow<Set<String>> = context.ventaDataStore.data.map { prefs ->
        prefs[readNotificationsKey] ?: emptySet()
    }

    suspend fun markNotificationRead(notificationId: String) {
        context.ventaDataStore.edit { prefs ->
            val current = prefs[readNotificationsKey] ?: emptySet()
            prefs[readNotificationsKey] = current + notificationId
        }
    }

    suspend fun markAllRead(ids: Collection<String>) {
        context.ventaDataStore.edit { prefs ->
            val current = prefs[readNotificationsKey] ?: emptySet()
            prefs[readNotificationsKey] = current + ids
        }
    }
}
