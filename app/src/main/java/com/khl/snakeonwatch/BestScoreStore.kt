package com.khl.snakeonwatch

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.scores by preferencesDataStore("scores")
private val BEST = intPreferencesKey("best")

class BestScoreStore(private val context: Context) {
    suspend fun load(): Int = context.scores.data.first()[BEST] ?: 0

    /** Never lowers a stored score. */
    suspend fun save(score: Int) {
        context.scores.edit { it[BEST] = maxOf(score, it[BEST] ?: 0) }
    }
}
