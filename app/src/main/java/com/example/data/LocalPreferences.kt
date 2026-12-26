package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.creatorPrefsStore by preferencesDataStore(name = "creatorpilot_local_prefs")

class LocalPreferences(private val context: Context) {
    companion object {
        private val KEY_YOUTUBE_API_KEY = stringPreferencesKey("youtube_data_api_key")
        private val KEY_YOUTUBE_CHANNEL_INPUT = stringPreferencesKey("youtube_channel_input")
        private val KEY_CUSTOM_FREE_API_LABEL = stringPreferencesKey("custom_free_api_label")
    }

    val youtubeApiKey: Flow<String> = context.creatorPrefsStore.data
        .map { prefs -> prefs[KEY_YOUTUBE_API_KEY].orEmpty() }

    val youtubeChannelInput: Flow<String> = context.creatorPrefsStore.data
        .map { prefs -> prefs[KEY_YOUTUBE_CHANNEL_INPUT].orEmpty() }

    val customFreeApiLabel: Flow<String> = context.creatorPrefsStore.data
        .map { prefs -> prefs[KEY_CUSTOM_FREE_API_LABEL].orEmpty() }

    suspend fun saveYouTubeConfig(apiKey: String, channelInput: String) {
        context.creatorPrefsStore.edit { prefs ->
            prefs[KEY_YOUTUBE_API_KEY] = apiKey.trim()
            prefs[KEY_YOUTUBE_CHANNEL_INPUT] = channelInput.trim()
        }
    }

    suspend fun saveCustomFreeApiNote(label: String) {
        context.creatorPrefsStore.edit { prefs ->
            prefs[KEY_CUSTOM_FREE_API_LABEL] = label.trim()
        }
    }

    suspend fun clearYouTubeKey() {
        context.creatorPrefsStore.edit { prefs ->
            prefs.remove(KEY_YOUTUBE_API_KEY)
        }
    }
}
