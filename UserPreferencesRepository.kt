package com.focusapp.timer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Creates a single instance of DataStore
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gamification_prefs")

class UserPreferencesRepository(private val context: Context) {
    
    companion object {
        val STUDY_STREAK = intPreferencesKey("study_streak")
        val PRODUCTIVITY_SCORE = intPreferencesKey("productivity_score")
        val TOTAL_FOCUS_TIME_MINS = intPreferencesKey("total_focus_time_mins")
    }

    val studyStreak: Flow<Int> = context.dataStore.data.map { it[STUDY_STREAK] ?: 0 }
    
    val productivityScore: Flow<Int> = context.dataStore.data.map { it[PRODUCTIVITY_SCORE] ?: 0 }
    
    val totalFocusTimeMins: Flow<Int> = context.dataStore.data.map { it[TOTAL_FOCUS_TIME_MINS] ?: 0 }

    suspend fun incrementStreak() {
        context.dataStore.edit { prefs ->
            val current = prefs[STUDY_STREAK] ?: 0
            prefs[STUDY_STREAK] = current + 1
        }
    }

    suspend fun addScore(score: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[PRODUCTIVITY_SCORE] ?: 0
            prefs[PRODUCTIVITY_SCORE] = current + score
        }
    }
    
    suspend fun addFocusTime(minutes: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[TOTAL_FOCUS_TIME_MINS] ?: 0
            prefs[TOTAL_FOCUS_TIME_MINS] = current + minutes
        }
    }
    
    suspend fun resetStats() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
